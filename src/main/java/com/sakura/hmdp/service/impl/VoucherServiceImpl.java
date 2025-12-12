package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.constant.CacheConstants;
import com.sakura.hmdp.entity.SeckillVoucher;
import com.sakura.hmdp.entity.Voucher;
import com.sakura.hmdp.mapper.VoucherMapper;
import com.sakura.hmdp.service.SeckillVoucherService;
import com.sakura.hmdp.service.VoucherService;

import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default placeholder implementation for voucher operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherServiceImpl extends ServiceImpl<VoucherMapper, Voucher> implements VoucherService {

    private final SeckillVoucherService seckillVoucherService;
    private final StringRedisTemplate stringRedisTemplate;
    @Override
    public void queryVouchersByShop(Long shopId) {
        log.debug("queryVouchersByShop not implemented, shopId={}", shopId);
        throw new UnsupportedOperationException("查询商户优惠券功能暂未实现");
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addSeckillVoucher(Voucher voucher) {
        // 保存优惠券
        save(voucher);
        // 保存秒杀信息
        SeckillVoucher seckillVoucher = new SeckillVoucher();
        seckillVoucher.setVoucherId(voucher.getId());
        seckillVoucher.setStock(voucher.getStock());
        seckillVoucher.setBeginTime(voucher.getBeginTime());
        seckillVoucher.setEndTime(voucher.getEndTime());
        seckillVoucherService.save(seckillVoucher);
        // 将秒杀库存存入Redis
        stringRedisTemplate.opsForValue().set(CacheConstants.SECKILL_STOCK_KEY_PREFIX + voucher.getId(), voucher.getStock().toString());
    }
}
