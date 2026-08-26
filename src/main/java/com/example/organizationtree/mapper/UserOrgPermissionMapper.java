package com.example.organizationtree.mapper;

import com.example.organizationtree.domain.UserOrgPermission;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface UserOrgPermissionMapper {

    List<UserOrgPermission> selectByUserAndBank(
        @Param("userId") Long userId,
        @Param("bankId") Long bankId
    );
}
