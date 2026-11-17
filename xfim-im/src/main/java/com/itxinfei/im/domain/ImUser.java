package com.itxinfei.im.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.itxinfei.im.common.BaseEntity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * IM用户实体
 *
 * @author itxinfei
 */
@TableName("im_user")
public class ImUser extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID，主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户名，用于登录系统，唯一标识 */
    private String username;

    /** 密码，加密存储 */
    private String password;

    /** 昵称，用户在系统中显示的名称 */
    private String nickname;

    /** 头像，存储头像文件的URL路径 */
    private String avatar;

    /** 性别: 0=未知, 1=男, 2=女 */
    private Integer gender;

    /** 手机号，用于登录或接收短信通知 */
    private String mobile;

    /** 邮箱，用于找回密码或接收通知 */
    private String email;

    /** 状态: 0=禁用, 1=启用 */
    private Integer status;

    /** 用户角色: USER=普通用户, ADMIN=管理员, SUPER_ADMIN=超级管理员 */
    private String role;

    /** 签名,用户个人简介或个性签名 */
    private String signature;

    /** 用户工作状态: WORKING=工作中, BUSY=忙碌, MEETING=会议中, LEAVE=请假中, ONLINE=在线 */
    @TableField("user_status")
    private String userStatus;

    /** 状态更新时间 */
    @TableField("status_update_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime statusUpdateTime;

    /** 部门 */
    private String department;

    /** 职位 */
    private String position;

    /** 最后在线时间,记录用户最近一次在线的时间 */
    @TableField("last_online_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastOnlineTime;

    /** 登录状态（非数据库字段，用于会话管理） */
    @TableField(exist = false)
    private Boolean online;

    /** 生日 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private java.time.LocalDate birthday;

    // Manual getters and setters for ImUser fields
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public LocalDateTime getLastOnlineTime() {
        return lastOnlineTime;
    }

    public void setLastOnlineTime(LocalDateTime lastOnlineTime) {
        this.lastOnlineTime = lastOnlineTime;
    }

    public Boolean getOnline() {
        return online;
    }

    public void setOnline(Boolean online) {
        this.online = online;
    }

    public java.time.LocalDate getBirthday() {
        return birthday;
    }

    public void setBirthday(java.time.LocalDate birthday) {
        this.birthday = birthday;
    }

    public String getUserStatus() {
        return userStatus;
    }

    public void setUserStatus(String userStatus) {
        this.userStatus = userStatus;
    }

    public LocalDateTime getStatusUpdateTime() {
        return statusUpdateTime;
    }

    public void setStatusUpdateTime(LocalDateTime statusUpdateTime) {
        this.statusUpdateTime = statusUpdateTime;
    }
}