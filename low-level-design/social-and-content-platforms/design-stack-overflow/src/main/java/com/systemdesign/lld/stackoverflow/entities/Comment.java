package com.systemdesign.lld.stackoverflow;

import java.util.UUID;

class Comment extends Content {
    public Comment(String body, User author) {
        super(UUID.randomUUID().toString(), body, author);
    }
}
