package com.example.newsfeedsystemdesign.modules.notification;

import com.example.newsfeed.contracts.model.Post;
import com.example.newsfeedsystemdesign.shared.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationService implements NotificationPort {
    private final NotificationLogRepository repository;
    private final Clock.IdGenerator idGenerator;

    @Override
    @Async
    public void notifyPostCreated(Post post) {
        repository.save(new NotificationLogEntity(
                idGenerator.nextId(),
                post.getId(),
                post.getAuthorId(),
                post.getCreatedAt().toInstant()
        ));
    }
}