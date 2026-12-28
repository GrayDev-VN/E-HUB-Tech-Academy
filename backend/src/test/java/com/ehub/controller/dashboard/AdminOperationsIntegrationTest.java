package com.ehub.controller.dashboard;

import com.ehub.security.jwt.JwtService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Transactional
class AdminOperationsIntegrationTest {
    private static final String DASHBOARD = "/api/v1/admin/dashboard";
    private static final String NOTIFICATIONS = "/api/v1/me/notifications";
    private static final Instant FROM = Instant.parse("2049-06-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2049-06-04T00:00:00Z");

    @Autowired private WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter security;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtEncoder jwt;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        String database = jdbc.queryForObject("select current_database()", String.class);
        assertTrue(database != null && database.startsWith("ehub_refactor_test"),
                "Admin operations integration tests require an isolated ehub_refactor_test database");
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @Test
    void dashboardUsesUtcHalfOpenPeriodAndOnlySuccessfulVndTransactions() throws Exception {
        UUID admin = user("ADMIN", FROM);
        UUID learner = user("LEARNER", TO);
        UUID category = jdbc.queryForObject(
                "insert into categories (name, slug) values ('Fixture', ?) returning id",
                UUID.class, UUID.randomUUID().toString());
        UUID course = jdbc.queryForObject("""
                insert into courses (category_id, title, slug, type, price, created_at)
                values (?, 'Fixture', ?, 'PAID', 100000, ?) returning id
                """, UUID.class, category, UUID.randomUUID().toString(), Timestamp.from(FROM));
        UUID order = jdbc.queryForObject("""
                insert into orders (user_id, status, total, currency, created_at)
                values (?, 'PAID', 100000, 'VND', ?) returning id
                """, UUID.class, learner, Timestamp.from(FROM));
        UUID item = jdbc.queryForObject("""
                insert into order_items (order_id, course_id, course_title_snapshot, unit_price_snapshot)
                values (?, ?, 'Fixture', 100000) returning id
                """, UUID.class, order, course);
        jdbc.update("""
                insert into enrollments (user_id, course_id, order_item_id, source, status, enrolled_at)
                values (?, ?, ?, 'PURCHASE', 'ACTIVE', ?)
                """, learner, course, item, Timestamp.from(FROM.plusSeconds(86400)));
        payment(order, "SUCCESS", "VND", FROM);
        payment(order, "SUCCESS", "VND", TO);
        payment(order, "FAILED", "VND", FROM);
        payment(order, "SUCCESS", "USD", FROM);
        jdbc.update("""
                insert into refunds (order_item_id, requested_by, amount, status, reason, provider_completed_at)
                values (?, ?, 25000, 'SUCCESS', 'Fixture', ?)
                """, item, learner, Timestamp.from(FROM));

        mvc.perform(get(DASHBOARD)).andExpect(status().isUnauthorized());
        mvc.perform(get(DASHBOARD).header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isForbidden());
        mvc.perform(get(DASHBOARD).header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .param("from", FROM.toString()).param("to", TO.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.counts.users").value(1))
                .andExpect(jsonPath("$.result.counts.courses").value(1))
                .andExpect(jsonPath("$.result.counts.enrollments").value(1))
                .andExpect(jsonPath("$.result.counts.activeEnrollments").value(1))
                .andExpect(jsonPath("$.result.counts.orders").value(1))
                .andExpect(jsonPath("$.result.revenue.gross").value(100000))
                .andExpect(jsonPath("$.result.revenue.refund").value(25000))
                .andExpect(jsonPath("$.result.revenue.net").value(75000))
                .andExpect(jsonPath("$.result.activity.length()").value(3))
                .andExpect(jsonPath("$.result.activity[0].date").value("2049-06-01"))
                .andExpect(jsonPath("$.result.activity[0].users").value(1))
                .andExpect(jsonPath("$.result.activity[1].enrollments").value(1))
                .andExpect(jsonPath("$.result.activity[2].enrollments").value(0));
    }

    @Test
    void notificationListAndReadAreBoundToRecipient() throws Exception {
        UUID learner = user("LEARNER", FROM);
        UUID admin = user("ADMIN", FROM);
        UUID notification = notification(learner);
        notification(admin);
        String learnerToken = bearer(learner);
        String readPath = NOTIFICATIONS + "/" + notification + "/read";

        mvc.perform(get(NOTIFICATIONS)).andExpect(status().isUnauthorized());
        mvc.perform(get(NOTIFICATIONS).param("unreadOnly", "true").header(HttpHeaders.AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items.length()").value(1))
                .andExpect(jsonPath("$.result.items[0].id").value(notification.toString()));
        mvc.perform(patch(readPath).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isForbidden());
        String first = mvc.perform(patch(readPath).header(HttpHeaders.AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.readAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String second = mvc.perform(patch(readPath).header(HttpHeaders.AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertEquals(first, second);
        mvc.perform(get(NOTIFICATIONS).param("unreadOnly", "true").header(HttpHeaders.AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items").isEmpty());
    }

    private UUID user(String role, Instant createdAt) {
        return jdbc.queryForObject("""
                insert into users (email, password_hash, display_name, role, status, email_verified, created_at)
                values (?, 'fixture', 'Fixture', ?, 'ACTIVE', true, ?) returning id
                """, UUID.class, UUID.randomUUID() + "@example.invalid", role, Timestamp.from(createdAt));
    }

    private UUID notification(UUID recipient) {
        return jdbc.queryForObject("""
                insert into notifications (user_id, type, title, content)
                values (?, 'SYSTEM', 'Fixture', 'Fixture') returning id
                """, UUID.class, recipient);
    }

    private void payment(UUID order, String status, String currency, Instant paidAt) {
        jdbc.update("""
                insert into payments (order_id, provider, amount, currency, status, paid_at)
                values (?, 'FIXTURE', 100000, ?, ?, ?)
                """, order, currency, status, Timestamp.from(paidAt));
    }

    private String bearer(UUID user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(JwtService.ISSUER).subject(user.toString())
                .claim(JwtService.VERSION_CLAIM, 0).issuedAt(now).expiresAt(now.plusSeconds(60)).build();
        return "Bearer " + jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
