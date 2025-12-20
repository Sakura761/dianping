package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.common.UserContext;
import com.sakura.hmdp.constant.CacheConstants;
import com.sakura.hmdp.constant.MqConstants;
import com.sakura.hmdp.dto.VoucherOrderMessage;
import com.sakura.hmdp.entity.VoucherOrder;
import com.sakura.hmdp.exception.BadRequestException;
import com.sakura.hmdp.mapper.VoucherOrderMapper;
import com.sakura.hmdp.service.SeckillVoucherService;
import com.sakura.hmdp.service.VoucherOrderService;
import com.sakura.hmdp.utils.RedisIdWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.Collections;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Default implementation placeholder for voucher order business logic.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder>
        implements VoucherOrderService {

    private final RedisIdWorker redisIdWorker;
    private final SeckillVoucherService seckillVoucherService;
    private final RedissonClient redissonClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final PlatformTransactionManager transactionManager;
    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT=new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("SECKILL.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }
    @Override
    public Long seckillVoucher(Long voucherId) {
        Long userId = UserContext.get().getId();
        //1.执行lua脚本
        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                voucherId.toString(),
                userId.toString()
        );
        //2.判断结果是否为0
        int r = result.intValue();
        if (r != 0) {
            //2.1 不为0，代表没有购买资格
            throw new BadRequestException(r == 1 ? "库存不足" : "不能重复下单");
        }
        long orderId = redisIdWorker.nextId("order");
        VoucherOrderMessage message = new VoucherOrderMessage(orderId, voucherId, userId);
        rabbitTemplate.convertAndSend(MqConstants.VOUCHER_ORDER_EXCHANGE,
                MqConstants.VOUCHER_ORDER_ROUTING_KEY,
                message);
        return orderId;
    }
    @Override
    public Long createVoucherOrder(Long voucherId, Long userId, Long orderId) {
        RLock lock = redissonClient.getLock(CacheConstants.LOCK_ORDER_KEY_PREFIX + userId);
        boolean isLock = lock.tryLock();
        if (!isLock) {
            throw new BadRequestException("不允许重复下单");
        }
        try {
            TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
            return transactionTemplate.execute(status -> {
                Long count = query().eq("user_id", userId)
                        .eq("voucher_id", voucherId).count();
                if (count > 0) {
                    throw new BadRequestException("用户已经购买过一次");
                }
                boolean success = seckillVoucherService.update().setSql("stock = stock - 1")
                        .eq("voucher_id", voucherId).gt("stock", 0).update();
                if (!success) {
                    throw new BadRequestException("库存不足");
                }
                VoucherOrder voucherOrder = new VoucherOrder();
                voucherOrder.setId(orderId);
                voucherOrder.setUserId(userId);
                voucherOrder.setVoucherId(voucherId);
                this.save(voucherOrder);
                return orderId;
            });
        } finally {
            lock.unlock();
        }
    }
}
