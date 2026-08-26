package com.example.organizationtree.mapper;

import com.example.organizationtree.domain.BankOrg;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface BankOrgMapper {

    List<BankOrg> selectAllActive(@Param("bankId") Long bankId);

    List<BankOrg> selectDirectChildren(
        @Param("bankId") Long bankId,
        @Param("parentCode") String parentCode
    );

    List<BankOrg> selectByCodes(
        @Param("bankId") Long bankId,
        @Param("orgCodes") Collection<String> orgCodes
    );
}
