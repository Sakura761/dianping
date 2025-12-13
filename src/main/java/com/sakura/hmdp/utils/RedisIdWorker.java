package com.sakura.hmdp.utils;

import com.sakura.hmdp.constant.CacheConstants;
import java.time.LocalDateTime;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisIdWorker {
    private final StringRedisTemplate stringRedisTemplate;
    
    public long nextId(String keyPrefix) {
        // Implementation for generating a unique ID using Redis
        // This is a placeholder implementation
        //利用时间戳和自增序列生成ID
        LocalDateTime now = LocalDateTime.now();
        long timestamp = now.toEpochSecond(java.time.ZoneOffset.UTC) - CacheConstants.ID_GENERATOR_BEGIN_TIMESTAMP;
        String today = now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy:MM:dd"));
        Long count = stringRedisTemplate.opsForValue().increment(CacheConstants.INCREMENT_KEY_PREFIX + keyPrefix + ":" + today); 
        return (timestamp << CacheConstants.ID_GENERATOR_COUNT_BITS) | count;
    }
    public static void main(String[] args) {
        PasswordEncoder passwordEncoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        System.out.println(passwordEncoder.encode("123456"));

    }
}
