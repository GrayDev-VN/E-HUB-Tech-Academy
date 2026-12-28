package com.ehub.community;

import com.ehub.security.jwt.JwtService;
import jakarta.servlet.Filter;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Transactional
class ForumIntegrationTest {
    private static final String FORUM = "/api/v1/forum";
    private static final String POSTS = FORUM + "/posts";

    @Autowired private WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter security;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtEncoder jwt;
    @Autowired private ObjectMapper json;

    private MockMvc mvc;
    private UUID learner;
    private UUID topic;

    @BeforeEach
    void setUp() {
        String database = jdbc.queryForObject("select current_database()", String.class);
        assertTrue(database != null && database.startsWith("ehub_refactor_test"),
                "Forum integration tests require an isolated ehub_refactor_test database");
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        learner = user("ACTIVE");
        topic = jdbc.queryForObject("insert into forum_topics (name, slug) values (?, ?) returning id",
                UUID.class, "Fixture topic", UUID.randomUUID().toString());
    }

    @Test
    void taxonomyIsPagedAndTagSearchFiltersByName() throws Exception {
        String marker = UUID.randomUUID().toString();
        jdbc.update("insert into tags (name, slug) values (?, ?), (?, ?), (?, ?)",
                "A " + marker, UUID.randomUUID().toString(),
                "B " + marker, UUID.randomUUID().toString(),
                "Other", UUID.randomUUID().toString());

        mvc.perform(get(FORUM + "/topics")).andExpect(status().isUnauthorized());
        mvc.perform(get(FORUM + "/topics").param("size", "1").header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.items.length()").value(1));
        mvc.perform(get(FORUM + "/tags").param("q", marker).param("size", "1").param("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].name").value("B " + marker))
                .andExpect(jsonPath("$.result.totalElements").value(2));
    }

    @Test
    void feedSortsAndFiltersPostsAndKeepsContentFromBlockedAuthors() throws Exception {
        UUID blocked = user("BLOCKED");
        UUID older = fixturePost(blocked, "Trustworthy Java", Instant.parse("2025-01-01T00:00:00Z"));
        UUID newer = fixturePost(learner, "New Java", Instant.parse("2025-01-02T00:00:00Z"));
        UUID tag = jdbc.queryForObject("insert into tags (name, slug) values ('Java', ?) returning id",
                UUID.class, UUID.randomUUID().toString());
        jdbc.update("insert into forum_post_tags (post_id, tag_id) values (?, ?), (?, ?)", older, tag, newer, tag);
        jdbc.update("insert into forum_replies (post_id, author_id, content) values (?, ?, 'Existing reply')",
                older, blocked);

        mvc.perform(get(POSTS).param("topicId", topic.toString()).param("tagId", tag.toString())
                        .param("q", "java").param("sort", "oldest").param("size", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].id").value(older.toString()))
                .andExpect(jsonPath("$.result.totalElements").value(2));
        mvc.perform(get(POSTS).param("topicId", topic.toString()).param("q", "%")
                        .header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.totalElements").value(0));
        mvc.perform(get(POSTS).param("sort", "unsupported").header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(4510));
        mvc.perform(get(POSTS + "/{id}", older).header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.author.id").value(blocked.toString()))
                .andExpect(jsonPath("$.result.author.email").doesNotExist());
        mvc.perform(get(POSTS + "/{id}/replies", older).header(HttpHeaders.AUTHORIZATION, bearer(learner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].author.id").value(blocked.toString()));
        mvc.perform(get(POSTS + "/{id}", older).header(HttpHeaders.AUTHORIZATION, bearer(blocked)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authorCanDeleteReplyBranchAndFeedCountsOnlyVisibleReplies() throws Exception {
        String token = bearer(learner);
        UUID postId = UUID.fromString(resultId(mvc.perform(post(POSTS).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("topicId", topic, "title", "Fixture", "content", "Forum post"))))
                .andExpect(status().isCreated())));
        String replyPath = POSTS + "/" + postId + "/replies";
        String root = resultId(writeReply(replyPath, token, Map.of("content", "Root reply")).andExpect(status().isCreated()));
        String child = resultId(writeReply(replyPath, token, Map.of("content", "Child reply", "parentId", root))
                .andExpect(status().isCreated()));
        writeReply(replyPath, token, Map.of("content", "Too deep", "parentId", child)).andExpect(status().isNotFound());
        mvc.perform(delete(replyPath + "/" + root).header(HttpHeaders.AUTHORIZATION, bearer(user("ACTIVE"))))
                .andExpect(status().isForbidden());
        mvc.perform(delete(replyPath + "/" + root).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
        mvc.perform(get(replyPath + "/" + root + "/children").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound());
        mvc.perform(patch(replyPath + "/" + child).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Edit hidden reply\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get(POSTS).param("topicId", topic.toString()).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.items[0].replyCount").value(0));
        mvc.perform(delete(POSTS + "/" + postId).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
        mvc.perform(get(replyPath).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isNotFound());
    }

    private ResultActions writeReply(String path, String token, Map<String, String> body) throws Exception {
        return mvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private String resultId(ResultActions action) throws Exception {
        return json.readTree(action.andReturn().getResponse().getContentAsByteArray()).path("result").path("id").asText();
    }

    private UUID fixturePost(UUID author, String title, Instant createdAt) {
        return jdbc.queryForObject("""
                insert into forum_posts (topic_id, author_id, title, content, created_at)
                values (?, ?, ?, 'Fixture text', ?) returning id
                """, UUID.class, topic, author, title, Timestamp.from(createdAt));
    }

    private UUID user(String status) {
        return jdbc.queryForObject("""
                insert into users (email, password_hash, display_name, role, status, email_verified)
                values (?, 'fixture', 'Forum fixture', 'LEARNER', ?, true) returning id
                """, UUID.class, UUID.randomUUID() + "@example.invalid", status);
    }

    private String bearer(UUID id) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(JwtService.ISSUER).subject(id.toString())
                .claim(JwtService.VERSION_CLAIM, 0).issuedAt(now).expiresAt(now.plusSeconds(60)).build();
        return "Bearer " + jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
