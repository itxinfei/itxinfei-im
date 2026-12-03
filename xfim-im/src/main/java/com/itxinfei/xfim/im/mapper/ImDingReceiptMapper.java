package com.itxinfei.xfim.im.mapper;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfim.im.domain.ImDingReceipt;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * DING回执Mapper
 */
public interface ImDingReceiptMapper extends BaseMapper<ImDingReceipt> {

    /**
     * 批量插入回执记录
     *
     * @param receipts 回执列表
     * @return 插入行数
     */
    int batchInsert(@Param("list") List<ImDingReceipt> receipts);
}
