package com.ehub.controller.course;

import com.ehub.config.MinioProperties;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.ListObjectsArgs;
import io.minio.RemoveBucketArgs;
import io.minio.RemoveObjectArgs;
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
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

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
        mvc.perform(get(adminVideos).header(AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.length()").value(3))
                .andExpect(jsonPath("$.result[0].id").value(created.path("video").path("id").asText()))
                .andExpect(jsonPath("$.result[1].originalName").value("practice.webm"))
                .andExpect(jsonPath("$.result[2].originalName").value("recap.webm"));

        String coursePath = "/api/v1/courses/" + courseId;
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
        mvc.perform(post(coursePath + "/enroll").header(AUTHORIZATION, learnerToken))
                .andExpect(status().is2xxSuccessful());
        String commentId = result(mvc.perform(post(comments).header(AUTHORIZATION, learnerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(comment))
                .andExpect(status().isCreated())).path("id").asText();
        mvc.perform(get(comments)).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items[0].id").value(commentId));

        String playback = result(mvc.perform(get(coursePath + "/learning").header(AUTHORIZATION, learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.videos.length()").value(3))
                .andExpect(jsonPath("$.result.videos[2].position").value(2)))
                .path("videos").path(2).path("playbackUrl").asText();
        URI signed = URI.create(playback);
        URI unsigned = URI.create(playback.substring(0, playback.indexOf('?')));
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        String signedCover = mvc.perform(get(coursePath + "/cover")).andExpect(status().isFound())
                .andReturn().getResponse().getHeader("Location");
        var coverResponse = client.send(HttpRequest.newBuilder(URI.create(signedCover)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, coverResponse.statusCode());
        assertArrayEquals(coverBytes.toByteArray(), coverResponse.body());
        HttpRequest privateObject = HttpRequest.newBuilder(unsigned).timeout(Duration.ofSeconds(5)).build();
        assertEquals(403, client.send(privateObject, HttpResponse.BodyHandlers.discarding()).statusCode());

        HttpRequest partial = HttpRequest.newBuilder(signed).header("Range", "bytes=0-15")
                .timeout(Duration.ofSeconds(5)).build();
        HttpResponse<byte[]> response = client.send(partial, HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(206, response.statusCode());
        assertArrayEquals(Arrays.copyOf(clip, 16), response.body());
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
