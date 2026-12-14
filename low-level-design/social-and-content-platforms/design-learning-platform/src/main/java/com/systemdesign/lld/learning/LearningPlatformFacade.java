package com.systemdesign.lld.learning;

import com.systemdesign.lld.learning.composite.Course;
import com.systemdesign.lld.learning.composite.Quiz;
import com.systemdesign.lld.learning.entities.Enrollment;
import com.systemdesign.lld.learning.observers.ProgressObserver;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Publish a course with an ordered syllabus, enroll learners and resume at the first unfinished
 * lesson.
 */
public final class LearningPlatformFacade {

    private final Map<String, Course> catalog = new TreeMap<>();
    private final Map<Enrollment, Set<String>> progress = new HashMap<>();

    public synchronized void publish(Course course) {
        if (catalog.putIfAbsent(course.title(), course) != null) {
            throw new IllegalArgumentException("Duplicate course");
        }
    }

    public synchronized void enroll(String student, String title) {
        if (student.isBlank() || !catalog.containsKey(title)) {
            throw new IllegalArgumentException("Invalid enrollment");
        }
        if (!requirements.getOrDefault(title, Set.of()).stream()
                .allMatch(t -> issued.contains(new Enrollment(student, t)))) {
            throw new IllegalStateException("Missing prerequisite");
        }
        progress.computeIfAbsent(new Enrollment(student, title), k -> new HashSet<>());
    }

    private Set<String> completed(String student, String title) {
        var lessons = progress.get(new Enrollment(student, title));
        if (lessons == null) {
            throw new IllegalStateException("Enroll first");
        }
        return lessons;
    }

    public void complete(String student, String title, String lesson) {
        complete(student, title, lesson, false);
    }

    private void complete(String student, String title, String lesson, boolean graded) {
        boolean notify;
        synchronized (this) {
            if (!graded && quizzes.containsKey(List.of(title, lesson))) {
                throw new IllegalStateException("Quiz required");
            }
            var done = completed(student, title);
            if (!catalog.get(title).lessons().contains(lesson)) {
                throw new IllegalArgumentException("Unknown lesson");
            }
            done.add(lesson);
            notify =
                    done.size() == catalog.get(title).lessons().size()
                            && issued.add(new Enrollment(student, title));
        }
        if (notify) {
            for (var o : observers) {
                o.completed(student, title);
            }
        }
    }

    public synchronized double percent(String student, String title) {
        return 100.0 * completed(student, title).size() / catalog.get(title).lessons().size();
    }

    public synchronized Optional<String> next(String student, String title) {
        var done = completed(student, title);
        return catalog.get(title).lessons().stream().filter(l -> !done.contains(l)).findFirst();
    }

    private final Set<Enrollment> issued = new HashSet<>();
    private final Map<String, Set<String>> requirements = new HashMap<>();
    private final Map<List<String>, Quiz> quizzes = new ConcurrentHashMap<>();
    private final List<ProgressObserver> observers = new CopyOnWriteArrayList<>();
    private final Map<String, Map<String, Review>> reviews = new HashMap<>();

    public record Review(int stars, String comment) {}

    public void observe(ProgressObserver o) {
        observers.add(o);
    }

    public synchronized void require(String title, String prerequisite) {
        if (!catalog.containsKey(prerequisite)
                || !catalog.containsKey(title)
                || title.equals(prerequisite)
                || progress.keySet().stream().anyMatch(e -> e.course().equals(title))) {
            throw new IllegalArgumentException();
        }
        for (String p = prerequisite; p != null; ) {
            if (p.equals(title)) {
                throw new IllegalArgumentException();
            }
            p = requirements.getOrDefault(p, Set.of()).stream().findFirst().orElse(null);
        }
        requirements.put(title, Set.of(prerequisite));
    }

    public synchronized void quiz(String title, Quiz quiz) {
        if (!catalog.get(title).lessons().contains(quiz.name())) {
            throw new IllegalArgumentException();
        }
        quizzes.put(List.of(title, quiz.name()), quiz);
    }

    public boolean submit(String user, String title, String lesson, List<String> answers) {
        if (!quizzes.get(List.of(title, lesson)).passes(answers)) {
            return false;
        }
        complete(user, title, lesson, true);
        return true;
    }

    public synchronized Optional<String> certificate(String user, String title) {
        return issued.contains(new Enrollment(user, title))
                ? Optional.of(user + " completed " + title)
                : Optional.empty();
    }

    public synchronized void review(String user, String title, int stars, String text) {
        if (stars < 1 || stars > 5 || certificate(user, title).isEmpty()) {
            throw new IllegalArgumentException();
        }
        reviews.computeIfAbsent(title, k -> new HashMap<>()).put(user, new Review(stars, text));
    }

    public synchronized double rating(String title) {
        return reviews.getOrDefault(title, Map.of()).values().stream()
                .mapToInt(Review::stars)
                .average()
                .orElse(0);
    }
}
