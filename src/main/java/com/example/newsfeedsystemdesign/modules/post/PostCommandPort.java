package com.example.newsfeedsystemdesign.modules.post;

import com.example.newsfeed.contracts.model.CreatePostResponse;
import com.example.newsfeed.contracts.model.Post;
import com.example.newsfeedsystemdesign.modules.fanout.FanoutPort;
import com.example.newsfeedsystemdesign.modules.notification.NotificationPort;
import com.example.newsfeedsystemdesign.shared.CacheClient;
import com.example.newsfeedsystemdesign.shared.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.NamedInterface;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@NamedInterface
public interface PostCommandPort {
    CreatePostResponse createPost(String userId, String content, List<URI> mediaUrls);

    @Service
    @RequiredArgsConstructor
    class PostService implements PostCommandPort {
        private final PostRepository postRepository;
        private final CacheClient cacheClient;
        private final FanoutPort fanoutPort;
        private final NotificationPort notificationPort;
        private final Clock clock;
        private final Clock.IdGenerator idGenerator;

        @Override
        public CreatePostResponse createPost(String userId, String content, List<URI> mediaUrls) {
            if (content == null || content.isBlank()) {
                throw new IllegalArgumentException("Post content must not be blank");
            }
            String postId = idGenerator.nextId();
            OffsetDateTime now = clock.now();
            List<String> urls = mediaUrls == null ? List.of() : mediaUrls.stream().map(URI::toString).toList();

            PostEntity entity = new PostEntity(postId, userId, content, urls, now.toInstant());
            PostEntity savedEntity = postRepository.save(entity);
            cacheClient.put("post:" + savedEntity.getId(), savedEntity);

            Post post = new Post(
                    savedEntity.getId(),
                    savedEntity.getAuthorId(),
                    savedEntity.getContent(),
                    savedEntity.getMediaUrls().stream().map(URI::create).toList(),
                    OffsetDateTime.ofInstant(savedEntity.getCreatedAt(), ZoneOffset.UTC)
            );
            fanoutPort.fanout(post);

            notificationPort.notifyPostCreated(post);
            return new CreatePostResponse(postId, now);
        }
    }
}