package com.systemdesign.lld.socialnetwork.services;

import com.systemdesign.lld.socialnetwork.entities.Comment;
import com.systemdesign.lld.socialnetwork.entities.Post;
import com.systemdesign.lld.socialnetwork.observer.PostObserver;
import com.systemdesign.lld.socialnetwork.repositories.PostRepository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PostService {
    private final PostRepository comments = new PostRepository();
    private final List<PostObserver> observers = new CopyOnWriteArrayList<>();

    public void observe(PostObserver o) {
        observers.add(o);
    }

    public void add(Post post, Comment comment) {
        comments.append(post.id(), comment);
        observers.forEach(o -> o.onEvent(post));
    }

    public List<Comment> comments(long id) {
        return comments.read(id);
    }
}
