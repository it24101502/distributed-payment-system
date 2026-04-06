package com.example.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class TimeSyncService {

    private static final Logger log = LoggerFactory.getLogger(TimeSyncService.class);

    private static final DateTimeFormatter ISO_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    /** Hybrid Logical Clock: upper 48 bits = wall ms, lower 16 bits = counter */
    private final AtomicLong hlcClock = new AtomicLong(0L);

    /** Maximum acceptable clock skew in milliseconds before a warning is emitted */
    private static final long MAX_SKEW_MS = 500;

    public String generateTimestamp() {
        long physicalMs = System.currentTimeMillis();
        long newHlc = advanceHlc(physicalMs);
        // Use only the wall-clock portion for the human-readable string
        Instant instant = Instant.ofEpochMilli(physicalMs);
        return ISO_FMT.format(instant);
    }

    public void receiveTimestamp(String remoteTimestamp) {
        if (remoteTimestamp == null || remoteTimestamp.isBlank()) return;
        try {
            long remoteMs = Instant.parse(remoteTimestamp).toEpochMilli();
            long localMs  = System.currentTimeMillis();
            long skew = Math.abs(localMs - remoteMs);

            if (skew > MAX_SKEW_MS) {
                log.warn("Clock skew detected: {}ms (remote={}, local={})", skew, remoteTimestamp,
                        ISO_FMT.format(Instant.ofEpochMilli(localMs)));
            }
            // Advance HLC to max(local, remote) + counter bump
            advanceHlc(Math.max(localMs, remoteMs));
        } catch (Exception e) {
            log.debug("Could not parse remote timestamp '{}': {}", remoteTimestamp, e.getMessage());
        }
    }

    public int compareTimestamps(String t1, String t2) {
        try {
            Instant i1 = Instant.parse(t1);
            Instant i2 = Instant.parse(t2);
            return i1.compareTo(i2);
        } catch (Exception e) {
            log.warn("Timestamp comparison failed: {} vs {}", t1, t2);
            return 0;
        }
    }

    private long advanceHlc(long physicalMs) {
        while (true) {
            long current = hlcClock.get();
            long currentMs = current >> 16;
            long newMs     = Math.max(currentMs, physicalMs);
            long newCounter = (newMs == currentMs) ? ((current & 0xFFFFL) + 1) : 0L;
            long newHlc = (newMs << 16) | (newCounter & 0xFFFFL);
            if (hlcClock.compareAndSet(current, newHlc)) {
                return newHlc;
            }
        }
    }
}
