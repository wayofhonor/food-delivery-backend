package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {

    /**
     * 插入订单数据
     * @param order
     */
    void insert(Orders order);

    /**
     * 根据订单号查询订单
     * @param orderNumber
     */
    @Select("select * from orders where number = #{orderNumber}")
    Orders getByNumber(String orderNumber);

    /**
     * 修改订单信息
     * @param orders
     */
    void update(Orders orders);

    /**
     * 用户订单历史查询
     * @param ordersPageQueryDTO
     * @return
     */
    Page<Orders> pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 根据订单id查询订单数据
     * @param id
     * @return
     */
    @Select("select * from orders where id = #{id}")
    Orders getById(Long id);

    /**
     * 各个状态的订单数量统计
     */
    @Select("select count(id) from orders where status = #{status}")
    Integer statusNumbersByStatus(Integer status);

    /**
     * 查询处于指定状态的订单
     * @param status 订单状态
     * @param orderTime 订单下单时间
     */
    @Select("select * from orders where status = #{status} and order_time < #{orderTime}")
    List<Orders> getByStatusAndOrderTimeLT(Integer status, LocalDateTime orderTime);

    /**
     * 根据订单状态和下单时间查询订单
     * @param status 订单状态
     * @param beginTime 下单时间开始
     * @param endTime 下单时间结束
     */
    BigDecimal sumByTime(Integer status, LocalDateTime beginTime, LocalDateTime endTime);

    /**
     * 根据动态条件统计订单数量
     * @param map 查询条件
     * @return 返回用户数据
     */
    Integer countByMap(Map map);


    /**
     * 销量排名
     * @param begin 开始日期
     * @param end   结束日期
     * @return      返回销量排名数据
     */
    List<GoodsSalesDTO> salesTop10(LocalDateTime begin, LocalDateTime end);

    /**
     * 昨日菜品售卖统计
     * @param beginTime 开始时间
     * @param endTime   结束时间
     * @return          返回昨日菜品售卖统计数据
     */
    List<GoodsSalesDTO> dishSaleYesterday(LocalDateTime beginTime, LocalDateTime endTime);
}
