package com.systemdesign.lld.linkedin.services;

import com.systemdesign.lld.linkedin.enums.NotificationType;
import com.systemdesign.lld.linkedin.models.Comment;
import com.systemdesign.lld.linkedin.models.Like;
import com.systemdesign.lld.linkedin.models.NewsFeed;
import com.systemdesign.lld.linkedin.models.Notification;
import com.systemdesign.lld.linkedin.models.Post;
import com.systemdesign.lld.linkedin.observer.NotificationObserver;
import com.systemdesign.lld.linkedin.observer.Subject;
import com.systemdesign.lld.linkedin.strategy.FeedSortingStrategy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class NewsFeedService {
    private final Map<Long, Post> posts = new TreeMap<>();
    private final Set<Like> likes = new HashSet<>();
    private final Subject events = new Subject();

    public void observe(NotificationObserver listener) {
        events.observe(listener);
    }

    public synchronized long publish(String author, String text) {
        long id = posts.size() + 1L;
        posts.put(id, new Post(id, author, text));
        return id;
    }

    public void like(long id, String member) {
        Post p;
        synchronized (this) {
            p = posts.get(id);
            if (p == null) {
                throw new IllegalArgumentException();
            }
            if (!likes.add(new Like(id, member))) {
                return;
            }
        }
        events.send(new Notification(p.author(), NotificationType.LIKE, member));
    }

    public synchronized int likes(long id) {
        return (int) likes.stream().filter(l -> l.post() == id).count();
    }

    public synchronized List<Post> search(String text) {
        return SearchService.find(posts.values(), text, Post::text);
    }

    public synchronized NewsFeed feed(FeedSortingStrategy order) {
        return new NewsFeed(posts.values().stream().sorted(order).toList());
    }

    private final Map<Long, List<Comment>> replies = new HashMap<>();

    public void reply(long id, Comment comment) {
        Post p;
        synchronized (this) {
            p = posts.get(id);
            if (p == null) {
                throw new IllegalArgumentException("Missing post");
            }
            replies.computeIfAbsent(id, k -> new ArrayList<>()).add(comment);
        }
        events.send(new Notification(p.author(), NotificationType.COMMENT, comment.user()));
    }

    public synchronized List<Comment> replies(long id) {
        return List.copyOf(replies.getOrDefault(id, List.of()));
    }
}
