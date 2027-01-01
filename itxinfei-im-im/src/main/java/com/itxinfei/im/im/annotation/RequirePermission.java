package com.itxinfei.im.im.annotation;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 要求权限注解
 * 
 * @author itxinfei（心飞为你飞）
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {
    String value() default "";
    String[] permissions() default {};
    String desc() default "";
    boolean allRequired() default false;
}