package com.example.payment;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

public class TimeSync {

    private static final Logger logger = Logger.getLogger(TimeSync.class.getName());

    // Hybrid Logical Clock state
    private final AtomicLong hlcMs;      // physical component (milliseconds)
    private final AtomicLong hlcCounter; // logical component (tiebreaker)

    // Simulated NTP offset for demo purposes (set via config)
    private volatile long ntpOffsetMs = 0L;

    private static final DateTimeFormatter ISO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    public TimeSync() {
        this.hlcMs = new AtomicLong(System.currentTimeMillis());
        this.hlcCounter = new AtomicLong(0);
    }

    public synchronized String now() {
        long wallMs = System.currentTimeMillis() + ntpOffsetMs;
        long prevHlcMs = hlcMs.get();

        if (wallMs > prevHlcMs) {
            hlcMs.set(wallMs);
            hlcCounter.set(0);
        } else {
            hlcCounter.incrementAndGet();
        }

        return formatTimestamp(hlcMs.get(), hlcCounter.get());
    }

    public synchronized void receiveRemoteTimestamp(String remoteTimestamp) {
        try {
            long remoteMs = parseMillis(remoteTimestamp);
            long wallMs   = System.currentTimeMillis() + ntpOffsetMs;
            long prevHlcMs = hlcMs.get();

            long newHlcMs = Math.max(Math.max(remoteMs, wallMs), prevHlcMs);

            if (newHlcMs == prevHlcMs && newHlcMs == remoteMs) {
                hlcCounter.incrementAndGet(); // same physical time → increment counter
            } else if (newHlcMs == prevHlcMs) {
                hlcCounter.incrementAndGet();
            } else {
                hlcMs.set(newHlcMs);
                hlcCounter.set(0);
            }

            logger.fine("HLC updated after remote event: remote=" + remoteTimestamp
                    + " local=" + formatTimestamp(hlcMs.get(), hlcCounter.get()));

        } catch (Exception e) {
            logger.warning("Could not parse remote timestamp: " + remoteTimestamp);
        }
    }

    public static int compare(String ts1, String ts2) {
        try {
            return Long.compare(parseMillis(ts1), parseMillis(ts2));
        } catch (Exception e) {
            return ts1.compareTo(ts2);
        }
    }

    public void applyNtpOffset(long offsetMs) {
        this.ntpOffsetMs = offsetMs;
        logger.info("NTP offset applied: " + offsetMs + " ms");
    }

    private static String formatTimestamp(long epochMs, long counter) {
        // Embed logical counter in the milliseconds portion for sortability
        return ISO_FORMATTER.format(Instant.ofEpochMilli(epochMs))
                + "[lc=" + counter + "]";
    }

    static long parseMillis(String ts) {
        // Strip logical counter suffix if present
        String clean = ts.replaceAll("\\[lc=\\d+]", "").trim();
        try {
            return Instant.parse(clean).toEpochMilli();
        } catch (Exception e) {
            // Fallback: try epoch ms string
            return Long.parseLong(clean);
        }
    }

    public long getHlcMs()      { return hlcMs.get(); }
    public long getHlcCounter() { return hlcCounter.get(); }
}
