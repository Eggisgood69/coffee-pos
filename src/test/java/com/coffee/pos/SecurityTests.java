package com.coffee.pos;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityTests {
    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/health", "/api/v2/health"})
    void healthIsPublic(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/goods",
                "/api/v1/good_price",
                "/api/products",
                "/api/users/a",
                "/v3/api-docs",
                "/swagger-ui.html"
            })
    void otherEndpointsRequireCredentials(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"coffee-pos\""))
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void anonymousWriteIsRejected() throws Exception {
        mvc.perform(
                        post("/api/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"latte\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(get("/api/products").with(httpBasic("test-user", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void correctCredentialsAreAccepted() throws Exception {
        mvc.perform(get("/api/products").with(httpBasic("test-user", "test-password")))
                .andExpect(status().isOk());
    }

    @Test
    void refusesToStartWithoutPassword() {
        assertThatThrownBy(
                        () ->
                                new SpringApplicationBuilder(PosApplication.class)
                                        .profiles("test")
                                        .run("--pos.api.password=", "--server.port=0"))
                .hasStackTraceContaining("POS_API_PASSWORD");
    }
}
