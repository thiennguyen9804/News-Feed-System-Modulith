package com.example.newsfeedsystemdesign.modules.fanout;

import com.example.newsfeed.contracts.model.FanoutPostToUser;
import com.example.newsfeed.contracts.model.Post;
import com.example.newsfeedsystemdesign.modules.feed.FeedWritePort;
import com.example.newsfeedsystemdesign.modules.identity.UserQueryPort;
import com.example.newsfeedsystemdesign.modules.socialgraph.SocialGraphPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FanoutOrchestratorTest {

    @Mock
    SocialGraphPort socialGraphPort;
    @Mock
    UserQueryPort userQueryPort;
    @Mock
    ApplicationEventPublisher eventPublisher;
    @Mock
    FeedWritePort feedWritePort;

    @InjectMocks
    FanoutOrchestrator orchestrator;

    @Test
    void fanoutSkipsPushForCelebrity() {
        when(socialGraphPort.isCelebrity("celeb-1")).thenReturn(true);

        orchestrator.fanout(post("p1", "celeb-1"));

        verifyNoInteractions(userQueryPort, eventPublisher);
    }

    @Test
    void fanoutEnqueuesOnlyEligibleFollowers() {
        OffsetDateTime now = OffsetDateTime.parse("2026-12-22T10:00:00Z");
        Post post = new Post("p1", "u1", "hello", List.of(URI.create("https://cdn.example/1.png")), now);
        when(socialGraphPort.isCelebrity("u1")).thenReturn(false);
        when(socialGraphPort.getFollowerIds("u1")).thenReturn(List.of("f1", "f2"));
        when(userQueryPort.filterEligibleRecipients(List.of("f1", "f2"), "u1")).thenReturn(List.of("f1"));

        orchestrator.fanout(post);

        verify(eventPublisher).publishEvent(new FanoutPostToUser("p1", "f1", now));
    }

    private static Post post(String postId, String authorId) {
        return new Post(postId, authorId, "hello", List.of(), OffsetDateTime.parse("2026-12-22T10:00:00Z"));
    }
}