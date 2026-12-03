package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import tools.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImMeetingBooking;
import com.itxinfei.xfim.im.domain.ImMeetingRoom;
import com.itxinfei.xfim.im.dto.meeting.ImMeetingBookingRequest;
import com.itxinfei.xfim.im.dto.meeting.ImMeetingRoomCreateRequest;
import com.itxinfei.xfim.im.dto.meeting.ImMeetingRoomQueryRequest;
import com.itxinfei.xfim.im.dto.meeting.ImMeetingRoomUpdateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImMeetingBookingMapper;
import com.itxinfei.xfim.im.mapper.ImMeetingRoomMapper;
import com.itxinfei.xfim.im.service.ImMeetingRoomService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.meeting.ImMeetingBookingVO;
import com.itxinfei.xfim.im.vo.meeting.ImMeetingRoomScheduleVO;
import com.itxinfei.xfim.im.vo.meeting.ImMeetingRoomVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 会议室管理服务实现
 *
 * @author itxinfei
 */
@Service
public class ImMeetingRoomServiceImpl implements ImMeetingRoomService {

    private static final Logger log = LoggerFactory.getLogger(ImMeetingRoomServiceImpl.class);

    private static final String ROOM_STATUS_AVAILABLE = "AVAILABLE";
    private static final String ROOM_STATUS_MAINTENANCE = "MAINTENANCE";
    private static final String ROOM_STATUS_DISABLED = "DISABLED";
    private static final String BOOKING_STATUS_PENDING = "PENDING";
    private static final String BOOKING_STATUS_CONFIRMED = "CONFIRMED";
    private static final String BOOKING_STATUS_CANCELLED = "CANCELLED";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static String toJson(Object obj) {
        try { return MAPPER.writeValueAsString(obj); }
        catch (Exception e) { throw new RuntimeException("JSON序列化失败", e); }
    }
    private static final String BOOKING_STATUS_COMPLETED = "COMPLETED";
    private static final String MEETING_TYPE_REGULAR = "REGULAR";
    private static final String MEETING_TYPE_TRAINING = "TRAINING";
    private static final String MEETING_TYPE_INTERVIEW = "INTERVIEW";
    private static final String MEETING_TYPE_CLIENT = "CLIENT";

    @Autowired
    private ImMeetingRoomMapper roomMapper;

    @Autowired
    private ImMeetingBookingMapper bookingMapper;

