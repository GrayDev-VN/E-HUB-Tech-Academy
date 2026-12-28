package com.ehub.service.community;

import com.ehub.dto.community.UpdateReplyRequest;
import com.ehub.entity.community.ForumPost;
import com.ehub.entity.community.ForumReply;
import com.ehub.entity.user.User;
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
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForumReplyLockingTest {
    @Mock private ForumPostRepository posts;
    @Mock private ForumReplyRepository replies;
    @Mock private ForumTopicRepository topics;
    @Mock private ForumTagRepository tags;
    @Mock private ForumPostTagRepository postTags;
    @Mock private UserRepository users;
    @Mock private CommunityMapper mapper;
    @InjectMocks private ForumService service;

    @Test
    void updateLocksRootThenReplyBeforeChangingNestedReply() {
        UUID actorId = UUID.randomUUID();
        UUID postId = UUID.randomUUID();
        UUID rootId = UUID.randomUUID();
        UUID replyId = UUID.randomUUID();
        User actor = learner(actorId);
        ForumReply root = reply(rootId, postId, null, actorId);
        ForumReply nested = reply(replyId, postId, rootId, actorId);
        when(users.findById(actorId)).thenReturn(Optional.of(actor));
        when(posts.lockVisiblePost(postId)).thenReturn(Optional.of(ForumPost.builder().id(postId).build()));
        when(replies.findByIdAndPostIdAndDeletedAtIsNull(replyId, postId)).thenReturn(Optional.of(nested));
        when(replies.lockVisibleRoot(rootId, postId)).thenReturn(Optional.of(root));
        when(replies.lockNotDeleted(replyId, postId)).thenReturn(Optional.of(nested));
        when(replies.saveAndFlush(nested)).thenReturn(nested);

        service.updateReply(actorId, postId, replyId, new UpdateReplyRequest("Updated reply"));

        assertEquals("Updated reply", nested.getContent());
        InOrder order = inOrder(posts, replies);
        order.verify(posts).lockVisiblePost(postId);
        order.verify(replies).findByIdAndPostIdAndDeletedAtIsNull(replyId, postId);
        order.verify(replies).lockVisibleRoot(rootId, postId);
        order.verify(replies).lockNotDeleted(replyId, postId);
        order.verify(replies).saveAndFlush(nested);
    }

    @Test
    void deletingNestedReplyStopsWhenItsRootIsAlreadyDeleted() {
        UUID actorId = UUID.randomUUID();
        UUID postId = UUID.randomUUID();
        UUID rootId = UUID.randomUUID();
        UUID replyId = UUID.randomUUID();
        User actor = learner(actorId);
        ForumReply nested = reply(replyId, postId, rootId, actorId);
        when(users.findById(actorId)).thenReturn(Optional.of(actor));
        when(posts.lockVisiblePost(postId)).thenReturn(Optional.of(ForumPost.builder().id(postId).build()));
        when(replies.findByIdAndPostIdAndDeletedAtIsNull(replyId, postId)).thenReturn(Optional.of(nested));
        when(replies.lockVisibleRoot(rootId, postId)).thenReturn(Optional.empty());

        BaseException error = assertThrows(BaseException.class,
                () -> service.deleteReply(actorId, postId, replyId));

        assertEquals(ErrorCode.FORUM_REPLY_NOT_FOUND, error.getErrorCode());
        verify(replies, never()).lockNotDeleted(replyId, postId);
        verify(replies, never()).saveAndFlush(nested);
    }

    private static User learner(UUID id) {
        User user = User.learner("learner@example.invalid", "hash", "Learner");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static ForumReply reply(UUID id, UUID postId, UUID parentId, UUID authorId) {
        return ForumReply.builder()
                .id(id)
                .postId(postId)
                .parentId(parentId)
                .authorId(authorId)
                .content("Original reply")
                .build();
    }
}
