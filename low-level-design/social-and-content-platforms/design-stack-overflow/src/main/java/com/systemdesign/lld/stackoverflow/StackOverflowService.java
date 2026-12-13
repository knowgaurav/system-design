package com.systemdesign.lld.stackoverflow;

import com.systemdesign.lld.stackoverflow.entities.Answer;
import com.systemdesign.lld.stackoverflow.entities.Comment;
import com.systemdesign.lld.stackoverflow.entities.Event;
import com.systemdesign.lld.stackoverflow.entities.Post;
import com.systemdesign.lld.stackoverflow.entities.Question;
import com.systemdesign.lld.stackoverflow.entities.User;
import com.systemdesign.lld.stackoverflow.enums.EventType;
import com.systemdesign.lld.stackoverflow.enums.VoteType;
import com.systemdesign.lld.stackoverflow.observer.ReputationManager;
import com.systemdesign.lld.stackoverflow.strategy.SearchStrategy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Post tagged questions, contribute answers and rank them by acceptance, score and submission
 * order.
 */
public final class StackOverflowService {
    private final Map<Long, Question> questions = new TreeMap<>();
    private long sequence;

    public synchronized long ask(String author, String title, Set<String> tags) {
        if (author.isBlank() || title.isBlank()) {
            throw new IllegalArgumentException("Missing question details");
        }
        questions.put(++sequence, new Question(author, title, tags));
        return sequence;
    }

    public synchronized List<Long> tagged(String tag) {
        return questions.entrySet().stream()
                .filter(e -> e.getValue().tags.contains(tag))
                .map(Map.Entry::getKey)
                .toList();
    }

    private Question get(long id) {
        var question = questions.get(id);
        if (question == null) {
            throw new IllegalArgumentException("Unknown question");
        }
        return question;
    }

    public synchronized long answer(long id, String author, String text) {
        if (author.isBlank() || text.isBlank()) {
            throw new IllegalArgumentException("Missing answer details");
        }
        get(id).answers.put(++sequence, new Post(author, text, new HashMap<>()));
        return sequence;
    }

    public synchronized void vote(long id, long answer, String voter, int value) {
        Post post = get(id).answers.get(answer);
        if (post == null
                || voter.isBlank()
                || post.author.equals(voter)
                || value < -1
                || value > 1) {
            throw new IllegalArgumentException("Invalid vote");
        }
        reputation.onEvent(
                new Event(
                        post.author,
                        EventType.VOTE,
                        10 * (value - post.votes.getOrDefault(voter, 0))));
        if (value == 0) {
            post.votes.remove(voter);
        } else {
            post.votes.put(voter, value);
        }
    }

    public synchronized void accept(long id, long answer, String user) {
        var q = get(id);
        if (!q.author.equals(user) || !q.answers.containsKey(answer)) {
            throw new IllegalArgumentException("Invalid acceptance");
        }
        if (q.accepted != 0) {
            reputation.onEvent(new Event(q.answers.get(q.accepted).author, EventType.ACCEPT, -15));
        }
        q.accepted = answer;
        reputation.onEvent(new Event(q.answers.get(answer).author, EventType.ACCEPT, 15));
    }

    public synchronized List<Answer> answers(long id) {
        var q = get(id);
        return q.answers.entrySet().stream()
                .map(
                        e ->
                                new Answer(
                                        e.getKey(),
                                        e.getValue().author,
                                        e.getValue().text,
                                        e.getValue().score(),
                                        q.accepted == e.getKey()))
                .sorted(
                        Comparator.comparing(Answer::accepted)
                                .thenComparingInt(Answer::score)
                                .reversed()
                                .thenComparingLong(Answer::id))
                .toList();
    }

    private final ReputationManager reputation = new ReputationManager();
    private final Map<Long, List<String>> changes = new HashMap<>();

    public synchronized int points(String author) {
        return reputation.points(author);
    }

    public synchronized Set<String> badges(String user) {
        int n = points(user);
        return n >= 100
                ? Set.of("Contributor", "Expert")
                : n >= 10 ? Set.of("Contributor") : Set.of();
    }

    public synchronized void edit(long question, long target, String author, String text) {
        var q = get(question);
        if (text.isBlank()) {
            throw new IllegalArgumentException();
        }
        if (target == question && q.author.equals(author)) {
            remember(target, q.title);
            q.title = text;
            return;
        }
        var a = q.answers.get(target);
        if (a == null || !a.author.equals(author)) {
            throw new IllegalArgumentException("Wrong author");
        }
        remember(target, a.text);
        q.answers.put(target, new Post(author, text, a.votes));
    }

    private void remember(long id, String old) {
        changes.computeIfAbsent(id, k -> new ArrayList<>()).add(old);
    }

    public synchronized List<String> history(long id) {
        return List.copyOf(changes.getOrDefault(id, List.of()));
    }

    public synchronized List<Long> search(SearchStrategy strategy, String query) {
        return questions.entrySet().stream()
                .filter(e -> strategy.matches(e.getValue(), query))
                .map(Map.Entry::getKey)
                .toList();
    }

    private final Map<Long, List<Comment>> comments = new HashMap<>();

    public synchronized void comment(long q, Comment c) {
        get(q);
        comments.computeIfAbsent(q, k -> new ArrayList<>()).add(c);
    }

    public synchronized List<Comment> comments(long q) {
        return List.copyOf(comments.getOrDefault(q, List.of()));
    }

    public void vote(long question, long answer, User voter, VoteType type) {
        vote(
                question,
                answer,
                voter.name(),
                switch (type) {
                    case UP -> 1;
                    case DOWN -> -1;
                    case REMOVE -> 0;
                });
    }
}
