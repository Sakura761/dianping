package com.sakura.hmdp.constant;

import java.time.Duration;

/**
 * Redis key prefixes and default TTLs used across the project.
 */
public final class CacheConstants {

    private CacheConstants() {
    }

    // Shop cache
    public static final String SHOP_CACHE_KEY_PREFIX = "cache:shop:";
    public static final String SHOP_TYPE_PAGE_CACHE_KEY_PREFIX = "cache:shop:type:";
    public static final String SHOP_TYPE_LIST_CACHE_KEY = "cache:shop:type:list";
    public static final Duration SHOP_TYPE_LIST_CACHE_TTL = Duration.ofHours(1);
    public static final String SHOP_NAME_PAGE_CACHE_KEY_PREFIX = "cache:shop:name:";
    public static final Duration SHOP_CACHE_TTL = Duration.ofMinutes(30);
    public static final Duration SHOP_LIST_CACHE_TTL = Duration.ofMinutes(10);
    public static final Duration NULL_CACHE_TTL = Duration.ofMinutes(2);
    public static final String SHOP_CACHE_LOCK_PREFIX = "lock:shop:";
    public static final Duration SHOP_CACHE_LOCK_TTL = Duration.ofSeconds(10);
    public static final String SECKILL_STOCK_KEY_PREFIX = "seckill:stock:";
    public static final String BLOG_LIKED_KEY_PREFIX = "blog:liked:";
    // Common cache defaults
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final String FEED_KEY_PREFIX = "feed:";
}
