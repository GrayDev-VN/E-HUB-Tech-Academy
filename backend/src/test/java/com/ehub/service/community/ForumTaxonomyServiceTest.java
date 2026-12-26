package com.ehub.service.community;

import com.ehub.dto.community.CreateTagRequest;
import com.ehub.dto.community.CreateTopicRequest;
import com.ehub.entity.community.Tag;
import com.ehub.entity.community.Topic;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.community.CommunityMapper;
import com.ehub.repository.community.ForumPostRepository;
import com.ehub.repository.community.ForumPostTagRepository;
import com.ehub.repository.community.ForumReplyRepository;
import com.ehub.repository.community.ForumTagRepository;
import com.ehub.repository.community.ForumTopicRepository;
import com.ehub.repository.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForumTaxonomyServiceTest {
    @Mock private ForumPostRepository posts;
    @Mock private ForumReplyRepository replies;
    @Mock private ForumTopicRepository topics;
    @Mock private ForumTagRepository tags;
    @Mock private ForumPostTagRepository postTags;
    @Mock private UserRepository users;
    @Mock private CommunityMapper mapper;
    @InjectMocks private ForumService service;

    @Test
    void rejectsDuplicateTopicSlugBeforeSaving() {
        when(topics.existsBySlug("spring-security")).thenReturn(true);

        BaseException error = assertThrows(BaseException.class,
                () -> service.createTopic(new CreateTopicRequest("Spring Security", "spring-security")));

        assertEquals(ErrorCode.FORUM_SLUG_EXISTS, error.getErrorCode());
        verify(topics, never()).saveAndFlush(org.mockito.ArgumentMatchers.any(Topic.class));
    }

    @Test
    void refusesToDeleteTopicReferencedByAnyPost() {
        UUID topicId = UUID.randomUUID();
        Topic topic = Topic.builder().id(topicId).name("Spring").slug("spring").build();
        when(topics.findById(topicId)).thenReturn(Optional.of(topic));
        when(posts.existsByTopicId(topicId)).thenReturn(true);

        BaseException error = assertThrows(BaseException.class, () -> service.deleteTopic(topicId));

        assertEquals(ErrorCode.FORUM_TOPIC_IN_USE, error.getErrorCode());
        verify(topics, never()).delete(topic);
    }

    @Test
    void refusesToDeleteTagReferencedByAnyPost() {
        UUID tagId = UUID.randomUUID();
        Tag tag = Tag.builder().id(tagId).name("Java").slug("java").build();
        when(tags.findById(tagId)).thenReturn(Optional.of(tag));
        when(postTags.existsById_TagId(tagId)).thenReturn(true);

        BaseException error = assertThrows(BaseException.class, () -> service.deleteTag(tagId));

        assertEquals(ErrorCode.FORUM_TAG_IN_USE, error.getErrorCode());
        verify(tags, never()).delete(tag);
    }

    @Test
    void deletesTagWhenNoPostReferencesIt() {
        UUID tagId = UUID.randomUUID();
        Tag tag = Tag.builder().id(tagId).name("Java").slug("java").build();
        when(tags.findById(tagId)).thenReturn(Optional.of(tag));
        when(postTags.existsById_TagId(tagId)).thenReturn(false);

        service.deleteTag(tagId);

        verify(tags).delete(tag);
    }

    @Test
    void createsTagAndReturnsMappedResponse() {
        UUID tagId = UUID.randomUUID();
        Tag tag = Tag.builder().id(tagId).name("Java").slug("java").build();
        var expected = new com.ehub.dto.community.TagResponse(tagId, "Java", "java");
        when(tags.existsBySlug("java")).thenReturn(false);
        when(tags.saveAndFlush(org.mockito.ArgumentMatchers.any(Tag.class))).thenReturn(tag);
        when(mapper.toTagResponse(tag)).thenReturn(expected);

        var response = service.createTag(new CreateTagRequest("Java", "java"));

        assertEquals(expected, response);
        verify(tags).saveAndFlush(org.mockito.ArgumentMatchers.any(Tag.class));
    }
}
