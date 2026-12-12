package com.itxinfei.im.im.service;

import com.itxinfei.im.common.core.domain.entity.SysUser;

public interface ImNoticeService {
    int getUnreadCount(Long userId);
}
