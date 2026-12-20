package com.github.niko91101.financetracker.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.niko91101.financetracker.IntegrationTestBase;
import com.github.niko91101.financetracker.dto.request.CreateTransactionRequest;
import com.github.niko91101.financetracker.model.Transaction;
import com.github.niko91101.financetracker.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertNotNull;


@SpringBootTest
@AutoConfigureMockMvc
public class SecurityIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Long registerUser(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(
                        registrationRequest(username, password)
                                .with(csrf())
                )
                .andExpect(status().isCreated())
                .andReturn();

        String body = result.getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(body);

        return root.get("id").asLong();
    }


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

        MvcResult csrfResult = mockMvc.perform(
                        get("/csrf")
                )
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = csrfResult.getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(responseBody);

        String token = root.get("token").asText();
        String headerName = root.get("headerName").asText();

        MockHttpSession session = (MockHttpSession) csrfResult.getRequest().getSession(false);

        assertNotNull(session);

        mockMvc.perform(
                        registrationRequest("teststas", "testpassword")
                                .session(session)
                                .header(headerName, token)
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

    @Test
    void shouldReturnNotFoundExceptionWhenUserRequestsAnotherUsersTransaction() throws Exception {

        String ownerUsername = "Stast";
        String ownerPassword = "password321";
        Long ownerId = registerUser(ownerUsername, ownerPassword);

        registerUser("Nikolai", "password123");

        CreateTransactionRequest transaction = CreateTransactionRequest.builder()
                .amount(new BigDecimal("500.00"))
                .description("Description")
                .categoryId(categoryRepository.findByName("Еда").orElseThrow().getId())
                .userId(ownerId).build();

        String transactionBody = objectMapper.writeValueAsString(transaction);

        MvcResult savedTransaction = mockMvc.perform(
                        post("/transaction")
                                .with(csrf())
                                .with(httpBasic(ownerUsername, ownerPassword))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(transactionBody)
                )
                .andExpect(status().isCreated())
                .andReturn();

        String responseBodySavedTransaction = savedTransaction.getResponse().getContentAsString();

        JsonNode rootTransaction = objectMapper.readTree(responseBodySavedTransaction);

        Long transactionId = rootTransaction.get("id").asLong();

        mockMvc.perform(
                        get("/transaction/{id}", transactionId)
                                .with(httpBasic("Nikolai", "password123"))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnTransactionWhenUserRequestsOwnTransaction() throws Exception {
        String ownerUsername = "Stasik";
        String ownerPassword = "password321";

        Long ownerId = registerUser(ownerUsername, ownerPassword);

        CreateTransactionRequest transaction = CreateTransactionRequest.builder()
                .amount(new BigDecimal("500.00"))
                .description("Description")
                .categoryId(categoryRepository.findByName("Еда").orElseThrow().getId())
                .userId(ownerId).build();

        String transactionBody = objectMapper.writeValueAsString(transaction);

        MvcResult savedTransaction = mockMvc.perform(
                        post("/transaction")
                                .with(csrf())
                                .with(httpBasic(ownerUsername, ownerPassword))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(transactionBody)
                )
                .andExpect(status().isCreated())
                .andReturn();

        String responseBodySavedTransaction = savedTransaction.getResponse().getContentAsString();

        JsonNode rootTransaction = objectMapper.readTree(responseBodySavedTransaction);

        Long transactionId = rootTransaction.get("id").asLong();

        mockMvc.perform(
                        get("/transaction/{id}", transactionId)
                                .with(httpBasic(ownerUsername, ownerPassword))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(transactionId));

    }
}
