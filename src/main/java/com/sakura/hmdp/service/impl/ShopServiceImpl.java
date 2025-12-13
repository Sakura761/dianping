package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.constant.CacheConstants;
import com.sakura.hmdp.constant.SystemConstants;
import com.sakura.hmdp.entity.Shop;
import com.sakura.hmdp.mapper.ShopMapper;
import com.sakura.hmdp.service.ShopService;
import com.sakura.hmdp.utils.CacheClient;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
/**
 * Shop service with Redis caching support.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements ShopService {

    private static final String SHOP_GEO_KEY = "shop:geo:";
    private final CacheClient cacheClient;
    private final StringRedisTemplate stringRedisTemplate;

    private static final long LOCK_RETRY_DELAY_MILLIS = 50L;

    @Override
    public Shop queryShopById(Long id) {
        if (id == null) {
            return null;
        }
        return cacheClient.queryWithMutex(CacheConstants.SHOP_CACHE_KEY_PREFIX, CacheConstants.SHOP_CACHE_LOCK_PREFIX, id, Shop.class, this::getById, CacheConstants.SHOP_CACHE_TTL, LOCK_RETRY_DELAY_MILLIS);
    }

    @Override
    public List<Shop> queryShopByType(Integer typeId, Integer current, Double x, Double y) {
    // 1.判断是否需要根据坐标查询
    if (x == null || y == null) {
        // 不需要坐标查询，按数据库查询
        Page<Shop> page = query()
                .eq("type_id", typeId)
                .page(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE));
        // 返回数据
        return page.getRecords();
    }

    // 2.计算分页参数
    int from = (current - 1) * SystemConstants.DEFAULT_PAGE_SIZE;
    int end = current * SystemConstants.DEFAULT_PAGE_SIZE;

    // 3.查询redis、按照距离排序、分页。结果：shopId、distance
    String key = SHOP_GEO_KEY + typeId;
    GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo() // GEOSEARCH key BYLONLAT x y BYRADIUS 10 WITHDISTANCE
            .search(
                    key,
                    GeoReference.fromCoordinate(x, y),
                    new Distance(5000),
                    RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance().limit(end)
            );
    // 4.解析出id
    if (results == null) {
        return Collections.emptyList();
    }
    List<GeoResult<RedisGeoCommands.GeoLocation<String>>> list = results.getContent();
    if (list.size() <= from) {
        // 没有下一页了，结束
        return Collections.emptyList();
    }
    // 4.1.截取 from ~ end的部分
    List<Long> ids = new ArrayList<>(list.size());
    Map<String, Distance> distanceMap = new HashMap<>(list.size());
    list.stream().skip(from).forEach(result -> {
        // 4.2.获取店铺id
        String shopIdStr = result.getContent().getName();
        ids.add(Long.valueOf(shopIdStr));
        // 4.3.获取距离
        Distance distance = result.getDistance();
        distanceMap.put(shopIdStr, distance);
    });
    // 5.根据id查询Shop
    String idStr = StrUtil.join(",", ids);
    List<Shop> shops = query().in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list();
    for (Shop shop : shops) {
        shop.setDistance(distanceMap.get(shop.getId().toString()).getValue());
    }
    // 6.返回
    return shops;
}

    @Override
    public List<Shop> queryShopByName(String name, int current, int size) {
        if (!StringUtils.hasText(name)) {
            return Collections.emptyList();
        }
        int pageSize = size > 0 ? size : CacheConstants.DEFAULT_PAGE_SIZE;
        int pageCurrent = Math.max(current, 1);
        String cacheKey = CacheConstants.SHOP_NAME_PAGE_CACHE_KEY_PREFIX + name + ':' + pageCurrent + ':' + pageSize;
        List<Shop> cached = readShopList(cacheKey);
        if (cached != null) {
            return cached;
        }
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(Shop::getName, name).orderByDesc(Shop::getUpdateTime);
        Page<Shop> page = this.page(new Page<>(pageCurrent, pageSize), wrapper);
        List<Shop> records = page.getRecords();
        writeShopList(cacheKey, records);
        return records;
    }

    private List<Shop> readShopList(String cacheKey) {
        String cacheValue = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cacheValue == null) {
            return null;
        }
        return JSONUtil.toList(cacheValue, Shop.class);
    }

    private void writeShopList(String cacheKey, List<Shop> shops) {
        try {
            String json = JSONUtil.toJsonStr(shops);
            stringRedisTemplate.opsForValue().set(cacheKey, json, CacheConstants.SHOP_LIST_CACHE_TTL);
        } catch (DataAccessException e) {
            log.warn("Failed to cache shop list key={} due to {}", cacheKey, e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(Shop shop) {
        Long id = shop.getId();
        if (id == null) {
            return false;
        }
        updateById(shop);
        String cacheKey = CacheConstants.SHOP_CACHE_KEY_PREFIX + id;
        try {
            stringRedisTemplate.delete(cacheKey);
        } catch (DataAccessException e) {
            log.warn("Failed to delete shop cache for id={} due to {}", id, e.getMessage());
        }
        return true;
    }

}
