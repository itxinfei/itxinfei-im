package com.itxinfei.xfim.im.service.impl;

import org.springframework.beans.factory.annotation.Qualifier;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.domain.ImVideoMeeting;
import com.itxinfei.xfim.im.domain.ImVideoMeetingParticipant;
import com.itxinfei.xfim.im.dto.meeting.ImVideoMeetingCreateRequest;
import com.itxinfei.xfim.im.dto.meeting.ImVideoMeetingUpdateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.mapper.ImVideoMeetingMapper;
import com.itxinfei.xfim.im.mapper.ImVideoMeetingParticipantMapper;
import com.itxinfei.xfim.im.service.ImVideoMeetingService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.util.ImRedisUtil;
import com.itxinfei.xfim.im.vo.meeting.ImVideoMeetingDetailVO;
import com.itxinfei.xfim.im.vo.meeting.ImVideoMeetingVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 视频会议服务实现
 *
 * @author itxinfei
 */
@Service
public class ImVideoMeetingServiceImpl implements ImVideoMeetingService {

    private static final Logger log = LoggerFactory.getLogger(ImVideoMeetingServiceImpl.class);

    private static final String MEETING_CACHE_KEY = "im:meeting:";

    /** 会议类型：普通会议 */
    private static final String MEETING_TYPE_MEETING = "MEETING";
    /** 会议状态：已计划 */
    private static final String STATUS_SCHEDULED = "SCHEDULED";
    /** 会议状态：进行中 */
    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    /** 会议状态：已结束 */
    private static final String STATUS_ENDED = "ENDED";
    /** 会议状态：已取消 */
    private static final String STATUS_CANCELLED = "CANCELLED";
    /** 参与者角色：主持人 */
    private static final String ROLE_HOST = "HOST";
    /** 参与者角色：参与者 */
    private static final String ROLE_ATTENDEE = "ATTENDEE";
    /** 参与者状态：已加入 */
    private static final String PARTICIPANT_STATUS_JOINED = "JOINED";
    /** 参与者状态：已离开 */
    private static final String PARTICIPANT_STATUS_LEFT = "LEFT";
    /** 参与者状态：已邀请 */
    private static final String PARTICIPANT_STATUS_INVITED = "INVITED";
    /** 未删除状态 */
    private static final int NOT_DELETED = 0;
    /** 已删除状态 */
    private static final int DELETED = 1;
    /** 默认最大参与者数 */
    private static final int DEFAULT_MAX_PARTICIPANTS = 9;
    /** 房间ID前缀 */
    private static final String ROOM_ID_PREFIX = "meeting_";
    /** 缓存过期时间（秒） */
    private static final long CACHE_EXPIRE_SECONDS = 3600;
    /** 会议邀请消息类型 */
    private static final String MESSAGE_TYPE_MEETING_INVITE = "meeting_invite";

    @Autowired
    private ImVideoMeetingMapper meetingMapper;

    @Autowired
    private ImVideoMeetingParticipantMapper participantMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Autowired
    private @Qualifier("imRedisTemplate") RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ImRedisUtil redisUtil;

