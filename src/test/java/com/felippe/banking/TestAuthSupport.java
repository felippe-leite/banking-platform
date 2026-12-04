package com.felippe.banking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

public final class TestAuthSupport {
    private static final AtomicInteger CPF_SEQUENCE = new AtomicInteger(123456000);
    private static final ObjectMapper JSON = new ObjectMapper();

    private TestAuthSupport() {
    }

    public static Session register(MockMvc mvc) throws Exception {
        String cpf = nextCpf();
        String password = "correct-horse-battery-staple";
        String body = """
                {"name":"API test","cpf":"%s","birthDate":"1990-01-01","password":"%s"}
                """.formatted(cpf, password);
        String response = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode token = JSON.readTree(response);
        return new Session(
                cpf,
                password,
                token.get("customerId").asText(),
                token.get("accessToken").asText());
    }

    private static String nextCpf() {
        String base = "%09d".formatted(CPF_SEQUENCE.getAndIncrement());
        int first = checkDigit(base, 9);
        String withFirst = base + first;
        return withFirst + checkDigit(withFirst, 10);
    }

    private static int checkDigit(String value, int length) {
        int sum = 0;
        for (int index = 0; index < length; index++) {
            sum += (value.charAt(index) - '0') * (length + 1 - index);
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }

    public record Session(String cpf, String password, String customerId, String accessToken) {
    }
}
