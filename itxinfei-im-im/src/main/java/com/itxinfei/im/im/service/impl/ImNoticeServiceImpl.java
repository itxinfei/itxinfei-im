package com.itxinfei.im.im.service.impl;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.service.ImNoticeService;
import org.springframework.stereotype.Service;

@Service
public class ImNoticeServiceImpl implements ImNoticeService {
    @Override
    public int getUnreadCount(Long userId) {
        return 0;
    }
}
