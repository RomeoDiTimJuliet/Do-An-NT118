package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Khi app.passkey.rp-id de trong, cac endpoint cong khai tra 503. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:studyy_passkey_off_test"
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "app.passkey.rp-id="
})
class PasskeyNotConfiguredTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void loginOptionsReturn503WhenRpIdIsEmpty() throws Exception {
        mockMvc.perform(post("/api/v1/auth/passkeys/login/options"))
                .andExpect(status().isServiceUnavailable());
    }
}
