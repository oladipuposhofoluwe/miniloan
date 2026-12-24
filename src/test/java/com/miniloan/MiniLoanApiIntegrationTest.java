package com.miniloan;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.miniloan.customer.domain.Customer;
import com.miniloan.customer.persistence.CustomerRepository;
import com.miniloan.loan.persistence.LoanApplicationRepository;
import com.miniloan.security.api.LoginRequest;
import com.miniloan.security.api.RegisterRequest;
import com.miniloan.security.application.JwtTokenService;
import com.miniloan.security.application.MiniLoanUserPrincipal;
import com.miniloan.security.domain.UserAccount;
import com.miniloan.security.persistence.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtTokenService jwtTokenService;
    @Autowired JwtEncoder jwtEncoder;

    @BeforeEach
    void cleanDatabase() {
        userAccountRepository.deleteAll();
        loanApplicationRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void registersCustomerAndAccountWithBcryptPasswordAndSafeResponse() throws Exception {
        String rawPassword = "correct-horse-1!";
        String responseBody = register(new RegisterRequest("Ada Lovelace", "Ada.Register@Example.com",
                "+2348000000000", rawPassword))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").exists())
                .andExpect(jsonPath("$.customerId").exists())
                .andExpect(jsonPath("$.email", is("ada.register@example.com")))
                .andExpect(jsonPath("$.role", is("CUSTOMER")))
                .andExpect(jsonPath("$.enabled", is(true)))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        UserAccount account = userAccountRepository.findByEmail("ada.register@example.com").orElseThrow();
        Customer customer = customerRepository.findById(account.getCustomerId()).orElseThrow();
        assertEquals(1, customerRepository.count());
        assertEquals(1, userAccountRepository.count());
        assertEquals(UserAccount.Role.CUSTOMER, account.getRole());
        assertEquals(response.get("userId").asText(), account.getId().toString());
        assertEquals(response.get("customerId").asLong(), account.getCustomerId());
        assertEquals("ada.register@example.com", account.getEmail());
        assertEquals("ada.register@example.com", customer.getEmail());
        assertTrue(passwordEncoder.matches(rawPassword, account.getPasswordHash()));
        assertNotEquals(rawPassword, account.getPasswordHash());
        assertFalse(response.has("password"));
        assertFalse(response.has("passwordHash"));
    }

    @Test
    void handlesDuplicateRegistrationWithEmailCaseAndWhitespace() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "duplicate@example.com", "+2348000000000", "valid-pass-1"))
                .andExpect(status().isCreated());

        register(new RegisterRequest("Ada Lovelace", " DUPLICATE@EXAMPLE.COM ", "+2348000000001", "valid-pass-2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());

        register(new RegisterRequest("Ada Lovelace", "DUPLICATE@EXAMPLE.COM", "+2348000000001", "valid-pass-2"))
                .andExpect(status().isConflict());

        assertEquals(1, customerRepository.count());
        assertEquals(1, userAccountRepository.count());
    }

    @Test
    void rejectsRegistrationWhenCustomerEmailAlreadyExistsWithoutAnAccount() throws Exception {
        mockMvc.perform(post("/api/v1/customers").header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Ada Lovelace","email":"existing@example.com","phoneNumber":"+2348000000000"}
                                """))
                .andExpect(status().isCreated());

        register(new RegisterRequest("Ada Lovelace", "existing@example.com", "+2348000000000", "valid-pass-1"))
                .andExpect(status().isConflict());

        assertEquals(1, customerRepository.count());
        assertEquals(0, userAccountRepository.count());
    }

    @Test
    void rejectsRegistrationWithInvalidEmailWithoutCreatingRecords() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "not-an-email", "+2348000000000", "valid-pass-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());

        assertNoRegistrationRecords();
    }

    @Test
    void rejectsRegistrationWithBlankPasswordWithoutCreatingRecords() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "blank-pass@example.com", "+2348000000000", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        assertNoRegistrationRecords();
    }

    @Test
    void rejectsRegistrationWithPasswordShorterThanEightCharactersWithoutCreatingRecords() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "short-pass@example.com", "+2348000000000", "short7"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        assertNoRegistrationRecords();
    }

    @Test
    void rejectsRegistrationWithPasswordOver72Utf8BytesWithoutCreatingRecords() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "long-pass@example.com", "+2348000000000", "é".repeat(37)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        assertNoRegistrationRecords();
    }

    @Test
    void acceptsPasswordExactly72Utf8Bytes() throws Exception {
        String password = "x".repeat(72);
        register(new RegisterRequest("Ada Lovelace", "boundary-pass@example.com", "+2348000000000", password))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role", is("CUSTOMER")))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        UserAccount account = userAccountRepository.findByEmail("boundary-pass@example.com").orElseThrow();
        assertEquals(1, customerRepository.count());
        assertEquals(1, userAccountRepository.count());
        assertTrue(passwordEncoder.matches(password, account.getPasswordHash()));
    }

    @Test
    void logsInWithValidCredentialsAndReturnsSafeAccountInformation() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "login@example.com", "+2348000000000", "correct-pass-1"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("LOGIN@Example.com", "correct-pass-1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").exists())
                .andExpect(jsonPath("$.customerId").exists())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.expiresIn", is(900)))
                .andExpect(jsonPath("$.email", is("login@example.com")))
                .andExpect(jsonPath("$.role", is("CUSTOMER")))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsIncorrectLoginPasswordWithGenericUnauthorizedResponse() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "wrong-password@example.com", "+2348000000000", "correct-pass-1"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("wrong-password@example.com", "incorrect-pass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Invalid email or password")));
    }

    @Test
    void rejectsUnknownLoginEmailWithSameGenericUnauthorizedResponse() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("missing@example.com", "any-password-1"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Invalid email or password")));
    }

    private ResultActions register(RegisterRequest request) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }

    private void assertNoRegistrationRecords() {
        assertEquals(0, customerRepository.count());
        assertEquals(0, userAccountRepository.count());
    }

    @Test
    void submitsAndRetrievesLoanApplicationForRegisteredCustomer() throws Exception {
        UserAccount customerAccount = registerCustomerAccount("ada@example.com");
        long customerId = customerAccount.getCustomerId();

        String applicationJson = submitAdminLoan(customerAccount.getId(), adminToken())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestedAmount", is(1250.50)))
                .andExpect(jsonPath("$.currency", is("NGN")))
                .andExpect(jsonPath("$.status", is("SUBMITTED")))
                .andReturn().getResponse().getContentAsString();
        long applicationId = objectMapper.readTree(applicationJson).get("id").asLong();

        mockMvc.perform(get("/api/v1/loan-applications/{id}", applicationId)
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) applicationId)))
                .andExpect(jsonPath("$.customerId", is((int) customerId)))
                .andExpect(jsonPath("$.termMonths", is(12)));
    }

    @Test
    void rejectsInvalidCustomerInputWithConsistentErrorBody() throws Exception {
        mockMvc.perform(post("/api/v1/customers").header("Authorization", bearer(adminToken()))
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
        mockMvc.perform(post("/api/v1/loan-applications")
                        .header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetUserId":"00000000-0000-0000-0000-000000000001","amount":100,"currency":"NGN","tenureMonths":6}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Customer not found")));

        mockMvc.perform(get("/api/v1/loan-applications/{id}", 9999)
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Loan application not found")));
    }

    @Test
    void rejectsDuplicateCustomerEmail() throws Exception {
        String body = """
                {"fullName":"Ada Lovelace","email":"ada@example.com","phoneNumber":"+2348000000000"}
                """;
        mockMvc.perform(post("/api/v1/customers").header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/customers").header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("ada@example.com", "ADA@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("A customer with this email already exists")));
    }

    @Test
    void protectedEndpointRejectsRequestWithoutBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/loan-applications/{id}", 9999))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", is("Authentication required")));
    }

    @Test
    void protectedEndpointRejectsMalformedBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/loan-applications/{id}", 9999)
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Authentication required")));
    }

    @Test
    void protectedEndpointRejectsExpiredBearerToken() throws Exception {
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .issuer("miniloan-api")
                        .subject("00000000-0000-0000-0000-000000000001")
                        .issuedAt(java.time.Instant.parse("2000-01-01T00:00:00Z"))
                        .expiresAt(java.time.Instant.parse("2000-01-01T00:15:00Z"))
                        .claim("email", "expired@example.com")
                        .claim("role", "CUSTOMER")
                        .claim("customerId", 1L)
                        .build())).getTokenValue();

        mockMvc.perform(get("/api/v1/loan-applications/{id}", 9999)
                        .header("Authorization", bearer(expiredToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Authentication required")));
    }

    @Test
    void protectedEndpointRejectsIncorrectTokenIssuer() throws Exception {
        java.time.Instant issuedAt = java.time.Instant.now();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .issuer("another-api")
                        .subject(java.util.UUID.randomUUID().toString())
                        .issuedAt(issuedAt)
                        .expiresAt(issuedAt.plusSeconds(900))
                        .claim("email", "issuer@example.com")
                        .claim("role", "ADMIN")
                        .build())).getTokenValue();

        mockMvc.perform(get("/api/v1/loan-applications/{id}", 9999)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Authentication required")));
    }

    @Test
    void protectedEndpointRejectsTamperedBearerToken() throws Exception {
        String[] tokenParts = adminToken().split("\\.");
        tokenParts[2] = (tokenParts[2].startsWith("A") ? "B" : "A") + tokenParts[2].substring(1);
        String tamperedToken = String.join(".", tokenParts);

        mockMvc.perform(get("/api/v1/loan-applications/{id}", 9999)
                        .header("Authorization", bearer(tamperedToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Authentication required")));
    }

    @Test
    void validCustomerTokenCanAccessAuthenticatedLoanEndpoint() throws Exception {
        String email = "jwt-customer@example.com";
        register(new RegisterRequest("Ada Lovelace", email, "+2348000000000", "correct-pass-1"))
                .andExpect(status().isCreated());
        UserAccount account = userAccountRepository.findByEmail(email).orElseThrow();
        String token = jwtTokenService.generateAccessToken(new MiniLoanUserPrincipal(account));

        mockMvc.perform(post("/api/v1/loan-applications")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":750,"currency":"USD","tenureMonths":12}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId", is(account.getCustomerId().intValue())))
                .andExpect(jsonPath("$.status", is("SUBMITTED")));
    }

    @Test
    void customerCannotSubmitForAnotherCustomerAndNoApplicationIsCreated() throws Exception {
        UserAccount authenticatedCustomer = registerCustomerAccount("owner@example.com");
        UserAccount otherCustomer = registerCustomerAccount("other-owner@example.com");

        mockMvc.perform(post("/api/v1/loan-applications")
                        .header("Authorization", bearer(customerToken(authenticatedCustomer)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetUserId":"%s","amount":750,"currency":"USD","tenureMonths":12}
                                """.formatted(otherCustomer.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.targetUserId", is("Customers must not specify targetUserId")));

        assertEquals(0, loanApplicationRepository.count());
    }

    @Test
    void adminCanSubmitForAndRetrieveApplicationsAcrossCustomers() throws Exception {
        UserAccount firstCustomer = registerCustomerAccount("first-admin-target@example.com");
        UserAccount secondCustomer = registerCustomerAccount("second-admin-target@example.com");
        String adminToken = adminToken();

        String firstResponse = submitAdminLoan(firstCustomer.getId(), adminToken)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String secondResponse = submitAdminLoan(secondCustomer.getId(), adminToken)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long firstApplicationId = objectMapper.readTree(firstResponse).get("id").asLong();
        long secondApplicationId = objectMapper.readTree(secondResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/loan-applications/{applicationId}", firstApplicationId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId", is(firstCustomer.getCustomerId().intValue())));
        mockMvc.perform(get("/api/v1/loan-applications/{applicationId}", secondApplicationId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId", is(secondCustomer.getCustomerId().intValue())));
    }

    @Test
    void adminCannotSubmitForUnknownUserId() throws Exception {
        mockMvc.perform(post("/api/v1/loan-applications")
                        .header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetUserId":"00000000-0000-0000-0000-000000000099","amount":750,"currency":"USD","tenureMonths":12}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Customer not found")));

        assertEquals(0, loanApplicationRepository.count());
    }

    @Test
    void adminCannotSubmitForAnotherAdminAccount() throws Exception {
        UserAccount adminAccount = userAccountRepository.saveAndFlush(new UserAccount(
                "target-admin@example.com", passwordEncoder.encode("unused-pass-1"), UserAccount.Role.ADMIN, null));

        mockMvc.perform(post("/api/v1/loan-applications")
                        .header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetUserId":"%s","amount":750,"currency":"USD","tenureMonths":12}
                                """.formatted(adminAccount.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Customer not found")));

        assertEquals(0, loanApplicationRepository.count());
    }

    @Test
    void adminMustProvideTargetUserId() throws Exception {
        mockMvc.perform(post("/api/v1/loan-applications")
                        .header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":750,"currency":"USD","tenureMonths":12}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.targetUserId", is("targetUserId is required for ADMIN submissions")));

        assertEquals(0, loanApplicationRepository.count());
    }

    @Test
    void oldCustomerPathSubmissionRouteIsNotAvailable() throws Exception {
        mockMvc.perform(post("/api/v1/loan-applications/customers/{customerId}", 42)
                        .header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"requestedAmount":750,"currency":"USD","termMonths":12}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesLoanRequestFieldsOnNewSubmissionRoute() throws Exception {
        UserAccount customer = registerCustomerAccount("invalid-loan-request@example.com");

        mockMvc.perform(post("/api/v1/loan-applications")
                        .header("Authorization", bearer(customerToken(customer)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":0,"currency":"US","tenureMonths":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists())
                .andExpect(jsonPath("$.fieldErrors.currency").exists())
                .andExpect(jsonPath("$.fieldErrors.tenureMonths").exists());
    }

    @Test
    void customerCanRetrieveOwnApplicationButNotAnotherCustomersApplication() throws Exception {
        UserAccount owner = registerCustomerAccount("loan-owner@example.com");
        UserAccount otherCustomer = registerCustomerAccount("loan-observer@example.com");
        String ownerToken = customerToken(owner);
        String otherCustomerToken = customerToken(otherCustomer);

        String response = submitCustomerLoan(ownerToken)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long applicationId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/api/v1/loan-applications/{applicationId}", applicationId)
                        .header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) applicationId)))
                .andExpect(jsonPath("$.customerId", is(owner.getCustomerId().intValue())));

        mockMvc.perform(get("/api/v1/loan-applications/{applicationId}", applicationId)
                        .header("Authorization", bearer(otherCustomerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Loan application not found")))
                .andExpect(jsonPath("$.requestedAmount").doesNotExist());
    }

    private UserAccount registerCustomerAccount(String email) throws Exception {
        register(new RegisterRequest("Test Customer", email, "+2348000000000", "correct-pass-1"))
                .andExpect(status().isCreated());
        return userAccountRepository.findByEmail(email).orElseThrow();
    }

    private String customerToken(UserAccount account) {
        return jwtTokenService.generateAccessToken(new MiniLoanUserPrincipal(account));
    }

    private ResultActions submitCustomerLoan(String token) throws Exception {
        return mockMvc.perform(post("/api/v1/loan-applications")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"amount":750,"currency":"USD","tenureMonths":12}
                        """));
    }

    private ResultActions submitAdminLoan(java.util.UUID targetUserId, String token) throws Exception {
        return mockMvc.perform(post("/api/v1/loan-applications")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"targetUserId":"%s","amount":1250.50,"currency":"ngn","tenureMonths":12}
                        """.formatted(targetUserId)));
    }

    @Test
    void customerTokenCannotCreateCustomer() throws Exception {
        register(new RegisterRequest("Ada Lovelace", "customer-role@example.com", "+2348000000000", "correct-pass-1"))
                .andExpect(status().isCreated());
        UserAccount account = userAccountRepository.findByEmail("customer-role@example.com").orElseThrow();
        String token = jwtTokenService.generateAccessToken(new MiniLoanUserPrincipal(account));

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Grace Hopper","email":"grace@example.com","phoneNumber":"+2348000000001"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)))
                .andExpect(jsonPath("$.message", is("Access denied")));
    }

    @Test
    void adminTokenCanCreateCustomer() throws Exception {
        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Grace Hopper","email":"grace@example.com","phoneNumber":"+2348000000001"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is("grace@example.com")));
    }

    private String adminToken() {
        java.time.Instant issuedAt = java.time.Instant.now();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .issuer("miniloan-api")
                        .subject(java.util.UUID.randomUUID().toString())
                        .issuedAt(issuedAt)
                        .expiresAt(issuedAt.plusSeconds(900))
                        .claim("email", "admin@example.com")
                        .claim("role", "ADMIN")
                        .build())).getTokenValue();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
