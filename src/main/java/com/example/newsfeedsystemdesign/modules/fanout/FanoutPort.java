package com.example.newsfeedsystemdesign.modules.fanout;

import com.example.newsfeed.contracts.model.Post;
import org.springframework.modulith.NamedInterface;

@NamedInterface
public interface FanoutPort {
    void fanout(Post post);
}