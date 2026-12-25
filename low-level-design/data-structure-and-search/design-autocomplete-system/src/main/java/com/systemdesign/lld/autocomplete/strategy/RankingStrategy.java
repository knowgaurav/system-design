package com.systemdesign.lld.autocomplete;

import java.util.List;

interface RankingStrategy {
    List<Suggestion> rank(List<Suggestion> suggestions);
}
