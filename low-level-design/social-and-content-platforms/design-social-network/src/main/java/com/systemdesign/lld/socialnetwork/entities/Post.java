package com.systemdesign.lld.socialnetwork;

class Post extends CommentableEntity {
    public Post(User author, String content) {
        super(author, content);
    }
}
