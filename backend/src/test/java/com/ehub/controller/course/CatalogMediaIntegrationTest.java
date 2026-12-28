package com.ehub.controller.course;

import com.ehub.config.MinioProperties;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.ListObjectsArgs;
import io.minio.RemoveBucketArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.StatObjectArgs;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=validate", "app.mail.from="})
@EnabledIfEnvironmentVariable(named = "EHUB_MEDIA_TEST_VIDEO", matches = ".+")
class CatalogMediaIntegrationTest {
    private static final String PASSWORD = "Catalog-media-test-pass";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter filter;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private MinioClient minio;
    @Autowired
    private MinioProperties storage;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.ehub.service.email.AccountEmailService emails;
    private String createdBucket;

    @AfterEach
    void removeTestBucket() throws Exception {
        if (createdBucket == null) return;
        for (var object : minio.listObjects(ListObjectsArgs.builder().bucket(createdBucket).recursive(true).build())) {
            minio.removeObject(RemoveObjectArgs.builder().bucket(createdBucket).object(object.get().objectName()).build());
        }
        minio.removeBucket(RemoveBucketArgs.builder().bucket(createdBucket).build());
    }

    @Test
    void adminUploadsAndEnrolledLearnerStreamsPrivateVideo() throws Exception {
        String database = jdbc.queryForObject("select current_database()", String.class);
        assertTrue(database != null && database.startsWith("ehub_refactor_test"));
        assertTrue(storage.bucket().startsWith("ehub-media-test-"));
        assertTrue(((FilterChainProxy) filter).getFilters("/api/v1/me").stream()
                .anyMatch(BearerTokenAuthenticationFilter.class::isInstance));

        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filter).build();
        minio.makeBucket(MakeBucketArgs.builder().bucket(storage.bucket()).build());
        createdBucket = storage.bucket();
        String suffix = UUID.randomUUID().toString();
        String adminEmail = "media-admin-" + suffix + "@example.invalid";
        String learnerEmail = "media-learner-" + suffix + "@example.invalid";
        register(mvc, adminEmail);
        register(mvc, learnerEmail);
        jdbc.update("update users set role = 'ADMIN' where email = ?", adminEmail);
        String adminToken = login(mvc, adminEmail);
        String learnerToken = login(mvc, learnerEmail);

