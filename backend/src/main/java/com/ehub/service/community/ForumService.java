package com.ehub.service.community;

import com.ehub.common.PageData;
import com.ehub.dto.community.AuthorSummaryResponse;
import com.ehub.dto.community.CreatePostRequest;
import com.ehub.dto.community.CreateReplyRequest;
import com.ehub.dto.community.CreateTagRequest;
import com.ehub.dto.community.CreateTopicRequest;
import com.ehub.dto.community.PostDetailResponse;
import com.ehub.dto.community.PostResponse;
import com.ehub.dto.community.ReplyResponse;
import com.ehub.dto.community.TagResponse;
import com.ehub.dto.community.TopicResponse;
import com.ehub.dto.community.UpdatePostRequest;
import com.ehub.dto.community.UpdateReplyRequest;
import com.ehub.dto.community.UpdateTagRequest;
import com.ehub.dto.community.UpdateTopicRequest;
import com.ehub.entity.community.ForumPost;
import com.ehub.entity.community.ForumPostTag;
import com.ehub.entity.community.ForumPostTagId;
import com.ehub.entity.community.ForumReply;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.community.CommunityMapper;
import com.ehub.repository.community.ForumPostRepository;
import com.ehub.repository.community.ForumPostTagRepository;
import com.ehub.repository.community.ForumReplyRepository;
import com.ehub.repository.community.ForumTagRepository;
import com.ehub.repository.community.ForumTopicRepository;
import com.ehub.repository.user.UserRepository;
import com.ehub.entity.user.User;
import com.ehub.entity.user.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ForumService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_REPLY_LENGTH = 4000;

    private final ForumPostRepository posts;
    private final ForumReplyRepository replies;
    private final ForumTopicRepository topics;
    private final ForumTagRepository tags;
    private final ForumPostTagRepository postTags;
    private final UserRepository users;
    private final CommunityMapper mapper;

    public PageData<TopicResponse> topics(int page, int size) {
        return PageData.from(topics.findAll(pageable(page, size, Sort.Direction.ASC, "name", "id"))
                .map(mapper::toTopicResponse));
    }

    public PageData<TagResponse> tags(String keyword, int page, int size) {
        Pageable pageable = pageable(page, size, Sort.Direction.ASC, "name", "id");
        String search = searchTerm(keyword);
        var result = search.isEmpty() ? tags.findAll(pageable) : tags.findByNameContainingIgnoreCase(search, pageable);
        return PageData.from(result.map(mapper::toTagResponse));
    }

    @Transactional
    public TopicResponse createTopic(CreateTopicRequest request) {
        if (topics.existsBySlug(request.slug())) throw new BaseException(ErrorCode.FORUM_SLUG_EXISTS);
        var topic = topics.saveAndFlush(com.ehub.entity.community.Topic.builder()
                .name(request.name()).slug(request.slug()).build());
        return mapper.toTopicResponse(topic);
    }

    @Transactional
    public TopicResponse updateTopic(UUID id, UpdateTopicRequest request) {
        var topic = topics.findById(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_TOPIC_NOT_FOUND));
        if (request.name() == null && request.slug() == null) throw new BaseException(ErrorCode.FORUM_CONTENT_INVALID);
        if (request.name() != null) topic.setName(request.name());
        if (request.slug() != null) {
            if (topics.existsBySlugAndIdNot(request.slug(), id)) throw new BaseException(ErrorCode.FORUM_SLUG_EXISTS);
            topic.setSlug(request.slug());
        }
        return mapper.toTopicResponse(topics.saveAndFlush(topic));
    }

    @Transactional
    public void deleteTopic(UUID id) {
        var topic = topics.findById(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_TOPIC_NOT_FOUND));
        if (posts.existsByTopicId(id)) throw new BaseException(ErrorCode.FORUM_TOPIC_IN_USE);
        topics.delete(topic);
    }

    @Transactional
    public TagResponse createTag(CreateTagRequest request) {
        if (tags.existsBySlug(request.slug())) throw new BaseException(ErrorCode.FORUM_SLUG_EXISTS);
        var tag = tags.saveAndFlush(com.ehub.entity.community.Tag.builder()
                .name(request.name()).slug(request.slug()).build());
        return mapper.toTagResponse(tag);
    }

    @Transactional
    public TagResponse updateTag(UUID id, UpdateTagRequest request) {
        var tag = tags.findById(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_TAG_NOT_FOUND));
        if (request.name() == null && request.slug() == null) throw new BaseException(ErrorCode.FORUM_CONTENT_INVALID);
        if (request.name() != null) tag.setName(request.name());
        if (request.slug() != null) {
            if (tags.existsBySlugAndIdNot(request.slug(), id)) throw new BaseException(ErrorCode.FORUM_SLUG_EXISTS);
            tag.setSlug(request.slug());
        }
        return mapper.toTagResponse(tags.saveAndFlush(tag));
    }

    @Transactional
    public void deleteTag(UUID id) {
        var tag = tags.findById(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_TAG_NOT_FOUND));
        if (postTags.existsById_TagId(id)) throw new BaseException(ErrorCode.FORUM_TAG_IN_USE);
        tags.delete(tag);
    }

    public PageData<PostResponse> listPosts(UUID topicId, UUID tagId, String keyword, String sort, int page, int size) {
        Sort.Direction direction = switch (sort) {
            case "newest" -> Sort.Direction.DESC;
            case "oldest" -> Sort.Direction.ASC;
            default -> throw new BaseException(ErrorCode.FORUM_SORT_INVALID);
        };
        Pageable pageable = pageable(page, size, direction, "createdAt", "id");
        String search = searchTerm(keyword);
        String pattern = search.isEmpty() ? "" : "%" + search.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        Page<ForumPost> result = posts.searchVisible(topicId, tagId, pattern, pageable);
        return PageData.from(result.map(this::postResponse));
    }

    public PostDetailResponse getPost(UUID postId) {
        return detail(findPost(postId));
    }

    public PageData<ReplyResponse> listReplies(UUID postId, int page, int size) {
        findPost(postId);
        var result = replies.findByPostIdAndParentIdIsNullAndDeletedAtIsNull(
                postId, pageable(page, size, Sort.Direction.ASC, "createdAt", "id"));
        return PageData.from(result.map(this::replyResponse));
    }

    public PageData<ReplyResponse> listChildReplies(UUID postId, UUID parentId, int page, int size) {
        findPost(postId);
        ForumReply root = replies.findByIdAndPostIdAndDeletedAtIsNull(parentId, postId)
                .filter(reply -> reply.getParentId() == null)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND));
        var result = replies.findByPostIdAndParentIdAndDeletedAtIsNull(
                postId, root.getId(), pageable(page, size, Sort.Direction.ASC, "createdAt", "id"));
        return PageData.from(result.map(this::replyResponse));
    }

    @Transactional
    public PostDetailResponse createPost(UUID actorId, CreatePostRequest request) {
        User actor = requireActiveUser(actorId);
        var topic = topics.findById(request.topicId())
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_TOPIC_NOT_FOUND));
        String title = validText(request.title(), 180);
        String content = validText(request.content(), 20000);
        List<com.ehub.entity.community.Tag> selectedTags = resolveTags(request.tagIds());
        ForumPost post = posts.saveAndFlush(ForumPost.builder()
                .topicId(topic.getId()).authorId(actor.getId()).title(title).content(content).build());
        saveTags(post.getId(), selectedTags);
        return detail(post);
    }

    @Transactional
    public PostDetailResponse updatePost(UUID actorId, UUID postId, UpdatePostRequest request) {
        User actor = requireActiveUser(actorId);
        ForumPost post = lockPost(postId);
        requireOwner(post.getAuthorId(), actor.getId());
        if (request.title() == null && request.content() == null
                && request.topicId() == null && request.tagIds() == null) {
            throw new BaseException(ErrorCode.FORUM_CONTENT_INVALID);
        }
        if (request.title() != null) post.setTitle(validText(request.title(), 180));
        if (request.content() != null) post.setContent(validText(request.content(), 20000));
        if (request.topicId() != null) {
            if (!topics.existsById(request.topicId())) throw new BaseException(ErrorCode.FORUM_TOPIC_NOT_FOUND);
            post.setTopicId(request.topicId());
        }
        if (request.tagIds() != null) {
            List<com.ehub.entity.community.Tag> selectedTags = resolveTags(request.tagIds());
            postTags.deleteAllForPost(postId);
            saveTags(postId, selectedTags);
        }
        return detail(posts.saveAndFlush(post));
    }

    @Transactional
    public void deletePost(UUID actorId, UUID postId) {
        User actor = requireActiveUser(actorId);
        ForumPost post = lockPost(postId);
        requireOwner(post.getAuthorId(), actor.getId());
        post.setDeletedAt(Instant.now());
        posts.saveAndFlush(post);
    }

    @Transactional
    public ReplyResponse createReply(UUID actorId, UUID postId, CreateReplyRequest request) {
        User actor = requireActiveUser(actorId);
        lockPost(postId);
        UUID parentId = request.parentId();
        if (parentId != null) {
            replies.lockVisibleRoot(parentId, postId)
                    .orElseThrow(() -> new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND));
        }
        ForumReply reply = replies.saveAndFlush(ForumReply.builder()
                .postId(postId).parentId(parentId).authorId(actor.getId())
                .content(validText(request.content(), MAX_REPLY_LENGTH)).build());
        return mapper.toReplyResponse(reply, author(actor));
    }

    @Transactional
    public ReplyResponse updateReply(UUID actorId, UUID postId, UUID replyId, UpdateReplyRequest request) {
        User actor = requireActiveUser(actorId);
        lockPost(postId);
        ForumReply snapshot = replies.findByIdAndPostIdAndDeletedAtIsNull(replyId, postId)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND));
        ForumReply reply = lockVisibleReply(snapshot, postId);
        requireOwner(reply.getAuthorId(), actor.getId());
        reply.setContent(validText(request.content(), MAX_REPLY_LENGTH));
        return mapper.toReplyResponse(replies.saveAndFlush(reply), author(actor));
    }

    @Transactional
    public void deleteReply(UUID actorId, UUID postId, UUID replyId) {
        User actor = requireActiveUser(actorId);
        lockPost(postId);
        ForumReply snapshot = replies.findByIdAndPostIdAndDeletedAtIsNull(replyId, postId)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND));
        ForumReply reply = lockVisibleReply(snapshot, postId);
        requireOwner(reply.getAuthorId(), actor.getId());
        reply.setDeletedAt(Instant.now());
        replies.saveAndFlush(reply);
    }

    private ForumReply lockVisibleReply(ForumReply snapshot, UUID postId) {
        UUID rootId = snapshot.getParentId() == null ? snapshot.getId() : snapshot.getParentId();
        replies.lockVisibleRoot(rootId, postId)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND));
        return replies.lockNotDeleted(snapshot.getId(), postId)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND));
    }

    private ForumPost findPost(UUID id) {
        return posts.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_POST_NOT_FOUND));
    }

    private ForumPost lockPost(UUID id) {
        return posts.lockVisiblePost(id)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_POST_NOT_FOUND));
    }

    private User requireActiveUser(UUID id) {
        return users.findById(id)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_ACCESS_DENIED));
    }

    private void requireOwner(UUID ownerId, UUID actorId) {
        if (!ownerId.equals(actorId)) throw new BaseException(ErrorCode.FORUM_ACCESS_DENIED);
    }

    private List<com.ehub.entity.community.Tag> resolveTags(List<UUID> ids) {
        if (ids == null) return List.of();
        Set<UUID> unique = new HashSet<>(ids);
        if (ids.size() > 5 || unique.size() != ids.size()) {
            throw new BaseException(ErrorCode.FORUM_CONTENT_INVALID);
        }
        List<com.ehub.entity.community.Tag> found = tags.findAllById(unique);
        if (found.size() != unique.size()) throw new BaseException(ErrorCode.FORUM_CONTENT_INVALID);
        return found;
    }

    private void saveTags(UUID postId, List<com.ehub.entity.community.Tag> selected) {
        postTags.saveAll(selected.stream().map(tag -> ForumPostTag.builder()
                .id(new ForumPostTagId(postId, tag.getId())).build()).toList());
    }

    private PostResponse postResponse(ForumPost post) {
        return mapper.toPostResponse(post, topic(post.getTopicId()), author(post.getAuthorId()),
                postTags(post.getId()), replies.countVisibleReplies(post.getId()));
    }

    private PostDetailResponse detail(ForumPost post) {
        return mapper.toPostDetailResponse(post, topic(post.getTopicId()), author(post.getAuthorId()), postTags(post.getId()));
    }

    private TopicResponse topic(UUID id) {
        return topics.findById(id).map(mapper::toTopicResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_TOPIC_NOT_FOUND));
    }

    private List<TagResponse> postTags(UUID postId) {
        return postTags.findAllForPost(postId).stream()
                .map(link -> tags.findById(link.getId().getTagId())
                        .map(mapper::toTagResponse)
                        .orElseThrow(() -> new BaseException(ErrorCode.FORUM_CONTENT_INVALID)))
                .toList();
    }

    private ReplyResponse replyResponse(ForumReply reply) {
        return mapper.toReplyResponse(reply, author(reply.getAuthorId()));
    }

    private AuthorSummaryResponse author(UUID id) {
        return users.findById(id).map(this::author)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
    }

    private AuthorSummaryResponse author(User user) {
        return new AuthorSummaryResponse(user.getId(), user.getDisplayName(), user.getAvatarUrl());
    }

    private String validText(String value, int maxLength) {
        String text = value == null ? "" : value.trim();
        if (text.isBlank() || text.length() > maxLength) throw new BaseException(ErrorCode.FORUM_CONTENT_INVALID);
        return text;
    }

    private String searchTerm(String value) {
        String term = value == null ? "" : value.strip();
        if (term.length() > 120) throw new BaseException(ErrorCode.FORUM_CONTENT_INVALID);
        return term;
    }

    private Pageable pageable(int page, int size, Sort.Direction direction, String... properties) {
        if (page < 0 || size < 1) throw new BaseException(ErrorCode.INVALID_PAGINATION);
        return PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), Sort.by(direction, properties));
    }
}
