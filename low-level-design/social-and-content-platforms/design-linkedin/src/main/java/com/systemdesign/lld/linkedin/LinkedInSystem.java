package com.systemdesign.lld.linkedin;

import com.systemdesign.lld.linkedin.models.Profile;
import com.systemdesign.lld.linkedin.services.NewsFeedService;
import com.systemdesign.lld.linkedin.services.SearchService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Register profiles, search by skill, exchange invitations and recommend second-degree connections.
 */
public final class LinkedInSystem {
    private record Invite(String sender, String receiver) {}

    private final Map<String, Profile> profiles = new TreeMap<>();
    private final Map<String, Set<String>> connections = new HashMap<>();
    private final Set<Invite> pending = new HashSet<>();

    public synchronized void register(Profile profile) {
        if (profiles.putIfAbsent(profile.name(), profile) != null) {
            throw new IllegalArgumentException("Name in use");
        }
        connections.put(profile.name(), new HashSet<>());
    }

    private Set<String> contacts(String name) {
        var result = connections.get(name);
        if (result == null) {
            throw new IllegalArgumentException("Unknown profile");
        }
        return result;
    }

    public synchronized void invite(String sender, String receiver) {
        contacts(receiver);
        if (contacts(sender).contains(receiver)
                || sender.equals(receiver)
                || pending.contains(new Invite(receiver, sender))) {
            throw new IllegalArgumentException("Invalid invitation");
        }
        pending.add(new Invite(sender, receiver));
    }

    public synchronized void accept(String receiver, String sender) {
        if (!pending.remove(new Invite(sender, receiver))) {
            throw new IllegalStateException("Missing invitation");
        }
        contacts(sender).add(receiver);
        contacts(receiver).add(sender);
    }

    public synchronized List<Profile> search(String skill) {
        return profiles.values().stream().filter(p -> p.skills().contains(skill)).toList();
    }

    /** Rank second-degree contacts by the number of shared connections. */
    public synchronized List<String> suggest(String name) {
        var direct = contacts(name);
        Map<String, Integer> mutual = new HashMap<>();
        for (String friend : direct) {
            for (String other : contacts(friend)) {
                if (!other.equals(name) && !direct.contains(other)) {
                    mutual.merge(other, 1, Integer::sum);
                }
            }
        }
        return mutual.keySet().stream()
                .sorted(
                        Comparator.<String>comparingInt(mutual::get)
                                .reversed()
                                .thenComparing(s -> s))
                .toList();
    }

    private final Map<List<String>, Set<String>> endorsements = new HashMap<>();
    private final Map<String, List<String>> recommendations = new HashMap<>();
    private final Map<Set<String>, List<String>> messages = new HashMap<>();
    private final List<String> jobs = new ArrayList<>();
    private final Map<Integer, Set<String>> applicants = new HashMap<>();
    private final NewsFeedService news = new NewsFeedService();

    private void connected(String a, String b) {
        if (!contacts(a).contains(b)) {
            throw new IllegalArgumentException("Connect first");
        }
    }

    public synchronized int endorse(String author, String member, String skill) {
        connected(author, member);
        if (!profiles.get(member).skills().contains(skill)) {
            throw new IllegalArgumentException();
        }
        var users = endorsements.computeIfAbsent(List.of(member, skill), k -> new HashSet<>());
        users.add(author);
        return users.size();
    }

    public synchronized void recommend(String from, String to, String text) {
        connected(from, to);
        recommendations.computeIfAbsent(to, k -> new ArrayList<>()).add(from + " " + text);
    }

    public synchronized List<String> recommendations(String user) {
        return List.copyOf(recommendations.getOrDefault(user, List.of()));
    }

    public synchronized void send(String a, String b, String text) {
        connected(a, b);
        messages.computeIfAbsent(Set.of(a, b), k -> new ArrayList<>()).add(a + " " + text);
    }

    public synchronized List<String> conversation(String a, String b) {
        connected(a, b);
        return List.copyOf(messages.getOrDefault(Set.of(a, b), List.of()));
    }

    public synchronized int postJob(String owner, String role) {
        contacts(owner);
        jobs.add(owner + " " + role);
        return jobs.size() - 1;
    }

    public synchronized List<String> jobs() {
        return List.copyOf(jobs);
    }

    public synchronized boolean apply(int id, String user) {
        contacts(user);
        Objects.checkIndex(id, jobs.size());
        return applicants.computeIfAbsent(id, k -> new HashSet<>()).add(user);
    }

    public synchronized List<Profile> profiles(String text) {
        return SearchService.find(profiles.values(), text, Profile::name);
    }

    public NewsFeedService news() {
        return news;
    }
}
