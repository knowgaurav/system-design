package com.systemdesign.lld.socialnetwork;

import com.systemdesign.lld.socialnetwork.entities.Post;
import com.systemdesign.lld.socialnetwork.repositories.UserRepository;
import com.systemdesign.lld.socialnetwork.services.NewsFeedService;
import com.systemdesign.lld.socialnetwork.services.UserService;
import com.systemdesign.lld.socialnetwork.strategy.ChronologicalStrategy;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

/** A pull-based timeline over directed follow relationships. */
public final class SocialNetworkFacade {
    private final Map<String, Set<String>> following = new HashMap<>();
    private final NavigableMap<Long, Post> posts = new TreeMap<>();
    private final Map<Long, Set<String>> likes = new HashMap<>();
    private long sequence;

    public synchronized void follow(String user, String author) {
        if (user.isBlank() || author.isBlank() || user.equals(author)) {
            throw new IllegalArgumentException("Invalid follow");
        }
        following.computeIfAbsent(user, k -> new HashSet<>()).add(author);
    }

    public synchronized void unfollow(String user, String author) {
        if (following.containsKey(user)) {
            following.get(user).remove(author);
        }
    }

    public synchronized long publish(String author, String text) {
        if (author.isBlank() || text.isBlank()) {
            throw new IllegalArgumentException("Invalid post");
        }
        posts.put(++sequence, new Post(sequence, author, text, 0));
        return sequence;
    }

    public synchronized void like(String user, long id) {
        if (user.isBlank()
                || !posts.containsKey(id)
                || audiences.containsKey(id) && !visible(user, posts.get(id))) {
            throw new IllegalArgumentException("Invalid like");
        }
        likes.computeIfAbsent(id, k -> new HashSet<>()).add(user);
    }

    public synchronized List<Post> feed(String user, int limit) {
        var authors = following.getOrDefault(user, Set.of());
        return posts.descendingMap().values().stream()
                .filter(p -> visible(user, p))
                .limit(limit)
                .map(
                        p ->
                                new Post(
                                        p.id(),
                                        p.author(),
                                        p.text(),
                                        likes.getOrDefault(p.id(), Set.of()).size()))
                .toList();
    }

    private final Map<Long, String> audiences = new HashMap<>();
    private final UserService friends = new UserService();
    private final UserRepository groups = new UserRepository();

    public synchronized void invite(String a, String b) {
        friends.invite(a, b);
    }

    public synchronized void accept(String b, String a) {
        friends.accept(b, a);
        follow(a, b);
        follow(b, a);
    }

    public synchronized void join(String group, String user) {
        groups.join(group, user);
    }

    public synchronized long post(String author, String text, String audience) {
        if (!Set.of("public", "friends", "private").contains(audience)
                && !groups.member(audience, author)) {
            throw new IllegalArgumentException("Join first");
        }
        long id = publish(author, text);
        audiences.put(id, audience);
        return id;
    }

    public synchronized long page(String page, String text) {
        return post(page, text, "public");
    }

    private boolean visible(String user, Post post) {
        if (user.equals(post.author())) {
            return true;
        }
        return switch (audiences.getOrDefault(post.id(), "followers")) {
            case "public" -> true;
            case "private" -> false;
            case "friends" -> friends.connected(user, post.author());
            case "followers" -> following.getOrDefault(user, Set.of()).contains(post.author());
            default -> groups.member(audiences.get(post.id()), user);
        };
    }

    public synchronized List<Post> ranked(String user, int limit) {
        return new NewsFeedService()
                .rank(
                        feed(user, Integer.MAX_VALUE),
                        Comparator.comparingInt(Post::likes)
                                .reversed()
                                .thenComparing(new ChronologicalStrategy()),
                        limit);
    }
}
