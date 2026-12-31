package com.securepay;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void openApiDocumentShouldBePublicAndDescribeApiAndBearerScheme()
            throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("SecurePay API"))
                .andExpect(jsonPath("$.info.description")
                        .value("Secure Digital Wallet and Payment API"))
                .andExpect(jsonPath("$.info.version").value("1.0.0"))
                .andExpect(jsonPath(
                        "$.components.securitySchemes.bearerAuth.type")
                        .value("http"))
                .andExpect(jsonPath(
                        "$.components.securitySchemes.bearerAuth.scheme")
                        .value("bearer"))
                .andExpect(jsonPath(
                        "$.components.securitySchemes.bearerAuth.bearerFormat")
                        .value("JWT"))
                .andExpect(jsonPath(
                        "$.paths['/api/v1/auth/login'].post").exists())
                .andExpect(jsonPath(
                        "$.paths['/api/v1/wallets/balance'].get").exists())
                .andExpect(jsonPath(
                        "$.paths['/api/v1/transactions/transfer'].post")
                        .exists())
                .andExpect(jsonPath(
                        "$.paths['/api/v1/wallets/balance'].get.security[0].bearerAuth")
                        .exists())
                .andExpect(jsonPath(
                        "$.paths['/api/v1/auth/login'].post.security")
                        .doesNotExist());
    }

    @Test
    void swaggerUiShouldBePublicAndProtectedWalletApiShouldStillRequireJwt()
            throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/wallets/balance"))
                .andExpect(status().isUnauthorized());
    }
}
