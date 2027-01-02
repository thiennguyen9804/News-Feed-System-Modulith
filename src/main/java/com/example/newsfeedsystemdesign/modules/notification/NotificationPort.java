package com.example.newsfeedsystemdesign.modules.notification;

import com.example.newsfeed.contracts.model.Post;
import org.springframework.modulith.NamedInterface;

@NamedInterface
public interface NotificationPort {
    void notifyPostCreated(Post post);
}