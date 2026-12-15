package com.systemdesign.lld.linkedin;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class LinkedInSystem {
    private static volatile LinkedInSystem instance;

    private final Map<String, Member> members = new ConcurrentHashMap<>();

    private final ConnectionService connectionService;
    private final NewsFeedService newsFeedService;
    private final SearchService searchService;

    private LinkedInSystem() {

        this.connectionService = new ConnectionService();
        this.newsFeedService = new NewsFeedService();
        this.searchService = new SearchService(members.values());
    }

    public static LinkedInSystem getInstance() {
        if (instance == null) {
            synchronized (LinkedInSystem.class) {
                if (instance == null) {
                    instance = new LinkedInSystem();
                }
            }
        }
        return instance;
    }

    public void registerMember(Member member) {
        members.put(member.getId(), member);
        System.out.println("New member registered: " + member.getName());
    }

    public Member getMemberById(String memberId) {
        return members.get(memberId);
    }

    public String sendConnectionRequest(Member from, Member to) {
        return connectionService.sendRequest(from, to);
    }

    public void acceptConnectionRequest(String requestId) {
        connectionService.acceptRequest(requestId);
    }

    public void rejectConnectionRequest(String requestId) {
        connectionService.rejectRequest(requestId);
    }

    public void createPost(String memberId, String content) {
        Member author = members.get(memberId);
        if (author == null) {
            System.out.println("Member not found: " + memberId);
            return;
        }
        Post post = new Post(author, content);
        newsFeedService.addPost(author, post);
        System.out.printf("%s created a new post.%n", author.getName());
    }

    public Post getLatestPostByMember(String memberId) {
        Member member = members.get(memberId);
        if (member == null) return null;
        List<Post> memberPosts = newsFeedService.getMemberPosts(member);
        if (memberPosts == null || memberPosts.isEmpty()) return null;
        return memberPosts.get(memberPosts.size() - 1);
    }

    public void viewNewsFeed(String memberId) {
        Member member = members.get(memberId);
        if (member == null) {
            System.out.println("Member not found: " + memberId);
            return;
        }
        System.out.println("\n--- News Feed for " + member.getName() + " ---");

        newsFeedService.displayFeedForMember(member, new ChronologicalSortStrategy());
    }

    public List<Member> searchMemberByName(String name) {
        return searchService.searchByName(name);
    }
}
