package com.sky.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 昨日菜品售卖统计VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DishSaleYesterdayVO implements Serializable {

    private static final long serialVersionUID = 1L;

    //菜品售卖列表
    private List<DishSaleItem> dishList;

    //售卖总数量
    private Integer totalCount;

    //菜品种类数量
    private Integer dishCount;

    /**
     * 菜品售卖项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DishSaleItem implements Serializable {

        private static final long serialVersionUID = 1L;

        //菜品名称
        private String name;

        //售卖数量
        private Integer value;
    }
}
