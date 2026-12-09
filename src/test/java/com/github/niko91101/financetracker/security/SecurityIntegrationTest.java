package com.github.niko91101.financetracker.security;

import com.github.niko91101.financetracker.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
public class SecurityIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    private MockHttpServletRequestBuilder registrationRequest(String username, String password) {

        String body = """
                {"username": "%s", "password": "%s"}
                """.formatted(username, password);

        return post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);

    }

    @Test
    void shouldReturnUnauthorizedWhenCredentialsAreMissing() throws Exception {
        mockMvc.perform(
                        get("/categories"))
                .andExpect(status().isUnauthorized());

    }

    @Test
    void shouldReturnCreatedIfCsrfTokenIsAvailable() throws Exception {
        mockMvc.perform(
                        registrationRequest("teststas", "testpassword")
                                .with(csrf())
                )
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturnOkWhenRegisteredUserAuthenticatesWithHttpBasic() throws Exception {

        String username = "basicstas";
        String password = "testpass";

        mockMvc.perform(
                        registrationRequest(username, password)
                                .with(csrf())
                )
                .andExpect(status().isCreated());

        mockMvc.perform(
                        get("/categories")
                                .with(httpBasic(username, password))

                )
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnUnauthorizedWhenPasswordIsIncorrect() throws Exception {

        String username = "basicivan";
        String password = "testpass";
        String wrongPassword = "wrongpassword";

        mockMvc.perform(
                        registrationRequest(username, password)
                                .with(csrf())
                )
                .andExpect(status().isCreated());

        mockMvc.perform(
                        get("/categories")
                                .with(httpBasic(username, wrongPassword))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenRegistrationHasNoCsrfToken() throws Exception {

        String username = "basicstas";
        String password = "testpass";

        mockMvc.perform(
                        registrationRequest(username, password)
                )
                .andExpect(status().isForbidden());
    }
}
