package com.systemdesign.lld.cricinfo;

interface MatchObserver {
    void update(Match match, Ball lastBall);
}
