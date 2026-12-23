package com.systemdesign.lld.ratelimiter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class FixedWindowStrategy implements RateLimitingStrategy {
    private final int maxRequests;
    private final long windowSizeInMillis;
    private final Map<String, UserRequestInfo> userRequestMap = new ConcurrentHashMap<>();

    public FixedWindowStrategy(int maxRequests, long windowSizeInSeconds) {
        this.maxRequests = maxRequests;
        this.windowSizeInMillis = windowSizeInSeconds * 1000;
    }

    @Override
    public boolean allowRequest(String userId) {
        long currentTime = System.currentTimeMillis();
        userRequestMap.putIfAbsent(userId, new UserRequestInfo(currentTime));

        UserRequestInfo requestInfo = userRequestMap.get(userId);

        synchronized (requestInfo) {
            if (currentTime - requestInfo.windowStart >= windowSizeInMillis) {
                requestInfo.reset(currentTime);
            }

            if (requestInfo.requestCount < maxRequests) {
                requestInfo.requestCount++;
                return true;
            } else {
                return false;
            }
        }
    }

    private static class UserRequestInfo {
        long windowStart;
        int requestCount;

        UserRequestInfo(long startTime) {
            this.windowStart = startTime;
            this.requestCount = 0;
        }

        void reset(long newStart) {
            this.windowStart = newStart;
            this.requestCount = 0;
        }
    }
}
