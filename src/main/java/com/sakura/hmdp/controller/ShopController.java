package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.entity.Shop;
import com.sakura.hmdp.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Placeholder endpoints for shop related APIs.
 */
@Slf4j
@RestController
@RequestMapping("/api/shop")
@RequiredArgsConstructor
@Tag(name = "商户管理", description = "商户相关接口，包括查询商户信息、按类型查询等")
public class ShopController {

    private final ShopService shopService;

    @Operation(summary = "查询商户详情", description = "根据ID查询商户详细信息")
    @GetMapping("/{id}")
    public Result<Shop> getShopById(@Parameter(description = "商户ID") @PathVariable("id") Long id) {
        log.info("getShopById invoked, shopId={}", id);
        Shop shop = shopService.queryShopById(id);
        if (shop == null) {
            return Result.fail(404, "商户不存在");
        }
        return Result.ok(shop);
    }

    @Operation(summary = "按类型查询商户", description = "分页查询指定类型的商户列表")
    @GetMapping("/of/type")
    public Result<List<Shop>> queryShopByType(@Parameter(description = "商户类型ID") @RequestParam("typeId") Long typeId,
                                              @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current,
                                              @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") Integer size) {
        log.info("queryShopByType invoked, typeId={}, current={}, size={}", typeId, current, size);
        return Result.ok(shopService.queryShopByType(typeId, current, size));
    }

    @Operation(summary = "按名称查询商户", description = "分页模糊查询商户列表")
    @GetMapping("/of/name")
    public Result<List<Shop>> queryShopByName(@Parameter(description = "商户名称关键字") @RequestParam("name") String name,
                                              @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current,
                                              @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") Integer size) {
        log.info("queryShopByName invoked, name={}, current={}, size={}", name, current, size);
        return Result.ok(shopService.queryShopByName(name, current, size));
    }
}
