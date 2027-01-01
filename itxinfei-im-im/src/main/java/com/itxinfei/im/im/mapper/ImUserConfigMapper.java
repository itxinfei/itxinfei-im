package com.itxinfei.im.im.mapper;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.im.im.domain.ImUserConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户配置Mapper接口
 *
 * @author itxinfei（心飞为你飞）
 */
@Mapper
public interface ImUserConfigMapper extends BaseMapper<ImUserConfig> {

    /**
     * 根据用户ID和配置类型查询配置列表
     *
     * @param userId 用户ID
     * @param configType 配置类型
     * @return 配置列表
     */
    List<ImUserConfig> selectByUserIdAndType(@Param("userId") Long userId, @Param("configType") String configType);

    /**
     * 根据用户ID和配置键查询单个配置
     *
     * @param userId 用户ID
     * @param configType 配置类型
     * @param configKey 配置键
     * @return 配置对象
     */
    ImUserConfig selectByUserIdAndKey(@Param("userId") Long userId,
                                       @Param("configType") String configType,
                                       @Param("configKey") String configKey);

    /**
     * 根据用户ID删除所有配置
     *
     * @param userId 用户ID
     * @return 删除行数
     */
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 插入或更新配置
     *
     * @param config 配置对象
     * @return 影响行数
     */
    int upsertConfig(ImUserConfig config);
}
