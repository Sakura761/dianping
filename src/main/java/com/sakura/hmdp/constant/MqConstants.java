package com.sakura.hmdp.constant;

/**
 * Central place for RabbitMQ related constants.
 */
public final class MqConstants {

    private MqConstants() {
    }

    public static final String VOUCHER_ORDER_EXCHANGE = "voucher.order.exchange";
    public static final String VOUCHER_ORDER_QUEUE = "voucher.order.queue";
    public static final String VOUCHER_ORDER_ROUTING_KEY = "voucher.order.created";
}
