package com.itxinfei.xfim.im.service;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.dto.BasePageRequest;
import com.itxinfei.xfim.im.dto.admin.ImUserBatchImportRequest;
import com.itxinfei.xfim.im.dto.user.ImLoginRequest;
import com.itxinfei.xfim.im.dto.user.ImRegisterRequest;
import com.itxinfei.xfim.im.dto.user.ImUserUpdateRequest;
import com.itxinfei.xfim.im.vo.admin.BatchOperationResult;
import com.itxinfei.xfim.im.vo.user.ImLoginVO;
import com.itxinfei.xfim.im.vo.user.ImUserVO;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

/**
 * 用户服务接口
 *
 * @author itxinfei
 */
public interface ImUserService {

    /**
     * 用户登录
     *
     * @param request 登录请求
     * @return 登录响应
     */
    ImLoginVO login(ImLoginRequest request);

    /**
     * 用户注册
     *
     * @param request 注册请求
     * @return 用户ID
     */
    Long register(ImRegisterRequest request);

    /**
     * 根据ID获取用户信息
     * 使用缓存提高查询性能
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    @Cacheable(value = "user_local_cache", key = "#userId", unless = "#result == null")
    ImUserVO getUserById(Long userId);

    /**
     * 更新用户信息
     * 更新缓存中的用户信息
     *
     * @param userId 用户ID
     * @param request 更新请求
     */
    @CacheEvict(value = "user_local_cache", key = "#userId")
    void updateUser(Long userId, ImUserUpdateRequest request);

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    SysUser findByUsername(String username);

    /**
     * 根据用户ID获取用户权限
     *
     * @param userId 用户ID
     * @return 用户权限集合
     */
    Set<String> getUserPermissions(Long userId);

    /**
     * 更新用户账号状态（禁用/启用）
     *
     * @param userId 用户ID
     * @param status 状态
     */
    @CacheEvict(value = "user_local_cache", key = "#userId")
    void updateStatus(Long userId, Integer status); // 0=禁用, 1=启用

    /**
     * 更新用户工作状态（如：工作中、会议中、在线等）
     *
     * @param userId 用户ID
     * @param presenceStatus 工作状态字符串
     */
    @CacheEvict(value = "user_local_cache", key = "#userId")
    void updateUserPresenceStatus(Long userId, String presenceStatus);

    /**
     * 修改密码
     *
     * @param userId 用户ID
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     * @return 是否成功
     */
    @CacheEvict(value = "user_local_cache", key = "#userId")
    boolean changePassword(Long userId, String oldPassword, String newPassword);

    /**
     * 获取用户总数
     *
     * @return 用户总数
     */
    int getTotalUserCount();

    /**
     * 获取用户列表（分页）
     *
     * @param request 分页请求参数
     * @return 用户列表
     */
    List<ImUserVO> getUserList(BasePageRequest request);

    /**
     * 创建用户
     *
     * @param request 创建请求参数
     * @return 新用户ID
     */
    Long createUser(ImRegisterRequest request);

    /**
     * 删除用户
     *
     * @param userId 用户ID
     */
    @CacheEvict(value = "user_local_cache", key = "#userId")
    void deleteUser(Long userId);

    /**
     * 批量删除用户
     *
     * @param userIds 用户ID列表
     */
    @CacheEvict(value = "user_local_cache", allEntries = true)
    void batchDeleteUsers(List<Long> userIds);

    /**
     * 重置用户密码
     *
     * @param userId 用户ID
     */
    @CacheEvict(value = "user_local_cache", key = "#userId")
    void resetPassword(Long userId);

    /**
     * 获取在线用户列表
     *
     * @return 在线用户列表
     */
    List<ImUserVO> getOnlineUsers();

    /**
     * 上传用户头像
     * 上传用户头像图片并更新用户头像字段
     *
     * @param userId 用户ID
     * @param file 头像文件
     * @return 头像URL
     */
    @CacheEvict(value = "user_local_cache", key = "#userId")
    String uploadAvatar(Long userId, MultipartFile file);

    /**
     * 搜索用户
     * 根据关键词搜索用户（用户名或昵称）
     *
     * @param keyword 搜索关键词
     * @return 用户列表
     */
    List<ImUserVO> searchUsers(String keyword);

    /**
     * 批量获取用户信息
     * 根据用户ID列表批量获取用户信息
     *
     * @param userIds 用户ID列表
     * @return 用户列表
     */
    List<ImUserVO> getUsersByIds(List<Long> userIds);

    /**
     * 批量导入用户
     *
     * @param request 批量导入请求
     * @return 导入结果
     */
    BatchOperationResult batchImportUsers(ImUserBatchImportRequest request);
}