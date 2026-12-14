package com.systemdesign.lld.cricinfo;

import com.systemdesign.lld.cricinfo.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.cricinfo.enums.ExtraType;
import com.systemdesign.lld.cricinfo.enums.MatchStatus;
import com.systemdesign.lld.cricinfo.enums.PlayerRole;
import com.systemdesign.lld.cricinfo.enums.WicketType;
import com.systemdesign.lld.cricinfo.models.Ball;
import com.systemdesign.lld.cricinfo.models.Match;
import com.systemdesign.lld.cricinfo.models.Player;
import com.systemdesign.lld.cricinfo.models.Team;
import com.systemdesign.lld.cricinfo.models.Wicket;
import com.systemdesign.lld.cricinfo.observers.CommentaryDisplay;
import com.systemdesign.lld.cricinfo.observers.UserNotifier;
import com.systemdesign.lld.cricinfo.strategy.ODIFormatStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class CricketMatchTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("wideAndChase", CricketMatchTest::wideAndChase);
        run("allOutTie", CricketMatchTest::allOutTie);
        run("defendedScore", CricketMatchTest::defendedScore);
        run("table", CricketMatchTest::table);
        run("subscriptionSnapshot", CricketMatchTest::subscriptionSnapshot);
        run("parallelMatches", ConcurrencyDemo::parallelMatches);
        run("matchObservers", CricketMatchTest::matchObservers);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void wideAndChase() {
        var match = new Match("A", "B", 1);
        match.record(new Ball(1, false, false));
        if (!(match.scores().getFirst().balls() == 0)) {
            throw new AssertionError("match.scores().getFirst().balls()==0");
        }
        for (int i = 0; i < 6; i++) {
            match.record(new Ball(0, true, false));
        }
        if (!(match.scores().getFirst().overs().equals("1.0"))) {
            throw new AssertionError("match.scores().getFirst().overs().equals(\"1.0\")");
        }
        match.record(new Ball(2, true, false));
        if (!(match.result().orElseThrow().equals("B wins"))) {
            throw new AssertionError("match.result().orElseThrow().equals(\"B wins\")");
        }
        assertThrows(IllegalStateException.class, () -> match.record(new Ball(0, true, false)));
    }

    private static void allOutTie() {
        var match = new Match("A", "B", 4);
        for (int i = 0; i < 20; i++) {
            match.record(new Ball(0, true, true));
        }
        if (!(match.result().orElseThrow().equals("Tie"))) {
            throw new AssertionError("match.result().orElseThrow().equals(\"Tie\")");
        }
    }

    private static void defendedScore() {
        var match = new Match("A", "B", 1);
        for (int i = 0; i < 6; i++) {
            match.record(new Ball(1, true, false));
        }
        for (int i = 0; i < 6; i++) {
            match.record(new Ball(0, true, false));
        }
        if (!(match.result().orElseThrow().equals("A wins"))) {
            throw new AssertionError("match.result().orElseThrow().equals(\"A wins\")");
        }
        if (!(match.deliveries().size() == 12)) {
            throw new AssertionError("match.deliveries().size()==12");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void table() {
        var games = new CricInfoService();
        games.start("x", "A", "B", () -> 1);
        for (int i = 0; i < 6; i++) {
            games.ball("x", "M", "N", new Ball(0, true, false));
        }
        games.ball("x", "N", "M", new Ball(1, true, false));
        check(
                games.standings().get("B") == 2 && games.career("N").runs() == 1,
                "games.standings().get(\"B\")==2&&games.career(\"N\").runs()==1");
    }

    private static void subscriptionSnapshot() {
        var games = new CricInfoService();
        games.start("x", "A", "B", () -> 2);
        var n = new AtomicInteger();
        games.observe((id, scores) -> games.observe((key, score) -> n.incrementAndGet()));
        for (int i = 0; i < 2; i++) {
            games.ball("x", "A", "B", new Ball(0, true, false));
        }
        check(n.get() == 1, "n.get()==1");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void matchObservers() {
        var batter = new Player("Lee", PlayerRole.BATTER);
        var team = new Team("Green", List.of(batter));
        var format = new ODIFormatStrategy();
        var game = new Match(team.name(), "Blue", format.overs());
        var wide = Ball.of(1, ExtraType.WIDE, null);
        game.record(wide);
        check(
                game.status() == MatchStatus.LIVE && game.scores().getFirst().balls() == 0,
                "game.status()==MatchStatus.LIVE&&game.scores().getFirst().balls()==0");
        var service = new CricInfoService();
        var messages = new ArrayList<String>();
        service.observe(new CommentaryDisplay(messages::add));
        service.observe(new UserNotifier(messages::add));
        service.start("cup", team.name(), "Blue", format);
        var wicket = new Wicket(batter, WicketType.BOWLED);
        service.ball("cup", batter.name(), "Sam", Ball.of(0, ExtraType.NONE, wicket));
        check(
                service.career("Sam").wickets() == 1 && messages.size() == 2,
                "service.career(\"Sam\").wickets()==1&&messages.size()==2");
    }
}
