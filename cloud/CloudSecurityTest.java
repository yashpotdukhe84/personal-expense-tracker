package com.yash.tracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "POCKET_PASSWORD=test-only-placeholder-123",
    "spring.datasource.url=jdbc:h2:mem:verification;MODE=MySQL",
    "spring.datasource.username=sa", "spring.datasource.password="
})
@AutoConfigureMockMvc
class CloudSecurityTest {
    @Autowired MockMvc client;
    @Autowired ObjectMapper json;

    @Test
    void separateAccounts() throws Exception {
        String month = "/api/months/2026-01";
        client.perform(get("/health")).andExpect(status().isOk());
        client.perform(get("/")).andExpect(status().is3xxRedirection());
        client.perform(get("/login")).andExpect(status().isOk());
        client.perform(get("/register")).andExpect(status().isOk());
        client.perform(get(month)).andExpect(status().is3xxRedirection());
        var session = register("first_user");
        client.perform(get("/storage").session(session)).andExpect(jsonPath("$.mysql").value(false));
        var response = client.perform(get("/session-token").session(session))
            .andExpect(status().isOk()).andReturn().getResponse();
        var token = json.readTree(response.getContentAsString());
        String header = token.get("header").asText();
        String value = token.get("value").asText();
        client.perform(post("/api/expenses").session(session)).andExpect(status().isForbidden());
        client.perform(put(month + "/budget").session(session).header(header, value)
            .contentType("application/json").content("{\"amount\":100}")).andExpect(status().isOk());
        client.perform(post("/api/expenses").session(session).header(header, value)
            .contentType("application/json").content("""
                {"title":"Lunch","amount":20,"date":"2026-01-01","category":"Food"}
                """)).andExpect(status().isCreated());
        client.perform(get(month).session(session)).andExpect(jsonPath("$.total").value(20))
            .andExpect(jsonPath("$.budget").value(100));

        var second = register("second_user");
        client.perform(get(month).session(second)).andExpect(jsonPath("$.total").value(0))
            .andExpect(jsonPath("$.expenses").isEmpty()).andExpect(jsonPath("$.budget").doesNotExist());
        client.perform(delete("/api/expenses/1").session(second).with(csrf()))
            .andExpect(status().isNotFound());
        client.perform(get(month).session(session)).andExpect(jsonPath("$.total").value(20));
    }

    private MockHttpSession register(String username) throws Exception {
        String password = "sample-test-password";
        client.perform(post("/register").with(csrf()).param("username", username)
            .param("password", password).param("confirm", password))
            .andExpect(redirectedUrl("/login?created"));
        var result = client.perform(post("/login").with(csrf())
            .param("username", username).param("password", password))
            .andExpect(authenticated().withUsername(username)).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
