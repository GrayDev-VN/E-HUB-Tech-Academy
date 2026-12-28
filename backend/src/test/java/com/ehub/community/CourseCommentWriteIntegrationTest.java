package com.ehub.community;

import com.ehub.dto.user.LearnerContext;
import com.ehub.exception.ErrorCode;
import com.ehub.service.user.CurrentLearnerProvider;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.when;
import com.ehub.entity.community.CourseComment;
import com.ehub.repository.community.CourseCommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Real Spring controller/service/repository and PostgreSQL, mock servlet requests.
// The shared learner provider is mocked for each test.
// This does not test JWT validation or authenticated Postman requests.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@Transactional
class CourseCommentWriteIntegrationTest {
    @MockitoBean
    private CurrentLearnerProvider currentLearnerProvider;

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CourseCommentRepository repository;

    private MockMvc mvc;
    private UUID course;
    private UUID otherCourse;
    private UUID owner;
    private UUID otherLearner;
    private UUID unenrolled;
    private UUID blocked;
    private UUID admin;
    private UUID revoked;

    @BeforeEach
    void seedIsolatedFixtures() {
        String database = jdbc.queryForObject("select current_database()", String.class);
        assertTrue(database != null && database.startsWith("ehub_refactor_test"),
                "Course comment integration tests require an isolated ehub_refactor_test database");
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        UUID category = UUID.randomUUID();
        course = UUID.randomUUID();
        otherCourse = UUID.randomUUID();
        jdbc.update("INSERT INTO categories (id, name, slug) VALUES (?, ?, ?)",
                category, "EH010 transactional test", "eh010-test-" + category);
        addCourse(course, category);
        addCourse(otherCourse, category);

        owner = addUser("LEARNER", "ACTIVE");
        otherLearner = addUser("LEARNER", "ACTIVE");
        unenrolled = addUser("LEARNER", "ACTIVE");
        blocked = addUser("LEARNER", "BLOCKED");
        admin = addUser("ADMIN", "ACTIVE");
        revoked = addUser("LEARNER", "ACTIVE");
        enroll(owner, "ACTIVE");
        enroll(otherLearner, "ACTIVE");
        enroll(blocked, "ACTIVE");
        enroll(revoked, "REVOKED");
    }

