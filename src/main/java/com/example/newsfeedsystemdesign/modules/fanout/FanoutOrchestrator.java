package com.example.newsfeedsystemdesign.modules.fanout;

import com.example.newsfeed.contracts.model.FanoutPostToUser;
import com.example.newsfeed.contracts.model.Post;
import com.example.newsfeedsystemdesign.modules.fanout.FanoutPort;
import com.example.newsfeedsystemdesign.modules.feed.FeedWritePort;
import com.example.newsfeedsystemdesign.modules.identity.UserQueryPort;
import com.example.newsfeedsystemdesign.modules.socialgraph.SocialGraphPort;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class FanoutOrchestrator implements FanoutPort {

    private final SocialGraphPort socialGraphPort;
    private final UserQueryPort userQueryPort;
    private final ApplicationEventPublisher eventPublisher;
    private final FeedWritePort feedWritePort;

    @Async
    @EventListener
    public void onFanoutPostToUser(FanoutPostToUser msg) {
        feedWritePort.appendToTimeline(msg.getRecipientId(), msg.getPostId(), msg.getCreatedAt());
    }

    @Override
    public void fanout(Post post) {
        String authorId = post.getAuthorId();
        if (socialGraphPort.isCelebrity(authorId)) {
            return;
        }
        List<String> followers = socialGraphPort.getFollowerIds(authorId);
        List<String> eligible = userQueryPort.filterEligibleRecipients(followers, authorId);
        for (String recipientId : eligible) {
            eventPublisher.publishEvent(
                    new FanoutPostToUser(post.getId(), recipientId, post.getCreatedAt())
            );
        }
    }
}
