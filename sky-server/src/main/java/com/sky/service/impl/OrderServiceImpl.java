package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.context.BaseContext;
import com.sky.dto.*;
import com.sky.entity.*;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.utils.HttpClientUtil;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import com.sky.websocket.WebSocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OrderServiceImpl implements OrderService {
    private Long ORDER_ID;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderDetailMapper orderDetailMapper;
    @Autowired
    private AddressBookMapper addressBookMapper;
    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WeChatPayUtil weChatPayUtil;
    @Autowired
    private WebSocketServer webSocketServer;

    @Value("${sky.shop.address}")
    private String shopAddress;
    @Value("${sky.baidu.ak}")
    private String ak;

    /**
     * 用户下单
     * @param ordersSubmitDTO
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO) {

        //处理各种业务异常（地址簿为空，购物车数据为空）
        //查询地址簿数据
        AddressBook addressBook = addressBookMapper.getById(ordersSubmitDTO.getAddressBookId());
        if (addressBook == null){
            //地址簿为空，不能下单
            throw new AddressBookBusinessException(MessageConstant.ADDRESS_BOOK_IS_NULL);
        }
        // 检查配送地址是否超出范围
        checkOutOfRange(addressBook.getDetail());
        //查询用户购物车数据
        Long userId = BaseContext.getCurrentId();
        ShoppingCart shoppingCart = ShoppingCart.builder()
                .userId(userId)
                .build();
        List<ShoppingCart> shoppingCartList = shoppingCartMapper.list(shoppingCart);
        if (shoppingCartList == null || shoppingCartList.isEmpty()){
            //购物车数据为空，不能下单
            throw new ShoppingCartBusinessException(MessageConstant.SHOPPING_CART_IS_NULL);
        }

        //向订单表插入1条数据
        Orders order = new Orders();
        BeanUtils.copyProperties(ordersSubmitDTO, order);
        order.setUserId(userId);
        order.setNumber(String.valueOf(System.currentTimeMillis()));
        order.setPayStatus(Orders.UN_PAID);
        order.setStatus(Orders.PENDING_PAYMENT);
        order.setPhone(addressBook.getPhone());
        order.setAddress(addressBook.getDetail());
        order.setConsignee(addressBook.getConsignee());
        order.setOrderTime(LocalDateTime.now());

        orderMapper.insert(order);
        ORDER_ID = order.getId();
        //向订单明细表插入n条数据
        List<OrderDetail> orderDetailList = new ArrayList<>();
        for (ShoppingCart cart : shoppingCartList) {
            OrderDetail orderDetail = new OrderDetail();
            BeanUtils.copyProperties(cart, orderDetail);
            orderDetail.setOrderId(order.getId());
            orderDetailList.add(orderDetail);
        }
        orderDetailMapper.insertBatch(orderDetailList);
        //清空用户当前购物车数据
        shoppingCartMapper.deleteByUserId(userId);
        //封装VO并返回结果
        OrderSubmitVO orderSubmitVO = OrderSubmitVO.builder()
                .id(order.getId())
                .orderNumber(order.getNumber())
                .orderAmount(order.getAmount())
                .orderTime(order.getOrderTime())
                .build();
        return orderSubmitVO;
    }

    /**
     * 订单支付
     *
     * @param ordersPaymentDTO
     * @return
     */
    public OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.getById(userId);

        //调用微信支付接口，生成预支付交易单
        /*
        JSONObject jsonObject = weChatPayUtil.pay(
                ordersPaymentDTO.getOrderNumber(), //商户订单号
                new BigDecimal(0.01), //支付金额，单位 元
                "苍穹外卖订单", //商品描述
                user.getOpenid() //微信用户的openid
        );

        if (jsonObject.getString("code") != null && jsonObject.getString("code").equals("ORDERPAID")) {
            throw new OrderBusinessException("该订单已支付");
        }*/

        JSONObject jsonObject = new JSONObject();
        jsonObject.put("code", "ORDERPAID");
        Integer orderStauts = Orders.TO_BE_CONFIRMED;
        Integer paymentStatus = Orders.PAID;
        LocalDateTime checkoutTime = LocalDateTime.now();
        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
        vo.setPackageStr(jsonObject.getString("package"));
        Orders orders = Orders.builder()
                .id(ORDER_ID)
                .status(orderStauts)
                .payStatus(paymentStatus)
                .checkoutTime(checkoutTime)
                .build();
        paymentNotify(orders.getId(), 1L);
        orderMapper.update(orders);

        return vo;
    }

    /**
     * 支付成功，修改订单状态
     *
     * @param outTradeNo
     */
    public void paySuccess(String outTradeNo) {

        // 根据订单号查询订单
        Orders ordersDB = orderMapper.getByNumber(outTradeNo);

        // 根据订单id更新订单的状态、支付方式、支付状态、结账时间
        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.update(orders);
    }

    /**
     * 用户历史订单查询
     *
     * @param ordersPageQueryDTO
     * @return
     */
    public PageResult pageQuery(OrdersPageQueryDTO ordersPageQueryDTO) {
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        ordersPageQueryDTO.setUserId(BaseContext.getCurrentId());
        List<OrderVO> list = new ArrayList<>();
        Page<Orders> page = orderMapper.pageQuery(ordersPageQueryDTO);
        if (page != null && page.getTotal() > 0) {
            for (Orders orders : page){
                Long orderId = orders.getId();
                List<OrderDetail> orderDetailList = orderDetailMapper.getByOrderId(orderId);
                OrderVO orderVO = new OrderVO();
                BeanUtils.copyProperties(orders, orderVO);
                orderVO.setOrderDetailList(orderDetailList);
                list.add(orderVO);
            }
        }

        return new PageResult(page.getTotal(), list);
    }

    /**
     * 用户端取消订单
     *
     * @param id 订单id
     */
    public void userCancel(Long id) throws Exception {
        // 获取当前订单并判断是否存在该订单
        Orders ordersDB = orderMapper.getById(id);

        if (ordersDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }

        // 判断订单状态——1.待支付2.待接单3.待派送4.派送中5.已完成6.已取消
        if (ordersDB.getStatus() > 2) {
            // 订单大于2时无法取消订单
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }

        Orders orders = new Orders();
        orders.setId(orders.getId());
        // 若订单状态处于已支付待接单状态则需要退款
        if (ordersDB.getStatus().equals(Orders.TO_BE_CONFIRMED)) {
            //由于退款需要用到有营业资格的商业用户所以只能先注释此退款功能
            //weChatPayUtil.refund(ordersDB.getNumber(), ordersDB.getNumber(), new BigDecimal("0.01"), new BigDecimal("0.01"));
            orders.setPayStatus(Orders.REFUND);
        }

        // 更新订单状态
        orders.setStatus(Orders.CANCELLED);
        orders.setCancelReason("用户取消");
        orders.setCancelTime(LocalDateTime.now());
        orderMapper.update(orders);
    }

    /**
     * 订单详情
     *
     * @param id 订单id
     * @return
     */
    public OrderVO orderDetailByOrderId(Long id) {
        // 获取数据订单信息并判断是否存在该订单
        Orders orderDB = orderMapper.getById(id);
        if (orderDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        // 获取订单详情
        List<OrderDetail> detailList = orderDetailMapper.getByOrderId(orderDB.getId());
        OrderVO orderVO = new OrderVO();
        BeanUtils.copyProperties(orderDB, orderVO);
        orderVO.setOrderDetailList(detailList);
        return orderVO;
    }

    /**
     * 再来一单
     * @param id 订单id
     */
    public void repeat(Long id) {
        // 查询当前订单详情
        List<OrderDetail> orderDetailList = orderDetailMapper.getByOrderId(id);
        // 将订单详情复制到购物车
        List<ShoppingCart> cartList = orderDetailList.stream().map(detail -> {
            ShoppingCart cart = new ShoppingCart();
            // 将原订单详情里的菜品信息复制到购物车
            BeanUtils.copyProperties(detail, cart, "id");
            cart.setUserId(BaseContext.getCurrentId());
            cart.setCreateTime(LocalDateTime.now());
            return cart;
        }).collect(Collectors.toList());
        // 将购物车数据批量插入数据库
        shoppingCartMapper.insertBatch(cartList);
    }

    /**
     * 订单分页查询（admin）
     * @param ordersPageQueryDTO
     * @return
     */
    public PageResult pageQueryAdmin(OrdersPageQueryDTO ordersPageQueryDTO) {
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        Page<Orders> page = orderMapper.pageQuery(ordersPageQueryDTO);
        List<OrderVO> list = getOrderVOList(page);
        return new PageResult(page.getTotal(), list);
    }

    /**
     * 统计各个订单状态数量
     */
    public OrderStatisticsVO countStatus() {
        // 待接单状态数量
        Integer toBeConfirmed = orderMapper.statusNumbersByStatus(Orders.TO_BE_CONFIRMED);
        // 待派送状态数量
        Integer confirmed = orderMapper.statusNumbersByStatus(Orders.CONFIRMED);
        // 派送中状态数量
        Integer deliveryInProgress = orderMapper.statusNumbersByStatus(Orders.DELIVERY_IN_PROGRESS);

        OrderStatisticsVO orderStatisticsVO = new OrderStatisticsVO();
        orderStatisticsVO.setToBeConfirmed(toBeConfirmed);
        orderStatisticsVO.setConfirmed(confirmed);
        orderStatisticsVO.setDeliveryInProgress(deliveryInProgress);
        return orderStatisticsVO;
    }

    /**
     * 接单
     * @param ordersConfirmDTO
     */
    public void confirmById(OrdersConfirmDTO ordersConfirmDTO) {
        // 将订单的状态改为已接单
        Orders orders = Orders.builder()
                .id(ordersConfirmDTO.getId())
                .status(Orders.CONFIRMED)
                .build();
        orderMapper.update(orders);
    }

    /**
     * 拒单
     * @param ordersRejectionDTO
     */
    public void rejectById(OrdersRejectionDTO ordersRejectionDTO) throws Exception {
        Long orderId = ordersRejectionDTO.getId();
        Orders ordersDB = orderMapper.getById(orderId);
        // 查询当前订单状态——只有待接单(=2)状态才可以拒单
        if (ordersDB == null || !ordersDB.getStatus().equals(Orders.TO_BE_CONFIRMED)) {
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        // 将订单状态改为取消且补充拒单原因，同时如果客户已付款，则需要给客户退款——目前无法模拟微信支付，所以无法测试此功能
        Integer payStatus = ordersDB.getPayStatus();
        if (payStatus.equals(Orders.PAID)) {
            //String refund = weChatPayUtil.refund(
            //        ordersDB.getNumber(), ordersDB.getNumber(),
            //        new BigDecimal("0.01"), new BigDecimal("0.01"));
            payStatus = Orders.REFUND;
            //log.info("订单退款成功，结果：{}", refund);
        }

        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .cancelReason("商家拒单")
                .status(Orders.CANCELLED)
                .payStatus(payStatus)
                .rejectionReason(ordersRejectionDTO.getRejectionReason())
                .cancelTime(LocalDateTime.now())
                .build();
        orderMapper.update(orders);

    }

    /**
     * 管理端取消订单
     * @param ordersCancelDTO
     */
    public void adminCancel(OrdersCancelDTO ordersCancelDTO) throws Exception{
        Orders orderDB = orderMapper.getById(ordersCancelDTO.getId());

        if (orderDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        Integer payStatus = orderDB.getPayStatus();
        // 如果用户已经付款则需要退款
        if (payStatus.equals(Orders.PAID)){
            //String refund = weChatPayUtil.refund(
            //        orderDB.getNumber(), orderDB.getNumber(),
            //        new BigDecimal("0.01"), new BigDecimal("0.01"));
            payStatus = Orders.REFUND;
            //log.info("订单退款成功，结果：{}", refund);
        }

        // 更新订单状态为取消
        Orders orders = Orders.builder()
                .id(ordersCancelDTO.getId())
                .payStatus(payStatus)
                .status(Orders.CANCELLED)
                .cancelReason(ordersCancelDTO.getCancelReason())
                .cancelTime(LocalDateTime.now())
                .build();
        orderMapper.update(orders);

    }

    /**
     * 派送订单
     * @param id
     */
    public void deliveryById(Long id) {
       Orders orderDB = orderMapper.getById(id);
       // 只有待派送（已接单=3）的订单可以派送
       if (orderDB == null || !orderDB.getStatus().equals(Orders.CONFIRMED)){
           throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
       }
       // 更新订单状态为派送中
       Orders orders = Orders.builder()
               .id(id)
               .status(Orders.DELIVERY_IN_PROGRESS)
               .build();
       orderMapper.update(orders);

    }

    /**
     * 完成订单
     * @param id
     */
    public void complete(Long id) {
        Orders orderDB = orderMapper.getById(id);
        // 只有派送中的订单才可以完成
        if (orderDB == null || !orderDB.getStatus().equals(Orders.DELIVERY_IN_PROGRESS)) {
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        // 订单完成，更新订单状态为完成
        Orders orders = Orders.builder()
                .id(id)
                .status(Orders.COMPLETED)
                .deliveryTime(LocalDateTime.now())
                .build();
        orderMapper.update(orders);
    }

    /**
     * 催单
     * @param id 订单id
     */
    public void reminder(Long id) {
        // 获取订单信息
        Orders orderDB = orderMapper.getById(id);

        // 如果订单不存在或者状态不是待接单状态则无法催单
        if (orderDB == null || !orderDB.getStatus().equals(Orders.TO_BE_CONFIRMED)){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }

        // 发送消息给客户端
        paymentNotify(id, 2L);
    }

    // 接单/催单提醒
    private void paymentNotify(Long orderId, Long type){
        //获取订单号
        String orderNumber = orderMapper.getById(orderId).getNumber();

        Map message = new HashMap();
        message.put("type", type);   // 1：来单提醒，2：派送催单
        message.put("orderId", orderId.toString()); // 订单id
        message.put("content", "订单号：" + orderNumber);   // 内容
        String msg = JSON.toJSONString(message);    // 转成Json字符串
        webSocketServer.sendToAllClient(msg);
    }

    //获取全部订单信息
    private List<OrderVO> getOrderVOList(Page<Orders> page){
        List<OrderVO> list = new ArrayList<>();
        if (page != null && !CollectionUtils.isEmpty(page.getResult())) {
            for (Orders orders : page){
                OrderVO orderVO = new OrderVO();
                BeanUtils.copyProperties(orders, orderVO);
                List<OrderDetail> orderDetailList = orderDetailMapper.getByOrderId(orders.getId());
                String dishesStr = getOrderDishesStr(orderDetailList);
                orderVO.setOrderDishes(dishesStr);
                list.add(orderVO);
            }
        }
        return list;
    }

    //获取订单菜品信息并转为字符串
    private String getOrderDishesStr(List<OrderDetail> orderDetailList){
        StringBuilder sb = new StringBuilder();
        for (OrderDetail orderDetail : orderDetailList){
            sb.append(orderDetail.getName()).append("x").append(orderDetail.getNumber()).append(";");
        }
        return sb.toString();
    }

    private void checkOutOfRange(String address){
        Map<String, String> map = new HashMap<>();
        map.put("address", shopAddress);    //店铺地址信息
        map.put("output", "json");      //返回数据格式
        map.put("ak", ak);              //百度地图接口密钥

        // 获取百度地图接口返回的店铺的经纬度
        String shopCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);

        JSONObject jsonObject = JSONObject.parseObject(shopCoordinate);
        // 判断获取店铺经纬度是否成功
        if (!jsonObject.getString("status").equals("0")) {
            throw new OrderBusinessException("店铺地址获取失败");
        }
        // 店铺地址获取成功，则取出经纬度
        JSONObject location = jsonObject.getJSONObject("result").getJSONObject("location");
        String lat = location.getString("lat");
        String lng = location.getString("lng");
        // 店铺地址经纬度
        String shoopLngLat = lat + "," + lng;

        // 获取用户地址经纬度
        map.put("address", address);
        String userCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);
        jsonObject = JSONObject.parseObject(userCoordinate);
        if (!jsonObject.getString("status").equals("0")) {
            throw new OrderBusinessException("收货地址获取失败");
        }
        location = jsonObject.getJSONObject("result").getJSONObject("location");
        // 收货地址经纬度
        String userLngLat = location.getString("lat") + "," + location.getString("lng");

        map.put("origin", shoopLngLat); // 起点
        map.put("destination", userLngLat); // 终点
        map.put("steps_info", "0"); // 是否下发step信息，0：否，1：是
        // 路线规划
        String json = HttpClientUtil.doGet("https://api.map.baidu.com/directionlite/v1/driving", map);
        jsonObject = JSONObject.parseObject(json);

        if (!jsonObject.getString("status").equals("0")){
            throw new OrderBusinessException("获取配送路线失败");
        }
        // 数据解析
        JSONArray routes = jsonObject.getJSONObject("result").getJSONArray("routes");
        Integer distance = routes.getJSONObject(0).getInteger("distance");

        // 判断店铺与收货地点距离是否大于5000
        if (distance > 5000){
            throw new OrderBusinessException("超出配送范围");
        }
    }
}
