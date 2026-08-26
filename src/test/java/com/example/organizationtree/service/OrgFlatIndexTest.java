package com.example.organizationtree.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.organizationtree.domain.BankOrg;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrgFlatIndexTest {

    @Test
    void shouldCollectDescendantsIncludingSelf() {
        OrgFlatIndex index = new OrgFlatIndex(List.of(
            org("A", null),
            org("B", "A"),
            org("C", "B"),
            org("D", "A")
        ));

        assertThat(index.descendantsIncludingSelf("A"))
            .containsExactly("A", "B", "C", "D");
    }

    @Test
    void shouldPointOutCyclePathInsteadOfLoopingForever() {
        OrgFlatIndex index = new OrgFlatIndex(List.of(
            org("A", "C"),
            org("B", "A"),
            org("C", "B")
        ));

        assertThatThrownBy(() -> index.descendantsIncludingSelf("A"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("A -> B -> C -> A");
    }

    private static BankOrg org(String code, String parentCode) {
        BankOrg org = new BankOrg();
        org.setBankId(1L);
        org.setOrgCode(code);
        org.setParentCode(parentCode);
        org.setOrgName(code);
        org.setOrgType("TEST");
        org.setSortNo(1);
        org.setStatus(1);
        return org;
    }
}
