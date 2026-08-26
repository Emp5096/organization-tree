package com.example.organizationtree;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OrgTreeDemoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void javaRecursiveMySqlRecursiveAndClosureShouldReturnSameAuthorizedSummary()
        throws Exception {
        assertBeijingSummary("JAVA_RECURSIVE");
        assertBeijingSummary("MYSQL_RECURSIVE");
        assertBeijingSummary("CLOSURE_TABLE");
    }

    @Test
    void selfPermissionMustNotLeakDescendantBusinessData() throws Exception {
        mockMvc.perform(get("/api/reports/aggregate")
                .header("X-User-Id", "1004")
                .param("strategy", "CLOSURE_TABLE")
                .param("orgCode", "BJ")
                .param("startDate", "2026-01-01")
                .param("endDateExclusive", "2027-01-01"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].metricType").value("DEPOSIT"))
            .andExpect(jsonPath("$[0].businessCount").value(1))
            .andExpect(jsonPath("$[0].totalAmount").value(2000.0))
            .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void treeUtilTreeShouldKeepNavigationAncestorsAndRemoveUnauthorizedBranches()
        throws Exception {
        mockMvc.perform(get("/api/orgs/tree")
                .header("X-User-Id", "1001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].orgCode").value("CCB"))
            .andExpect(jsonPath("$[0].children[0].orgCode").value("BJ"))
            .andExpect(jsonPath("$[0].children[0].children[0].orgCode").value("BJ-CY"))
            .andExpect(jsonPath("$[0].children[0].children[1].orgCode").value("BJ-XREG"))
            .andExpect(jsonPath("$[0].children.length()").value(1));
    }

    @Test
    void databaseAndCachedMapLazyLoadingShouldRespectPermissions() throws Exception {
        mockMvc.perform(get("/api/orgs/lazy/database")
                .header("X-User-Id", "1001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].orgCode").value("BJ"))
            .andExpect(jsonPath("$[0].hasChildren").value(true));

        mockMvc.perform(get("/api/orgs/lazy/database")
                .header("X-User-Id", "1001")
                .param("parentCode", "BJ"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].orgCode").value("BJ-CY"))
            .andExpect(jsonPath("$[1].orgCode").value("BJ-XREG"));

        mockMvc.perform(get("/api/orgs/lazy/cache")
                .header("X-User-Id", "1001")
                .param("parentCode", "BJ"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].orgCode").value("BJ-CY"))
            .andExpect(jsonPath("$[1].orgCode").value("BJ-XREG"));
    }

    @Test
    void missingAuthenticationHeaderShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/orgs/tree"))
            .andExpect(status().isUnauthorized());
    }

    private void assertBeijingSummary(String strategy) throws Exception {
        mockMvc.perform(get("/api/reports/aggregate")
                .header("X-User-Id", "1001")
                .param("strategy", strategy)
                .param("orgCode", "BJ")
                .param("startDate", "2026-01-01")
                .param("endDateExclusive", "2027-01-01"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].metricType").value("DEPOSIT"))
            .andExpect(jsonPath("$[0].businessCount").value(4))
            .andExpect(jsonPath("$[0].totalAmount").value(6400.0))
            .andExpect(jsonPath("$[1].metricType").value("LOAN"))
            .andExpect(jsonPath("$[1].businessCount").value(1))
            .andExpect(jsonPath("$[1].totalAmount").value(500.0));
    }
}
