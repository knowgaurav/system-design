package com.systemdesign.lld.socialnetwork;

import java.util.List;

class Comment extends CommentableEntity {
    public Comment(User author, String content) {
        super(author, content);
    }

    public List<Comment> getReplies() {
        return getComments();
    }
}
