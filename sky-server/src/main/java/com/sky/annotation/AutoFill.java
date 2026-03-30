package com.sky.annotation;

import com.sky.enumeration.OperationType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

//@Targete注解：用于标识该注解所修饰的对象范围；ElementType.METHOD：表示修饰方法
@Target(ElementType.METHOD)
//@Retention注解：用于标识该注解所存活的时间；RetentionPolicy.RUNTIME：表示该注解在运行时
@Retention(RetentionPolicy.RUNTIME)
public @interface AutoFill {
    // 数据库操作类型：UPDATE INSERT
    OperationType value();
}
