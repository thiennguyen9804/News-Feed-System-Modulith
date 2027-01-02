package com.example.newsfeedsystemdesign.modules.notification;

import com.example.newsfeed.contracts.model.Post;
import com.example.newsfeedsystemdesign.shared.Clock;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    @Test
    void recordsNotificationFromThePostPassedThroughItsPort() {
        NotificationLogRepository repository = mock(NotificationLogRepository.class);
        Clock.IdGenerator idGenerator = mock(Clock.IdGenerator.class);
        when(idGenerator.nextId()).thenReturn("notification-1");
        NotificationService service = new NotificationService(repository, idGenerator);
        OffsetDateTime createdAt = OffsetDateTime.of(2026, 12, 22, 10, 0, 0, 0, ZoneOffset.UTC);
        Post post = new Post("post-1", "author-1", "hello", List.of(URI.create("https://cdn.example/1.png")), createdAt);

        service.notifyPostCreated(post);

        org.mockito.ArgumentCaptor<NotificationLogEntity> captor =
                org.mockito.ArgumentCaptor.forClass(NotificationLogEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo("notification-1");
        assertThat(captor.getValue().getPostId()).isEqualTo("post-1");
        assertThat(captor.getValue().getAuthorId()).isEqualTo("author-1");
        assertThat(captor.getValue().getCreatedAt()).isEqualTo(createdAt.toInstant());
    }
}