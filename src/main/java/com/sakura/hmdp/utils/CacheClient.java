package com.sakura.hmdp.utils;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.sakura.hmdp.constant.CacheConstants;

import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class CacheClient {
    private final StringRedisTemplate stringRedisTemplate;

    public void set(String key, Object value, Duration time) {
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value), time);
    }

    // 互斥锁解决缓存击穿问题
    public boolean tryLock(String key) {
        Boolean success = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", CacheConstants.DEFAULT_LOCK_TTL_SECONDS, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(success);
    }

    public void unlock(String key) {
        try {
            stringRedisTemplate.delete(key);
        } catch (Exception e) {
            log.error("Failed to release lock for key={} due to {}", key, e.getMessage());
        }
    }

    public <R, ID> R queryWithPassThrough(
            String keyPrefix,
            ID id,
            Class<R> type,
            java.util.function.Function<ID, R> dbFallback,
            Duration time) {
        String key = keyPrefix + id;
        String cacheValue = stringRedisTemplate.opsForValue().get(key);
        if (cacheValue != null) {
            if (cacheValue.isEmpty()) {
                return null;
            }
            return JSONUtil.toBean(cacheValue, type);
        }
        R result = dbFallback.apply(id);
        if (result == null) {
            stringRedisTemplate.opsForValue().set(key, "", CacheConstants.NULL_CACHE_TTL);
            return null;
        }
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(result), time);
        return result;
    }

    public <R, ID> R queryWithMutex(
            String keyPrefix,
            String lockPrefix,
            ID id,
            Class<R> type,
            java.util.function.Function<ID, R> dbFallback,
            Duration time,
            long lockRetryDelayMillis) {
        String key = keyPrefix + id;

        // 建议：锁的Key应该由 lockPrefix 组成，或者保持统一风格
        String lockKey = (lockPrefix != null ? lockPrefix : keyPrefix) + id + ":lock";

        while (true) {
            // 1. 查询缓存
            String cacheValue = stringRedisTemplate.opsForValue().get(key);
            if (org.springframework.util.StringUtils.hasText(cacheValue)) {
                // 命中缓存，直接返回
                return JSONUtil.toBean(cacheValue, type);
            }
            // 处理缓存穿透的空对象 ("")
            if (cacheValue != null) {
                return null;
            }

            // 2. 尝试获取互斥锁
            boolean lockAcquired = tryLock(lockKey); // 假设 tryLock 内部设置了过期时间防止死锁

            if (!lockAcquired) {
                // 获取锁失败，休眠后重试
                try {
                    TimeUnit.MILLISECONDS.sleep(lockRetryDelayMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // 保持中断状态
                    throw new RuntimeException(e); // 或返回 null，视业务而定
                }
                continue;
            }

            try {
                // 3. 双重检查（Double Check）
                // 获取锁成功后，再次检测缓存是否存在。
                String doubleCheckValue = stringRedisTemplate.opsForValue().get(key);
                if (StringUtils.isNotBlank(doubleCheckValue)) {
                    return JSONUtil.toBean(doubleCheckValue, type);
                }
                if (doubleCheckValue != null) { // 再次检查是否是空值缓存
                    return null;
                }

                // 4. 查询数据库
                R result = dbFallback.apply(id);

                // 5. 重建缓存
                if (result == null) {
                    // 解决缓存穿透：缓存空值，但过期时间应该较短（例如 2分钟）
                    // 假设有一个常量 NULL_CACHE_TTL
                    stringRedisTemplate.opsForValue().set(key, "", Duration.ofMinutes(2));
                    return null;
                }

                // 写入实际数据
                set(key, result, time);
                return result;

            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                // 6. 释放锁
                unlock(lockKey);
            }
        }
    }
}