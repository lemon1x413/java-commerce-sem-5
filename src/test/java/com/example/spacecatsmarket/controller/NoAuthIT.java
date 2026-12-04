package com.example.spacecatsmarket.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.spacecatsmarket.TestcontainersConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@Import(TestcontainersConfig.class)
@AutoConfigureMockMvc
@ActiveProfiles("no-auth")
@DisplayName("no-auth profile IT")
class NoAuthIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void requestsPassWithoutCredentialsAndAdminMethodsAreOpen() throws Exception {
        mockMvc.perform(get("/api/v1/products")).andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/products/99999999-9999-9999-9999-999999999999"))
                .andExpect(status().isNotFound());
    }
}
