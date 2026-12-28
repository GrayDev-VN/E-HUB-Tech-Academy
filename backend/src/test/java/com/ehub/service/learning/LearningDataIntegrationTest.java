package com.ehub.service.learning;

import com.ehub.dto.learning.CourseReviewRequest;
import com.ehub.dto.learning.NoteRequest;
import com.ehub.dto.user.LearnerContext;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.learning.NoteRepository;
import com.ehub.security.jwt.JwtService;
import com.ehub.service.user.CurrentLearnerProvider;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Transactional
class LearningDataIntegrationTest {
    @MockitoBean
    private CurrentLearnerProvider currentLearnerProvider;

    @Autowired private JdbcTemplate jdbc;
    @Autowired private PrivateLearningDataService learningData;
    @Autowired private NoteRepository notes;
    @Autowired private WebApplicationContext context;
    @Autowired private JwtEncoder jwtEncoder;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter securityFilterChain;

    private UUID userId;
    private UUID courseId;
    private UUID courseVideoId;

    @BeforeEach
    void seedCourseVideoAndEnrollment() {
        UUID categoryId = UUID.randomUUID();
        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();
        courseVideoId = UUID.randomUUID();
        jdbc.update("INSERT INTO categories (id, name, slug) VALUES (?, ?, ?)",
                categoryId, "Learning integration", "learning-integration-" + courseId);
        jdbc.update("INSERT INTO courses (id, category_id, title, slug, type, price) VALUES (?, ?, ?, ?, 'FREE', 0)",
                courseId, categoryId, "Learning integration", "learning-integration-course-" + courseId);
        jdbc.update("INSERT INTO course_videos (id, course_id, title, object_key, original_name, content_type, size_bytes, position) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                courseVideoId, courseId, "Video 1", "courses/test/video.mp4", "video.mp4", "video/mp4", 1L, 0);
        jdbc.update("INSERT INTO users (id, email, password_hash, display_name, role, status, email_verified) "
                        + "VALUES (?, ?, ?, ?, 'LEARNER', 'ACTIVE', TRUE)",
                userId, "learning-test-" + courseId + "@example.invalid", "not-a-login-hash", "Learning test");
        jdbc.update("INSERT INTO enrollments (user_id, course_id, source, status) VALUES (?, ?, 'FREE', 'ACTIVE')",
                userId, courseId);
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(LearnerContext.builder()
                .userId(userId).role("LEARNER").status("ACTIVE").build());
    }

    @Test
    void courseNotesPersistAndAreListedFromPostgreSqlForThePrincipal() {
        var created = learningData.createCourseNote(courseId, courseVideoId,
                new NoteRequest(42, "Ghi chú integration"));

        var page = learningData.listCourseNotes(courseId, null, 0, 20);

        assertEquals(courseVideoId, created.courseVideoId());
        assertEquals(1, page.totalElements());
        assertEquals(created.id(), page.items().get(0).id());
        assertEquals(42, page.items().get(0).timestampSeconds());
        assertEquals("Ghi chú integration", notes.findByIdAndUserId(created.id(), userId).orElseThrow().getContent());
    }

    @Test
    void httpRoutesRequireLoginForNotesAndForumButAllowPublicCourseReviews() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
        String token = learnerToken();

        mvc.perform(get("/api/v1/courses/{courseId}/notes", courseId))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/forum/topics"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/courses/{courseId}/reviews", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items").isArray());

        mvc.perform(post("/api/v1/courses/{courseId}/notes?courseVideoId={videoId}", courseId, courseVideoId)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timestampSeconds\":75,\"content\":\"Ghi chú qua HTTP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.courseVideoId").value(courseVideoId.toString()))
                .andExpect(jsonPath("$.result.timestampSeconds").value(75));

        mvc.perform(get("/api/v1/courses/{courseId}/notes", courseId)
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].content").value("Ghi chú qua HTTP"));

        mvc.perform(post("/api/v1/courses/{courseId}/notes", courseId)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timestampSeconds\":15,\"content\":\"Video mặc định\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.courseVideoId").value(courseVideoId.toString()));

        mvc.perform(put("/api/v1/courses/{courseId}/reviews/me", courseId)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"content\":\"Review qua HTTP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.rating").value(5));
        mvc.perform(get("/api/v1/courses/{courseId}/reviews", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].content").value("Review qua HTTP"));
        mvc.perform(put("/api/v1/courses/{courseId}/reviews/me", courseId)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4,\"content\":\"Đánh giá đã sửa\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.rating").value(4));
        assertEquals(1L, jdbc.queryForObject(
                "select count(*) from reviews where user_id=? and course_id=?", Long.class, userId, courseId));
        mvc.perform(delete("/api/v1/courses/{courseId}/reviews/me", courseId)
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.deleted").value(true));
    }

    @Test
    void adminCannotUseLearnerNotesOrWriteAReview() {
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(LearnerContext.builder()
                .userId(userId).role("ADMIN").status("ACTIVE").build());
        assertEquals(ErrorCode.LEARNER_ACCESS_DENIED, assertThrows(BaseException.class,
                () -> learningData.listCourseNotes(courseId, null, 0, 20)).getErrorCode());
        assertEquals(ErrorCode.LEARNER_ACCESS_DENIED, assertThrows(BaseException.class,
                () -> learningData.saveReview(courseId, new CourseReviewRequest(5, "Admin"))).getErrorCode());
    }

    private String learnerToken() {
        var now = java.time.Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(JwtService.ISSUER)
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim(JwtService.VERSION_CLAIM, 0)
                .build();
        return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
