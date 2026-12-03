package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.annotation.Anonymous;
import com.itxinfei.xfim.common.core.domain.model.LoginUser;
import com.itxinfei.xfim.framework.web.service.TokenService;
import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.constant.ImErrorCode;
import com.itxinfei.xfim.im.dto.user.ImLoginRequest;
import com.itxinfei.xfim.im.dto.user.ImRegisterRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.service.ImUserService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.user.ImLoginVO;
import com.itxinfei.xfim.im.vo.user.ImUserVO;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.system.service.ISysUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Collections;

/**
 * 认证控制器
 * 提供用户登录、注册、获取用户信息、退出等认证相关功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/auth")
public class ImAuthController {

    private static final Logger logger = LoggerFactory.getLogger(ImAuthController.class);

    private final ImUserService imUserService;
    private final TokenService tokenService;
    private final ISysUserService sysUserService;

    /**
     * 构造器注入依赖
     *
     * @param imUserService 用户服务
     * @param tokenService Token服务（若依）
     * @param sysUserService 系统用户服务（若依）
     */
    public ImAuthController(ImUserService imUserService, TokenService tokenService, ISysUserService sysUserService) {
        this.imUserService = imUserService;
        this.tokenService = tokenService;
        this.sysUserService = sysUserService;
    }

    /**
     * 用户登录
     * 验证用户名和密码，验证成功后返回JWT Token和用户信息
     *
     * @param request 登录请求参数，包含用户名和密码
     * @return 登录结果，包含JWT Token和用户基本信息
     * @apiNote 使用 @Valid 注解进行参数校验，确保用户名和密码不为空
     * @throws BusinessException 当用户不存在或密码错误时抛出业务异常
     */
    
    @Anonymous
    @PostMapping("/login")
    public Result<ImLoginVO> login(@Valid @RequestBody ImLoginRequest request) {
        logger.info("收到登录请求 - 用户名: {}, 客户端: {}", request.getUsername(), request.getClientType());
        try {
            ImLoginVO vo = imUserService.login(request);
            logger.info("登录成功 - 用户名: {}", request.getUsername());
            return Result.success(vo);
        } catch (BusinessException e) {
            logger.warn("登录业务异常 - 用户名: {}, 错误: {}", request.getUsername(), e.getMessage());
            throw e;
        } catch (Exception e) {
            logger.error("登录系统异常 - 用户名: {}, 异常: {}", request.getUsername(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 用户注册
     * 创建新用户账号，密码会自动加密存储
     *
     * @param request 注册请求参数，包含用户名、密码、昵称等信息
     * @return 注册结果，包含新创建的用户ID
     * @apiNote 使用 @Valid 注解进行参数校验，确保必填字段不为空
     * @throws BusinessException 当用户名已存在时抛出业务异常
     */
    
    @Anonymous
    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody ImRegisterRequest request) {
        Long userId = imUserService.register(request);
        return Result.success("注册成功", userId);
    }

    /**
     * 获取用户信息
     * 获取当前登录用户的详细信息
     *
     * @param userId 用户ID，从请求头中获取
     * @return 用户详细信息
     * @apiNote 需要有效的JWT Token进行身份验证
     * @throws BusinessException 当用户不存在时抛出业务异常
     */
    
    @GetMapping("/getInfo")
    public Result<ImLoginVO> getInfo() {
        Long userId = SecurityUtils.getLoginUserId();

        ImUserVO userVO = imUserService.getUserById(userId);
        if (userVO == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }

        // 基于若依登录态签发 token
        LoginUser loginUser = com.itxinfei.xfim.common.utils.SecurityUtils.getLoginUser();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录");
        }
        String token = tokenService.createToken(loginUser);

        ImLoginVO loginVO = new ImLoginVO();
        loginVO.setToken(token);

        // 设置用户信息
        ImLoginVO.UserInfo userInfo = new ImLoginVO.UserInfo();
        userInfo.setId(userVO.getId());
        userInfo.setUsername(userVO.getUsername());
        userInfo.setNickname(userVO.getNickname());
        userInfo.setAvatar(userVO.getAvatar());
        loginVO.setUserInfo(userInfo);

        return Result.success(loginVO);
    }

    /**
     * 退出登录
     * 用户退出登录，清理相关会话信息
     *
     * @param userId 用户ID，从请求头中获取
     * @return 退出结果
     * @apiNote 退出后用户需要重新登录才能访问受保护的资源
     */
    
    @PostMapping("/logout")
    public Result<Void> logout() {
        Long userId = SecurityUtils.getLoginUserId();
        // 实际应用中可以在这里做一些清理工作，如：
        // 1. 从Redis中移除用户token
        // 2. 通知WebSocket断开连接等

        return Result.success("退出成功");
    }

    /**
     * 刷新Token
     * 使用refresh token获取新的access token
     *
     * @param refreshToken 刷新令牌
     * @return 新的登录信息，包含新的JWT Token
     * @apiNote 当access token过期时，使用此接口获取新token
     */
    
    @PostMapping("/refresh")
    public Result<ImLoginVO> refreshToken(@RequestParam String refreshToken) {
        try {
            // 验证 refresh token（若依 TokenService）
            String username = tokenService.getUsernameFromToken(refreshToken);
            if (username == null) {
                throw new BusinessException("刷新令牌无效或已过期");
            }

            // 获取用户详细信息
            SysUser sysUser = sysUserService.selectUserByUserName(username);
            if (sysUser == null) {
                throw new BusinessException("用户不存在");
            }
            ImUserVO userVO = imUserService.getUserById(sysUser.getUserId());
            if (userVO == null) {
                throw new BusinessException("用户不存在");
            }

            // 生成新的 token（若依）
            LoginUser loginUser = new LoginUser(sysUser.getUserId(), sysUser.getDeptId(), sysUser, Collections.emptySet());
            String newToken = tokenService.createToken(loginUser);

            ImLoginVO loginVO = new ImLoginVO();
            loginVO.setToken(newToken);

            // 设置用户信息
            ImLoginVO.UserInfo userInfo = new ImLoginVO.UserInfo();
            userInfo.setId(userVO.getId());
            userInfo.setUsername(userVO.getUsername());
            userInfo.setNickname(userVO.getNickname());
            userInfo.setAvatar(userVO.getAvatar());
            loginVO.setUserInfo(userInfo);

            return Result.success(loginVO);
        } catch (Exception e) {
            throw new BusinessException("刷新Token失败");
        }
    }

    /**
     * 验证Token
     * 验证token是否有效
     *
     * @param token JWT令牌
     * @return 验证结果，true表示有效，false表示无效
     * @apiNote 用于前端检查token是否仍然有效
     */
    
    /**
     * 验证Token
     * 验证token是否有效
     *
     * @return 验证结果，true表示有效，false表示无效
     */
    @PostMapping("/validateToken")
    public Result<Boolean> validateToken(jakarta.servlet.http.HttpServletRequest request) {
        try {
            // 尝试从参数中获取（兼容老版本传参）
            String token = request.getParameter("token");
            
            // 如果参数中没有，从 Header 获取（现代标准）
            if (token == null || token.isEmpty()) {
                String bearerToken = request.getHeader("Authorization");
                if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
                    token = bearerToken.substring(7);
                }
            }

            if (token == null || token.isEmpty()) {
                logger.warn("validateToken 失败：未提供 Token");
                return Result.success(false);
            }

            boolean valid = tokenService.getUsernameFromToken(token) != null;
            return Result.success(valid);
        } catch (Exception e) {
            logger.error("validateToken 异常", e);
            return Result.success(false);
        }
    }
}
