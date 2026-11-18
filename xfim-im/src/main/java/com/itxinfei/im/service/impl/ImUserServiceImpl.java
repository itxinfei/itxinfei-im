package com.itxinfei.im.service.impl;

import java.util.Date;

import com.itxinfei.im.constant.ImErrorCode;
import com.itxinfei.im.constant.SystemConstants;
import com.itxinfei.common.core.domain.entity.SysUser;
import com.itxinfei.im.dto.BasePageRequest;
import com.itxinfei.im.dto.admin.ImUserBatchImportRequest;
import com.itxinfei.im.dto.user.ImLoginRequest;
import com.itxinfei.im.dto.user.ImRegisterRequest;
import com.itxinfei.im.dto.user.ImUserUpdateRequest;
import com.itxinfei.im.exception.BusinessException;
import com.itxinfei.im.mapper.ImSysUserMapper;
import com.itxinfei.im.service.ImUserService;

import com.itxinfei.im.util.BeanCopyUtil;
import com.itxinfei.im.util.FileUtils;
import com.itxinfei.im.util.ImRedisUtil;
import com.itxinfei.common.core.domain.model.LoginUser;
import com.itxinfei.framework.web.service.TokenService;
import com.itxinfei.im.vo.admin.BatchOperationResult;
import com.itxinfei.im.vo.user.ImLoginVO;
import com.itxinfei.im.vo.user.ImUserVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 *
 * @author itxinfei
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ImUserServiceImpl implements ImUserService {

    private static final Logger logger = LoggerFactory.getLogger(ImUserServiceImpl.class);

    private final ImSysUserMapper imUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final ImRedisUtil imRedisUtil;
    private final com.itxinfei.im.service.ImWebSocketBroadcastService broadcastService;

    @Value("${file.upload.path}")
    private String uploadPath;

    @Value("${file.upload.url-prefix}")
    private String urlPrefix;

    @Value("${user.default-password:}")
    private String defaultPassword;

    /**
     * 构造器注入依赖
     *
     * @param imUserMapper 用户Mapper
     * @param passwordEncoder 密码加密器
     * @param authenticationManager 认证管理器（若依）
     * @param tokenService Token服务（若依）
     * @param imRedisUtil Redis工具类
     */
    public ImUserServiceImpl(ImSysUserMapper imUserMapper,
                              PasswordEncoder passwordEncoder,
                              AuthenticationManager authenticationManager,
                              TokenService tokenService,
                              ImRedisUtil imRedisUtil,
                              com.itxinfei.im.service.ImWebSocketBroadcastService broadcastService) {
        this.imUserMapper = imUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.imRedisUtil = imRedisUtil;
        this.broadcastService = broadcastService;
    }

    /**
     * 统一双层缓存清除：Spring Cache + Redis
     */
    private void evictUserCaches(Long userId) {
        // 清除 Redis 手动缓存（Spring Cache 由 @CacheEvict 注解处理）
        imRedisUtil.evictUserInfo(userId);
    }

    @Override
    public ImLoginVO login(ImLoginRequest request) {
        SysUser user = imUserMapper.selectImUserByUsername(request.getUsername());

        if (user == null) {
            logger.warn("登录失败 - 用户不存在: {}", request.getUsername());
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST, "用户不存在");
        }

        // 认证统一走若依 AuthenticationManager（sys_user 与 im_user 同库同 id）
        LoginUser loginUser;
        try {
            UsernamePasswordAuthenticationToken authenticationToken =
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword());
            com.itxinfei.framework.security.context.AuthenticationContextHolder.setContext(authenticationToken);
            Authentication authentication = authenticationManager.authenticate(authenticationToken);
            loginUser = (LoginUser) authentication.getPrincipal();
        } catch (BadCredentialsException e) {
            logger.error("密码验证失败 - 用户名: {}", request.getUsername());
            throw new BusinessException("PASSWORD_ERROR", "密码错误");
        } finally {
            com.itxinfei.framework.security.context.AuthenticationContextHolder.clearContext();
        }

        logger.info("密码验证成功 - 用户名: {}, 用户ID: {}", request.getUsername(), user.getUserId());

        String token = tokenService.createToken(loginUser);

        user.setLastOnlineTime(new Date());
        imUserMapper.updateImUser(user);

        // 清除双层缓存：Spring Cache + Redis
        evictUserCaches(user.getUserId());

        ImLoginVO vo = new ImLoginVO();
        vo.setToken(token);

        ImLoginVO.UserInfo userInfo = new ImLoginVO.UserInfo();
        userInfo.setId(user.getUserId());
        userInfo.setUsername(user.getUserName());
        userInfo.setNickname(user.getNickName());
        userInfo.setAvatar(user.getAvatar());
        vo.setUserInfo(userInfo);

        return vo;
    }

    @Override
    @CacheEvict(value = "user_local_cache", allEntries = true)
    public Long register(ImRegisterRequest request) {
        SysUser existingUser = imUserMapper.selectImUserByUsername(request.getUsername());
        if (existingUser != null) {
            throw new BusinessException("USER_ALREADY_EXIST", "用户已存在");
        }

        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus("1"); // 1=启用
        user.setSex("0");
        user.setAvatar("/avatar/default.png");
        user.setCreateTime(new Date());
        user.setUpdateTime(new Date());

        int result = imUserMapper.insertImUser(user);
        if (result <= 0) {
            throw new BusinessException("REGISTER_FAILED", "注册失败");
        }

        return user.getUserId();
    }

    @Override
    @Cacheable(value = "user_local_cache", key = "#userId", unless = "#result == null")
    public ImUserVO getUserById(Long userId) {
        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }

        ImUserVO vo = BeanCopyUtil.toImUserVO(user);
        vo.setOnline(true);
        return vo;
    }

    @Override
    @CacheEvict(value = "user_local_cache", key = "#userId")
    public void updateUser(Long userId, ImUserUpdateRequest request) {
        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }

        BeanUtils.copyProperties(request, user);
        user.setUpdateTime(new Date());
        imUserMapper.updateImUser(user);
        evictUserCaches(userId);
    }

    @Override
    @CacheEvict(value = "user_local_cache", key = "#userId")
    public void updateStatus(Long userId, Integer status) { // 0=禁用, 1=启用
        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }

        user.setStatus(String.valueOf(status));
        user.setUpdateTime(new Date());
        imUserMapper.updateImUser(user);
        evictUserCaches(userId);
    }

    @Override
    @CacheEvict(value = "user_local_cache", key = "#userId")
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ImErrorCode.PASSWORD_ERROR);
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdateTime(new Date());
        int result = imUserMapper.updateImUser(user);
        if (result > 0) {
            evictUserCaches(userId);
        }
        return result > 0;
    }

    @Override
    public SysUser findByUsername(String username) {
        return imUserMapper.selectImUserByUsername(username);
    }

    @Override
    public Set<String> getUserPermissions(Long userId) {
        Set<String> permissions = new HashSet<>();
        try {
            SysUser user = imUserMapper.selectImUserById(userId);
            if (user != null) {
                permissions.add("im:user:view");
                permissions.add("im:message:send");
                permissions.add("im:message:view");
                permissions.add("im:group:view");
                permissions.add("im:contact:view");
            }
        } catch (Exception e) {
            logger.error("查询用户权限失败，userId={}", userId, e);
        }
        return permissions;
    }

    @Override
    public int getTotalUserCount() {
        return imUserMapper.countImUsers();
    }

    @Override
    public List<ImUserVO> getUserList(BasePageRequest request) {
        // 使用Optional优化分页参数默认值设置
        int pageNum = Optional.ofNullable(request.getPageNum())
                .filter(p -> p > 0)
                .orElse(1);

        int pageSize = Optional.ofNullable(request.getPageSize())
                .filter(p -> p > 0)
                .map(p -> Math.min(p, SystemConstants.MAX_PAGE_SIZE))
                .orElse(10);

        int offset = (pageNum - 1) * pageSize;

        SysUser queryUser = new SysUser();
        List<SysUser> users = imUserMapper.selectImUserListWithPagination(queryUser, offset, pageSize);
        return users.stream()
                .map(user -> {
                    ImUserVO vo = BeanCopyUtil.toImUserVO(user);
                    vo.setOnline(imRedisUtil.isOnlineUser(user.getUserId()));
                    return vo;
                })
                .collect(Collectors.toList());
    }

    @Override
    public Long createUser(ImRegisterRequest request) {
        SysUser existingUser = imUserMapper.selectImUserByUsername(request.getUsername());
        if (existingUser != null) {
            throw new BusinessException(ImErrorCode.USER_ALREADY_EXIST);
        }

        SysUser user = new SysUser();
        // SysUser 与注册 DTO 字段名不一致（username/nickname/mobile），需显式映射
        user.setUserName(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickName(request.getNickname() != null ? request.getNickname() : request.getUsername());
        user.setEmail(request.getEmail());
        user.setPhonenumber(request.getMobile());
        user.setDepartment(request.getDepartment());
        user.setPosition(request.getPosition());
        user.setStatus("0"); // sys_user.status：0=正常 1=停用
        user.setSex("0");
        if (user.getAvatar() == null || user.getAvatar().isEmpty()) {
            user.setAvatar("/avatar/default.png");
        }
        user.setCreateTime(new Date());
        user.setUpdateTime(new Date());

        int result = imUserMapper.insertImUser(user);
        if (result <= 0) {
            throw new BusinessException(ImErrorCode.REGISTER_FAILED);
        }
        return user.getUserId();
    }

    @Override
    @CacheEvict(value = "user_local_cache", key = "#userId")
    public void deleteUser(Long userId) {
        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }
        imUserMapper.deleteImUserById(userId);
    }

    @Override
    public void batchDeleteUsers(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        // 批量删除优化：使用Mapper的批量删除方法
        imUserMapper.deleteImUserByIds(userIds.toArray(new Long[0]));
        // 清除所有被删除用户的双层缓存
        for (Long userId : userIds) {
            evictUserCaches(userId);
        }
    }

    @Override
    @CacheEvict(value = "user_local_cache", key = "#userId")
    public void resetPassword(Long userId) {
        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }

        // 重置为默认密码，从配置读取或使用随机密码（使用Optional优化）
        String pwd = Optional.ofNullable(defaultPassword)
                .filter(p -> !p.isEmpty())
                .orElseGet(() -> UUID.randomUUID().toString().substring(0, 8));
        user.setPassword(passwordEncoder.encode(pwd));
        user.setUpdateTime(new Date());
        imUserMapper.updateImUser(user);
    }

    @Override
    public List<ImUserVO> getOnlineUsers() {
        Set<String> onlineUserIds = imRedisUtil.getOnlineUsers();
        return onlineUserIds.stream()
                .map(userIdStr -> {
                    try {
                        return Long.parseLong(userIdStr);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .map(imUserMapper::selectImUserById)
                .filter(Objects::nonNull)
                .map(user -> {
                    ImUserVO vo = BeanCopyUtil.toImUserVO(user);
                    vo.setOnline(true);
                    return vo;
                })
                .collect(Collectors.toList());
    }

    @Override
    @CacheEvict(value = "user_local_cache", key = "#userId")
    public String uploadAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ImErrorCode.FILE_EMPTY);
        }

        String originalFilename = file.getOriginalFilename();
        String fileExtension = FileUtils.getFileExtension(originalFilename);

        if (!FileUtils.isImage(originalFilename)) {
            throw new BusinessException(ImErrorCode.FILE_TYPE_NOT_SUPPORTED);
        }

        long maxSize = SystemConstants.MAX_AVATAR_SIZE_MB * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new BusinessException(ImErrorCode.FILE_SIZE_EXCEEDED);
        }

        String fileName = UUID.randomUUID().toString() + "." + fileExtension;
        String datePath = LocalDate.now().format(SystemConstants.DATE_FORMAT_SLASH);
        String relativePath = "avatar/" + datePath + "/" + fileName;

        try {
            File canonicalUploadPath = new File(uploadPath).getCanonicalFile();
            File targetFile = new File(canonicalUploadPath, relativePath);

            String canonicalPath = targetFile.getCanonicalPath();
            if (!canonicalPath.startsWith(canonicalUploadPath.getCanonicalPath() + File.separator)) {
                throw new BusinessException("FILE_PATH_ERROR", "无效的文件路径");
            }

            File parentDir = targetFile.getParentFile();
            if (!parentDir.exists()) {
                parentDir.mkdirs();
            }

            file.transferTo(targetFile);
        } catch (IOException e) {
            logger.error("头像上传失败: {}", e.getMessage(), e);
            throw new BusinessException("UPLOAD_FAILED", "头像上传失败");
        }

        String avatarUrl = urlPrefix + relativePath;

        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            throw new BusinessException(ImErrorCode.USER_NOT_EXIST);
        }

        user.setAvatar(avatarUrl);
        user.setUpdateTime(new Date());
        imUserMapper.updateImUser(user);

        imRedisUtil.evictUserInfo(userId);

        logger.info("用户头像上传成功，userId={}, avatarUrl={}", userId, avatarUrl);

        return avatarUrl;
    }

    @Override
    public List<ImUserVO> searchUsers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return new ArrayList<>();
        }

        List<SysUser> users = imUserMapper.selectImUserByKeyword(keyword.trim());
        List<ImUserVO> voList = new ArrayList<>();

        for (SysUser user : users) {
            ImUserVO vo = BeanCopyUtil.toImUserVO(user);
            vo.setOnline(imRedisUtil.isOnlineUser(user.getUserId()));
            voList.add(vo);
        }

        return voList;
    }

    @Override
    public List<ImUserVO> getUsersByIds(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<SysUser> users = imUserMapper.selectImUserListByIds(userIds);
        List<ImUserVO> voList = new ArrayList<>();

        for (SysUser user : users) {
            ImUserVO vo = BeanCopyUtil.toImUserVO(user);
            vo.setOnline(imRedisUtil.isOnlineUser(user.getUserId()));
            voList.add(vo);
        }

        return voList;
    }

    @Override
    public void updateUserPresenceStatus(Long userId, String presenceStatus) {
        SysUser user = imUserMapper.selectImUserById(userId);
        if (user == null) {
            return;
        }

        user.setUserStatus(presenceStatus);
        user.setStatusUpdateTime(new Date());
        imUserMapper.updateImUser(user);

        // 触发 WebSocket 广播，告知其他用户状态变更
        broadcastService.broadcastUserStatusChange(userId, presenceStatus);

        // 清除缓存，确保下次获取的是最新状态
        imRedisUtil.evictUserInfo(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchOperationResult batchImportUsers(ImUserBatchImportRequest request) {
        BatchOperationResult result = new BatchOperationResult();
        int successCount = 0;
        for (ImUserBatchImportRequest.UserItem item : request.getUsers()) {
            try {
                // 检查用户名是否已存在
                SysUser existing = imUserMapper.selectImUserByUsername(item.getUsername());
                if (existing != null) {
                    result.addFailedItem(null, "用户名 " + item.getUsername() + " 已存在");
                    continue;
                }
                // 构建注册请求
                ImRegisterRequest regRequest = new ImRegisterRequest();
                regRequest.setUsername(item.getUsername());
                regRequest.setNickname(item.getNickname() != null ? item.getNickname() : item.getUsername());
                regRequest.setMobile(item.getMobile());
                regRequest.setPassword(item.getPassword() != null ? item.getPassword() : "123456");
                createUser(regRequest);
                // 设置角色（如果不同默认角色）
                if (item.getRole() != null && !"USER".equals(item.getRole())) {
                    SysUser newUser = imUserMapper.selectImUserByUsername(item.getUsername());
                    if (newUser != null) {
                        newUser.setRole(item.getRole());
                        imUserMapper.updateImUser(newUser);
                    }
                }
                successCount++;
            } catch (Exception e) {
                logger.error("用户导入失败: username={}", item.getUsername(), e);
                result.addFailedItem(null, "用户 " + item.getUsername() + " 导入失败");
            }
        }
        result.setSuccessCount(successCount);
        result.setFailCount(result.getFailedItems().size());
        result.setTotalCount(request.getUsers().size());
        return result;
    }
}