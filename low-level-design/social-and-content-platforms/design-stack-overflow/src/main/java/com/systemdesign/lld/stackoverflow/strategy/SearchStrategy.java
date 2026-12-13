package com.systemdesign.lld.stackoverflow;

import java.util.List;

interface SearchStrategy {
    List<Question> filter(List<Question> questions);
}