    @Autowired
    private com.itxinfei.xfim.im.service.ImWebSocketBroadcastService broadcastService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMeeting(ImVideoMeetingCreateRequest request, Long userId) {
        // 获取用户信息
        SysUser host = userMapper.selectImUserById(userId);
        if (host == null) {
            BusinessExceptionHelper.throwUserNotFound();
        }

        // 创建会议
        ImVideoMeeting meeting = new ImVideoMeeting();
        meeting.setTitle(request.getTitle());
        meeting.setDescription(request.getDescription());
        meeting.setHostId(userId);
        meeting.setHostName(host.getNickName() != null ? host.getNickName() : host.getUserName());
        meeting.setMeetingType(request.getMeetingType() != null ? request.getMeetingType() : MEETING_TYPE_MEETING);
        meeting.setStatus(STATUS_SCHEDULED);
        meeting.setScheduledStartTime(request.getScheduledStartTime());
        meeting.setScheduledEndTime(request.getScheduledEndTime());
        meeting.setDuration(request.getDuration());
        meeting.setMaxParticipants(request.getMaxParticipants() != null ? request.getMaxParticipants() : DEFAULT_MAX_PARTICIPANTS);
        meeting.setCurrentParticipants(1); // 发起者自动加入
        meeting.setRequirePassword(request.getRequirePassword() != null ? request.getRequirePassword() : false);
        meeting.setMeetingPassword(request.getMeetingPassword());
        meeting.setMuteOnJoin(request.getMuteOnJoin() != null ? request.getMuteOnJoin() : false);
        meeting.setAllowScreenShare(request.getAllowScreenShare() != null ? request.getAllowScreenShare() : true);
        meeting.setAllowRecord(request.getAllowRecord() != null ? request.getAllowRecord() : false);
        meeting.setDelFlag(0);
        meeting.setCreateTime(LocalDateTime.now());

        // 生成房间ID和会议链接
        String roomId = ROOM_ID_PREFIX + System.currentTimeMillis();
        meeting.setRoomId(roomId);
        meeting.setMeetingLink(generateMeetingLink(roomId));

        meetingMapper.insert(meeting);

        Long meetingId = meeting.getId();

        // 添加发起者作为参与者
        ImVideoMeetingParticipant hostParticipant = new ImVideoMeetingParticipant();
        hostParticipant.setMeetingId(meetingId);
        hostParticipant.setUserId(userId);
        hostParticipant.setUserName(host.getNickName() != null ? host.getNickName() : host.getUserName());
        hostParticipant.setUserAvatar(host.getAvatar());
        hostParticipant.setRole(ROLE_HOST);
        hostParticipant.setStatus(PARTICIPANT_STATUS_JOINED);
        hostParticipant.setJoinTime(LocalDateTime.now());
        hostParticipant.setIsMuted(false);
        hostParticipant.setIsVideoOff(false);
        hostParticipant.setIsSharing(false);
        hostParticipant.setCreateTime(LocalDateTime.now());

        participantMapper.insert(hostParticipant);

        // 邀请其他用户
        if (request.getInvitedUserIds() != null && !request.getInvitedUserIds().isEmpty()) {
            inviteUsers(meetingId, request.getInvitedUserIds(), userId);
        }

        // 缓存会议信息
        cacheMeetingInfo(meeting);

        log.info("创建视频会议: meetingId={}, title={}, host={}", meetingId, meeting.getTitle(), userId);

        return meetingId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMeeting(Long meetingId, ImVideoMeetingUpdateRequest request, Long userId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwVideoMeetingNotFound();
        }

        // 只有主持人可以修改会议
        if (!meeting.getHostId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyHostCanModify();
        }

        // 已开始或已结束的会议不能修改
        if (SystemConstants.MEETING_STATUS_IN_PROGRESS.equals(meeting.getStatus()) || SystemConstants.MEETING_STATUS_ENDED.equals(meeting.getStatus())) {
            BusinessExceptionHelper.throwMeetingCannotModify();
        }

        // 更新字段
        if (request.getTitle() != null) {
            meeting.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            meeting.setDescription(request.getDescription());
        }
        if (request.getScheduledStartTime() != null) {
            meeting.setScheduledStartTime(LocalDateTime.parse(request.getScheduledStartTime()));
        }
        if (request.getScheduledEndTime() != null) {
            meeting.setScheduledEndTime(LocalDateTime.parse(request.getScheduledEndTime()));
        }
        if (request.getDuration() != null) {
            meeting.setDuration(request.getDuration());
        }
        if (request.getMaxParticipants() != null) {
            meeting.setMaxParticipants(request.getMaxParticipants());
        }
        if (request.getRequirePassword() != null) {
            meeting.setRequirePassword(request.getRequirePassword());
        }
        if (request.getMeetingPassword() != null) {
            meeting.setMeetingPassword(request.getMeetingPassword());
        }
        if (request.getMuteOnJoin() != null) {
            meeting.setMuteOnJoin(request.getMuteOnJoin());
        }
        if (request.getAllowScreenShare() != null) {
            meeting.setAllowScreenShare(request.getAllowScreenShare());
        }
        if (request.getAllowRecord() != null) {
            meeting.setAllowRecord(request.getAllowRecord());
        }

        meeting.setUpdateTime(LocalDateTime.now());
        meetingMapper.updateById(meeting);

        cacheMeetingInfo(meeting);

        log.info("更新视频会议: meetingId={}, title={}", meetingId, meeting.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelMeeting(Long meetingId, Long userId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwVideoMeetingNotFound();
        }

        // 只有主持人可以取消会议
        if (!meeting.getHostId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyHostCanCancel();
        }

        // 只有预定状态的会议可以取消
        if (!STATUS_SCHEDULED.equals(meeting.getStatus())) {
            BusinessExceptionHelper.throwOnlyScheduledCanCancel();
        }

        meeting.setStatus(STATUS_CANCELLED);
        meeting.setUpdateTime(LocalDateTime.now());
        meetingMapper.updateById(meeting);

        // 清除缓存
        clearMeetingCache(meetingId);

        // 广播会议取消通知给所有参与者
        broadcastMeetingNotification(meetingId, STATUS_CANCELLED, "会议已被主持人取消", userId);

        log.info("取消视频会议: meetingId={}, title={}", meetingId, meeting.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMeeting(Long meetingId, Long userId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwVideoMeetingNotFound();
        }

        // 只有主持人可以删除会议
        if (!meeting.getHostId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyHostCanDelete();
        }

        // 只有已结束或已取消的会议可以删除
        if (!SystemConstants.MEETING_STATUS_ENDED.equals(meeting.getStatus()) && !STATUS_CANCELLED.equals(meeting.getStatus())) {
            BusinessExceptionHelper.throwOnlyEndedOrCancelledCanDelete();
        }

        meeting.setDelFlag(1);
        meetingMapper.updateById(meeting);

        log.info("删除视频会议: meetingId={}, title={}", meetingId, meeting.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void startMeeting(Long meetingId, Long userId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwVideoMeetingNotFound();
        }

        if (!meeting.getHostId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyHostCanStart();
        }

        if (!STATUS_SCHEDULED.equals(meeting.getStatus())) {
            BusinessExceptionHelper.throwVideoMeetingStatusError();
        }

        meeting.setStatus(SystemConstants.MEETING_STATUS_IN_PROGRESS);
        meeting.setActualStartTime(LocalDateTime.now());
        meeting.setUpdateTime(LocalDateTime.now());
        meetingMapper.updateById(meeting);

        cacheMeetingInfo(meeting);

        // 广播会议开始通知
        broadcastMeetingNotification(meetingId, STATUS_IN_PROGRESS, "会议已开始", userId);

        log.info("开始视频会议: meetingId={}, title={}", meetingId, meeting.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void endMeeting(Long meetingId, Long userId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwMeetingNotFound();
        }

        if (!SystemConstants.MEETING_STATUS_IN_PROGRESS.equals(meeting.getStatus())) {
            return;
        }

        // 计算实际时长
        LocalDateTime endTime = LocalDateTime.now();
        Integer duration = null;
        if (meeting.getActualStartTime() != null) {
            duration = (int) java.time.Duration.between(meeting.getActualStartTime(), endTime).toMinutes();
        }

        meeting.setStatus(SystemConstants.MEETING_STATUS_ENDED);
        meeting.setActualEndTime(endTime);
        meeting.setDuration(duration);
        meeting.setUpdateTime(LocalDateTime.now());
        meetingMapper.updateById(meeting);

        clearMeetingCache(meetingId);

        // 广播会议结束通知
        broadcastMeetingNotification(meetingId, SystemConstants.MEETING_STATUS_ENDED, "会议已结束", userId);

        log.info("结束视频会议: meetingId={}, title={}, duration={}分钟", meetingId, meeting.getTitle(), duration);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImVideoMeetingDetailVO joinMeeting(Long meetingId, String password, Long userId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwMeetingNotFound();
        }

        // 检查会议状态
        if (STATUS_CANCELLED.equals(meeting.getStatus())) {
            BusinessExceptionHelper.throwMeetingCancelled();
        }

        // 检查密码
        if (Boolean.TRUE.equals(meeting.getRequirePassword())) {
            if (password == null || !password.equals(meeting.getMeetingPassword())) {
                BusinessExceptionHelper.throwMeetingPasswordError();
            }
        }

        // 获取用户信息
        SysUser user = userMapper.selectImUserById(userId);
        if (user == null) {
            BusinessExceptionHelper.throwUserNotFound();
        }

        // 检查或创建参与者记录
        ImVideoMeetingParticipant participant = participantMapper.selectByMeetingAndUser(meetingId, userId);
        if (participant == null) {
            // 原子增加参与人数（带上限检查），防止并发超限
            int updated = meetingMapper.incrementParticipants(meetingId, meeting.getMaxParticipants());
            if (updated == 0) {
                BusinessExceptionHelper.throwMeetingFull();
            }

            // 创建参与者记录
            participant = new ImVideoMeetingParticipant();
            participant.setMeetingId(meetingId);
            participant.setUserId(userId);
            participant.setUserName(user.getNickName() != null ? user.getNickName() : user.getUserName());
            participant.setUserAvatar(user.getAvatar());
            participant.setRole(ROLE_ATTENDEE);
            participant.setStatus(PARTICIPANT_STATUS_JOINED);
            participant.setJoinTime(LocalDateTime.now());
            participant.setIsMuted(meeting.getMuteOnJoin());
            participant.setIsVideoOff(false);
            participant.setIsSharing(false);
            participant.setCreateTime(LocalDateTime.now());

            participantMapper.insert(participant);
        } else if (PARTICIPANT_STATUS_LEFT.equals(participant.getStatus())) {
            // 重新加入
            participant.setStatus(PARTICIPANT_STATUS_JOINED);
            participant.setLeaveTime(null);
            participantMapper.updateById(participant);
        }

        cacheMeetingInfo(meeting);

        return formatMeetingDetail(meeting, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void leaveMeeting(Long meetingId, Long userId) {
        ImVideoMeetingParticipant participant = participantMapper.selectByMeetingAndUser(meetingId, userId);
        if (participant == null) {
            return; // 用户不在会议中
        }

        participant.setStatus(PARTICIPANT_STATUS_LEFT);
        participant.setLeaveTime(LocalDateTime.now());
        participantMapper.updateById(participant);

        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting != null && SystemConstants.MEETING_STATUS_IN_PROGRESS.equals(meeting.getStatus())) {
            // 原子递减参与人数
            meetingMapper.decrementParticipants(meetingId);
        }

        // 如果正在共享屏幕，停止共享
        if (Boolean.TRUE.equals(participant.getIsSharing())) {
            stopScreenShare(meetingId, userId);
        }

        log.info("离开视频会议: meetingId={}, userId={}", meetingId, userId);
    }

    @Override
    public ImVideoMeetingDetailVO getMeetingDetail(Long meetingId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null || meeting.getDelFlag() == DELETED) {
            return null;
        }

        // 获取参与者列表
        List<ImVideoMeetingParticipant> participants = participantMapper.selectByMeetingId(meetingId);

        return formatMeetingDetail(meeting, null);
    }

    @Override
    public List<ImVideoMeetingVO> getUserMeetings(Long userId, String status) {
        LambdaQueryWrapper<ImVideoMeeting> query = new LambdaQueryWrapper<>();
        query.eq(ImVideoMeeting::getDelFlag, NOT_DELETED);

        // 查询用户参与的会议
        // 这里需要通过参与者表来查询，简化处理直接查询发起的会议
        query.and(wrapper -> wrapper
            .eq(ImVideoMeeting::getHostId, userId)
            .or().exists(
                "SELECT 1 FROM im_video_meeting_participant WHERE meeting_id = im_video_meeting.id AND user_id = {0}".replace("{0}", String.valueOf(userId))
            )
        );

        if (status != null && !status.isEmpty()) {
            query.eq(ImVideoMeeting::getStatus, status);
        }

        query.orderByDesc(ImVideoMeeting::getCreateTime);

        List<ImVideoMeeting> meetings = meetingMapper.selectList(query);

        return meetings.stream()
            .map(this::formatMeetingVO)
            .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<?> getMeetingParticipants(Long meetingId) {
        List<ImVideoMeetingParticipant> participants = participantMapper.selectByMeetingId(meetingId);

        return participants.stream()
            .map(p -> {
                Map<String, Object> info = new HashMap<>();
                info.put("userId", p.getUserId());
                info.put("userName", p.getUserName());
                info.put("userAvatar", p.getUserAvatar());
                info.put("role", p.getRole());
                info.put("status", p.getStatus());
                info.put("isMuted", p.getIsMuted());
                info.put("isVideoOff", p.getIsVideoOff());
                info.put("isSharing", p.getIsSharing());
                return info;
            })
            .collect(java.util.stream.Collectors.toList());
    }

    @Override
    @SuppressWarnings("all")
    @Transactional(rollbackFor = Exception.class)
    public void inviteUsers(Long meetingId, List<Long> userIds, Long inviterId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwMeetingNotFound();
        }

        // 获取邀请者信息
        SysUser inviter = userMapper.selectImUserById(inviterId);
        String inviterName = inviter != null ?
            (inviter.getNickName() != null ? inviter.getNickName() : inviter.getUserName()) : "系统";

        for (Long userId : userIds) {
            // 检查是否已是参与者
            ImVideoMeetingParticipant existing = participantMapper.selectByMeetingAndUser(meetingId, userId);
            if (existing == null) {
                SysUser user = userMapper.selectImUserById(userId);
                if (user == null) {
                    continue;
                }

                ImVideoMeetingParticipant participant = new ImVideoMeetingParticipant();
                participant.setMeetingId(meetingId);
                participant.setUserId(userId);
                participant.setUserName(user.getNickName() != null ? user.getNickName() : user.getUserName());
                participant.setUserAvatar(user.getAvatar());
                participant.setRole(ROLE_ATTENDEE);
                participant.setStatus(PARTICIPANT_STATUS_INVITED);
                participant.setCreateTime(LocalDateTime.now());

                participantMapper.insert(participant);

                // 发送邀请通知：通过 WebSocket 实时推送到目标用户
                Map<String, Object> inviteMsg = new HashMap<>();
                inviteMsg.put("type", MESSAGE_TYPE_MEETING_INVITE);
                Map<String, Object> data = new HashMap<>();
                data.put("meetingId", meetingId);
                data.put("title", meeting.getTitle());
                data.put("hostName", inviterName);
                data.put("scheduledStartTime", meeting.getScheduledStartTime());
                data.put("roomId", meeting.getRoomId());
                inviteMsg.put("data", data);

                try {
                    broadcastService.sendToUser(userId, inviteMsg);
                } catch (Exception e) {
                    log.error("发送会议邀请通知失败: userId={}, error={}", userId, e.getMessage());
                }

                log.info("会议邀请已发送: meetingId={}, invited={}, inviter={}", meetingId, userId, inviterName);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeParticipant(Long meetingId, Long userId, Long operatorId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            BusinessExceptionHelper.throwMeetingNotFound();
        }

        // 只有主持人可以移除参与者
        if (!meeting.getHostId().equals(operatorId)) {
            BusinessExceptionHelper.throwOnlyHostCanRemoveParticipant();
        }

        ImVideoMeetingParticipant participant = participantMapper.selectByMeetingAndUser(meetingId, userId);
        if (participant == null) {
            BusinessExceptionHelper.throwParticipantNotInMeeting();
        }

        // 不能移除主持人
        if (ROLE_HOST.equals(participant.getRole())) {
            BusinessExceptionHelper.throwCannotRemoveHost();
        }

        participant.setStatus(PARTICIPANT_STATUS_LEFT);
        participant.setLeaveTime(LocalDateTime.now());
        participantMapper.updateById(participant);

        // 更新参与人数
        // 原子递减参与人数
        meetingMapper.decrementParticipants(meetingId);

        cacheMeetingInfo(meeting);

        log.info("移除会议参与者: meetingId={}, userId={}", meetingId, userId);
    }

    @Override
    public void muteParticipant(Long meetingId, Long userId, Boolean muted) {
        ImVideoMeetingParticipant participant = participantMapper.selectByMeetingAndUser(meetingId, userId);
        if (participant == null) {
            throw new BusinessException("用户不在会议中");
        }

        participant.setIsMuted(muted);
        participantMapper.updateById(participant);

        log.info("设置静音状态: meetingId={}, userId={}, muted={}", meetingId, userId, muted);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void startScreenShare(Long meetingId, Long userId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            throw new BusinessException("会议不存在");
        }

        if (!Boolean.TRUE.equals(meeting.getAllowScreenShare())) {
            throw new BusinessException("该会议不允许屏幕共享");
        }

        ImVideoMeetingParticipant participant = participantMapper.selectByMeetingAndUser(meetingId, userId);
        if (participant == null) {
            throw new BusinessException("用户不在会议中");
        }

        // 先停止其他人的屏幕共享
        participantMapper.stopAllScreenShare(meetingId, false);

        participant.setIsSharing(true);
        participantMapper.updateById(participant);

        // 广播屏幕共享事件
        broadcastScreenShareEvent(meetingId, userId, true);

        log.info("开始屏幕共享: meetingId={}, userId={}", meetingId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stopScreenShare(Long meetingId, Long userId) {
        ImVideoMeetingParticipant participant = participantMapper.selectByMeetingAndUser(meetingId, userId);
        if (participant == null) {
            return; // 用户不在会议中
        }

        if (Boolean.TRUE.equals(participant.getIsSharing())) {
            participant.setIsSharing(false);
            participantMapper.updateById(participant);

            // 广播屏幕共享事件
            broadcastScreenShareEvent(meetingId, userId, false);

            log.info("停止屏幕共享: meetingId={}, userId={}", meetingId, userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeHost(Long meetingId, Long userId, Long operatorId) {
        ImVideoMeeting meeting = getMeetingEntity(meetingId);
        if (meeting == null) {
            throw new BusinessException("会议不存在");
        }

        // 只有当前主持人可以转移
        if (!meeting.getHostId().equals(operatorId)) {
            throw new BusinessException("只有主持人可以转移权限");
        }

        ImVideoMeetingParticipant participant = participantMapper.selectByMeetingAndUser(meetingId, userId);
        if (participant == null) {
            throw new BusinessException("用户不在会议中");
        }

        // 更新旧主持人角色
        ImVideoMeetingParticipant oldHost = participantMapper.selectByMeetingAndUser(meetingId, operatorId);
        if (oldHost != null) {
            oldHost.setRole(ROLE_ATTENDEE);
            participantMapper.updateById(oldHost);
        }

        // 更新新主持人
        participant.setRole(ROLE_HOST);
        participantMapper.updateById(participant);

        // 更新会议表
        meeting.setHostId(userId);
        SysUser newUser = userMapper.selectImUserById(userId);
        if (newUser != null) {
            meeting.setHostName(newUser.getNickName() != null ? newUser.getNickName() : newUser.getUserName());
        }
        meetingMapper.updateById(meeting);

        cacheMeetingInfo(meeting);

        log.info("转移主持人: meetingId={}, oldHost={}, newHost={}", meetingId, operatorId, userId);
    }

    // ==================== 私有方法 ====================

    /**
     * 获取会议实体
     */
    private ImVideoMeeting getMeetingEntity(Long meetingId) {
        String cacheKey = MEETING_CACHE_KEY + meetingId;
        ImVideoMeeting meeting = (ImVideoMeeting) redisTemplate.opsForValue().get(cacheKey);
        if (meeting == null) {
            meeting = meetingMapper.selectById(meetingId);
        }
        return meeting;
    }

    /**
     * 缓存会议信息
     */
    private void cacheMeetingInfo(ImVideoMeeting meeting) {
        if (meeting == null) {
            return;
        }
        String cacheKey = MEETING_CACHE_KEY + meeting.getId();
        // 缓存1小时
        redisTemplate.opsForValue().set(cacheKey, meeting, CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 清除会议缓存
     */
    private void clearMeetingCache(Long meetingId) {
        String cacheKey = MEETING_CACHE_KEY + meetingId;
        redisTemplate.delete(cacheKey);
    }

    /**
     * 广播会议通知
     */
    private void broadcastMeetingNotification(Long meetingId, String eventType, String message, Long operatorId) {
        // 通过WebSocket推送会议通知
        log.info("会议通知: meetingId={}, type={}, message={}, operator={}", meetingId, eventType, message, operatorId);
    }

    /**
     * 广播屏幕共享事件
     */
    private void broadcastScreenShareEvent(Long meetingId, Long userId, Boolean isSharing) {
        // 通过WebSocket推送屏幕共享状态
        log.info("屏幕共享事件: meetingId={}, userId={}, sharing={}", meetingId, userId, isSharing);
    }

    /**
     * 生成会议链接
     */
    private String generateMeetingLink(String roomId) {
        // 根据部署环境生成实际链接
        return "https://meeting.example.com/join?room=" + roomId;
    }

    /**
     * 格式化会议VO
     */
    private ImVideoMeetingVO formatMeetingVO(ImVideoMeeting meeting) {
        if (meeting == null) {
            return null;
        }

        ImVideoMeetingVO vo = new ImVideoMeetingVO();
        BeanUtils.copyProperties(meeting, vo);

        // 设置发起人头像
        SysUser host = userMapper.selectImUserById(meeting.getHostId());
        if (host != null) {
            vo.setHostAvatar(host.getAvatar());
        }

        return vo;
    }

    /**
     * 格式化会议详情
     */
    private ImVideoMeetingDetailVO formatMeetingDetail(ImVideoMeeting meeting, Long currentUserId) {
        if (meeting == null) {
            return null;
        }

        ImVideoMeetingDetailVO vo = new ImVideoMeetingDetailVO();
        BeanUtils.copyProperties(meeting, vo);

        // 设置发起人头像
        SysUser host = userMapper.selectImUserById(meeting.getHostId());
        if (host != null) {
            vo.setHostAvatar(host.getAvatar());
        }

        // 判断是否为主持人
        if (currentUserId != null) {
            vo.setIsHost(meeting.getHostId().equals(currentUserId));
        }

        // 获取参与者列表
        List<ImVideoMeetingParticipant> participants = participantMapper.selectByMeetingId(meeting.getId());
        if (participants != null) {
            List<ImVideoMeetingDetailVO.ParticipantInfo> participantInfos = participants.stream()
                .map(p -> {
                    ImVideoMeetingDetailVO.ParticipantInfo info = new ImVideoMeetingDetailVO.ParticipantInfo();
                    info.setUserId(p.getUserId());
                    info.setUserName(p.getUserName());
                    info.setUserAvatar(p.getUserAvatar());
                    info.setRole(p.getRole());
                    info.setStatus(p.getStatus());
                    info.setIsMuted(p.getIsMuted());
                    info.setIsVideoOff(p.getIsVideoOff());
                    info.setIsSharing(p.getIsSharing());
                    return info;
                })
                .collect(Collectors.toList());
            vo.setParticipants(participantInfos);

            // 设置当前屏幕共享者
            participants.stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsSharing()))
                .findFirst()
                .ifPresent(p -> vo.setScreenSharerId(p.getUserId()));
        }

        return vo;
    }
}
