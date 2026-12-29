package com.ehub.controller.support;

import com.ehub.security.jwt.JwtService;
import com.ehub.service.email.AccountEmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mail.MailSendException;
import org.springframework.mail.MailAuthenticationException;
import com.ehub.service.support.SupportEmailService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Transactional
class SupportRequestIntegrationTest {
    @MockitoBean
    private AccountEmailService emails;

    @Autowired private JdbcTemplate jdbc;
    @Autowired private SupportEmailService delivery;
    @Autowired private WebApplicationContext context;
    @Autowired private JwtEncoder jwtEncoder;
    @Autowired @Qualifier("springSecurityFilterChain") private jakarta.servlet.Filter securityFilterChain;

    private UUID adminId;
    private String senderEmail;
    private MockMvc mvc;

    @BeforeEach
    void setUpAdminAndMvc() {
        String database = jdbc.queryForObject("select current_database()", String.class);
        assertTrue(database != null && database.startsWith("ehub_refactor_test"),
                "Integration test must use the isolated ehub_refactor_test database");

        adminId = UUID.randomUUID();
        senderEmail = "support-integration-" + adminId + "@example.invalid";
        jdbc.update("INSERT INTO users (id, email, password_hash, display_name, role, status, email_verified) "
                        + "VALUES (?, ?, ?, ?, 'ADMIN', 'ACTIVE', TRUE)",
                adminId, senderEmail, "not-a-login-hash", "Support test admin");
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void committedRequestSurvivesSmtpFailuresAndRetriesOnlyWhenDue() throws Exception {
        try {
            doThrow(new MailSendException("temporary")).doThrow(new MailSendException("temporary"))
                    .doThrow(new MailSendException("temporary")).doNothing().when(emails).sendSupport(any());
            UUID id = submitCommitted();
            assertDelivery(id, "RETRYING", 1);
            delivery.processDueEmails();
            verify(emails, times(1)).sendSupport(any());
            makeDue(id);
            delivery.processDueEmails();
            assertDelivery(id, "RETRYING", 2);
            makeDue(id);
            delivery.processDueEmails();
            assertDelivery(id, "FAILED", 3);
            delivery.processDueEmails();
            verify(emails, times(3)).sendSupport(any());

            String url = "/api/v1/admin/support-requests/" + id + "/resend?expectedAttempts=3";
            mvc.perform(post(url)).andExpect(status().isUnauthorized());
            mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, adminToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.result.emailStatus").value("ACCEPTED"))
                    .andExpect(jsonPath("$.result.emailAttempts").value(4));
            mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, adminToken()))
                    .andExpect(status().isConflict());
            assertDelivery(id, "ACCEPTED", 4);
            verify(emails, times(4)).sendSupport(any());
        } finally {
            cleanUp();
        }
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void invalidCredentialsRequireManualActionAndAnInterruptedSendIsNeverReplayed() throws Exception {
        try {
            doThrow(new MailAuthenticationException("rejected")).when(emails).sendSupport(any());
            UUID id = submitCommitted();
            assertDelivery(id, "FAILED", 1);
            jdbc.update("update support_requests set email_status='SENDING', "
                    + "email_last_attempt_at=now()-interval '6 minutes' where id=?", id);
            delivery.processDueEmails();
            assertDelivery(id, "UNKNOWN", 1);
            verify(emails, times(1)).sendSupport(any());
        } finally {
            cleanUp();
        }
    }

    private UUID submitCommitted() throws Exception {
        mvc.perform(post("/api/v1/support-requests").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Learner","email":"%s","topic":"ACCOUNT","message":"Please help"}
                        """.formatted(senderEmail)))
                .andExpect(status().isCreated());
        return jdbc.queryForObject("select id from support_requests where email=?", UUID.class, senderEmail);
    }

    private void makeDue(UUID id) {
        jdbc.update("update support_requests set email_next_attempt_at=now()-interval '1 second' where id=?", id);
    }

    private void assertDelivery(UUID id, String status, int attempts) {
        var row = jdbc.queryForMap("select * from support_requests where id=?", id);
        assertEquals(status, row.get("email_status"));
        assertEquals(attempts, row.get("email_attempts"));
        assertEquals("RETRYING".equals(status), row.get("email_next_attempt_at") != null);
    }

    private void cleanUp() {
        jdbc.update("delete from support_requests where email=?", senderEmail);
        jdbc.update("delete from users where id=?", adminId);
    }

    @Test
    void submitsRequestThenAdminListsAndMarksItRead() throws Exception {
        mvc.perform(post("/api/v1/support-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Learner","email":"learner@example.com","topic":"ACCOUNT",
                                 "message":"Please help with my account"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result.id").isNotEmpty())
                .andExpect(jsonPath("$.result.email").value("learner@example.com"));

        UUID requestId = jdbc.queryForObject(
                "select id from support_requests where email = ?", UUID.class, "learner@example.com");

        mvc.perform(get("/api/v1/admin/support-requests"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/support-requests")
                        .header(HttpHeaders.AUTHORIZATION, adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].id").value(requestId.toString()))
                .andExpect(jsonPath("$.result.items[0].readAt").isEmpty());

        mvc.perform(patch("/api/v1/admin/support-requests/{id}/read", requestId)
                        .header(HttpHeaders.AUTHORIZATION, adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.readAt").isNotEmpty());

        assertTrue(jdbc.queryForObject(
                "select read_at is not null from support_requests where id = ?", Boolean.class, requestId));
    }

    private String adminToken() {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(JwtService.ISSUER)
                .subject(adminId.toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim(JwtService.VERSION_CLAIM, 0)
                .build();
        return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
