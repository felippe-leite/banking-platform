package com.felippe.banking.account.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.felippe.banking.TestAuthSupport;
import com.felippe.banking.TestAuthSupport.Session;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("in-memory")
class AccountControllerTest {
    private static final AtomicInteger ACCOUNT_SEQUENCE = new AtomicInteger(234567);

    @Autowired private MockMvc mvc;
    private Session session;

    @BeforeEach
    void registerUser() throws Exception {
        session = TestAuthSupport.register(mvc);
    }

    @Test
    void opensFindsReadsBalanceAndRejectsDuplicateAccount() throws Exception {
        String request = accountRequest();
        String location = mvc.perform(post("/accounts")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.customerId").value(session.customerId()))
                .andExpect(jsonPath("$.branch").value("0001"))
                .andExpect(jsonPath("$.digit").value("7"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(0))
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get(location).header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(session.customerId()));
        mvc.perform(get(location + "/balance").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
        mvc.perform(post("/accounts")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void accountOwnershipComesFromAuthenticatedCustomer() throws Exception {
        String foreignCustomer = UUID.randomUUID().toString();
        String request = """
                {"customerId":"%s","branch":"0001","number":"%s","digit":"7"}
                """.formatted(foreignCustomer, nextAccountNumber());

        mvc.perform(post("/accounts")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(session.customerId()));
    }

    @Test
    void doesNotAllowReadingAnotherCustomersAccount() throws Exception {
        String location = mvc.perform(post("/accounts")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountRequest()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        Session otherCustomer = TestAuthSupport.register(mvc);

        mvc.perform(get(location)
                        .header("Authorization", "Bearer " + otherCustomer.accessToken()))
                .andExpect(status().isNotFound());
    }

    @Test
    void doesNotAllowMovingFundsFromAnotherCustomersAccount() throws Exception {
        Session accountOwner = TestAuthSupport.register(mvc);
        String location = mvc.perform(post("/accounts")
                        .header("Authorization", "Bearer " + accountOwner.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountRequest()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(post(location + "/withdrawals")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":1.00,"idempotencyKey":"unauthorized-withdrawal"}
                                """))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"branch\":\"1\",\"number\":\"123456\",\"digit\":\"7\"}",
            "{\"branch\":\"0001\",\"number\":\"123\",\"digit\":\"7\"}",
            "{\"branch\":\"0001\",\"number\":\"123456\",\"digit\":\"a\"}"
    })
    void rejectsInvalidOpeningRequest(String request) throws Exception {
        mvc.perform(post("/accounts")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void returnsNotFoundForUnknownAccountAndBalance() throws Exception {
        String path = "/accounts/" + UUID.randomUUID();
        mvc.perform(get(path).header("Authorization", bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get(path + "/balance").header("Authorization", bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void rejectsInvalidAccountId() throws Exception {
        mvc.perform(get("/accounts/invalid/balance").header("Authorization", bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    private String bearer() {
        return "Bearer " + session.accessToken();
    }

    private static String accountRequest() {
        return """
                {"branch":"0001","number":"%s","digit":"7"}
                """.formatted(nextAccountNumber());
    }

    private static String nextAccountNumber() {
        return "%06d".formatted(ACCOUNT_SEQUENCE.getAndIncrement());
    }
}
