package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.entity.ShopType;

import java.util.List;

/**
 * Business abstraction for shop type operations.
 */
public interface ShopTypeService extends IService<ShopType> {

    List<ShopType> listShopTypes();
}
