package com.systemdesign.lld.pubsub.extensions;

import com.systemdesign.lld.pubsub.entities.Message;
import com.systemdesign.lld.pubsub.subscriber.Subscriber;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class Journal {
    private final List<List<Message>> logs = new ArrayList<>();
    private final Map<String, Integer> cursors = new ConcurrentHashMap<>();

    public Journal(int partitions) {
        if (partitions < 1) {
            throw new IllegalArgumentException();
        }
        for (int i = 0; i < partitions; i++) {
            logs.add(new ArrayList<>());
        }
    }

    public int append(String topic, String key, String body) {
        int p = Math.floorMod(key.hashCode(), logs.size());
        var log = logs.get(p);
        synchronized (log) {
            log.add(new Message(topic, key, body));
        }
        return p;
    }

    private String key(String user, int p) {
        return p + "/" + user;
    }

    public synchronized void rewind(String user, int p) {
        cursors.remove(key(user, p));
    }

    public int poll(
            String user, int p, Predicate<Message> filter, Subscriber subscriber, int retries) {
        if (retries < 0) {
            throw new IllegalArgumentException();
        }
        var log = logs.get(p);
        String key = key(user, p);
        synchronized (log) {
            int start = cursors.getOrDefault(key, 0), end = log.size(), acked = 0;
            for (int i = start; i < end; i++) {
                var m = log.get(i);
                if (filter.test(m)) {
                    boolean ok = false;
                    for (int n = 0; n <= retries && !ok; n++) {
                        ok = subscriber.receive(m);
                    }
                    if (!ok) {
                        break;
                    }
                    acked++;
                }
                cursors.put(key, i + 1);
            }
            return acked;
        }
    }

    public void checkpoint(Path file) throws IOException {
        try (var out = new DataOutputStream(Files.newOutputStream(file))) {
            out.writeInt(logs.size());
            for (int p = 0; p < logs.size(); p++) {
                var log = logs.get(p);
                synchronized (log) {
                    out.writeInt(log.size());
                    for (Message m : log) {
                        out.writeUTF(m.topic());
                        out.writeUTF(m.key());
                        out.writeUTF(m.text());
                    }
                    String prefix = p + "/";
                    var offsets =
                            cursors.entrySet().stream()
                                    .filter(e -> e.getKey().startsWith(prefix))
                                    .toList();
                    out.writeInt(offsets.size());
                    for (var e : offsets) {
                        out.writeUTF(e.getKey());
                        out.writeInt(e.getValue());
                    }
                }
            }
        }
    }

    public static Journal load(Path file) throws IOException {
        try (var in = new DataInputStream(Files.newInputStream(file))) {
            Journal j = new Journal(in.readInt());
            for (var log : j.logs) {
                for (int i = in.readInt(); i > 0; i--) {
                    log.add(new Message(in.readUTF(), in.readUTF(), in.readUTF()));
                }
                for (int i = in.readInt(); i > 0; i--) {
                    j.cursors.put(in.readUTF(), in.readInt());
                }
            }
            return j;
        }
    }
}
