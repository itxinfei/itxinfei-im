package com.itxinfei.im.im.mapper;

import com.itxinfei.im.common.core.domain.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * IM 用户数据访问（基于若依 sys_user）。
 *
 * @author itxinfei（心飞为你飞）
 */
public interface ImSysUserMapper {

    SysUser selectImUserById(@Param("id") Long id);

    List<SysUser> selectImUserList(@Param("user") SysUser user);

    int insertImUser(@Param("user") SysUser user);

    int updateImUser(@Param("user") SysUser user);

    int deleteImUserById(@Param("id") Long id);

    int deleteImUserByIds(@Param("ids") Long[] ids);

    SysUser selectImUserByUsername(@Param("username") String username);

    SysUser selectImUserByEmail(@Param("email") String email);

    int batchInsertImUser(@Param("users") List<SysUser> users);

    int batchUpdateUserStatus(@Param("userIds") List<Long> userIds, @Param("status") String status);

    List<SysUser> selectImUserListWithPagination(@Param("user") SysUser user,
                                                 @Param("offset") int offset,
                                                 @Param("limit") int limit);

    List<SysUser> selectImUserListByIds(@Param("userIds") List<Long> userIds);

    int selectImUserCount(@Param("user") SysUser user);

    List<SysUser> selectImUserListByStatus(@Param("status") String status, @Param("limit") int limit);

    Set<String> selectUserPermissionsByUserId(@Param("userId") Long userId);

    Set<String> selectUserRolesByUserId(@Param("userId") Long userId);

    List<SysUser> selectImUserByKeyword(@Param("keyword") String keyword);

    int countImUsers();

    boolean existsByUsername(@Param("username") String username);

    boolean existsByEmail(@Param("email") String email);
}
