package com.sakura.hmdp.dto;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload published to RabbitMQ for async voucher order processing.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VoucherOrderMessage implements Serializable {

    private Long orderId;
    private Long voucherId;
    private Long userId;
}
