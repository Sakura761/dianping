package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.entity.Shop;

import java.util.List;

public interface ShopService extends IService<Shop> {

    Shop queryShopById(Long id);

    List<Shop> queryShopByType(Long typeId, int current, int size);

    List<Shop> queryShopByName(String name, int current, int size);

    public boolean update(Shop shop);
}
