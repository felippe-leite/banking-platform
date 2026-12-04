package com.felippe.banking.customer.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.felippe.banking.TestAuthSupport;
import com.felippe.banking.TestAuthSupport.Session;
import java.util.UUID;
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
class CustomerControllerTest {
    @Autowired private MockMvc mvc;
    private Session session;

    @BeforeEach
    void registerUser() throws Exception {
        session = TestAuthSupport.register(mvc);
    }

    @Test
    void logsInAndReadsOwnCustomer() throws Exception {
        mvc.perform(get("/customers/" + session.customerId())
                        .header("Authorization", "Bearer " + session.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("API test"))
                .andExpect(jsonPath("$.cpf").value(session.cpf()))
                .andExpect(jsonPath("$.birthDate").value("1990-01-01"));

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cpf":"%s","password":"%s"}
                                """.formatted(session.cpf(), session.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.customerId").value(session.customerId()));
    }

    @Test
    void rejectsDuplicateRegistration() throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"API test","cpf":"%s","birthDate":"1990-01-01",
                                 "password":"correct-horse-battery-staple"}
                                """.formatted(session.cpf())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"name\":\" \",\"cpf\":\"52998224725\",\"birthDate\":\"1995-05-20\",\"password\":\"correct-horse-battery-staple\"}",
            "{\"name\":\"Felippe\",\"cpf\":\"11111111111\",\"birthDate\":\"1995-05-20\",\"password\":\"correct-horse-battery-staple\"}",
            "{\"name\":\"Felippe\",\"cpf\":\"52998224725\",\"birthDate\":\"9999-01-01\",\"password\":\"correct-horse-battery-staple\"}",
            "{\"name\":\"Felippe\",\"cpf\":\"52998224725\",\"birthDate\":\"not-a-date\",\"password\":\"correct-horse-battery-staple\"}",
            "{\"name\":\"Felippe\",\"cpf\":\"52998224725\",\"birthDate\":\"1995-05-20\",\"password\":\"short\"}",
            "null", "{"
    })
    void rejectsInvalidRegistrationWithStandardError(String request) throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void rejectsInvalidCredentialsWithoutRevealingWhetherCpfExists() throws Exception {
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cpf":"%s","password":"incorrect-password"}
                                """.formatted(session.cpf())))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cpf":"52998224725","password":"incorrect-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsTamperedBearerToken() throws Exception {
        String tamperedToken = session.accessToken().substring(0, session.accessToken().length() - 1) + "x";
        mvc.perform(get("/customers/" + session.customerId())
                        .header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresAuthenticationAndHidesOtherCustomers() throws Exception {
        mvc.perform(get("/customers/" + session.customerId()))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/customers/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + session.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void rejectsInvalidCustomerId() throws Exception {
        mvc.perform(get("/customers/not-a-uuid")
                        .header("Authorization", "Bearer " + session.accessToken()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
