package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.service.ImNoticeService;
import org.springframework.stereotype.Service;

@Service
public class ImNoticeServiceImpl implements ImNoticeService {
    @Override
    public int getUnreadCount(Long userId) {
        return 0;
    }
}
