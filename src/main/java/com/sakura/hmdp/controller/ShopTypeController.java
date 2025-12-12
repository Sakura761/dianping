package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.entity.ShopType;
import com.sakura.hmdp.service.ShopTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Placeholder endpoints for shop type related APIs.
 */
@Slf4j
@RestController
@RequestMapping("/api/shop-type")
@Tag(name = "商户类型", description = "商户类型相关接口")
@RequiredArgsConstructor
public class ShopTypeController {

    private final ShopTypeService shopTypeService;

    @Operation(summary = "查询商户类型列表", description = "获取所有商户类型")
    @GetMapping("/list")
    public Result<List<ShopType>> listShopTypes() {
        log.info("listShopTypes invoked");
        return Result.ok(shopTypeService.listShopTypes());
    }
}
