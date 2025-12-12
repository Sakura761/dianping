package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.entity.VoucherOrder;

/**
 * Service abstraction for voucher order operations.
 */
public interface VoucherOrderService extends IService<VoucherOrder> {

    /**
     * Execute seckill ordering flow for the specified voucher.
     *
     * @param voucherId voucher identifier
     */
    Long seckillVoucher(Long voucherId);

    Long createVoucherOrder(Long voucherId, Long userId, Long orderId);
}
