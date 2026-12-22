package com.systemdesign.lld.logging;

import com.systemdesign.lld.logging.enums.LogLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LogManager {
    private record Route(Logger logger, boolean additive) {}

    private final Map<String, Route> routes = new HashMap<>();

    public synchronized void register(String path, Logger logger, boolean additive) {
        routes.put(path, new Route(logger, additive));
    }

    public void write(String path, LogLevel level, String line) {
        List<Logger> dispatch = new ArrayList<>();
        synchronized (this) {
            while (true) {
                Route r = routes.get(path);
                if (r != null) {
                    dispatch.add(r.logger);
                    if (!r.additive) {
                        break;
                    }
                }
                if (path.isEmpty()) {
                    break;
                }
                int end = path.lastIndexOf('.');
                path = end < 0 ? "" : path.substring(0, end);
            }
        }
        dispatch.forEach(logger -> logger.log(level, () -> line));
    }
}
