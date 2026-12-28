package com.ehub.community;

import com.ehub.dto.community.AuthorSummaryResponse;
import com.ehub.dto.community.CommentResponse;
import com.ehub.dto.community.CreateCommentRequest;
import com.ehub.dto.community.UpdateCommentRequest;
import com.ehub.entity.community.CourseComment;
import com.ehub.entity.community.ForumReply;
import com.ehub.mapper.community.CommunityMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Plain unit tests: no Spring context, datasource, HTTP server or fixture writes.
class CommunityContractTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    private final CommunityMapper mapper = new CommunityMapper();

    @BeforeAll
    static void setUpValidation() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidation() {
        if (factory != null) {
            factory.close();
        }
    }

    @Test
    void createCommentUsesLengthAfterTrimming() {
        var atLimit = new CreateCommentRequest("  " + "x".repeat(2000) + "  ", null);
        assertEquals(2000, atLimit.content().length());
        assertTrue(validator.validate(atLimit).isEmpty());
        assertContentRejected(new CreateCommentRequest("x".repeat(2001), null));
    }

    @Test
    void createCommentRejectsMissingAndBlankContent() {
        assertContentRejected(new CreateCommentRequest(null, null));
        assertContentRejected(new CreateCommentRequest("", null));
        assertContentRejected(new CreateCommentRequest(" \t\r\n ", null));
    }

    @Test
    void updateCommentUsesLengthAfterTrimming() {
        var atLimit = new UpdateCommentRequest("  " + "x".repeat(2000) + "  ");
        assertEquals(2000, atLimit.content().length());
        assertTrue(validator.validate(atLimit).isEmpty());
        assertContentRejected(new UpdateCommentRequest("x".repeat(2001)));
    }

    @Test
    void updateCommentRejectsMissingAndBlankContent() {
        assertContentRejected(new UpdateCommentRequest(null));
        assertContentRejected(new UpdateCommentRequest(""));
        assertContentRejected(new UpdateCommentRequest(" \t\r\n "));
    }

    @Test
    void commentMappingDistinguishesRootFromReplyAndKeepsAuthor() {
        UUID parentId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        var author = new CommentResponse.Author(authorId, "Bao", null, "LEARNER");
        var comment = CourseComment.builder()
                .id(UUID.randomUUID())
                .courseId(UUID.randomUUID())
                .authorId(authorId)
                .content("Comment")
                .createdAt(Instant.parse("2026-12-04T00:00:00Z"))
                .updatedAt(Instant.parse("2026-12-04T00:00:00Z"))
                .build();

        assertNull(mapper.toCommentResponse(comment, author).parentId());

        comment.setParentId(parentId);
        var response = mapper.toCommentResponse(comment, author);
        assertEquals(parentId, response.parentId());
        assertEquals(author, response.author());
    }

    @Test
    void forumReplyMappingKeepsParentAddedByV8() {
        UUID parentId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        var author = new AuthorSummaryResponse(authorId, "Bao", null);
        var reply = ForumReply.builder()
                .id(UUID.randomUUID())
                .postId(UUID.randomUUID())
                .authorId(authorId)
                .content("Forum reply")
                .createdAt(Instant.parse("2026-12-04T00:00:00Z"))
                .updatedAt(Instant.parse("2026-12-04T00:00:00Z"))
                .build();

        assertNull(mapper.toReplyResponse(reply, author).parentId());

        reply.setParentId(parentId);
        var response = mapper.toReplyResponse(reply, author);
        assertEquals(parentId, response.parentId());
        assertEquals(author, response.author());
    }

    private static void assertContentRejected(Object request) {
        assertTrue(validator.validate(request).stream().anyMatch(violation ->
                        "content".equals(violation.getPropertyPath().toString())),
                "Expected a validation error on content");
    }
}
