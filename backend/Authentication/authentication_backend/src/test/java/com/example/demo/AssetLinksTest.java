package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Android doc /.well-known/assetlinks.json ma khong co token de xac nhan app
 * duoc dung ma khoa (passkey) cua domain.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssetLinksTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void assetLinksIsPublicAndNamesTheApp() throws Exception {
        mockMvc.perform(get("/.well-known/assetlinks.json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$[0].target.package_name").value("com.doan.studyy"))
                .andExpect(jsonPath("$[0].relation[0]")
                        .value("delegate_permission/common.get_login_creds"));
    }
}
