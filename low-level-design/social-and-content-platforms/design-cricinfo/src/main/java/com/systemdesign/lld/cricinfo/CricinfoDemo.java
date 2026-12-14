package com.systemdesign.lld.cricinfo;

import com.systemdesign.lld.cricinfo.models.Ball;
import com.systemdesign.lld.cricinfo.observers.ScorecardDisplay;
import com.systemdesign.lld.cricinfo.strategy.T20FormatStrategy;

public final class CricinfoDemo {
    public static void main(String[] args) throws Exception {
        var games = new CricInfoService();
        games.observe(new ScorecardDisplay(System.out::println));
        games.start("A", "Red", "Blue", new T20FormatStrategy());
        games.ball("A", "Ali", "Tia", new Ball(4, true, false));
        System.out.println(games.feed("A"));
    }
}
