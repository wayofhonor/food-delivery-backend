package com.sky.service;

import com.sky.vo.DishSaleYesterdayVO;
import com.sky.vo.OrderReportVO;
import com.sky.vo.SalesTop10ReportVO;
import com.sky.vo.TurnoverReportVO;
import com.sky.vo.UserReportVO;

import java.time.LocalDate;

/**
 * 统计接口
 */
public interface ReportService {
    /**
     * 营业额统计
     * @param begin 开始日期
     * @param end   结束日期
     * @return      返回营业额数据
     */
    TurnoverReportVO getTurnoverStatistics(LocalDate begin, LocalDate end);

    /**
     * 用户统计
     * @param begin 开始日期
     * @param end   结束日期
     * @return 用户数据返回
     */
    UserReportVO getUserStatistics(LocalDate begin, LocalDate end);

    /**
     * 订单统计
     * @param begin 开始日期
     * @param end   结束日期
     * @return 订单数据返回
     */
    OrderReportVO getOrderStatistics(LocalDate begin, LocalDate end);

    /**
     * 销量排名
     * @param begin 开始日期
     * @param end   结束日期
     * @return      返回销量排名数据
     */
    SalesTop10ReportVO getSalesTop10(LocalDate begin, LocalDate end);

    /**
     * 昨日菜品售卖统计
     * @return 返回昨日菜品售卖统计数据
     */
    DishSaleYesterdayVO getDishSaleYesterday();
}
