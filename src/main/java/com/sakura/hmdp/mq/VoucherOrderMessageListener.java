package com.sakura.hmdp.mq;

import com.sakura.hmdp.constant.MqConstants;
import com.sakura.hmdp.dto.VoucherOrderMessage;
import com.sakura.hmdp.exception.BusinessException;
import com.sakura.hmdp.service.VoucherOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes voucher order messages and delegates to the service layer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VoucherOrderMessageListener {

    private final VoucherOrderService voucherOrderService;

    @RabbitListener(queues = MqConstants.VOUCHER_ORDER_QUEUE)
    public void handleVoucherOrder(VoucherOrderMessage message) {
        log.debug("Received voucher order message: {}", message);
        try {
            voucherOrderService.createVoucherOrder(message.getVoucherId(), message.getUserId(), message.getOrderId());
        } catch (BusinessException ex) {
            log.warn("Voucher order {} rejected: {}", message.getOrderId(), ex.getMessage());
        } catch (Exception ex) {
            log.error("Voucher order {} processing failed", message.getOrderId(), ex);
            throw ex;
        }
    }
}
