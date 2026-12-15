package com.systemdesign.lld.spotify;

import com.systemdesign.lld.spotify.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.spotify.enums.SubscriptionTier;
import com.systemdesign.lld.spotify.models.Album;
import com.systemdesign.lld.spotify.models.Artist;
import com.systemdesign.lld.spotify.models.Player;
import com.systemdesign.lld.spotify.models.Playlist;
import com.systemdesign.lld.spotify.models.Song;
import com.systemdesign.lld.spotify.models.User;
import com.systemdesign.lld.spotify.services.RecommendationService;
import com.systemdesign.lld.spotify.services.SearchService;
import com.systemdesign.lld.spotify.states.PlayingState;
import com.systemdesign.lld.spotify.strategies.recommendation.SimpleRecommendationStrategy;

import java.util.ArrayList;
import java.util.List;

public final class MusicPlayerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("crossTrackBoundary", MusicPlayerTest::crossTrackBoundary);
        run("queueSnapshot", MusicPlayerTest::queueSnapshot);
        run("advancePastEnd", MusicPlayerTest::advancePastEnd);
        run("collaborators", MusicPlayerTest::collaborators);
        run("radio", MusicPlayerTest::radio);
        run("sharedPlaylist", ConcurrencyDemo::sharedPlaylist);
        run("releasesAndRadio", MusicPlayerTest::releasesAndRadio);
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

    private static void crossTrackBoundary() {
        var player = new Player();
        player.add("Mix", new Song("One", "A", 60));
        player.add("Mix", new Song("Two", "B", 90));
        player.play("Mix");
        player.advance(64);
        if (!(player.current().orElseThrow().title().equals("Two") && player.elapsed() == 4)) {
            throw new AssertionError(
                    "player.current().orElseThrow().title().equals(\"Two\")&&player.elapsed()==4");
        }
        player.pause();
        player.advance(20);
        if (!(player.elapsed() == 4)) {
            throw new AssertionError("player.elapsed()==4");
        }
        player.resume();
        player.advance(86);
        if (!(player.current().isEmpty())) {
            throw new AssertionError("player.current().isEmpty()");
        }
    }

    private static void queueSnapshot() {
        var player = new Player();
        var track = new Song("One", "A", 30);
        player.add("List", track);
        player.play("List");
        player.add("List", track);
        player.skip();
        if (!(player.current().isEmpty())) {
            throw new AssertionError("player.current().isEmpty()");
        }
        assertThrows(IllegalArgumentException.class, () -> player.play("missing"));
    }

    private static void advancePastEnd() {
        var player = new Player();
        player.add("Mix", new Song("One", "A", 10));
        player.add("Mix", new Song("Two", "A", 20));
        player.play("Mix");
        player.advance(100);
        if (!(player.current().isEmpty() && player.elapsed() == 0)) {
            throw new AssertionError("player.current().isEmpty()&&player.elapsed()==0");
        }
        assertThrows(IllegalArgumentException.class, () -> player.advance(-1));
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

    private static void collaborators() {
        var mix = new Playlist("A");
        var song = new Song("One", "Duo", 10);
        assertThrows(IllegalArgumentException.class, () -> mix.add("B", song));
        mix.invite("A", "B");
        mix.add("B", song);
        check(mix.songs().size() == 1, "mix.songs().size()==1");
    }

    private static void radio() {
        var player = new Player();
        var seed = new Song("One", "Duo", 30);
        var next = new Song("Two", "Duo", 50);
        player.add("A", seed);
        player.listen("A");
        player.radio(
                seed,
                List.of(new Song("Other", "B", 20), next, seed),
                new SimpleRecommendationStrategy());
        check(
                player.current().orElseThrow().equals(next),
                "player.current().orElseThrow().equals(next)");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void releasesAndRadio() {
        var artist = new Artist();
        var releases = new ArrayList<Song>();
        artist.follow(releases::add);
        var first = new Song("Dawn", "Sam", 180);
        var second = new Song("Dusk", "Sam", 150);
        artist.release(first);
        artist.release(second);
        var album = new Album("Sky", releases);
        check(
                new SearchService().search(album, "dusk").equals(List.of(second)),
                "new SearchService().search(album,\"dusk\").equals(List.of(second))");
        var system = new MusicStreamingSystem(new User("Ana", SubscriptionTier.PREMIUM));
        system.play(album);
        check(
                system.state() instanceof PlayingState && system.skip(),
                "system.state() instanceof PlayingState&&system.skip()");
        var player = new Player();
        new RecommendationService(new SimpleRecommendationStrategy()).start(player, first, album);
        check(
                player.current().orElseThrow().equals(second),
                "player.current().orElseThrow().equals(second)");
    }
}
