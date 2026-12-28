package com.ehub.controller.user;

import com.ehub.security.jwt.JwtService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.timeout;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.mail.host=localhost", "app.mail.from=no-reply@example.invalid",
        "app.mail.support-to=support@example.invalid"})
class AuthFlowIntegrationTest {
    private static final String PASSWORD = "Example-test-password";
    private static final String ADMIN_CATEGORIES = "/api/v1/admin/categories";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private JwtEncoder encoder;
    @MockitoBean
    private JavaMailSender mail;

    private MockMvc mvc;
    private String email;
    private String replacementEmail;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
        email = "auth-test-" + UUID.randomUUID() + "@example.invalid";
        replacementEmail = "new-" + email;
        when(mail.createMimeMessage()).thenAnswer(invocation -> new MimeMessage((jakarta.mail.Session) null));
    }

    @AfterEach
    void deleteTestAccount() {
        jdbc.update("delete from app_settings where updated_by in (select id from users where email = ?)", email);
        jdbc.update("delete from password_reset_tokens where user_id in (select id from users where email = ?)", email);
        jdbc.update("delete from support_requests where email = ?", email);
        jdbc.update("delete from users where email = ?", email);
        jdbc.update("delete from users where email = ?", replacementEmail);
    }

    @Test
    void emailChangeRequiresMailboxConfirmationAndRevokesOldSession() throws Exception {
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        var signedIn = login(PASSWORD).andExpect(status().isOk()).andReturn().getResponse();
        String access = json.readTree(signedIn.getContentAsString()).path("result").path("accessToken").asText();
        clearInvocations(mail);

        requestEmailChange("wrong-password", access).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1290));
        requestEmailChange(PASSWORD, access).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.email").value(email))
                .andExpect(jsonPath("$.result.pendingEmail").doesNotExist());
        String token = mailedToken(replacementEmail);
        requestEmailChange(PASSWORD, access).andExpect(status().isTooManyRequests());
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.email").value(email));
        login(PASSWORD).andExpect(status().isOk());
        login(replacementEmail, PASSWORD).andExpect(status().isUnauthorized());

        confirm(token).andExpect(status().isOk());
        confirm(token).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(signedIn.getCookie("ehub_refresh")))
                .andExpect(status().isUnauthorized());
        login(PASSWORD).andExpect(status().isUnauthorized());
        login(replacementEmail, PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.user.email").value(replacementEmail));
    }

    @Test
    void failedEmailChangeDeliveryLeavesCurrentProfileAndSessionIntact() throws Exception {
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        String access = accessToken().substring("Bearer ".length());
        doThrow(new MailSendException("test")).when(mail).send(any(MimeMessage.class));

        requestEmailChange(PASSWORD, access).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.email").value(email))
                .andExpect(jsonPath("$.result.displayName").value("Test Learner"));
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from users where email = ? and pending_email is not null", Integer.class, email));
    }

    private ResultActions requestEmailChange(String password, String access) throws Exception {
        return mvc.perform(patch("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + access)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("displayName", "Updated Learner",
                        "email", replacementEmail, "currentPassword", password))));
    }

    @Test
    void registerLoginMeAndLogout() throws Exception {
        register(email)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result.role").value("LEARNER"))
                .andExpect(jsonPath("$.result.status").value("ACTIVE"))
                .andExpect(jsonPath("$.result.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.result.tokenVersion").doesNotExist());
        assertNotEquals(PASSWORD, jdbc.queryForObject("select password_hash from users where email = ?", String.class, email));
        login(PASSWORD).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1291));
        String verificationToken = mailedToken();
        confirm(verificationToken).andExpect(status().isOk());
        confirm(verificationToken).andExpect(status().isBadRequest());

        String first = accessToken();
        String second = accessToken();
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.email").value(email));
        mvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.loggedOut").value(true));
        assertEquals(1, jdbc.queryForObject("select token_version from users where email = ?", Integer.class, email));
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, second))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, accessToken()))
                .andExpect(status().isOk());
    }

    @Test
    void adminUsersListsAccountsWithoutKeywordAndSupportsFilters() throws Exception {
        String path = "/api/v1/admin/users";
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, accessToken()))
                .andExpect(status().isForbidden());

        jdbc.update("update users set role = 'ADMIN' where email = ?", email);
        String adminToken = accessToken();
        mvc.perform(get(path).param("size", "1").header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items.length()").value(1))
                .andExpect(jsonPath("$.result.items[0].passwordHash").doesNotExist());
        mvc.perform(get(path).param("q", " ").param("role", "ADMIN").param("status", "ACTIVE")
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].role").value("ADMIN"));
        mvc.perform(get(path).param("q", email.toUpperCase(Locale.ROOT))
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items.length()").value(1))
                .andExpect(jsonPath("$.result.items[0].email").value(email));
    }

    @Test
    void rejectsRoleFromRegistrationAndDuplicateEmail() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", PASSWORD,
                                "displayName", "Test Learner", "role", "ADMIN"))))
                .andExpect(status().isBadRequest());
        register(email.toUpperCase(Locale.ROOT)).andExpect(status().isCreated());
        register(email).andExpect(status().isTooManyRequests());
    }

    @Test
    void distinguishesMissingAuthenticationFromInsufficientRoleAndUsesCurrentDbRole() throws Exception {
        mvc.perform(get(ADMIN_CATEGORIES)).andExpect(status().isUnauthorized());
        mvc.perform(get(ADMIN_CATEGORIES).header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        String token = accessToken();
        mvc.perform(get(ADMIN_CATEGORIES).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());

        jdbc.update("update users set role = 'ADMIN' where email = ?", email);
        mvc.perform(get(ADMIN_CATEGORIES).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
        jdbc.update("update users set status = 'BLOCKED' where email = ?", email);
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized());
        login(PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidCredentialsUseTheSameError() throws Exception {
        login("wrong").andExpect(status().isUnauthorized());
        register(email).andExpect(status().isCreated());
        login("wrong").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(1203));
    }

    @Test
    void expiredTokenIsRejectedEvenIfAccountAndVersionAreValid() throws Exception {
        register(email).andExpect(status().isCreated());
        UUID id = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtService.ISSUER)
                .subject(id.toString())
                .issuedAt(now.minusSeconds(900))
                .expiresAt(now.minusSeconds(1))
                .claim(JwtService.VERSION_CLAIM, 0)
                .build();
        String expired = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sendsWelcomeOnceAfterVerification() throws Exception {
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        register(email).andExpect(status().isConflict());
        verify(mail).send(argThat((SimpleMailMessage message) ->
                "no-reply@example.invalid".equals(message.getFrom())
                        && message.getTo() != null
                        && message.getTo().length == 1
                        && email.equals(message.getTo()[0])
                        && message.getText() != null
                        && message.getText().contains("Test Learner")));
    }

    @Test
    void rejectsExpiredVerification() throws Exception {
        register(email).andExpect(status().isCreated());
        jdbc.update("update users set email_verification_expires_at = now() - interval '1 minute' where email = ?", email);
        confirm(mailedToken()).andExpect(status().isBadRequest());
        login(PASSWORD).andExpect(status().isForbidden());
    }

    @Test
    void registrationRollsBackWhenSmtpFails() throws Exception {
        doThrow(new MailSendException("SMTP unavailable")).when(mail).send(any(MimeMessage.class));
        register(email).andExpect(status().isServiceUnavailable());
        verify(mail).send(any(MimeMessage.class));
        assertEquals(0, jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, email));
        login(PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void supportSendsToConfiguredInboxAndKeepsAdminRecord() throws Exception {
        mvc.perform(post("/api/v1/support-requests").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", "Test Learner", "email", email,
                                "topic", "LEARNING", "message", "I need help playing a video."))))
                .andExpect(status().isCreated());
        verify(mail).send(argThat((SimpleMailMessage message) ->
                "support@example.invalid".equals(message.getTo()[0]) && email.equals(message.getReplyTo())
                        && message.getText().contains("I need help playing a video.")));
        assertEquals(1, jdbc.queryForObject("select count(*) from support_requests where email = ?", Integer.class, email));
    }

    @Test
    void resetIsSingleUseAndRevokesExistingSession() throws Exception {
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        var oldLogin = login(PASSWORD).andExpect(status().isOk()).andReturn().getResponse();
        String oldToken = json.readTree(oldLogin.getContentAsString()).path("result").path("accessToken").asText();
        var refresh = oldLogin.getCookie("ehub_refresh");

        String unknownResponse = forgot("missing-" + email).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String knownResponse = forgot(email).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertEquals(unknownResponse, knownResponse);

        var capture = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, timeout(5000).times(2)).send(capture.capture());
        String resetToken = capture.getAllValues().get(1).getText().lines()
                .filter(line -> line.contains("/reset-password#"))
                .findFirst().orElseThrow().split("#", 2)[1];
        String storedHash = jdbc.queryForObject("select token_hash from password_reset_tokens where user_id = "
                + "(select id from users where email = ?)", String.class, email);
        assertNotEquals(resetToken, storedHash);
        String replacement = "Example-replacement-password";
        reset(resetToken, replacement).andExpect(status().isOk());
        reset(resetToken, PASSWORD).andExpect(status().isBadRequest());
        login(PASSWORD).andExpect(status().isUnauthorized());
        login(replacement).andExpect(status().isOk());
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + oldToken))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(refresh)).andExpect(status().isUnauthorized());
    }

    @Test
    void unverifiedAccountCannotKeepAnExistingSession() throws Exception {
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        var login = login(PASSWORD).andExpect(status().isOk()).andReturn().getResponse();
        String access = json.readTree(login.getContentAsString()).path("result").path("accessToken").asText();
        jdbc.update("update users set email_verified = false where email = ?", email);

        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(login.getCookie("ehub_refresh")))
                .andExpect(status().isUnauthorized());
        login(PASSWORD).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1291));
    }

    @Test
    void onlyAdminCanPersistAllowlistedEmailSettings() throws Exception {
        String path = "/api/v1/admin/settings";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        register(email).andExpect(status().isCreated());
        confirm(mailedToken()).andExpect(status().isOk());
        String token = accessToken();
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isForbidden());
        jdbc.update("update users set role = 'ADMIN' where email = ?", email);
        mvc.perform(put(path).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"welcomeEmail\":false,\"passwordResetMinutes\":10}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put(path).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"welcomeEmail\":false,\"passwordResetMinutes\":45,\"other\":true}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put(path).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"welcomeEmail\":false,\"passwordResetMinutes\":45}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.welcomeEmail").value(false));
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.passwordResetMinutes").value(45));
        mvc.perform(put(path + "/welcomeEmail").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"false\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.key").value("welcomeEmail"))
                .andExpect(jsonPath("$.result.value").value("false"))
                .andExpect(jsonPath("$.result.valueType").value("BOOLEAN"));
        mvc.perform(put(path + "/passwordResetMinutes").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"45\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.value").value("45"))
                .andExpect(jsonPath("$.result.valueType").value("INTEGER"));
        mvc.perform(put(path + "/unknownSetting").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"true\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put(path + "/passwordResetMinutes").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"10\"}"))
                .andExpect(status().isBadRequest());
    }

    private ResultActions forgot(String address) throws Exception {
        return mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", address))));
    }

    private ResultActions reset(String token, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token, "newPassword", password))));
    }

    private String mailedToken() throws Exception {
        return mailedToken(email);
    }

    private String mailedToken(String expectedRecipient) throws Exception {
        var capture = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail).send(capture.capture());
        MimeMessage mail = capture.getValue();
        assertEquals(expectedRecipient, mail.getAllRecipients()[0].toString());
        mail.saveChanges();
        String html = htmlBody(mail);
        var fragment = java.util.regex.Pattern.compile("/login#verify=([A-Za-z0-9_-]{43})").matcher(html);
        if (!html.contains("Xác nhận email</a>") || !fragment.find()) {
            throw new AssertionError("Expected an email confirmation button linking to login");
        }
        return fragment.group(1);
    }

    private String htmlBody(Part part) throws Exception {
        if (part.isMimeType("text/html")) return part.getContent().toString();
        if (!(part.getContent() instanceof Multipart parts)) return "";
        for (int i = 0; i < parts.getCount(); i++) {
            String html = htmlBody(parts.getBodyPart(i));
            if (!html.isEmpty()) return html;
        }
        return "";
    }

    private ResultActions confirm(String token) throws Exception {
        return mvc.perform(post("/api/v1/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token))));
    }

    private ResultActions register(String address) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", address, "password", PASSWORD,
                        "displayName", "Test Learner"))));
    }

    private ResultActions login(String password) throws Exception {
        return login(email, password);
    }

    private ResultActions login(String address, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", address, "password", password))));
    }

    private String accessToken() throws Exception {
        String body = login(PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).path("result").path("accessToken").asText();
    }
}