    @Test
    void purchasedEnrollmentAllowsCommentsUntilRevoked() throws Exception {
        jdbc.update("update courses set type = 'PAID', price = 100000 where id = ?", otherCourse);
        UUID order = jdbc.queryForObject("""
                insert into orders (user_id, status, total, currency)
                values (?, 'PAID', 100000, 'VND') returning id
                """, UUID.class, owner);
        UUID item = jdbc.queryForObject("""
                insert into order_items (order_id, course_id, course_title_snapshot, unit_price_snapshot)
                values (?, ?, 'Fixture paid course', 100000) returning id
                """, UUID.class, order, otherCourse);
        jdbc.update("""
                insert into enrollments (user_id, course_id, order_item_id, source, status)
                values (?, ?, ?, 'PURCHASE', 'ACTIVE')
                """, owner, otherCourse, item);
        String paidPath = "/api/v1/courses/" + otherCourse + "/comments";
        mvc.perform(as(post(paidPath), owner).contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("Purchased course comment")))
                .andExpect(status().isCreated());
        jdbc.update("update enrollments set status = 'REVOKED', revoked_at = CURRENT_TIMESTAMP where order_item_id = ?", item);
        mvc.perform(as(post(paidPath), owner).contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("Revoked course comment")))
                .andExpect(status().isForbidden());
    }

    @Test
    void enrolledLearnerCreatesRootAndJpaPersistsIt() throws Exception {
        mvc.perform(as(post(url()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("  Created root  ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.id").isNotEmpty())
                .andExpect(jsonPath("$.result.courseId").value(course.toString()))
                .andExpect(jsonPath("$.result.author.id").value(owner.toString()))
                .andExpect(jsonPath("$.result.content").value("Created root"))
                .andExpect(jsonPath("$.result.parentId").doesNotExist())
                .andExpect(jsonPath("$.result.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.result.updatedAt").isNotEmpty());

        assertEquals("Created root", jdbc.queryForObject(
                "SELECT content FROM course_comments WHERE course_id = ?",
                String.class, course));
    }

    @Test
    void enrolledLearnerRepliesToAnotherAuthorsRoot() throws Exception {
        var root = comment(course, otherLearner, null, false);
        mvc.perform(as(post(url()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replyBody(root.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result.parentId").value(root.getId().toString()))
                .andExpect(jsonPath("$.result.author.id").value(owner.toString()));
        assertEquals(1L, jdbc.queryForObject(
                "SELECT count(*) FROM course_comments WHERE parent_id = ? AND author_id = ?",
                Long.class, root.getId(), owner));
    }

    @Test
    void authorUpdatesOwnContentWithoutChangingCourseOrAuthor() throws Exception {
        var root = comment(course, owner, null, false);
        mvc.perform(as(patch(url() + "/" + root.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("  Edited content  ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.content").value("Edited content"))
                .andExpect(jsonPath("$.result.courseId").value(course.toString()))
                .andExpect(jsonPath("$.result.author.id").value(owner.toString()));
        assertEquals("Edited content", jdbc.queryForObject(
                "SELECT content FROM course_comments WHERE id = ?", String.class, root.getId()));
    }

    @Test
    void deletingRootSoftDeletesItAndHidesItsReplyBranch() throws Exception {
        var root = comment(course, owner, null, false);
        var reply = comment(course, otherLearner, root.getId(), false);
        mvc.perform(as(delete(url() + "/" + root.getId()), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.deleted").value(true));
        assertNotNull(jdbc.queryForObject(
                "SELECT deleted_at FROM course_comments WHERE id = ?", Timestamp.class, root.getId()));
        assertNull(jdbc.queryForObject(
                "SELECT deleted_at FROM course_comments WHERE id = ?", Timestamp.class, reply.getId()));
        mvc.perform(get(url()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.totalElements").value(0));
        mvc.perform(get(url() + "/" + root.getId() + "/replies"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingReplyKeepsItsRootAndSiblingVisible() throws Exception {
        var root = comment(course, owner, null, false);
        var mine = comment(course, owner, root.getId(), false);
        var sibling = comment(course, otherLearner, root.getId(), false);
        mvc.perform(as(delete(url() + "/" + mine.getId()), owner))
                .andExpect(status().isOk());
        mvc.perform(get(url()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.totalElements").value(1));
        mvc.perform(get(url() + "/" + root.getId() + "/replies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.totalElements").value(1))
                .andExpect(jsonPath("$.result.items[0].id").value(sibling.getId().toString()));
    }

    @Test
    void otherEnrolledLearnerCannotEditOrDeleteAuthorsComment() throws Exception {
        var root = comment(course, owner, null, false);
        mvc.perform(as(patch(url() + "/" + root.getId()), otherLearner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("Unauthorized edit")))
                .andExpect(status().isForbidden());
        mvc.perform(as(delete(url() + "/" + root.getId()), otherLearner))
                .andExpect(status().isForbidden());
        assertUnchanged(root);
    }

    @Test
    void learnerWithoutEnrollmentCannotWriteEvenToOwnComment() throws Exception {
        assertWritesForbidden(unenrolled);
    }

    @Test
    void revokedEnrollmentCannotWriteEvenToOwnComment() throws Exception {
        assertWritesForbidden(revoked);
    }

    @Test
    void blockedLearnerCannotWriteDespiteActiveEnrollment() throws Exception {
        assertWritesForbidden(blocked);
    }

    @Test
    void activeAdminParticipatesWithoutEnrollment() throws Exception {
        mvc.perform(as(post(url()), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("Admin question")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result.author.role").value("ADMIN"));
        var root = comment(course, owner, null, false);
        mvc.perform(as(post(url()), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(replyBody(root.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result.author.id").value(admin.toString()));
        var mine = comment(course, admin, null, false);
        mvc.perform(as(patch(url() + "/" + mine.getId()), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("Edited")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.editedByAdmin").value(false));
        mvc.perform(as(delete(url() + "/" + mine.getId()), admin)).andExpect(status().isOk());
    }

    @Test
    void adminCanEditButCannotDeleteLearnerCommentsAndReplies() throws Exception {
        var root = comment(course, owner, null, false);
        var reply = comment(course, owner, root.getId(), false);
        for (var item : java.util.List.of(root, reply)) {
            String path = url() + "/" + item.getId();
            mvc.perform(as(patch(path), admin).contentType(MediaType.APPLICATION_JSON)
                            .content(contentBody("Moderated")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.result.author.id").value(owner.toString()))
                    .andExpect(jsonPath("$.result.author.role").value("LEARNER"))
                    .andExpect(jsonPath("$.result.editedByAdmin").value(true));
            mvc.perform(as(delete(path), admin)).andExpect(status().isForbidden());
            assertEquals(admin, jdbc.queryForObject(
                    "SELECT moderator_id FROM course_comments WHERE id = ?", UUID.class, item.getId()));
        }
        mvc.perform(get(url())).andExpect(jsonPath("$.result.items[0].editedByAdmin").value(true));
        mvc.perform(get(url() + "/" + root.getId() + "/replies"))
                .andExpect(jsonPath("$.result.items[0].author.id").value(owner.toString()))
                .andExpect(jsonPath("$.result.items[0].content").value("Moderated"));
    }

    @Test
    void adminCannotEditAnotherAdminsCommentAndBlockedAdminCannotWrite() throws Exception {
        var other = comment(course, addUser("ADMIN", "ACTIVE"), null, false);
        mvc.perform(as(patch(url() + "/" + other.getId()), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(contentBody("Not allowed")))
                .andExpect(status().isForbidden());
        assertWritesForbidden(addUser("ADMIN", "BLOCKED"));
    }

    @Test
    void parentFromAnotherCourseIsRejectedWithBadRequest() throws Exception {
        var root = comment(otherCourse, owner, null, false);
        mvc.perform(as(post(url()), owner)
                        .contentType(MediaType.APPLICATION_JSON).content(replyBody(root.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replyingToAReplyIsRejectedWithBadRequest() throws Exception {
        var root = comment(course, owner, null, false);
        var reply = comment(course, otherLearner, root.getId(), false);
        mvc.perform(as(post(url()), owner)
                        .contentType(MediaType.APPLICATION_JSON).content(replyBody(reply.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletedRootCannotReceiveNewReplies() throws Exception {
        var root = comment(course, owner, null, true);
        mvc.perform(as(post(url()), owner)
                        .contentType(MediaType.APPLICATION_JSON).content(replyBody(root.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replyUnderDeletedRootCannotBeEditedOrDeleted() throws Exception {
        var root = comment(course, owner, null, true);
        var reply = comment(course, owner, root.getId(), false);
        mvc.perform(as(patch(url() + "/" + reply.getId()), owner)
                        .contentType(MediaType.APPLICATION_JSON).content(contentBody("Hidden edit")))
                .andExpect(status().isNotFound());
        mvc.perform(as(delete(url() + "/" + reply.getId()), owner))
                .andExpect(status().isNotFound());
        assertUnchanged(reply);
    }

    @Test
    void controllerValidatesContentOnCreateAndUpdate() throws Exception {
        var root = comment(course, owner, null, false);
        String[] values = {null, "", "   ", "x".repeat(2001)};
        for (String value : values) {
            mvc.perform(as(post(url()), owner)
                            .contentType(MediaType.APPLICATION_JSON).content(contentBody(value)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));
            mvc.perform(as(patch(url() + "/" + root.getId()), owner)
                            .contentType(MediaType.APPLICATION_JSON).content(contentBody(value)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));
        }
        assertUnchanged(root);
    }

    @Test
    void missingOrUnknownLearnerIsNotAuthenticated() throws Exception {
        mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON).content(contentBody("Content")))
                .andExpect(status().isUnauthorized());
        mvc.perform(as(post(url()), UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(contentBody("Content")))
                .andExpect(status().isUnauthorized());
    }

    private void assertWritesForbidden(UUID actor) throws Exception {
        var root = comment(course, actor, null, false);
        mvc.perform(as(post(url()), actor)
                        .contentType(MediaType.APPLICATION_JSON).content(contentBody("New comment")))
                .andExpect(status().isForbidden());
        mvc.perform(as(patch(url() + "/" + root.getId()), actor)
                        .contentType(MediaType.APPLICATION_JSON).content(contentBody("Changed")))
                .andExpect(status().isForbidden());
        mvc.perform(as(delete(url() + "/" + root.getId()), actor))
                .andExpect(status().isForbidden());
        assertUnchanged(root);
    }

    private void assertUnchanged(CourseComment comment) {
        assertEquals("Original content", jdbc.queryForObject(
                "SELECT content FROM course_comments WHERE id = ?", String.class, comment.getId()));
        assertNull(jdbc.queryForObject(
                "SELECT deleted_at FROM course_comments WHERE id = ?", Timestamp.class, comment.getId()));
    }

    private UUID addUser(String role, String accountStatus) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, email, password_hash, display_name, role, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """, id, id + "@eh010-test.invalid", "TRANSACTIONAL_FIXTURE_NOT_A_LOGIN",
                "EH010 transactional author", role, accountStatus);
        return id;
    }

    private void addCourse(UUID id, UUID category) {
        jdbc.update("""
                INSERT INTO courses (id, category_id, title, slug, type, price)
                VALUES (?, ?, ?, ?, 'FREE', 0)
                """, id, category, "EH010 transactional course", "eh010-test-" + id);
    }

    private void enroll(UUID user, String enrollmentStatus) {
        Timestamp revokedAt = "REVOKED".equals(enrollmentStatus)
                ? Timestamp.from(Instant.now()) : null;
        jdbc.update("""
                INSERT INTO enrollments (id, user_id, course_id, source, status, revoked_at)
                VALUES (?, ?, ?, 'FREE', ?, ?)
                """, UUID.randomUUID(), user, course, enrollmentStatus, revokedAt);
    }

    private CourseComment comment(UUID courseId, UUID author, UUID parent, boolean deleted) {
        return repository.saveAndFlush(CourseComment.builder()
                .courseId(courseId).authorId(author).parentId(parent)
                .content("Original content").deletedAt(deleted ? Instant.now() : null).build());
    }

    private String url() {
        return "/api/v1/courses/" + course + "/comments";
    }

    private MockHttpServletRequestBuilder as(
            MockHttpServletRequestBuilder request, UUID actor) {
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(
                LearnerContext.builder().userId(actor).role(actor.equals(admin) ? "ADMIN" : "LEARNER")
                        .status("ACTIVE").build());
        return request;
    }

    private static String contentBody(String value) {
        // Test inputs are deliberately only ASCII letters/spaces or null.
        return "{\"content\":" + (value == null ? "null" : "\"" + value + "\"") + "}";
    }

    private static String replyBody(UUID parentId) {
        return "{\"content\":\"Reply content\",\"parentId\":\"" + parentId + "\"}";
    }
}
