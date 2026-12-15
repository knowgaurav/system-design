# Design Spotify

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Playlist snapshots, playback queue

Build named playlists and simulate play, pause, resume and skip using elapsed seconds.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class MusicStreamingDemo {
        +main()
    }
    class Song {
        +songs()
    }
    class Player {
        +add()
        +play()
        +pause()
        +resume()
    }
    class Playlist {
        +invite()
        +add()
        +songs()
    }
    class MusicStreamingSystem {
        +play()
        +skip()
        +state()
    }
    class Artist {
        +follow()
        +unfollow()
        +release()
    }
    class PlayingState {
        +name()
        +allows()
    }
    class RecommendationService {
        +start()
    }
    MusicStreamingDemo ..> Song
    MusicStreamingDemo ..> Playlist
    Player ..> Song
    Player ..> PlayingState
    Playlist ..> Song
    MusicStreamingSystem ..> Song
    MusicStreamingSystem ..> Player
    Artist ..> Song
    RecommendationService ..> Song
    RecommendationService ..> Player
```

### Rules and scope

Playback copies the playlist into a queue. Playlist edits affect the next playback session. A single time advance can cross several tracks. The example uses metadata only.

## Complexity and Trade-offs

Starting N tracks costs O(N) time and space. Advancing costs O(1 + K) for K completed tracks, independent of the number of elapsed seconds.

## Extensions

Collaborative playlists, artist subscriptions, listening history and personalized radio.

Radio favors artists heard most often and skips the seed track. It queues a finite metadata-only playlist for deterministic playback.

## Concurrency and Thread Safety

Edits and player transitions use the player monitor. Artist callbacks iterate a copy-on-write set. Radio selection reads a stable snapshot of plays.

## Test Coverage

- **Behavior**  [`crossTrackBoundary`](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java), [`queueSnapshot`](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java), [`advancePastEnd`](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java), [`collaborators`](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java), [`radio`](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java), [`releasesAndRadio`](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java)
- **Concurrency**  [`sharedPlaylist`](./src/main/java/com/systemdesign/lld/spotify/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`MusicStreamingDemo.java`](./src/main/java/com/systemdesign/lld/spotify/MusicStreamingDemo.java)
- [`MusicStreamingSystem.java`](./src/main/java/com/systemdesign/lld/spotify/MusicStreamingSystem.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/spotify/concurrency/ConcurrencyDemo.java)

**enums**

- [`SubscriptionTier.java`](./src/main/java/com/systemdesign/lld/spotify/enums/SubscriptionTier.java)

**models**

- [`Album.java`](./src/main/java/com/systemdesign/lld/spotify/models/Album.java)
- [`Artist.java`](./src/main/java/com/systemdesign/lld/spotify/models/Artist.java)
- [`Playable.java`](./src/main/java/com/systemdesign/lld/spotify/models/Playable.java)
- [`Player.java`](./src/main/java/com/systemdesign/lld/spotify/models/Player.java)
- [`Playlist.java`](./src/main/java/com/systemdesign/lld/spotify/models/Playlist.java)
- [`Song.java`](./src/main/java/com/systemdesign/lld/spotify/models/Song.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/spotify/models/User.java)

**observer**

- [`ArtistObserver.java`](./src/main/java/com/systemdesign/lld/spotify/observer/ArtistObserver.java)
- [`Subject.java`](./src/main/java/com/systemdesign/lld/spotify/observer/Subject.java)

**services**

- [`RecommendationService.java`](./src/main/java/com/systemdesign/lld/spotify/services/RecommendationService.java)
- [`SearchService.java`](./src/main/java/com/systemdesign/lld/spotify/services/SearchService.java)

**states**

- [`PausedState.java`](./src/main/java/com/systemdesign/lld/spotify/states/PausedState.java)
- [`PlayerState.java`](./src/main/java/com/systemdesign/lld/spotify/states/PlayerState.java)
- [`PlayingState.java`](./src/main/java/com/systemdesign/lld/spotify/states/PlayingState.java)
- [`StoppedState.java`](./src/main/java/com/systemdesign/lld/spotify/states/StoppedState.java)

**strategies/playback**

- [`FreePlaybackStrategy.java`](./src/main/java/com/systemdesign/lld/spotify/strategies/playback/FreePlaybackStrategy.java)
- [`PlaybackStrategy.java`](./src/main/java/com/systemdesign/lld/spotify/strategies/playback/PlaybackStrategy.java)
- [`PremiumPlaybackStrategy.java`](./src/main/java/com/systemdesign/lld/spotify/strategies/playback/PremiumPlaybackStrategy.java)

**strategies/recommendation**

- [`SimpleRecommendationStrategy.java`](./src/main/java/com/systemdesign/lld/spotify/strategies/recommendation/SimpleRecommendationStrategy.java)
- [`recommendation.java`](./src/main/java/com/systemdesign/lld/spotify/strategies/recommendation/recommendation.java)

**tests**

- [`MusicPlayerTest.java`](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.spotify.MusicPlayerTest
java -cp out com.systemdesign.lld.spotify.MusicStreamingDemo
java -cp out com.systemdesign.lld.spotify.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] crossTrackBoundary
  [PASS] queueSnapshot
  [PASS] advancePastEnd
  [PASS] collaborators
  [PASS] radio
  [PASS] sharedPlaylist
  [PASS] releasesAndRadio
Results: 7 passed, 0 failed
[Song[title=North, artist=Duo, seconds=90]]
Verified sharedPlaylist
```
