package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.domain.ImGroupMember;
import com.itxinfei.xfim.im.mapper.ImGroupMemberMapper;
import com.itxinfei.xfim.im.service.ImGroupMemberService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Group member service implementation
 */
@Service
public class ImGroupMemberServiceImpl implements ImGroupMemberService {

    private final ImGroupMemberMapper imGroupMemberMapper;

    public ImGroupMemberServiceImpl(ImGroupMemberMapper imGroupMemberMapper) {
        this.imGroupMemberMapper = imGroupMemberMapper;
    }

    @Override
    public ImGroupMember selectImGroupMemberById(Long id) {
        return imGroupMemberMapper.selectImGroupMemberById(id);
    }

    @Override
    public List<ImGroupMember> selectImGroupMemberList(ImGroupMember imGroupMember) {
        return imGroupMemberMapper.selectImGroupMemberList(imGroupMember);
    }

    @Override
    public int insertImGroupMember(ImGroupMember imGroupMember) {
        return imGroupMemberMapper.insertImGroupMember(imGroupMember);
    }

    @Override
    public int updateImGroupMember(ImGroupMember imGroupMember) {
        return imGroupMemberMapper.updateImGroupMember(imGroupMember);
    }

    @Override
    public int deleteImGroupMemberById(Long id) {
        return imGroupMemberMapper.deleteImGroupMemberSoftById(id);
    }

    @Override
    public List<ImGroupMember> selectImGroupMemberListByGroupId(Long groupId) {
        return imGroupMemberMapper.selectImGroupMemberListByGroupId(groupId);
    }

    @Override
    public ImGroupMember selectImGroupMemberByGroupIdAndUserId(Long groupId, Long userId) {
        return imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
    }
}
