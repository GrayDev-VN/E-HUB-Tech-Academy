package com.ehub.service;

import com.ehub.common.PageData;
import com.ehub.dto.*;
import com.ehub.entity.*;
import com.ehub.exception.*;
import com.ehub.mapper.CommunityMapper;
import com.ehub.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ForumService {
    private final ForumPostRepository posts;
    private final ForumReplyRepository replies;
    private final ForumPostTagRepository links;
    private final TopicRepository topics;
    private final TagRepository tags;
    private final CommunityMapper mapper;
    private final CurrentLearnerProvider identity;

    private ForumPostRepository.ActorView actor(boolean admin) {
        var context = identity.getCurrentLearner();
        if (context == null || context.getUserId() == null)
            throw new BaseException(ErrorCode.FORUM_AUTH_REQUIRED);
        var user = posts.findActor(context.getUserId())
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_AUTH_REQUIRED));
        if (!"ACTIVE".equals(context.getStatus()) || !"ACTIVE".equals(user.getStatus())
                || !Set.of("ADMIN", "LEARNER").contains(user.getRole())
                || (admin && (!"ADMIN".equals(context.getRole()) || !"ADMIN".equals(user.getRole()))))
            throw new BaseException(ErrorCode.FORUM_ACCESS_DENIED);
        return user;
    }
    public PageData<TopicResponse> topics(int page, int size) {
        actor(false);
        return PageData.from(topics.findAll(pageable(page, size, "name,asc")).map(mapper::toTopicResponse));
    }
    public PageData<TagResponse> tags(String q, int page, int size) {
        actor(false);
        return PageData.from(tags.search(query(q), pageable(page, size, "name,asc")).map(mapper::toTagResponse));
    }
    public PageData<PostResponse> posts(String q, UUID topicId, UUID tagId, int page, int size, String sort) {
        actor(false);
        if (sort != null && !Set.of("id","title","createdAt","updatedAt").contains(sort.split(",", -1)[0]))
            throw new BaseException(ErrorCode.FORUM_INVALID_PAGINATION);
        return PageData.from(posts.search(query(q), topicId, tagId, pageable(page, size, sort)).map(this::postResponse));
    }
    public PostDetailResponse detail(UUID id) {
        actor(false);
        var p = visiblePost(id);
        return mapper.toPostDetailResponse(p, topic(p.getTopicId()), author(p.getAuthorId()), postTags(id));
    }
    @Transactional
    public PostResponse create(CreatePostRequest request) {
        var user = actor(false);
        var topic = lockTopic(request.topicId());
        var selected = lockTags(request.tagIds());
        var p = posts.saveAndFlush(ForumPost.builder().topicId(topic.getId()).authorId(user.getId())
                .title(request.title()).content(request.content()).build());
        replaceTags(p.getId(), selected);
        return postResponse(p);
    }
    @Transactional
    public PostResponse update(UUID id, UpdatePostRequest request) {
        var user = actor(false);
        var p = lockPost(id);
        owner(user.getId(), p.getAuthorId());
        if (request.topicId() != null) p.setTopicId(lockTopic(request.topicId()).getId());
        if (request.title() != null) p.setTitle(request.title());
        if (request.content() != null) p.setContent(request.content());
        if (request.tagIds() != null) replaceTags(id, lockTags(request.tagIds()));
        return postResponse(posts.saveAndFlush(p));
    }
    @Transactional
    public void delete(UUID id) {
        var user = actor(false);
        var p = lockPost(id);
        owner(user.getId(), p.getAuthorId());
        p.setDeletedAt(Instant.now());
        posts.saveAndFlush(p);
    }
    public PageData<ReplyResponse> replies(UUID postId, int page, int size) {
        actor(false);
        visiblePost(postId);
        return PageData.from(replies.findVisible(postId, pageable(page, size, "createdAt,asc"))
                .map(r -> mapper.toReplyResponse(r, author(r.getAuthorId()))));
    }
    @Transactional
    public ReplyResponse createReply(UUID postId, CreateReplyRequest request) {
        var user = actor(false);
        lockPost(postId);
        if (request.parentId() != null) {
            var parent = replies.findByIdAndPostIdAndDeletedAtIsNull(request.parentId(), postId)
                    .orElseThrow(() -> new BaseException(ErrorCode.FORUM_INVALID_PARENT));
            if (parent.getParentId() != null) throw new BaseException(ErrorCode.FORUM_INVALID_PARENT);
        }
        var r = replies.saveAndFlush(ForumReply.builder().postId(postId).authorId(user.getId())
                .parentId(request.parentId()).content(request.content()).build());
        return mapper.toReplyResponse(r, author(user.getId()));
    }
    @Transactional
    public ReplyResponse updateReply(UUID postId, UUID id, UpdateReplyRequest request) {
        var user = actor(false);
        lockPost(postId);
        var r = visibleReply(postId, id);
        owner(user.getId(), r.getAuthorId());
        r.setContent(request.content());
        return mapper.toReplyResponse(replies.saveAndFlush(r), author(user.getId()));
    }
    @Transactional
    public void deleteReply(UUID postId, UUID id) {
        var user = actor(false);
        lockPost(postId);
        var r = visibleReply(postId, id);
        owner(user.getId(), r.getAuthorId());
        r.setDeletedAt(Instant.now());
        replies.saveAndFlush(r);
    }
    @Transactional
    public TopicResponse createTopic(CreateTopicRequest request) {
        actor(true);
        if (topics.existsBySlug(request.slug())) duplicate();
        try { return mapper.toTopicResponse(topics.saveAndFlush(Topic.builder().name(request.name()).slug(request.slug()).build())); }
        catch (DataIntegrityViolationException e) { throw new BaseException(ErrorCode.FORUM_TAXONOMY_CONFLICT); }
    }
    @Transactional
    public TopicResponse updateTopic(UUID id, UpdateTopicRequest request) {
        actor(true);
        var topic = lockTopic(id);
        if (request.slug() != null) {
            if (topics.existsBySlugAndIdNot(request.slug(), id)) duplicate();
            topic.setSlug(request.slug());
        }
        if (request.name() != null) topic.setName(request.name());
        try { return mapper.toTopicResponse(topics.saveAndFlush(topic)); }
        catch (DataIntegrityViolationException e) { throw new BaseException(ErrorCode.FORUM_TAXONOMY_CONFLICT); }
    }
    @Transactional
    public void deleteTopic(UUID id) {
        actor(true);
        var topic = lockTopic(id);
        if (posts.existsByTopicId(id)) throw new BaseException(ErrorCode.FORUM_TAXONOMY_IN_USE);
        try { topics.delete(topic); topics.flush(); }
        catch (DataIntegrityViolationException e) { throw new BaseException(ErrorCode.FORUM_TAXONOMY_IN_USE); }
    }
    @Transactional
    public TagResponse createTag(CreateTagRequest request) {
        actor(true);
        if (tags.existsBySlug(request.slug())) duplicate();
        try { return mapper.toTagResponse(tags.saveAndFlush(Tag.builder().name(request.name()).slug(request.slug()).build())); }
        catch (DataIntegrityViolationException e) { throw new BaseException(ErrorCode.FORUM_TAXONOMY_CONFLICT); }
    }
    @Transactional
    public TagResponse updateTag(UUID id, UpdateTagRequest request) {
        actor(true);
        var tag = lockTag(id);
        if (request.slug() != null) {
            if (tags.existsBySlugAndIdNot(request.slug(), id)) duplicate();
            tag.setSlug(request.slug());
        }
        if (request.name() != null) tag.setName(request.name());
        try { return mapper.toTagResponse(tags.saveAndFlush(tag)); }
        catch (DataIntegrityViolationException e) { throw new BaseException(ErrorCode.FORUM_TAXONOMY_CONFLICT); }
    }
    @Transactional
    public void deleteTag(UUID id) {
        actor(true);
        var tag = lockTag(id);
        if (links.existsByIdTagId(id)) throw new BaseException(ErrorCode.FORUM_TAXONOMY_IN_USE);
        try { tags.delete(tag); tags.flush(); }
        catch (DataIntegrityViolationException e) { throw new BaseException(ErrorCode.FORUM_TAXONOMY_IN_USE); }
    }
    private ForumPost visiblePost(UUID id) {
        return posts.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_POST_NOT_FOUND));
    }
    private ForumPost lockPost(UUID id) {
        // All reply writes lock the post first so deletion and reply writes are serialized.
        return posts.lockVisible(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_POST_NOT_FOUND));
    }
    private ForumReply visibleReply(UUID postId, UUID id) {
        var r = replies.findByIdAndPostIdAndDeletedAtIsNull(id, postId)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND));
        if (r.getParentId() != null) {
            var parent = replies.findByIdAndPostIdAndDeletedAtIsNull(r.getParentId(), postId);
            if (parent.isEmpty() || parent.get().getParentId() != null)
                throw new BaseException(ErrorCode.FORUM_REPLY_NOT_FOUND);
        }
        return r;
    }
    private void owner(UUID actorId, UUID authorId) {
        if (!actorId.equals(authorId)) throw new BaseException(ErrorCode.FORUM_ACCESS_DENIED);
    }
    private Topic lockTopic(UUID id) {
        return topics.lockById(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_TOPIC_NOT_FOUND));
    }
    private Tag lockTag(UUID id) {
        return tags.lockById(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_TAG_NOT_FOUND));
    }
    private List<Tag> lockTags(List<UUID> ids) {
        return ids.stream().distinct().sorted().map(this::lockTag).toList();
    }
    private void replaceTags(UUID postId, List<Tag> selected) {
        links.deleteByIdPostId(postId);
        links.flush();
        links.saveAll(selected.stream().map(t -> ForumPostTag.builder()
                .id(new ForumPostTagId(postId, t.getId())).build()).toList());
        links.flush();
    }
    private TopicResponse topic(UUID id) {
        return mapper.toTopicResponse(topics.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_TOPIC_NOT_FOUND)));
    }
    private AuthorSummaryResponse author(UUID id) {
        var user = posts.findActor(id).orElseThrow(() -> new BaseException(ErrorCode.FORUM_AUTHOR_MISSING));
        return new AuthorSummaryResponse(user.getId(), user.getDisplayName(), user.getAvatarUrl());
    }
    private List<TagResponse> postTags(UUID id) {
        return links.findByIdPostId(id).stream().map(l -> tags.findById(l.getId().getTagId())
                .orElseThrow(() -> new BaseException(ErrorCode.FORUM_TAG_NOT_FOUND))).map(mapper::toTagResponse).toList();
    }
    private PostResponse postResponse(ForumPost p) {
        return mapper.toPostResponse(p, topic(p.getTopicId()), author(p.getAuthorId()), postTags(p.getId()));
    }
    private void duplicate() { throw new BaseException(ErrorCode.FORUM_TAXONOMY_CONFLICT); }
    private String query(String value) { return value == null ? "" : value.trim(); }
    private Pageable pageable(int page, int size, String sort) {
        if (page < 0 || size < 1 || size > 100) throw new BaseException(ErrorCode.FORUM_INVALID_PAGINATION);
        String[] parts = (sort == null ? "createdAt,desc" : sort).split(",", -1);
        if (parts.length > 2 || !Set.of("id","name","title","createdAt","updatedAt").contains(parts[0])
                || (parts.length == 2 && !Set.of("asc","desc").contains(parts[1])))
            throw new BaseException(ErrorCode.FORUM_INVALID_PAGINATION);
        if ("name".equals(parts[0]) && sort != null && !"name,asc".equals(sort))
            throw new BaseException(ErrorCode.FORUM_INVALID_PAGINATION);
        var direction = parts.length == 1 || "asc".equals(parts[1]) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(page, size, Sort.by(direction, parts[0]).and(Sort.by("id")));
    }
}
