package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.constant.CacheConstants;
import com.sakura.hmdp.entity.Shop;
import com.sakura.hmdp.mapper.ShopMapper;
import com.sakura.hmdp.service.ShopService;
import com.sakura.hmdp.utils.CacheClient;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
/**
 * Shop service with Redis caching support.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements ShopService {

    private final CacheClient cacheClient;
    private final StringRedisTemplate stringRedisTemplate;

    private static final long LOCK_RETRY_DELAY_MILLIS = 50L;

    @Override
    public Shop queryShopById(Long id) {
        if (id == null) {
            return null;
        }
        Shop shop = cacheClient.queryWithMutex(CacheConstants.SHOP_CACHE_KEY_PREFIX, CacheConstants.SHOP_CACHE_LOCK_PREFIX, id, Shop.class, this::getById, CacheConstants.SHOP_CACHE_TTL, LOCK_RETRY_DELAY_MILLIS);
        return shop;
    }

    @Override
    public List<Shop> queryShopByType(Long typeId, int current, int size) {
        if (typeId == null) {
            return Collections.emptyList();
        }
        int pageSize = size > 0 ? size : CacheConstants.DEFAULT_PAGE_SIZE;
        int pageCurrent = Math.max(current, 1);
        String cacheKey = CacheConstants.SHOP_TYPE_PAGE_CACHE_KEY_PREFIX + typeId + ':' + pageCurrent + ':' + pageSize;
        List<Shop> cached = readShopList(cacheKey);
        if (cached != null) {
            return cached;
        }
        Page<Shop> page = this.lambdaQuery()
                .eq(Shop::getTypeId, typeId)
                .orderByDesc(Shop::getUpdateTime)
                .page(new Page<>(pageCurrent, pageSize));
        List<Shop> records = page.getRecords();
        writeShopList(cacheKey, records);
        return records;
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
