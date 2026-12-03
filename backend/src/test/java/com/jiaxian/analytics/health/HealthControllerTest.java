package com.jiaxian.analytics.health;

import com.jiaxian.analytics.community.security.CommunitySecurityConfig;
import com.jiaxian.analytics.community.security.CommunityViewer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
@Import(CommunitySecurityConfig.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockBean
    private CommunityViewer viewers;

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(content().string("OK"));
    }
}
