package com.sky.task;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时处理订单任务
 */
@Slf4j
@Component
public class OrderTask {
    @Autowired
    private OrderMapper orderMapper;
    /**
     * 处理超时未支付订单(1分钟执行一次)
     */
    //@Scheduled(cron = "1/5 * * * * ?")
    //@Scheduled(cron = "0 * * * * ?")
    public void processTimeoutOrder(){
        log.info("处理处于待支付超时订单");
        // 查询处于待支付且未支付超过15分钟的订单
        LocalDateTime time = LocalDateTime.now().plusMinutes(-15);
        List<Orders> ordersTimeOut = orderMapper.getByStatusAndOrderTimeLT(Orders.PENDING_PAYMENT, time);

        ordersTimeOut.forEach(order -> {
            log.info("处理待支付订单：{}", order.getId());
            order.setStatus(Orders.CANCELLED);
            order.setCancelReason("订单支付超时，自动取消订单");
            order.setCancelTime(LocalDateTime.now());
            orderMapper.update(order);
        });

    }

    /**
     * 处理一直处于派送中的订单（每天凌晨1点执行一次）
     */
    //@Scheduled(cron="0/5 * * * * ?")
    //@Scheduled(cron = "0 0 1 * * ?")
    public void processDeliveryOrder(){
        log.info("处理处于派送中的订单");
        // 查询处于派送中
        LocalDateTime time = LocalDateTime.now().plusMinutes(-60);
        List<Orders> ordersTimeOut = orderMapper.getByStatusAndOrderTimeLT(Orders.DELIVERY_IN_PROGRESS, time);

        ordersTimeOut.forEach(order -> {
            log.info("处理派送中订单：{}", order.getId());
            order.setStatus(Orders.CANCELLED);
            orderMapper.update(order);
        });
    }
}
