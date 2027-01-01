package com.itxinfei.im.im.service.impl;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.domain.ImUserLayout;
import com.itxinfei.im.im.mapper.ImUserLayoutMapper;
import com.itxinfei.im.im.service.ImUserLayoutService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 用户布局配置服务实现
 *
 * @author itxinfei（心飞为你飞）
 */
@Service
public class ImUserLayoutServiceImpl implements ImUserLayoutService {

    @Autowired
    private ImUserLayoutMapper userLayoutMapper;

    @Override
    public String getLayoutConfig(Long userId, String layoutType) {
        ImUserLayout layout = userLayoutMapper.selectByUserIdAndType(userId, layoutType);
        return layout != null ? layout.getLayoutConfig() : null;
    }

    @Override
    public void saveLayoutConfig(Long userId, String layoutType, String layoutConfig) {
        ImUserLayout layout = new ImUserLayout();
        layout.setUserId(userId);
        layout.setLayoutType(layoutType);
        layout.setLayoutConfig(layoutConfig);
        userLayoutMapper.upsertLayout(layout);
    }

    @Override
    public void deleteLayoutConfig(Long userId, String layoutType) {
        userLayoutMapper.deleteByUserIdAndType(userId, layoutType);
    }
}
