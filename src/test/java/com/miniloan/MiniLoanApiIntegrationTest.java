package com.miniloan;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.miniloan.customer.persistence.CustomerRepository;
import com.miniloan.loan.persistence.LoanApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class MiniLoanApiIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CustomerRepository customerRepository;
    @Autowired LoanApplicationRepository loanApplicationRepository;

    @BeforeEach
    void cleanDatabase() {
        loanApplicationRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void createsCustomerAndSubmitsAndRetrievesLoanApplication() throws Exception {
        String customerJson = mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Ada Lovelace","email":"ada@example.com","phoneNumber":"+2348000000000"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is("ada@example.com")))
                .andReturn().getResponse().getContentAsString();
        JsonNode customer = objectMapper.readTree(customerJson);
        long customerId = customer.get("id").asLong();

        String applicationJson = mockMvc.perform(post("/api/v1/loan-applications/customers/{customerId}", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"requestedAmount":1250.50,"currency":"ngn","termMonths":12}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestedAmount", is(1250.50)))
                .andExpect(jsonPath("$.currency", is("NGN")))
                .andExpect(jsonPath("$.status", is("SUBMITTED")))
                .andReturn().getResponse().getContentAsString();
        long applicationId = objectMapper.readTree(applicationJson).get("id").asLong();

        mockMvc.perform(get("/api/v1/loan-applications/{id}", applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) applicationId)))
                .andExpect(jsonPath("$.customerId", is((int) customerId)))
                .andExpect(jsonPath("$.termMonths", is(12)));
    }

    @Test
    void rejectsInvalidCustomerInputWithConsistentErrorBody() throws Exception {
        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":" ","email":"not-an-email","phoneNumber":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Request validation failed")))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void rejectsUnknownCustomerAndUnknownApplication() throws Exception {
        mockMvc.perform(post("/api/v1/loan-applications/customers/{customerId}", 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"requestedAmount":100,"currency":"NGN","termMonths":6}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Customer not found")));

        mockMvc.perform(get("/api/v1/loan-applications/{id}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Loan application not found")));
    }

    @Test
    void rejectsDuplicateCustomerEmail() throws Exception {
        String body = """
                {"fullName":"Ada Lovelace","email":"ada@example.com","phoneNumber":"+2348000000000"}
                """;
        mockMvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("ada@example.com", "ADA@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("A customer with this email already exists")));
    }
}
