package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.entity.Voucher;

/**
 * Business abstraction for voucher CRUD operations.
 */
public interface VoucherService extends IService<Voucher> {

    void queryVouchersByShop(Long shopId);

    void addSeckillVoucher(Voucher voucher);
}
