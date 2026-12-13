package com.systemdesign.lld.socialnetwork.observer;

import com.systemdesign.lld.socialnetwork.entities.Post;

@FunctionalInterface
public interface PostObserver {
    void onEvent(Post event);
}
