package com.systemdesign.lld.linkedin;

import java.util.List;

interface FeedSortingStrategy {
    List<Post> sort(List<Post> posts);
}
