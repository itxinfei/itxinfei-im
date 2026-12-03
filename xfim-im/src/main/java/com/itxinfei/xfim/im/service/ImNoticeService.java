package com.itxinfei.xfim.im.service;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

public interface ImNoticeService {
    int getUnreadCount(Long userId);
}
