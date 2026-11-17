package com.itxinfei.im.mapper;

import com.itxinfei.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.im.domain.ImDocumentComment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档评论Mapper接口
 *
 * @author itxinfei
 */
@Mapper
public interface ImDocumentCommentMapper extends BaseMapper<ImDocumentComment> {
}
