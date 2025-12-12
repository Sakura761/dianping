package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.entity.Voucher;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sakura.hmdp.service.VoucherService;

/**
 * Placeholder endpoints for vouchers.
 */
@Slf4j
@RestController
@RequestMapping("/api/voucher")
@Tag(name = "优惠券管理", description = "优惠券相关接口")
@RequiredArgsConstructor
public class VoucherController {

    private final VoucherService voucherService;

    /**
     * 新增普通券
     * @param voucher 优惠券信息
     * @return 优惠券id
     */
    @PostMapping
    public Result addVoucher(@RequestBody Voucher voucher) {
        voucherService.save(voucher);
        return Result.ok(voucher.getId());
    }

    /**
     * 新增秒杀券
     * @param voucher 优惠券信息，包含秒杀信息
     * @return 优惠券id
     */
    @PostMapping("seckill")
    public Result addSeckillVoucher(@RequestBody Voucher voucher) {
        log.info("addSeckillVoucher invoked, voucher={}", voucher);
        voucherService.addSeckillVoucher(voucher);
        return Result.ok(voucher.getId());
    }
    @Operation(summary = "查询商户优惠券", description = "查询指定商户的优惠券列表")
    @GetMapping("/list/{shopId}")
    public Result<Void> queryVouchersByShop(@Parameter(description = "商户ID") @PathVariable("shopId") Long shopId) {
        log.info("queryVouchersByShop invoked, shopId={}", shopId);
        try {
            voucherService.queryVouchersByShop(shopId);
            return Result.ok();
        } catch (UnsupportedOperationException ex) {
            log.warn("Voucher service not implemented: {}", ex.getMessage());
            return Result.fail(501, ex.getMessage());
        } catch (Exception ex) {
            log.error("queryVouchersByShop failed", ex);
            return Result.fail("查询商户优惠券失败，请稍后重试");
        }
    }
}
