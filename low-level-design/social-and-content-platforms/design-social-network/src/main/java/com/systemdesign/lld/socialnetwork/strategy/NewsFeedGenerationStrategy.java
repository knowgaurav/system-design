package com.systemdesign.lld.socialnetwork;

import java.util.List;

interface NewsFeedGenerationStrategy {
    List<Post> generateFeed(User user);
}
