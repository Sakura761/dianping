package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sakura.hmdp.service.VoucherOrderService;

/**
 * Placeholder endpoints for voucher orders.
 */
@Slf4j
@RestController
@RequestMapping("/api/voucher-order")
@Tag(name = "优惠券订单", description = "优惠券订单相关接口，包括秒杀下单等")
@RequiredArgsConstructor
public class VoucherOrderController {

    private final VoucherOrderService voucherOrderService;

    @Operation(summary = "秒杀优惠券", description = "抢购指定的秒杀优惠券")
    @PostMapping("/seckill/{voucherId}")
    public Result<Long> seckillVoucher(@Parameter(description = "优惠券ID") @PathVariable("voucherId") Long voucherId) {
        log.info("seckillVoucher invoked, voucherId={}", voucherId);
        Long orderId = voucherOrderService.seckillVoucher(voucherId);
        return Result.ok(orderId, "抢购成功");
    }
}
