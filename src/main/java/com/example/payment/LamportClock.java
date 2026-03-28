package com.example.payment;

import java.util.concurrent.atomic.AtomicInteger;

public class LamportClock {
    private final AtomicInteger time = new AtomicInteger(0);

    public int tick() {
        return time.incrementAndGet();
    }

    public int update(int receivedTime) {
        int current = time.get();
        int newTime = Math.max(current, receivedTime) + 1;
        time.set(newTime);
        return newTime;
    }

    public int getTime() {
        return time.get();
    }
}
