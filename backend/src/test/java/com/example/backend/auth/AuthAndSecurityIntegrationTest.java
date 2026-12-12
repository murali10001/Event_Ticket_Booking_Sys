package com.example.backend.auth;

import com.example.backend.email.EmailService;
import com.example.backend.event.repository.EventRepository;
import com.example.backend.user.Role;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndSecurityIntegrationTest {

    private static final String VALID_EVENT_JSON = """
            {
              "eventCode": "EVT-SEC-001",
              "name": "Security Test Concert",
              "venue": "Main Hall",
              "category": "CONCERT",
              "eventDateTime": "2027-05-15T19:30:00",
              "ticketPrice": 75.00,
              "seatsAvailable": 100
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EmailService emailService;

    @BeforeEach
    void cleanDatabase() {
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void fullAuthFlow_registerVerifyAndLogin_succeedsAndBlocksUnverifiedLogin() throws Exception {
        String registerBody = """
                {
                  "email": "jane@example.com",
                  "password": "Password123!",
                  "fullName": "Jane Doe",
                  "age": 24,
                  "phoneNumber": "+1-555-0199"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").exists());

        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendVerificationEmail(eq("jane@example.com"), tokenCaptor.capture());
        String verificationToken = tokenCaptor.getValue();
        assertThat(verificationToken).isNotBlank();

        String loginBody = """
                {
                  "email": "jane@example.com",
                  "password": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(get("/api/auth/verify")
                        .param("token", verificationToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.fullName").value("Jane Doe"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void unauthenticatedRequestsToProtectedEndpoints_return401() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(put("/api/events/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/events/1"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/events/1/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\":10}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonAdminUserAccessingAdminEventEndpoints_returns403() throws Exception {
        createVerifiedUser("regular@example.com", "Password123!", Role.USER);
        String userJwt = loginAndExtractToken("regular@example.com", "Password123!");

        mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(put("/api/events/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/events/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/events/1/add-seats")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\":10}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminUserAccessingAdminEventEndpoint_succeeds() throws Exception {
        createVerifiedUser("admin@example.com", "AdminPass123!", Role.ADMIN);
        String adminJwt = loginAndExtractToken("admin@example.com", "AdminPass123!");

        mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventCode").value("EVT-SEC-001"));
    }

    @Test
    void publicUpcomingEventsAndSearch_withoutAuthentication_returns200() throws Exception {
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/events/search").param("name", "Concert"))
                .andExpect(status().isOk());
    }

    @Test
    void corsPreflight_fromAllowedOrigin_returnsAllowedHeaders() throws Exception {
        mockMvc.perform(options("/api/events")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    @Test
    void corsPreflight_fromDisallowedOrigin_isRejected() throws Exception {
        mockMvc.perform(options("/api/events")
                        .header(HttpHeaders.ORIGIN, "http://evil.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    private void createVerifiedUser(String email, String rawPassword, Role role) {
        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(role)
                .emailVerified(true)
                .build();
        userRepository.save(user);
    }

    private String loginAndExtractToken(String email, String password) throws Exception {
        String body = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