    @Autowired
    private com.itxinfei.xfim.im.util.ImDistributedLock distributedLock;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRoom(ImMeetingRoomCreateRequest request, Long userId) {
        // 检查编号是否重复
        if (request.getRoomNumber() != null) {
            ImMeetingRoom existing = roomMapper.selectOne(
                    new LambdaQueryWrapper<ImMeetingRoom>()
                            .eq(ImMeetingRoom::getRoomNumber, request.getRoomNumber())
            );
            if (existing != null) {
                BusinessExceptionHelper.throwMeetingRoomCodeExists();
            }
        }

        ImMeetingRoom room = new ImMeetingRoom();
        BeanUtils.copyProperties(request, room);

        room.setStatus(ROOM_STATUS_AVAILABLE);
        room.setIsBookable(true);
        room.setCreateTime(LocalDateTime.now());
        room.setUpdateTime(LocalDateTime.now());

        // 处理设施列表
        if (request.getFacilities() != null && !request.getFacilities().isEmpty()) {
            room.setFacilities(toJson(request.getFacilities()));
        }

        // 处理图片列表
        if (request.getPhotos() != null && !request.getPhotos().isEmpty()) {
            room.setPhotos(toJson(request.getPhotos()));
        }

        roomMapper.insert(room);
        log.info("创建会议室成功: roomId={}, name={}, operator={}", room.getId(), room.getRoomName(), userId);
        return room.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRoom(ImMeetingRoomUpdateRequest request, Long userId) {
        ImMeetingRoom room = roomMapper.selectById(request.getId());
        if (room == null) {
            BusinessExceptionHelper.throwMeetingRoomNotFound();
        }

        // 检查编号是否重复
        if (request.getRoomNumber() != null && !request.getRoomNumber().equals(room.getRoomNumber())) {
            ImMeetingRoom existing = roomMapper.selectOne(
                    new LambdaQueryWrapper<ImMeetingRoom>()
                            .eq(ImMeetingRoom::getRoomNumber, request.getRoomNumber())
                            .ne(ImMeetingRoom::getId, request.getId())
            );
            if (existing != null) {
                BusinessExceptionHelper.throwMeetingRoomCodeExists();
            }
        }

        if (request.getRoomName() != null) {
            room.setRoomName(request.getRoomName());
        }
        if (request.getRoomNumber() != null) {
            room.setRoomNumber(request.getRoomNumber());
        }
        if (request.getDepartmentId() != null) {
            room.setDepartmentId(request.getDepartmentId());
        }
        if (request.getLocation() != null) {
            room.setLocation(request.getLocation());
        }
        if (request.getFloor() != null) {
            room.setFloor(request.getFloor());
        }
        if (request.getCapacity() != null) {
            room.setCapacity(request.getCapacity());
        }
        if (request.getHasProjector() != null) {
            room.setHasProjector(request.getHasProjector());
        }
        if (request.getHasWhiteboard() != null) {
            room.setHasWhiteboard(request.getHasWhiteboard());
        }
        if (request.getHasVideoConf() != null) {
            room.setHasVideoConf(request.getHasVideoConf());
        }
        if (request.getHasPhone() != null) {
            room.setHasPhone(request.getHasPhone());
        }
        if (request.getFacilities() != null) {
            room.setFacilities(toJson(request.getFacilities()));
        }
        if (request.getPhotos() != null) {
            room.setPhotos(toJson(request.getPhotos()));
        }
        if (request.getStatus() != null) {
            room.setStatus(request.getStatus());
        }
        if (request.getIsBookable() != null) {
            room.setIsBookable(request.getIsBookable());
        }
        if (request.getDescription() != null) {
            room.setDescription(request.getDescription());
        }
        if (request.getRemark() != null) {
            room.setRemark(request.getRemark());
        }

        room.setUpdateTime(LocalDateTime.now());
        roomMapper.updateById(room);
        log.info("更新会议室成功: roomId={}, operator={}", request.getId(), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRoom(Long roomId, Long userId) {
        ImMeetingRoom room = roomMapper.selectById(roomId);
        if (room == null) {
            BusinessExceptionHelper.throwMeetingRoomNotFound();
        }

        // 检查是否有未完成的预订
        Long bookingCount = bookingMapper.selectCount(
                new LambdaQueryWrapper<ImMeetingBooking>()
                        .eq(ImMeetingBooking::getRoomId, roomId)
                        .in(ImMeetingBooking::getStatus, Arrays.asList(BOOKING_STATUS_PENDING, BOOKING_STATUS_CONFIRMED))
                        .gt(ImMeetingBooking::getEndTime, LocalDateTime.now())
        );
        if (bookingCount != null && bookingCount > 0) {
            BusinessExceptionHelper.throwMeetingRoomHasActiveBookings();
        }

        roomMapper.deleteById(roomId);
        log.info("删除会议室成功: roomId={}, operator={}", roomId, userId);
    }

    @Override
    public ImMeetingRoomVO getRoomDetail(Long roomId) {
        ImMeetingRoom room = roomMapper.selectById(roomId);
        if (room == null) {
            BusinessExceptionHelper.throwMeetingRoomNotFound();
        }
        return convertToVO(room);
    }

    @Override
    public IPage<ImMeetingRoomVO> getRoomPage(ImMeetingRoomQueryRequest request) {
        Page<ImMeetingRoom> page = new Page<>(request.getPageNum(), request.getPageSize());
        IPage<ImMeetingRoom> roomPage = roomMapper.selectRoomPage(page, request);

        Page<ImMeetingRoomVO> voPage = new Page<>(roomPage.getCurrent(), roomPage.getSize(), roomPage.getTotal());
        List<ImMeetingRoomVO> vos = roomPage.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        voPage.setRecords(vos);

        return voPage;
    }

    @Override
    public List<ImMeetingRoomVO> getAvailableRooms() {
        List<ImMeetingRoom> rooms = roomMapper.selectAvailableRooms();
        return rooms.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long bookRoom(ImMeetingBookingRequest request, Long userId) {
        // 使用分布式锁保护会议室预订，防止并发预订同一时段
        String lockKey = "meeting:room:book:" + request.getRoomId() + ":" +
                request.getStartTime().toLocalDate();
        return distributedLock.executeWithLock(lockKey, 15, () -> {
            // 检查会议室是否存在
            ImMeetingRoom room = roomMapper.selectById(request.getRoomId());
            if (room == null) {
                BusinessExceptionHelper.throwMeetingRoomNotFound();
            }

            if (!room.getIsBookable()) {
                BusinessExceptionHelper.throwMeetingRoomNotAvailable();
            }

            if (!ROOM_STATUS_AVAILABLE.equals(room.getStatus())) {
                BusinessExceptionHelper.throwMeetingRoomUnavailable();
            }

            // 检查时间范围
            if (request.getStartTime().isAfter(request.getEndTime())) {
                BusinessExceptionHelper.throwInvalidTimeRange();
            }

            if (request.getStartTime().isBefore(LocalDateTime.now())) {
                BusinessExceptionHelper.throwCannotBookPastTime();
            }

            // 检查容纳人数
            if (request.getAttendeeCount() > room.getCapacity()) {
                BusinessExceptionHelper.throwExceedCapacity();
            }

            // 检查时间冲突
            if (!checkAvailability(request.getRoomId(), request.getStartTime(), request.getEndTime())) {
                BusinessExceptionHelper.throwTimeSlotBooked();
            }

            // 创建预订
            ImMeetingBooking booking = new ImMeetingBooking();
            BeanUtils.copyProperties(request, booking);
            booking.setBookingUserId(userId);
            booking.setStatus(BOOKING_STATUS_CONFIRMED);
            booking.setReminderSent(false);
            booking.setCreateTime(LocalDateTime.now());
            booking.setUpdateTime(LocalDateTime.now());

            if (request.getAttendees() != null && !request.getAttendees().isEmpty()) {
                booking.setAttendees(toJson(request.getAttendees()));
            }

            if (request.getResources() != null && !request.getResources().isEmpty()) {
                booking.setResources(toJson(request.getResources()));
            }

            bookingMapper.insert(booking);
            log.info("预订会议室成功: bookingId={}, roomId={}, userId={}", booking.getId(), request.getRoomId(), userId);

            return booking.getId();
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelBooking(Long bookingId, Long userId) {
        ImMeetingBooking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            BusinessExceptionHelper.throwBookingNotFound();
        }

        if (!booking.getBookingUserId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyBookerCanCancel();
        }

        if (BOOKING_STATUS_CANCELLED.equals(booking.getStatus()) || BOOKING_STATUS_COMPLETED.equals(booking.getStatus())) {
            BusinessExceptionHelper.throwBookingCannotCancel();
        }

        booking.setStatus(BOOKING_STATUS_CANCELLED);
        booking.setUpdateTime(LocalDateTime.now());
        bookingMapper.updateById(booking);
        log.info("取消预订成功: bookingId={}, userId={}", bookingId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmBooking(Long bookingId, Long userId) {
        ImMeetingBooking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            BusinessExceptionHelper.throwBookingNotFound();
        }

        if (!BOOKING_STATUS_PENDING.equals(booking.getStatus())) {
            BusinessExceptionHelper.throwBookingNoNeedConfirm();
        }

        booking.setStatus(BOOKING_STATUS_CONFIRMED);
        booking.setUpdateTime(LocalDateTime.now());
        bookingMapper.updateById(booking);
        log.info("确认预订成功: bookingId={}, userId={}", bookingId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkIn(Long bookingId, Long userId) {
        ImMeetingBooking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            BusinessExceptionHelper.throwBookingNotFound();
        }

        if (!booking.getBookingUserId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyBookerCanCheckIn();
        }

        if (!BOOKING_STATUS_CONFIRMED.equals(booking.getStatus())) {
            BusinessExceptionHelper.throwBookingStatusError();
        }

        if (booking.getCheckInTime() != null) {
            BusinessExceptionHelper.throwAlreadyCheckedIn();
        }

        booking.setCheckInTime(LocalDateTime.now());
        booking.setUpdateTime(LocalDateTime.now());
        bookingMapper.updateById(booking);
        log.info("签到成功: bookingId={}, userId={}", bookingId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkOut(Long bookingId, Long userId) {
        ImMeetingBooking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            BusinessExceptionHelper.throwBookingNotFound();
        }

        if (!booking.getBookingUserId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyBookerCanCheckOut();
        }

        if (booking.getCheckInTime() == null) {
            BusinessExceptionHelper.throwPleaseCheckInFirst();
        }

        if (booking.getCheckOutTime() != null) {
            BusinessExceptionHelper.throwAlreadyCheckedOut();
        }

        booking.setCheckOutTime(LocalDateTime.now());
        booking.setStatus(BOOKING_STATUS_COMPLETED);
        booking.setUpdateTime(LocalDateTime.now());
        bookingMapper.updateById(booking);
        log.info("签退成功: bookingId={}, userId={}", bookingId, userId);
    }

    @Override
    public ImMeetingBookingVO getBookingDetail(Long bookingId, Long userId) {
        ImMeetingBooking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            BusinessExceptionHelper.throwBookingNotFound();
        }

        return convertToBookingVO(booking);
    }

    @Override
    public List<ImMeetingBookingVO> getUserBookings(Long userId) {
        List<ImMeetingBooking> bookings = bookingMapper.selectUserBookings(userId);
        return bookings.stream()
                .map(this::convertToBookingVO)
                .collect(Collectors.toList());
    }

    @Override
    public ImMeetingRoomScheduleVO getRoomSchedule(Long roomId, String date) {
        ImMeetingRoom room = roomMapper.selectById(roomId);
        if (room == null) {
            BusinessExceptionHelper.throwMeetingRoomNotFound();
        }

        // 解析日期
        LocalDate queryDate;
        try {
            queryDate = LocalDate.parse(date, SystemConstants.DATE_FORMAT_STANDARD);
        } catch (Exception e) {
            queryDate = LocalDate.now();
        }

        LocalDateTime startOfDay = queryDate.atStartOfDay();
        LocalDateTime endOfDay = queryDate.plusDays(1).atStartOfDay();

        List<ImMeetingBooking> bookings = bookingMapper.selectRoomBookings(roomId, startOfDay, endOfDay);

        ImMeetingRoomScheduleVO vo = new ImMeetingRoomScheduleVO();
        vo.setRoomId(room.getId());
        vo.setRoomName(room.getRoomName());
        vo.setLocation(room.getLocation());
        vo.setCapacity(room.getCapacity());
        vo.setDate(date);

        List<ImMeetingRoomScheduleVO.ScheduleItem> items = bookings.stream()
                .map(booking -> {
                    ImMeetingRoomScheduleVO.ScheduleItem item = new ImMeetingRoomScheduleVO.ScheduleItem();
                    item.setBookingId(booking.getId());
                    item.setMeetingTitle(booking.getMeetingTitle());
                    item.setMeetingType(booking.getMeetingType());
                    item.setBookingUserName(booking.getBookingUserName());
                            item.setStartTime(booking.getStartTime().format(SystemConstants.TIME_FORMAT));
                            item.setEndTime(booking.getEndTime().format(SystemConstants.TIME_FORMAT));                    item.setStatus(booking.getStatus());
                    item.setAttendeeCount(booking.getAttendeeCount());
                    return item;
                })
                .collect(Collectors.toList());

        vo.setSchedules(items);
        return vo;
    }

    @Override
    public boolean checkAvailability(Long roomId, LocalDateTime startTime, LocalDateTime endTime) {
        int conflicts = roomMapper.checkRoomAvailability(roomId, startTime, endTime);
        return conflicts == 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitFeedback(Long bookingId, String feedback, Integer rating, Long userId) {
        ImMeetingBooking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            BusinessExceptionHelper.throwBookingNotFound();
        }

        if (!booking.getBookingUserId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyBookerCanSubmitFeedback();
        }

        if (!BOOKING_STATUS_COMPLETED.equals(booking.getStatus())) {
            BusinessExceptionHelper.throwCanSubmitFeedbackAfterMeeting();
        }

        booking.setFeedback(feedback);
        booking.setRating(rating);
        booking.setUpdateTime(LocalDateTime.now());
        bookingMapper.updateById(booking);
        log.info("提交会议反馈成功: bookingId={}, userId={}", bookingId, userId);
    }

    @Override
    public Map<String, Object> getStatistics(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 总预订次数
        int totalBookings = bookingMapper.countByUserId(userId);
        stats.put("totalBookings", totalBookings);

        // 即将开始的预订
        List<ImMeetingBooking> upcomingBookings = bookingMapper.selectList(
                new LambdaQueryWrapper<ImMeetingBooking>()
                        .eq(ImMeetingBooking::getBookingUserId, userId)
                        .eq(ImMeetingBooking::getStatus, BOOKING_STATUS_CONFIRMED)
                        .gt(ImMeetingBooking::getStartTime, LocalDateTime.now())
                        .orderByAsc(ImMeetingBooking::getStartTime)
                        .last("LIMIT 5")
        );
        stats.put("upcomingBookings", upcomingBookings.stream()
                .map(this::convertToBookingVO)
                .collect(Collectors.toList()));

        return stats;
    }

    /**
     * 转换为VO
     */
    private ImMeetingRoomVO convertToVO(ImMeetingRoom room) {
        ImMeetingRoomVO vo = new ImMeetingRoomVO();
        BeanUtils.copyProperties(room, vo);

        vo.setStatusDisplay(getStatusDisplay(room.getStatus()));

        // 解析设施列表
        if (room.getFacilities() != null && !room.getFacilities().isEmpty()) {
            try {
                vo.setFacilities(MAPPER.readValue(room.getFacilities(),
                        MAPPER.getTypeFactory().constructCollectionType(List.class, String.class)));
            } catch (Exception e) {
                log.warn("解析设施列表失败: roomId={}", room.getId());
            }
        }

        // 解析图片列表
        if (room.getPhotos() != null && !room.getPhotos().isEmpty()) {
            try {
                vo.setPhotos(MAPPER.readValue(room.getPhotos(),
                        MAPPER.getTypeFactory().constructCollectionType(List.class, String.class)));
            } catch (Exception e) {
                log.warn("解析图片列表失败: roomId={}", room.getId());
            }
        }

        // 获取预订数量
        int bookingCount = roomMapper.countBookingsByRoomId(room.getId());
        vo.setBookingCount(bookingCount);

        return vo;
    }

    /**
     * 转换为预订VO
     */
    private ImMeetingBookingVO convertToBookingVO(ImMeetingBooking booking) {
        ImMeetingBookingVO vo = new ImMeetingBookingVO();
        BeanUtils.copyProperties(booking, vo);

        vo.setStatusDisplay(getStatusDisplay(booking.getStatus()));
        vo.setMeetingTypeDisplay(getMeetingTypeDisplay(booking.getMeetingType()));

        // 判断是否已过期
        vo.setIsExpired(booking.getEndTime().isBefore(LocalDateTime.now()));

        // 判断签到状态
        vo.setIsCheckedIn(booking.getCheckInTime() != null);
        vo.setIsCheckedOut(booking.getCheckOutTime() != null);

        // 解析参会人员
        if (booking.getAttendees() != null && !booking.getAttendees().isEmpty()) {
            try {
                // 解析并填充参会人员信息
            } catch (Exception e) {
                log.warn("解析参会人员失败: bookingId={}", booking.getId());
            }
        }

        // 解析资源列表
        if (booking.getResources() != null && !booking.getResources().isEmpty()) {
            try {
                vo.setResources(MAPPER.readValue(booking.getResources(),
                        MAPPER.getTypeFactory().constructCollectionType(List.class, String.class)));
            } catch (Exception e) {
                log.warn("解析资源列表失败: bookingId={}", booking.getId());
            }
        }

        return vo;
    }

    private String getStatusDisplay(String status) {
        if (status == null) { return "未知"; }
        switch (status) {
            case ROOM_STATUS_AVAILABLE: return "可用";
            case ROOM_STATUS_MAINTENANCE: return "维护中";
            case ROOM_STATUS_DISABLED: return "已停用";
            case BOOKING_STATUS_PENDING: return "待确认";
            case BOOKING_STATUS_CONFIRMED: return "已确认";
            case BOOKING_STATUS_CANCELLED: return "已取消";
            case BOOKING_STATUS_COMPLETED: return "已完成";
            default: return status;
        }
    }

    private String getMeetingTypeDisplay(String type) {
        if (type == null) { return "常规会议"; }
        switch (type) {
            case MEETING_TYPE_REGULAR: return "常规会议";
            case MEETING_TYPE_TRAINING: return "培训";
            case MEETING_TYPE_INTERVIEW: return "面试";
            case MEETING_TYPE_CLIENT: return "客户会议";
            default: return type;
        }
    }
}
