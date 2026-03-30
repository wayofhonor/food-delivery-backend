package com.sky.service;

import com.sky.dto.*;
import com.sky.result.PageResult;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;

public interface OrderService {

    /**
     * 用户下单
     * @param ordersSubmitDTO
     * @return
     */
    OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO);

    /**
     * 用户支付
     * @param ordersPaymentDTO
     * @return
     */
    OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception;

    /**
     * 支付成功，修改订单状态
     * @param outTradeNo
     */
    void paySuccess(String outTradeNo);

    /**
     * 用户订单历史列表
     * @param ordersPageQueryDTO
     * @return
     */
    PageResult pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 用户取消订单
     * @param id 订单id
     */
    void userCancel(Long id) throws Exception;

    /**
     * 订单详情
     * @param id 订单id
     */
    OrderVO orderDetailByOrderId(Long id);

    /**
     * 用户再来一单
     * @param id 订单id
     */
    void repeat(Long id);

    /**
     * 订单搜索（admin）
     * @param ordersPageQueryDTO
     * @return
     */
    PageResult pageQueryAdmin(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 统计订单数量
     */
    OrderStatisticsVO countStatus();

    /**
     * 接单
     * @param ordersConfirmDTO
     */
    void confirmById(OrdersConfirmDTO ordersConfirmDTO);

    /**
     * 拒单
     * @param ordersRejectionDTO
     */
    void rejectById(OrdersRejectionDTO ordersRejectionDTO) throws Exception;

    /**
     * 管理员取消订单
     * @param ordersCancelDTO
     */
    void adminCancel(OrdersCancelDTO ordersCancelDTO) throws Exception;

    /**
     * 派送订单
     * @param id
     */
    void deliveryById(Long id);

    /**
     * 完成订单
     * @param id
     */
    void complete(Long id);

    /**
     * 催单
     * @param id
     */
    void reminder(Long id);
}
