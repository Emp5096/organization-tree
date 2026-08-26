package com.example.organizationtree.mapper;

import com.example.organizationtree.domain.AppUser;
import org.apache.ibatis.annotations.Param;

public interface AppUserMapper {

    AppUser selectActiveById(@Param("userId") Long userId);
}
