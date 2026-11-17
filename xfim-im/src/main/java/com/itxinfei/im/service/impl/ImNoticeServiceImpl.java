package com.itxinfei.im.service.impl;

import com.itxinfei.common.core.domain.entity.SysUser;

import com.itxinfei.im.service.ImNoticeService;
import org.springframework.stereotype.Service;

@Service
public class ImNoticeServiceImpl implements ImNoticeService {
    @Override
    public int getUnreadCount(Long userId) {
        return 0;
    }
}
