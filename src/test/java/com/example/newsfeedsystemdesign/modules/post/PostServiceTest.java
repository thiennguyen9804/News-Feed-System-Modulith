package com.example.newsfeedsystemdesign.modules.post;

import com.example.newsfeed.contracts.model.CreatePostResponse;
import com.example.newsfeed.contracts.model.Post;
import com.example.newsfeedsystemdesign.modules.fanout.FanoutPort;
import com.example.newsfeedsystemdesign.modules.notification.NotificationPort;
import com.example.newsfeedsystemdesign.shared.CacheClient;
import com.example.newsfeedsystemdesign.shared.Clock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    PostRepository postRepository;
    @Mock
    CacheClient cacheClient;
    @Mock
    FanoutPort fanoutPort;
    @Mock
    NotificationPort notificationPort;
    @Mock
    Clock clock;
    @Mock
    Clock.IdGenerator idGenerator;

    @InjectMocks
    PostCommandPort.PostService service;

    @Test
    void createPostPersistsCachesAndPassesSavedPostDirectlyToFanoutAndNotification() {
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 22, 10, 0, 0, 0, ZoneOffset.UTC);
        when(idGenerator.nextId()).thenReturn("post-1");
        when(clock.now()).thenReturn(now);
        when(postRepository.save(any(PostEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreatePostResponse response = service.createPost(
                "user-1", "Hello", List.of(URI.create("https://cdn.example/1.png")));

        assertThat(response.getPostId()).isEqualTo("post-1");
        assertThat(response.getCreatedAt()).isEqualTo(now);
        ArgumentCaptor<Post> postCaptor = ArgumentCaptor.forClass(Post.class);
        verify(fanoutPort).fanout(postCaptor.capture());
        verify(notificationPort).notifyPostCreated(postCaptor.capture());
        Post postPassedToBothModules = postCaptor.getAllValues().get(0);
        assertThat(postCaptor.getAllValues()).hasSize(2);
        assertThat(postCaptor.getAllValues().get(1)).isSameAs(postPassedToBothModules);
        assertThat(postPassedToBothModules.getId()).isEqualTo("post-1");
        assertThat(postPassedToBothModules.getAuthorId()).isEqualTo("user-1");
        assertThat(postPassedToBothModules.getContent()).isEqualTo("Hello");
        assertThat(postPassedToBothModules.getCreatedAt()).isEqualTo(now);

        InOrder order = inOrder(postRepository, cacheClient, fanoutPort, notificationPort);
        order.verify(postRepository).save(any(PostEntity.class));
        order.verify(cacheClient).put(eq("post:post-1"), any(PostEntity.class));
        order.verify(fanoutPort).fanout(any(Post.class));
        order.verify(notificationPort).notifyPostCreated(any(Post.class));
    }

    @Test
    void createPostRejectsBlankContentWithoutCallingDependencies() {
        assertThatThrownBy(() -> service.createPost("user-1", "   ", List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(postRepository, cacheClient, fanoutPort, notificationPort);
    }
}