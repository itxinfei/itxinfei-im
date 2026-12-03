package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.domain.ImAttendance;
import com.itxinfei.xfim.im.service.ImAttendanceService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 考勤打卡控制器
 * 提供打卡、打卡记录查询、统计等功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/attendance")
public class ImAttendanceController {

    private final ImAttendanceService attendanceService;

    /**
     * 构造器注入依赖
     *
     * @param attendanceService 考勤服务
     */
    public ImAttendanceController(ImAttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    /**
     * 上班打卡
     *
     * @param location 打卡位置（JSON格式：{"latitude": 0, "longitude": 0, "address": ""}）
     * @param deviceInfo 设备信息
     * @return 打卡结果
     */
    
    @PostMapping("/checkIn")
    public Result<ImAttendance> checkIn(@RequestParam(required = false) String location,
                                        @RequestParam(required = false) String deviceInfo) {
        Long userId = SecurityUtils.getLoginUserId();
        ImAttendance attendance = attendanceService.checkIn(userId, location, deviceInfo);
        return Result.success("上班打卡成功", attendance);
    }

    /**
     * 下班打卡
     *
     * @param location 打卡位置（JSON格式）
     * @param deviceInfo 设备信息
     * @return 打卡结果
     */
    
    @PostMapping("/checkOut")
    public Result<ImAttendance> checkOut(@RequestParam(required = false) String location,
                                         @RequestParam(required = false) String deviceInfo) {
        Long userId = SecurityUtils.getLoginUserId();
        ImAttendance attendance = attendanceService.checkOut(userId, location, deviceInfo);
        return Result.success("下班打卡成功", attendance);
    }

    /**
     * 获取今日打卡状态
     *
     * @return 今日打卡记录
     */
    
    @GetMapping("/today")
    public Result<ImAttendance> getTodayStatus() {
        Long userId = SecurityUtils.getLoginUserId();
        ImAttendance attendance = attendanceService.getTodayAttendance(userId);
        if (attendance == null) {
            attendance = new ImAttendance();
        }
        return Result.success(attendance);
    }

    /**
     * 获取打卡记录详情
     *
     * @param id 打卡ID
     * @return 打卡记录
     */
    
    @GetMapping("/{id}")
    public Result<ImAttendance> getDetail(@PathVariable Long id) {
        ImAttendance attendance = attendanceService.getAttendanceById(id);
        return Result.success(attendance);
    }

    /**
     * 获取打卡记录列表
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 打卡记录列表
     */
    
    @GetMapping("/list")
    public Result<List<ImAttendance>> getList(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
                                              @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImAttendance> list = attendanceService.getAttendanceList(userId, startDate, endDate);
        return Result.success(list);
    }

    /**
     * 获取月度统计
     *
     * @param year 年份
     * @param month 月份
     * @return 统计数据
     */
    
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics(@RequestParam int year,
                                                     @RequestParam int month) {
        Long userId = SecurityUtils.getLoginUserId();
        Map<String, Object> statistics = attendanceService.getMonthlyStatistics(userId, year, month);
        return Result.success(statistics);
    }

    /**
     * 补卡申请
     *
     * @param id 打卡ID
     * @param reason 补卡原因
     * @return 操作结果
     */
    
    @PostMapping("/{id}/supplement")
    public Result<Void> applySupplement(@PathVariable Long id,
                                        @RequestParam String reason) {
        Long userId = SecurityUtils.getLoginUserId();
        attendanceService.applySupplement(id, reason, userId);
        return Result.success("补卡申请已提交");
    }

    /**
     * 审批补卡申请
     *
     * @param id 打卡ID
     * @param approved 是否通过
     * @param comment 审批意见
     * @return 操作结果
     */
    
    @PostMapping("/{id}/approve")
    public Result<Void> approveSupplement(@PathVariable Long id,
                                          @RequestParam boolean approved,
                                          @RequestParam(required = false) String comment) {
        Long approverId = SecurityUtils.getLoginUserId();
        attendanceService.approveSupplement(id, approverId, approved, comment);
        return Result.success(approved ? "已通过" : "已拒绝");
    }

    /**
     * 删除打卡记录
     *
     * @param id 打卡ID
     * @return 操作结果
     */
    
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long userId = SecurityUtils.getLoginUserId();
        attendanceService.deleteAttendance(id, userId);
        return Result.success("删除成功");
    }
}

