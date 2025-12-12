package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.constant.CacheConstants;
import com.sakura.hmdp.entity.ShopType;
import com.sakura.hmdp.mapper.ShopTypeMapper;
import com.sakura.hmdp.service.ShopTypeService;
import cn.hutool.json.JSONUtil;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements ShopTypeService {

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public List<ShopType> listShopTypes() {
        String cacheKey = CacheConstants.SHOP_TYPE_LIST_CACHE_KEY;
        String cacheValue = stringRedisTemplate.opsForValue().get(cacheKey);
        if (StringUtils.hasText(cacheValue)) {
            return JSONUtil.toList(cacheValue, ShopType.class);
        }
        List<ShopType> types = this.lambdaQuery()
                .orderByAsc(ShopType::getSort)
                .list();
        List<ShopType> result = CollectionUtils.isEmpty(types) ? Collections.emptyList() : types;
        try {
            stringRedisTemplate.opsForValue().set(cacheKey, JSONUtil.toJsonStr(result), CacheConstants.SHOP_TYPE_LIST_CACHE_TTL);
        } catch (DataAccessException ex) {
            log.warn("Failed to cache shop types due to {}", ex.getMessage());
        }
        return result;
    }
}
