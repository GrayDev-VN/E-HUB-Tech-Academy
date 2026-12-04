package com.ehub.mapper;

import com.ehub.dto.*;
import com.ehub.entity.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CommunityMapper {

    public CommentResponse toCommentResponse(
            CourseComment comment,
            AuthorSummaryResponse author
    ) {
        return new CommentResponse(
                comment.getId(),
                comment.getCourseId(),
                author,
                comment.getParentId(),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }

    public TopicResponse toTopicResponse(Topic topic) {
        return new TopicResponse(
                topic.getId(),
                topic.getName(),
                topic.getSlug()
        );
    }

    public TagResponse toTagResponse(Tag tag) {
        return new TagResponse(
                tag.getId(),
                tag.getName(),
                tag.getSlug()
        );
    }

    public PostResponse toPostResponse(
            ForumPost post,
            TopicResponse topic,
            AuthorSummaryResponse author,
            List<TagResponse> tags
    ) {
        return new PostResponse(
                post.getId(),
                topic,
                author,
                post.getTitle(),
                post.getContent(),
                tags,
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }

    public PostDetailResponse toPostDetailResponse(
            ForumPost post,
            TopicResponse topic,
            AuthorSummaryResponse author,
            List<TagResponse> tags
    ) {
        return new PostDetailResponse(
                post.getId(),
                topic,
                author,
                post.getTitle(),
                post.getContent(),
                tags,
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }

    public ReplyResponse toReplyResponse(
            ForumReply reply,
            AuthorSummaryResponse author
    ) {
        return new ReplyResponse(
                reply.getId(),
                reply.getPostId(),
                author,
                reply.getParentId(),
                reply.getContent(),
                reply.getCreatedAt(),
                reply.getUpdatedAt()
        );
    }

    public ForumPostTagResponse toPostTagResponse(
            ForumPostTag postTag
    ) {
        ForumPostTagId key = postTag.getId();

        return new ForumPostTagResponse(
                key.getPostId(),
                key.getTagId()
        );
    }
}