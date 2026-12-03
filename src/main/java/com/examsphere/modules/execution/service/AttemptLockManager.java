package com.examsphere.modules.execution.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Provides striped per-attempt {@link ReentrantLock} synchronization so concurrent
 * auto-saves, manual submissions, and timeout jobs never race on the same attempt.
 */
@Component
public class AttemptLockManager {

    private final ConcurrentHashMap<Long, ReentrantLock> locks = new ConcurrentHashMap<>();

    public <T> T executeWithLock(Long attemptId, Supplier<T> action) {
        ReentrantLock lock = locks.computeIfAbsent(attemptId, id -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    public void runWithLock(Long attemptId, Runnable action) {
        executeWithLock(attemptId, () -> {
            action.run();
            return null;
        });
    }
}
