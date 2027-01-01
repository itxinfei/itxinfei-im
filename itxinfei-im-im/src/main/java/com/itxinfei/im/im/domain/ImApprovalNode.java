package com.itxinfei.im.im.domain;

import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审批节点实体
 *
 * 用于存储IM系统中的审批节点信息（模板节点定义）
 *
 * @author itxinfei（心飞为你飞）
 */
@TableName("im_approval_node")
@Data
public class ImApprovalNode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点ID，主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 模板ID，关联到im_approval_template表
     */
    @TableField("template_id")
    private Long templateId;

    /**
     * 节点编码
     */
    @TableField("node_key")
    private String nodeKey;

    /**
     * 节点名称
     */
    @TableField("node_name")
    private String nodeName;

    /**
     * 节点类型
     */
    @TableField("node_type")
    private String nodeType;

    /**
     * 审批人列表（JSON格式）
     */
    private String approvers;

    /**
     * 排序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 审批ID（实例节点关联审批实例；模板节点为空）
     */
    @TableField("approval_id")
    private Long approvalId;

    /**
     * 节点状态：PENDING待处理 APPROVED已通过 REJECTED已拒绝 SKIPPED已跳过
     */
    @TableField("status")
    private String status;

    /**
     * 审批方式：ANY任一人 ALL所有人
     */
    @TableField("approve_type")
    private String approveType;

    /**
     * 审批人ID列表（逗号分隔）
     */
    @TableField("approver_ids")
    private String approverIds;

    /**
     * 处理时间
     */
    @TableField("process_time")
    private LocalDateTime processTime;

    /**
     * 处理人ID
     */
    @TableField("processor_id")
    private Long processorId;

}
