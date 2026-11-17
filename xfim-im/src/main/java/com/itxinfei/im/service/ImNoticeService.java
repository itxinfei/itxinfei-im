package com.itxinfei.im.service;

import com.itxinfei.common.core.domain.entity.SysUser;

public interface ImNoticeService {
    int getUnreadCount(Long userId);
}
