# Design Spotify

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Composite`, `Player State`, `Playback Strategy`, `Recommendations`

`Song`, `Album` and `Playlist` share `Playable`. `Player` loads the selected tracks into a queue. `PlayerState` interprets controls and `PlaybackStrategy` applies subscription rules.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-spotify#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Load a playlist, pause halfway through a song, then resume. The current track must survive the state transition. Skipping moves the queue index only if the user’s policy permits it.

**Trace the demo** · [MusicStreamingDemo](./src/main/java/com/systemdesign/lld/spotify/MusicStreamingDemo.java)

The album release triggers a subscriber notification. Later, a search for `love` finds *Digital Love*. Playback and search use different parts of the system.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate playback state and subscription tier?** | State answers what play or pause does now. The tier answers whether the listener may perform an action such as another skip. |
| **Why expose a shared Playable contract?** | A song can yield one track while an album or playlist yields several. The player needs only the resulting queue. |
| **What if someone edits a shared playlist during playback?** | Coordinate changes to the playlist and take a stable track list when loading it. The current index then remains meaningful during playback. |
| **How can radio extend playback?** | Use a seed track and listening history to rank related songs. Avoid immediately replaying the seed when filling the next part of the queue. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class SubscriptionTier {
        <<enumeration>>
        FREE
        PREMIUM
    }

    class Playable {
        <<interface>>
        +getTracks() List~Song~
    }

    class Song {
        -String id
        -String title
        -Artist artist
        -int durationInSeconds
        +getTracks() List~Song~
    }

    class Album {
        -String title
        -Artist artist
        -List~Song~ tracks
        +addTrack(Song song) void
        +getTracks() List~Song~
        +getArtist() Artist
    }

    class Playlist {
        -String name
        -List~Song~ tracks
        +addTrack(Song song) void
        +getTracks() List~Song~
    }

    class ArtistObserver {
        <<interface>>
        +update(Artist artist, Album newAlbum) void
    }

    class Subject {
        <<abstract>>
        -List~ArtistObserver~ observers
        +addObserver(ArtistObserver observer) void
        +removeObserver(ArtistObserver observer) void
        +notifyObservers(Artist artist, Album album) void
    }

    class Artist {
        -String id
        -String name
        -List~Album~ discography
        +releaseAlbum(Album album) void
    }

    class User {
        -String id
        -String name
        -PlaybackStrategy playbackStrategy
        -Set~Artist~ followedArtists
        +followArtist(Artist artist) void
        +update(Artist artist, Album newAlbum) void
    }

    class PlayerState {
        <<interface>>
        +play(Player player) void
        +pause(Player player) void
        +stop(Player player) void
        +next(Player player) void
    }

    class PlayingState {
        +play(Player player) void
        +pause(Player player) void
        +stop(Player player) void
        +next(Player player) void
    }

    class PausedState {
        +play(Player player) void
        +pause(Player player) void
        +stop(Player player) void
        +next(Player player) void
    }

    class StoppedState {
        +play(Player player) void
        +pause(Player player) void
        +stop(Player player) void
        +next(Player player) void
    }

    class Player {
        -PlayerState state
        -List~Song~ Queue
        -int currentIndex
        -User currentUser
        +load(Playable playable, User user) void
        +playCurrentSongInQueue() void
        +clickPlay() void
        +clickPause() void
        +clickNext() void
        +advanceToNextSong() void
        +changeState(PlayerState state) void
        +hasQueue() boolean
    }

    class PlaybackStrategy {
        <<interface>>
        +play(Song song, Player player) void
        +getStrategy(SubscriptionTier tier, int songsPlayed) PlaybackStrategy
    }

    class FreePlaybackStrategy {
        -int songsPlayed
        +play(Song song, Player player) void
    }

    class PremiumPlaybackStrategy {
        +play(Song song, Player player) void
    }

    class RecommendationStrategy {
        <<interface>>
        +recommend(List~Song~ allSongs) List~Song~
    }

    class SimpleRecommendationStrategy {
        +recommend(List~Song~ allSongs) List~Song~
    }

    class SearchService {
        +searchSongsByTitle(List~Song~ songs, String query) List~Song~
        +searchArtistsByName(List~Artist~ artists, String query) List~Artist~
    }

    class RecommendationService {
        -RecommendationStrategy strategy
        +setStrategy(RecommendationStrategy strategy) void
        +generateRecommendations(List~Song~ allSongs) List~Song~
    }

    class MusicStreamingSystem {
        -MusicStreamingSystem instance
        -Map~String, User~ users
        -Map~String, Song~ songs
        -Map~String, Artist~ artists
        -Player player
        -SearchService searchService
        -RecommendationService recommendationService
        +getInstance() MusicStreamingSystem
        +registerUser(User user) void
        +addSong(String id, String title, String artistId, int duration) Song
        +addArtist(Artist artist) void
        +searchSongsByTitle(String title) List~Song~
        +searchArtistsByName(String name) List~Artist~
        +getSongRecommendations() List~Song~
        +getPlayer() Player
    }

    Playable <|.. Song
    Playable <|.. Album
    Playable <|.. Playlist
    Subject <|-- Artist
    ArtistObserver <|.. User
    PlayerState <|.. PlayingState
    PlayerState <|.. PausedState
    PlayerState <|.. StoppedState
    PlaybackStrategy <|.. FreePlaybackStrategy
    PlaybackStrategy <|.. PremiumPlaybackStrategy
    RecommendationStrategy <|.. SimpleRecommendationStrategy
    Album o--> Song
    Album --> Artist
    Playlist o--> Song
    Song --> Artist
    Artist o--> Album
    Subject o--> ArtistObserver
    User --> PlaybackStrategy
    User --> Artist : follows
    Player o--> PlayerState
    Player --> User
    Player o--> Song
    RecommendationService o--> RecommendationStrategy
    MusicStreamingSystem *--> User
    MusicStreamingSystem *--> Song
    MusicStreamingSystem *--> Artist
    MusicStreamingSystem *--> Player
    MusicStreamingSystem *--> SearchService
    MusicStreamingSystem *--> RecommendationService
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Copy a playlist | $O(N)$ | $O(N)$ | N song references in the playback queue. |
| Read the current song | $O(1)$ | $O(1)$ | Indexed access in an array-backed queue. |

---

## Project Layout

```text
design-spotify/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/spotify/
    │   ├── enums/
    │   │   └── SubscriptionTier.java                  # FREE, PREMIUM
    │   ├── models/
    │   │   ├── Album.java                             # Playable · addTrack()
    │   │   ├── Artist.java                            # Subject · releaseAlbum()
    │   │   ├── Playable.java                          # getTracks()
    │   │   ├── Player.java                            # load(), playCurrentSongInQueue()
    │   │   ├── Playlist.java                          # Playable · addTrack()
    │   │   ├── Song.java                              # id, title, artist, durationInSeconds
    │   │   └── User.java                              # followArtist(), update()
    │   ├── observer/
    │   │   ├── ArtistObserver.java                    # update()
    │   │   └── Subject.java                           # addObserver(), removeObserver()
    │   ├── services/
    │   │   ├── RecommendationService.java             # generateRecommendations()
    │   │   └── SearchService.java                     # searchSongsByTitle(), searchArtistsByName()
    │   ├── states/
    │   │   ├── PausedState.java                       # PlayerState · play(), pause()
    │   │   ├── PlayerState.java                       # play(), pause()
    │   │   ├── PlayingState.java                      # PlayerState · play(), next()
    │   │   └── StoppedState.java                      # PlayerState · play(), pause()
    │   ├── strategies/
    │   │   ├── playback/
    │   │   │   ├── FreePlaybackStrategy.java          # PlaybackStrategy · play()
    │   │   │   ├── PlaybackStrategy.java              # play()
    │   │   │   └── PremiumPlaybackStrategy.java       # PlaybackStrategy · play()
    │   │   └── recommendation/
    │   │       ├── recommendation                     # Recommend from the song catalog
    │   │       └── SimpleRecommendationStrategy.java  # RecommendationStrategy · recommend()
    │   ├── MusicStreamingDemo.java                    # Run the course scenarios
    │   └── MusicStreamingSystem.java                  # registerUser(), addSong()
    └── test/java/com/systemdesign/lld/spotify/
        └── MusicPlayerTest.java                       # Playlist order and track identity
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [SubscriptionTier.java](./src/main/java/com/systemdesign/lld/spotify/enums/SubscriptionTier.java) |
| `models` | [Album.java](./src/main/java/com/systemdesign/lld/spotify/models/Album.java) · [Artist.java](./src/main/java/com/systemdesign/lld/spotify/models/Artist.java) · [Playable.java](./src/main/java/com/systemdesign/lld/spotify/models/Playable.java) · [Player.java](./src/main/java/com/systemdesign/lld/spotify/models/Player.java) · [Playlist.java](./src/main/java/com/systemdesign/lld/spotify/models/Playlist.java) · [Song.java](./src/main/java/com/systemdesign/lld/spotify/models/Song.java) · [User.java](./src/main/java/com/systemdesign/lld/spotify/models/User.java) |
| `observer` | [ArtistObserver.java](./src/main/java/com/systemdesign/lld/spotify/observer/ArtistObserver.java) · [Subject.java](./src/main/java/com/systemdesign/lld/spotify/observer/Subject.java) |
| `services` | [RecommendationService.java](./src/main/java/com/systemdesign/lld/spotify/services/RecommendationService.java) · [SearchService.java](./src/main/java/com/systemdesign/lld/spotify/services/SearchService.java) |
| `states` | [PausedState.java](./src/main/java/com/systemdesign/lld/spotify/states/PausedState.java) · [PlayerState.java](./src/main/java/com/systemdesign/lld/spotify/states/PlayerState.java) · [PlayingState.java](./src/main/java/com/systemdesign/lld/spotify/states/PlayingState.java) · [StoppedState.java](./src/main/java/com/systemdesign/lld/spotify/states/StoppedState.java) |
| `strategies/playback` | [FreePlaybackStrategy.java](./src/main/java/com/systemdesign/lld/spotify/strategies/playback/FreePlaybackStrategy.java) · [PlaybackStrategy.java](./src/main/java/com/systemdesign/lld/spotify/strategies/playback/PlaybackStrategy.java) · [PremiumPlaybackStrategy.java](./src/main/java/com/systemdesign/lld/spotify/strategies/playback/PremiumPlaybackStrategy.java) |
| `strategies/recommendation` | [recommendation](./src/main/java/com/systemdesign/lld/spotify/strategies/recommendation/recommendation) · [SimpleRecommendationStrategy.java](./src/main/java/com/systemdesign/lld/spotify/strategies/recommendation/SimpleRecommendationStrategy.java) |
| Main | [MusicStreamingDemo.java](./src/main/java/com/systemdesign/lld/spotify/MusicStreamingDemo.java) · [MusicStreamingSystem.java](./src/main/java/com/systemdesign/lld/spotify/MusicStreamingSystem.java) |
| Local test | [MusicPlayerTest.java](./src/test/java/com/systemdesign/lld/spotify/MusicPlayerTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-spotify#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-spotify#5-run-and-test)

The course stores `RecommendationStrategy` in the extensionless file `strategies/recommendation/recommendation`. The command below gives a temporary copy a Java filename for compilation.

From this folder, run the local check for **playlist order and track identity** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
cp src/main/java/com/systemdesign/lld/spotify/strategies/recommendation/recommendation "$classes/RecommendationStrategy.java"
printf '%s\n' "$classes/RecommendationStrategy.java" >> "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.spotify.MusicPlayerTest
java -cp "$classes" com.systemdesign.lld.spotify.MusicStreamingDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Playlist order and track identity

--- Observer Pattern Demo ---
[System] Artist Daft Punk has released a new album: Discovery
[Notification for Bob] Your followed artist Daft Punk just released a new album: Discovery!

--- Strategy Pattern (Free vs Premium) & State Pattern (Player) Demo ---
Loaded 4 tracks for user Alice.
Starting playback.
Free User is now playing: 'One More Time' by Daft Punk
Free User is now playing: 'Aerodynamic' by Daft Punk
Pausing playback.
Resuming playback.
Free User is now playing: 'Digital Love' by Daft Punk

>>> Playing Advertisement: 'Buy Spotify Premium for ad-free music!' <<<

Free User is now playing: 'Radioactive' by Daft Punk

--- Premium User Experience ---
Loaded 4 tracks for user Bob.
Starting playback.
Premium User is now playing: 'One More Time' by Daft Punk
Premium User is now playing: 'Aerodynamic' by Daft Punk

--- Composite Pattern Demo ---
Loaded 2 tracks for user Bob.
Starting playback.
Premium User is now playing: 'Digital Love' by Daft Punk
Premium User is now playing: 'One More Time' by Daft Punk

--- Search and Recommendation Service Demo ---
Search results for 'love': ['Digital Love' by Daft Punk]
Artist search for 'daft': [Daft Punk]
Generating recommendations...
Your daily recommendations: ['Aerodynamic' by Daft Punk, 'Digital Love' by Daft Punk, 'One More Time' by Daft Punk, 'Radioactive' by Daft Punk]
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-spotify#6-concurrency-and-thread-safety)

Creating one streaming service does not serialize player commands. A skip and a pause can race on the current track, playback state and position.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void clickPlay() { state.play(this); }
public synchronized void clickPause() { state.pause(this); }
public synchronized void clickNext() { state.next(this); }
```

```java
class Playlist implements Playable {
    private final String name;
    private final List<Song> tracks = new ArrayList<>();

    public synchronized void addTrack(Song song) {
        tracks.add(song);
    }

    @Override
    public synchronized List<Song> getTracks() {

        return new ArrayList<>(tracks);
    }
}
```

```java
abstract class Subject {
    private final List<ArtistObserver> observers = new ArrayList<>();

    public synchronized void addObserver(ArtistObserver observer) {
        observers.add(observer);
    }

    public synchronized void removeObserver(ArtistObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(Artist artist, Album album) {
        List<ArtistObserver> snapshot;
        synchronized (this) {
            snapshot = new ArrayList<>(observers);
        }
        for (ArtistObserver observer : snapshot) {
            observer.update(artist, album);
        }
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-spotify#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Collaborative Playlists</summary>

```java
class CollaborativePlaylist extends Playlist {
    private final Set<String> editorIds = new HashSet<>();
    private final Map<Song, String> addedBy = new HashMap<>();

    public void addEditor(String userId) { editorIds.add(userId); }

    public synchronized void addTrack(Song song, String userId) {
        if (!editorIds.contains(userId)) {
            throw new IllegalStateException(userId + " cannot edit this playlist");
        }
        super.addTrack(song);
        addedBy.put(song, userId);
    }
}
```

</details>

<details>
<summary>Personalized Radio Queue</summary>

```java
class RadioRecommendationStrategy implements RecommendationStrategy {
    private final Song seed;

    public RadioRecommendationStrategy(Song seed) { this.seed = seed; }

    @Override
    public List<Song> recommend(List<Song> allSongs) {

        return allSongs.stream()
            .filter(s -> s.getArtist().equals(seed.getArtist()) && !s.equals(seed))
            .limit(10)
            .collect(Collectors.toList());
    }
}

class RadioQueue {
    private final RadioRecommendationStrategy strategy;
    private final List<Song> catalog;
    private final Queue<Song> upcoming = new LinkedList<>();

    public RadioQueue(RadioRecommendationStrategy strategy, List<Song> catalog) {
        this.strategy = strategy;
        this.catalog = catalog;
    }

    public Song next() {
        if (upcoming.size() < 3) {
            upcoming.addAll(strategy.recommend(catalog));
        }
        return upcoming.poll();
    }
}
```

</details>
