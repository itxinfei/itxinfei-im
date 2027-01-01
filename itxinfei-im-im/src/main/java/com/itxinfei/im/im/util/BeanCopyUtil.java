package com.itxinfei.im.im.util;

import com.itxinfei.im.common.core.domain.entity.SysUser;
import com.itxinfei.im.im.vo.user.ImUserVO;

import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;

import java.beans.PropertyDescriptor;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Bean复制工具类
 * 解决项目中大量重复的BeanUtils.copyProperties模式
 *
 * @author itxinfei（心飞为你飞）
 */
public class BeanCopyUtil {

    /**
     * 获取null属性的名称
     */
    public static String[] getNullPropertyNames(Object source) {
        final BeanWrapper src = new BeanWrapperImpl(source);
        PropertyDescriptor[] pds = src.getPropertyDescriptors();

        Set<String> emptyNames = new HashSet<>();
        for (PropertyDescriptor pd : pds) {
            Object srcValue = src.getPropertyValue(pd.getName());
            if (srcValue == null) {
                emptyNames.add(pd.getName());
            }
        }

        String[] result = new String[emptyNames.size()];
        return emptyNames.toArray(result);
    }

    /**
     * 复制对象属性（跳过null值）
     */
    public static void copyNonNullProperties(Object src, Object target) {
        org.springframework.beans.BeanUtils.copyProperties(src, target, getNullPropertyNames(src));
    }

    /**
     * 复制列表对象（基础版本）
     */
    public static <S, T> List<T> copyList(List<S> sourceList, Class<T> targetClass) {
        if (sourceList == null || sourceList.isEmpty()) {
            return Collections.emptyList();
        }
        return sourceList.stream()
                .map(source -> copyToObject(source, targetClass))
                .collect(Collectors.toList());
    }

    /**
     * 复制列表对象（带自定义处理）
     */
    public static <S, T> List<T> copyList(List<S> sourceList, Class<T> targetClass,
                                            Consumer<S> customizer) {
        if (sourceList == null || sourceList.isEmpty()) {
            return Collections.emptyList();
        }
        return sourceList.stream()
                .map(source -> {
                    T target = copyToObject(source, targetClass);
                    if (customizer != null) {
                        customizer.accept(source);
                    }
                    return target;
                })
                .collect(Collectors.toList());
    }

    /**
     * 复制单个对象
     */
    public static <S, T> T copyToObject(S source, Class<T> targetClass) {
        if (source == null) {
            return null;
        }
        try {
            T target = targetClass.getDeclaredConstructor().newInstance();
            org.springframework.beans.BeanUtils.copyProperties(source, target);
            return target;
        } catch (Exception e) {
            throw new RuntimeException("Bean复制失败: " + e.getMessage(), e);
        }
    }

    /**
     * 复制单个对象（带自定义处理）
     */
    public static <S, T> T copyToObject(S source, Class<T> targetClass, Consumer<S> customizer) {
        if (source == null) {
            return null;
        }
        T target = copyToObject(source, targetClass);
        if (customizer != null) {
            customizer.accept(source);
        }
        return target;
    }

    /**
     * 复制并设置属性（简化版，用于常见场景）
     */
    public static <S, T> T copyAndSet(S source, Class<T> targetClass,
                                        Consumer<T> propertySetter) {
        if (source == null) {
            return null;
        }
        T target = copyToObject(source, targetClass);
        if (propertySetter != null) {
            propertySetter.accept(target);
        }
        return target;
    }

    /**
     * SysUser 转 ImUserVO
     *
     * <p>SysUser 与 ImUserVO 字段名/类型不一致（userId↔id、userName↔username、
     * nickName↔nickname、phonenumber↔mobile、sex↔gender、status 字符串↔整型），
     * 不能依赖 BeanUtils 同名复制，必须显式映射。</p>
     *
     * @param user 系统用户
     * @return 用户响应 VO，入参为 null 时返回 null
     */
    public static ImUserVO toImUserVO(SysUser user) {
        if (user == null) {
            return null;
        }
        ImUserVO vo = new ImUserVO();
        vo.setId(user.getUserId());
        vo.setUsername(user.getUserName());
        vo.setNickname(user.getNickName());
        vo.setAvatar(user.getAvatar());
        vo.setEmail(user.getEmail());
        vo.setMobile(user.getPhonenumber());
        vo.setGender(parseInteger(user.getSex()));
        vo.setStatus(parseInteger(user.getStatus()));
        vo.setRole(user.getRole());
        vo.setSignature(user.getSignature());
        vo.setDepartment(user.getDepartment());
        vo.setPosition(user.getPosition());
        if (user.getLastOnlineTime() != null) {
            vo.setLastOnlineTime(user.getLastOnlineTime().toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDateTime());
        }
        return vo;
    }

    /**
     * 字符串安全转整型（sys_user 的 sex/status 为字符串列）
     */
    private static Integer parseInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
