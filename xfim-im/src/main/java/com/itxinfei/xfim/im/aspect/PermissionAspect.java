package com.itxinfei.xfim.im.aspect;

import com.itxinfei.xfim.framework.web.service.TokenService;
import com.itxinfei.xfim.im.annotation.RequirePermission;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.service.ImUserService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.Set;

/**
 * 权限控制切面
 * 
 * @author itxinfei
 */
@Aspect
@Component
public class PermissionAspect {
    
    private static final Logger log = LoggerFactory.getLogger(PermissionAspect.class);
    private static final String BEARER_PREFIX = "Bearer ";
    private static final int BEARER_PREFIX_LENGTH = 7;

    @Autowired
    private ImUserService userService;

    @Autowired
    private TokenService tokenService;

    @Around("@annotation(requirePermission)")
    public Object around(ProceedingJoinPoint point, RequirePermission requirePermission) throws Throwable {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        
        log.debug("开始权限检查 method={}, permission={}", method.getName(), requirePermission.value());
        
        // 获取当前用户
        SysUser currentUser = getCurrentUser();
        if (currentUser == null) {
            log.warn("权限检查失败，当前用户未登录");
            throw new BusinessException(401, "用户未登录");
        }
        
        // 检查权限
        boolean hasPermission = checkPermission(currentUser, requirePermission);
        if (!hasPermission) {
            log.warn("权限检查失败， userId={}, method={}, permission={}", 
                    currentUser.getUserId(), method.getName(), requirePermission.value());
            throw new BusinessException(403, "权限不足: " + requirePermission.desc());
        }
        
        log.debug("权限检查通过: userId={}, method={}, permission={}", 
                currentUser.getUserId(), method.getName(), requirePermission.value());
        
        return point.proceed();
    }

    /**
     * 获取当前用户
     */
    private SysUser getCurrentUser() {
        try {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
            String authHeader = request.getHeader("Authorization");
            
            if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
                String token = authHeader.substring(BEARER_PREFIX_LENGTH);
                String username = tokenService.getUsernameFromToken(token);
                if (username != null) {
                    return userService.findByUsername(username);
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户失败", e);
        }
        return null;
    }

    /**
     * 检查用户权限
     */
    private boolean checkPermission(SysUser user, RequirePermission requirePermission) {
        String permission = requirePermission.value();
        String[] permissions = requirePermission.permissions();
        if (permission.isEmpty() && (permissions == null || permissions.length == 0)) {
            return true;
        }
        
        // 获取用户所有权限
        Set<String> userPermissions = userService.getUserPermissions(user.getUserId());
        
        // 检查单个权限
        if (!requirePermission.allRequired() && !permission.isEmpty()) {
            return userPermissions.contains(permission);
        }
        
        // 检查多个权限（AND逻辑）
        if (requirePermission.allRequired()) {
            if (permissions.length > 0) {
                for (String perm : permissions) {
                    if (!userPermissions.contains(perm.trim())) {
                        return false;
                    }
                }
                return true;
            } else if (!permission.isEmpty()) {
                String[] permArray = permission.split(",");
                for (String perm : permArray) {
                    if (!userPermissions.contains(perm.trim())) {
                        return false;
                    }
                }
                return true;
            }
        } else {
            // 检查多个权限（OR逻辑）
            if (permissions.length > 0) {
                for (String perm : permissions) {
                    if (userPermissions.contains(perm.trim())) {
                        return true;
                    }
                }
                return false;
            } else if (!permission.isEmpty()) {
                String[] permArray = permission.split(",");
                for (String perm : permArray) {
                    if (userPermissions.contains(perm.trim())) {
                        return true;
                    }
                }
                return false;
            }
        }
        
        return true;
    }
}