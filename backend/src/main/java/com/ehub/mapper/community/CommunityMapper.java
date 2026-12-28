package com.ehub.mapper.community;

import com.ehub.dto.community.AuthorSummaryResponse;
import com.ehub.dto.community.CommentResponse;
import com.ehub.dto.community.ForumPostTagResponse;
import com.ehub.dto.community.PostDetailResponse;
import com.ehub.dto.community.PostResponse;
import com.ehub.dto.community.ReplyResponse;
import com.ehub.dto.community.TagResponse;
import com.ehub.dto.community.TopicResponse;
import com.ehub.entity.community.CourseComment;
import com.ehub.entity.community.ForumPost;
import com.ehub.entity.community.ForumPostTag;
import com.ehub.entity.community.ForumPostTagId;
import com.ehub.entity.community.ForumReply;
import com.ehub.entity.community.Tag;
import com.ehub.entity.community.Topic;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CommunityMapper {

    public CommentResponse toCommentResponse(
            CourseComment comment,
            CommentResponse.Author author
    ) {
        return new CommentResponse(
                comment.getId(),
                comment.getCourseId(),
                author,
                comment.getParentId(),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt(),
                comment.getModeratorId() != null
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
            List<TagResponse> tags,
            long replyCount
    ) {
        return new PostResponse(
                post.getId(),
                topic,
                author,
                post.getTitle(),
                post.getContent(),
                tags,
                post.getCreatedAt(),
                post.getUpdatedAt(),
                replyCount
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