        String categoryId = result(mvc.perform(post("/api/v1/admin/categories")
                        .header(AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("name", "Spring Boot", "slug", "spring-" + suffix))))
                .andExpect(status().isCreated())).path("id").asText();

        byte[] clip = Files.readAllBytes(Path.of(System.getenv("EHUB_MEDIA_TEST_VIDEO")));
        assertTrue(clip.length > 16);
        var metadata = new MockMultipartFile("metadata", "", "application/json",
                json.writeValueAsBytes(Map.of("categoryId", categoryId, "title", "E-HUB local media sample",
                        "slug", "media-demo-" + suffix, "description", "Khóa kiểm tra nội bộ",
                        "syllabusText", "Video giới thiệu", "videoTitle", "Giới thiệu")));
        var video = new MockMultipartFile("video", "intro.webm", "video/webm", clip);
        var coverBytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2, 2, java.awt.image.BufferedImage.TYPE_INT_RGB),
                "png", coverBytes);
        var cover = new MockMultipartFile("thumbnail", "cover.png", "image/png", coverBytes.toByteArray());
        mvc.perform(multipart("/api/v1/admin/courses").file(metadata).file(video).file(cover)
                        .header(AUTHORIZATION, learnerToken))
                .andExpect(status().isForbidden());
        JsonNode created = result(mvc.perform(multipart("/api/v1/admin/courses").file(metadata).file(video).file(cover)
                        .header(AUTHORIZATION, adminToken))
                .andExpect(status().isCreated()));
        UUID courseId = UUID.fromString(created.path("id").asText());
        assertEquals("FREE", created.path("type").asText());
        assertEquals(0, created.path("price").decimalValue().signum());
        assertEquals((long) clip.length, jdbc.queryForObject(
                "select size_bytes from course_videos where course_id = ?", Long.class, courseId));
        String mediaPrefix = "courses/media-demo-" + suffix + "/" + courseId + "/";
        String coverKey = jdbc.queryForObject(
                "select thumbnail_object_key from courses where id = ?", String.class, courseId);
        assertTrue(coverKey.startsWith(mediaPrefix + "thumbnail/"));

        mvc.perform(patch("/api/v1/admin/courses/{id}", courseId)
                        .header(AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("slug", "media-renamed-" + suffix))))
                .andExpect(status().isOk());

        String adminVideos = "/api/v1/admin/courses/" + courseId + "/videos";
        var second = new MockMultipartFile("file", "practice.webm", "video/webm", clip);
        mvc.perform(multipart(adminVideos).file(second).header(AUTHORIZATION, learnerToken))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(adminVideos).file(second).header(AUTHORIZATION, adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result.originalName").value("practice.webm"));
        var third = new MockMultipartFile("file", "recap.webm", "video/webm", clip);
        mvc.perform(multipart(adminVideos).file(third).header(AUTHORIZATION, adminToken))
                .andExpect(status().isCreated());
        List<String> keys = jdbc.queryForList(
                "select object_key from course_videos where course_id = ?", String.class, courseId);
        assertEquals(3, keys.size());
        assertTrue(keys.stream().allMatch(key -> key.startsWith(mediaPrefix + "video/")));
        mvc.perform(get(adminVideos).header(AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.length()").value(3))
                .andExpect(jsonPath("$.result[0].id").value(created.path("video").path("id").asText()))
                .andExpect(jsonPath("$.result[1].originalName").value("practice.webm"))
                .andExpect(jsonPath("$.result[2].originalName").value("recap.webm"));

        String coursePath = "/api/v1/courses/" + courseId;
        String adminAttachments = "/api/v1/admin/courses/" + courseId + "/attachments";
        byte[] pdfBytes = "%PDF-1.7\n%%EOF\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        var pdf = new MockMultipartFile("file", "practice.pdf", "application/pdf", pdfBytes);
        mvc.perform(multipart(adminAttachments).file(pdf).header(AUTHORIZATION, learnerToken))
                .andExpect(status().isForbidden());
        UUID attachmentId = UUID.fromString(result(mvc.perform(multipart(adminAttachments).file(pdf)
                        .header(AUTHORIZATION, adminToken)).andExpect(status().isOk()))
                .path("id").asText());
        String attachmentAccess = coursePath + "/attachments/" + attachmentId + "/access";
        mvc.perform(get(adminAttachments).header(AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].originalName").value("practice.pdf"))
                .andExpect(jsonPath("$.result[0].objectKey").doesNotExist());
        mvc.perform(get(attachmentAccess).header(AUTHORIZATION, learnerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get(coursePath))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.coverUrl").isNotEmpty())
                .andExpect(jsonPath("$.result.video.objectKey").doesNotExist())
                .andExpect(jsonPath("$.result.video.playbackUrl").doesNotExist());
        mvc.perform(get(coursePath + "/learning").header(AUTHORIZATION, learnerToken))
                .andExpect(status().isForbidden());
        String comments = coursePath + "/comments";
        byte[] comment = json.writeValueAsBytes(Map.of("content", "E-HUB integration comment"));
        mvc.perform(post(comments).header(AUTHORIZATION, learnerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(comment))
                .andExpect(status().isForbidden());
        assertConcurrentEnrollment(mvc, learnerToken, coursePath, courseId);
        mvc.perform(get("/api/v1/me/courses").param("size", "1").param("sort", "enrolledAt,desc")
                        .header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.content[0].courseId").value(courseId.toString()))
                .andExpect(jsonPath("$.result.content[0].thumbnailUrl")
                        .value(org.hamcrest.Matchers.startsWith(coursePath + "/cover")));
        mvc.perform(get("/api/v1/me/courses").param("sort", "unknownField")
                        .header(AUTHORIZATION, learnerToken))
                .andExpect(status().isBadRequest());
        String firstVideoKey = jdbc.queryForObject(
                "select object_key from course_videos where course_id=? and position=0", String.class, courseId);
        mvc.perform(get(coursePath + "/video-access").header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.url").value(org.hamcrest.Matchers.containsString(firstVideoKey)));
        String commentId = result(mvc.perform(post(comments).header(AUTHORIZATION, learnerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(comment))
                .andExpect(status().isCreated())).path("id").asText();
        mvc.perform(get(comments)).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].id").value(commentId));

        String playback = result(mvc.perform(get(coursePath + "/learning").header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.videos.length()").value(3))
                .andExpect(jsonPath("$.result.videos[2].position").value(2))
                .andExpect(jsonPath("$.result.attachments[0].id").value(attachmentId.toString()))
                .andExpect(jsonPath("$.result.attachments[0].objectKey").doesNotExist())
                .andExpect(jsonPath("$.result.attachments[0].url").doesNotExist()))
                .path("videos").path(2).path("playbackUrl").asText();
        String selectedId = result(mvc.perform(get(coursePath + "/learning").param("includePlaybackUrls", "false")
                        .header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.videos[0].playbackUrl").doesNotExist())
                .andExpect(jsonPath("$.result.videos[2].playbackUrl").doesNotExist()))
                .path("videos").path(2).path("id").asText();
        var selectedUrl = result(mvc.perform(get(coursePath + "/video-access").param("courseVideoId", selectedId)
                        .header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.expiresAt").isNotEmpty()))
                .path("url").asText();
        String selectedKey = jdbc.queryForObject(
                "select object_key from course_videos where id = ?", String.class, UUID.fromString(selectedId));
        assertTrue(selectedUrl.contains(selectedKey));
        URI unsigned = URI.create(playback.substring(0, playback.indexOf('?')));
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        String signedCover = mvc.perform(get(coursePath + "/cover")).andExpect(status().isFound())
                .andReturn().getResponse().getHeader("Location");
        var coverResponse = client.send(HttpRequest.newBuilder(URI.create(signedCover)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, coverResponse.statusCode());
        assertArrayEquals(coverBytes.toByteArray(), coverResponse.body());
        replaceCoverConcurrently(mvc, adminToken, courseId, mediaPrefix, coverBytes.toByteArray());
        HttpRequest privateObject = HttpRequest.newBuilder(unsigned).timeout(Duration.ofSeconds(5)).build();
        assertEquals(403, client.send(privateObject, HttpResponse.BodyHandlers.discarding()).statusCode());

        HttpRequest partial = HttpRequest.newBuilder(URI.create(selectedUrl)).header("Range", "bytes=0-15")
                .timeout(Duration.ofSeconds(5)).build();
        HttpResponse<byte[]> response = client.send(partial, HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(206, response.statusCode());
        assertArrayEquals(Arrays.copyOf(clip, 16), response.body());

        var replacement = new MockMultipartFile("file", "intro-updated.webm", "video/webm", clip);
        mvc.perform(multipart("/api/v1/admin/courses/" + courseId + "/video").file(replacement)
                        .header(AUTHORIZATION, adminToken))
                .andExpect(status().isOk());
        mvc.perform(get(adminVideos).header(AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.length()").value(3))
                .andExpect(jsonPath("$.result[0].id").value(created.path("video").path("id").asText()))
                .andExpect(jsonPath("$.result[0].originalName").value("intro-updated.webm"));
        String updatedKey = jdbc.queryForObject(
                "select object_key from course_videos where course_id=? and position=0", String.class, courseId);
        assertNotEquals(firstVideoKey, updatedKey);
        minio.statObject(StatObjectArgs.builder().bucket(storage.bucket()).object(updatedKey).build());
        var missing = assertThrows(ErrorResponseException.class, () -> minio.statObject(StatObjectArgs.builder()
                .bucket(storage.bucket()).object(firstVideoKey).build()));
        assertEquals("NoSuchKey", missing.errorResponse().code());

        String attachmentUrl = result(mvc.perform(get(attachmentAccess).header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())).path("url").asText();
        var downloaded = client.send(HttpRequest.newBuilder(URI.create(attachmentUrl))
                .timeout(Duration.ofSeconds(5)).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, downloaded.statusCode());
        assertArrayEquals(pdfBytes, downloaded.body());

        jdbc.update("update enrollments set status='REVOKED', revoked_at=current_timestamp where course_id=?", courseId);
        mvc.perform(get(attachmentAccess).header(AUTHORIZATION, learnerToken)).andExpect(status().isForbidden());
        mvc.perform(get(coursePath + "/video-access").param("courseVideoId", selectedId).header(AUTHORIZATION, learnerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/me/courses").header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.content").isEmpty());
        mvc.perform(delete(adminAttachments + "/" + attachmentId).header(AUTHORIZATION, adminToken))
                .andExpect(status().isOk());
        mvc.perform(get(adminAttachments).header(AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").isEmpty());
        mvc.perform(delete("/api/v1/admin/courses/{id}", courseId).header(AUTHORIZATION, adminToken))
                .andExpect(status().isConflict());
    }

    private void assertConcurrentEnrollment(MockMvc mvc, String token, String coursePath, UUID courseId) throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<JsonNode> enroll = () -> result(mvc.perform(
                    post(coursePath + "/enroll").header(AUTHORIZATION, token)).andExpect(status().isOk()));
            var first = executor.submit(enroll);
            var second = executor.submit(enroll);
            assertEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, jdbc.queryForObject(
                    "select count(*) from enrollments where course_id = ?", Integer.class, courseId));
        } finally {
            executor.shutdownNow();
        }
    }

    private void replaceCoverConcurrently(MockMvc mvc, String token, UUID courseId, String mediaPrefix, byte[] png)
            throws Exception {
        String path = "/api/v1/admin/courses/" + courseId + "/thumbnail";
        var executor = Executors.newFixedThreadPool(2);
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (var statement = connection.prepareStatement("select id from courses where id = ? for update")) {
                statement.setObject(1, courseId);
                statement.executeQuery().close();
            }
            try {
                var first = executor.submit(() -> mvc.perform(multipart(path)
                        .file(new MockMultipartFile("file", "first.png", "image/png", png))
                        .header(AUTHORIZATION, token)).andExpect(status().isOk()));
                var second = executor.submit(() -> mvc.perform(multipart(path)
                        .file(new MockMultipartFile("file", "second.png", "image/png", png))
                        .header(AUTHORIZATION, token)).andExpect(status().isOk()));
                boolean bothWaiting = false;
                long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
                while (System.nanoTime() < deadline) {
                    Integer waiting = jdbc.queryForObject("""
                            select count(*) from pg_stat_activity
                            where datname = current_database() and wait_event_type = 'Lock'
                              and (query ilike 'update courses%' or query ilike '%from courses%for %update%')
                            """, Integer.class);
                    if (waiting != null && waiting >= 2) {
                        bothWaiting = true;
                        break;
                    }
                    Thread.sleep(40);
                }
                assertTrue(bothWaiting, "both HTTP requests should reach the database while the course is locked");
                connection.commit();
                first.get(10, TimeUnit.SECONDS);
                second.get(10, TimeUnit.SECONDS);
            } finally {
                connection.rollback();
            }
        } finally {
            executor.shutdownNow();
        }
        String currentKey = jdbc.queryForObject(
                "select thumbnail_object_key from courses where id = ?", String.class, courseId);
        List<String> storedKeys = new ArrayList<>();
        for (var object : minio.listObjects(ListObjectsArgs.builder().bucket(storage.bucket())
                .prefix(mediaPrefix + "thumbnail/").recursive(true).build())) {
            storedKeys.add(object.get().objectName());
        }
        assertEquals(List.of(currentKey), storedKeys, "MinIO should contain only the cover referenced by PostgreSQL");
    }

    private void register(MockMvc mvc, String email) throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", email, "password", PASSWORD,
                                "displayName", "Tài khoản thử media"))))
                .andExpect(status().isCreated());
        jdbc.update("update users set email_verified = true where email = ?", email);
    }

    private String login(MockMvc mvc, String email) throws Exception {
        return "Bearer " + result(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk())).path("accessToken").asText();
    }

    private JsonNode result(ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsByteArray()).path("result");
    }
}
