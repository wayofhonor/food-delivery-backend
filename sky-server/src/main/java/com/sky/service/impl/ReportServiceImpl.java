package com.sky.service.impl;

import com.sky.dto.GoodsSalesDTO;
import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.vo.DishSaleYesterdayVO;
import com.sky.vo.OrderReportVO;
import com.sky.vo.SalesTop10ReportVO;
import com.sky.vo.TurnoverReportVO;
import com.sky.vo.UserReportVO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportServiceImpl implements ReportService {
    @Autowired
    OrderMapper orderMapper;
    @Autowired
    UserMapper userMapper;

    /**
     * 营业额统计
     * @param begin 开始日期
     * @param end   结束日期
     * @return      返回营业额数据
     */
    public TurnoverReportVO getTurnoverStatistics(LocalDate begin, LocalDate end) {
        // 用集合存放开始日期至结束日期
        List<LocalDate> dateList = new ArrayList<>();

        dateList.add(begin);
        while (!begin.equals(end)) {
            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        List<BigDecimal> turnoverList = new ArrayList<>();
        /**
         * -- 查询日期在begin到end期间内每一天的营业额，要求状态为已完成
         * select sum(amount) as 营业额 from orders
         * where status = 5
         * and order_time >= '2025-01-01'
         * and order_time <= '2026-01-31'
         * group by DATE_FORMAT(order_time, '%Y-%m-%d');
         * 但如果某一天的营业额为0，则不会返回此日期
         */
        dateList.forEach(date -> {
            // date这个日期的最开始的时间——00:00:00
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            // date这个日期的结尾的时间——23:59:59
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            // select sum(amount) from orders where status = 5 and order_time >= beginTime and order_time <= endTime
            BigDecimal turnover = orderMapper.sumByTime(Orders.COMPLETED ,beginTime, endTime);
            // 判断是否为null，如果为null则设为0
            turnover = turnover == null ? BigDecimal.ZERO : turnover;
            // 只保留两位小数
            turnover = turnover.setScale(2, BigDecimal.ROUND_HALF_UP);
            turnoverList.add(turnover);
        });

        String dateString = StringUtils.join(dateList, ",");
        String turnoverString = StringUtils.join(turnoverList, ",");
        return TurnoverReportVO
                .builder()
                .dateList(dateString)
                .turnoverList(turnoverString)
                .build();
    }

    /**
     * 用户统计
     * @param begin 开始日期
     * @param end   结束日期
     * @return      返回用户数据
     */
    public UserReportVO getUserStatistics(LocalDate begin, LocalDate end) {
        // 用集合存放开始日期至结束日期
        List<LocalDate> dateList = new ArrayList<>();

        dateList.add(begin);
        while (!begin.equals(end)) {
            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        // 总用户数量——select count(id) from user where create_time < ?
        List<Integer> totalUserList = new ArrayList<>();
        // 新增用户数量——select count(id) from user where create_time > ? and create_time < ?
        List<Integer> newUserList = new ArrayList<>();
        dateList.forEach(date -> {
            // date这个日期的最开始的时间——00:00:00
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            // date这个日期的结尾的时间——23:59:59
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);

            Map map = new HashMap();
            map.put("end", endTime);
            // 总用户数量
            totalUserList.add(userMapper.countByMap(map));
            map.put("begin", beginTime);
            // 新增用户数量
            newUserList.add(userMapper.countByMap(map));
        });
        return UserReportVO.builder()
                .dateList(StringUtils.join(dateList, ","))
                .newUserList(StringUtils.join(newUserList, ","))
                .totalUserList(StringUtils.join(totalUserList, ","))
                .build();
    }

    /**
     * 订单统计
     * @param begin 开始日期
     * @param end   结束日期
     * @return      返回订单数据
     */
    public OrderReportVO getOrderStatistics(LocalDate begin, LocalDate end) {
        // 用集合存放开始日期至结束日期
        List<LocalDate> dateList = new ArrayList<>();

        dateList.add(begin);
        while (!begin.equals(end)) {
            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        // 遍历dateList集合，查询每天订单总量和有效订单数
        List<Integer> orderCountList = new ArrayList<>();
        List<Integer> validOrderCountList = new ArrayList<>();
        // 订单完成率 = 有效订单数/订单总数
        Double orderCompletionRate = 0.0;
        dateList.forEach(date -> {
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            // 查询每日订单总数 select count(id) from orders where order_time > ? and order_time < ?
            orderCountList.add(getOrderCount(beginTime, endTime, null));

            // 查询每日有效订单数 select count(id) from orders where order_time > ? and order_time < ? and status = 5
            validOrderCountList.add(getOrderCount(beginTime, endTime, Orders.COMPLETED));
        });

        // 订单总数
        Integer totalOrderCount = orderCountList.stream().reduce(Integer::sum).get();
        // 有效订单数
        Integer validOrderCount = validOrderCountList.stream().reduce(Integer::sum).get();

        // 计算订单完成率
        if (totalOrderCount != 0){
            orderCompletionRate = validOrderCount.doubleValue() / totalOrderCount;
        }

        return OrderReportVO.builder()
                .dateList(StringUtils.join(dateList, ","))
                .validOrderCountList(StringUtils.join(validOrderCountList, ","))
                .orderCountList(StringUtils.join(orderCountList, ","))
                .totalOrderCount(totalOrderCount)
                .validOrderCount(validOrderCount)
                .orderCompletionRate(orderCompletionRate)
                .build();
    }

    /**
     * 销量排名
     * @param begin 开始日期
     * @param end   结束日期
     * @return      返回销量排名数据
     */
    public SalesTop10ReportVO getSalesTop10(LocalDate begin, LocalDate end) {
        // 用集合Map存放开始日期至结束日期的销量前十的商品名称和销量
        /*
         // 另一种方法
         List<Map<String, Object>> salesTop10 = orderMapper.salesTop10(begin, end);
         List<Object> nameList = salesTop10.stream().map(map ->
         map.get("name")
         ).collect(Collectors.toList());
         List<Object> numberList = salesTop10.stream().map(map ->
         map.get("number")
         ).collect(Collectors.toList());
         */
        // 课程方法
        LocalDateTime beginTime = LocalDateTime.of(begin, LocalTime.MIN);
        LocalDateTime endTime = LocalDateTime.of(end, LocalTime.MAX);

        List<GoodsSalesDTO> goodsList = orderMapper.salesTop10(beginTime, endTime);

        List<String> nameList = goodsList.stream().map(GoodsSalesDTO::getName).collect(Collectors.toList());
        List<Integer> numberList = goodsList.stream().map(GoodsSalesDTO::getNumber).collect(Collectors.toList());
        return SalesTop10ReportVO.builder()
                .nameList(StringUtils.join(nameList, ","))
                .numberList(StringUtils.join(numberList, ","))
                .build();
    }

    // 获取订单数量
    private Integer getOrderCount(LocalDateTime begin, LocalDateTime end, Integer status){
        // 封装查询参数
        Map map = new HashMap();
        map.put("begin", begin);
        map.put("end", end);
        map.put("status", status);

        return orderMapper.countByMap(map);
    }

    /**
     * 昨日菜品售卖统计
     * @return 返回昨日菜品售卖统计数据
     */
    public DishSaleYesterdayVO getDishSaleYesterday() {
        // 获取昨日的开始时间和结束时间
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDateTime beginTime = LocalDateTime.of(yesterday, LocalTime.MIN);
        LocalDateTime endTime = LocalDateTime.of(yesterday, LocalTime.MAX);

        // 查询昨日菜品售卖数据
        List<GoodsSalesDTO> goodsList = orderMapper.dishSaleYesterday(beginTime, endTime);

        // 转换为菜品售卖项列表
        List<DishSaleYesterdayVO.DishSaleItem> dishList = goodsList.stream()
                .map(item -> DishSaleYesterdayVO.DishSaleItem.builder()
                        .name(item.getName())
                        .value(item.getNumber())
                        .build())
                .collect(Collectors.toList());

        // 计算总数量
        Integer totalCount = goodsList.stream()
                .map(GoodsSalesDTO::getNumber)
                .reduce(0, Integer::sum);

        // 菜品种类数量
        Integer dishCount = goodsList.size();

        return DishSaleYesterdayVO.builder()
                .dishList(dishList)
                .totalCount(totalCount)
                .dishCount(dishCount)
                .build();
    }
}
