package org.example.ui;

import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

/** Only the scheduler posts from a worker. start, stop, sync and the delivery run on the UI thread. */
public final class GameClock implements AutoCloseable {
    private final ScheduledExecutorService scheduler;
    private final Consumer<Runnable> post;
    private final LongSupplier nowMillis;
    private ScheduledFuture<?> task;
    private LongConsumer onElapsed;
    private long lastMillis;
    private long generation;

    public GameClock(Consumer<Runnable> post) {
        this(Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, "open-house-clock")),
                post, () -> System.nanoTime() / 1_000_000);
    }

    GameClock(ScheduledExecutorService scheduler, Consumer<Runnable> post, LongSupplier nowMillis) {
        this.scheduler = scheduler;
        this.post = post;
        this.nowMillis = nowMillis;
    }

    public void start(LongConsumer onElapsed) {
        stop();
        this.onElapsed = onElapsed;
        lastMillis = nowMillis.getAsLong();
        long ticket = generation;
        task = scheduler.scheduleWithFixedDelay(() -> post.accept(() -> {
            if (ticket == generation) sync();
        }), 100, 100, TimeUnit.MILLISECONDS);
    }

    public void sync() {
        if (onElapsed == null) return;
        long current = nowMillis.getAsLong();
        long delta = current - lastMillis;
        lastMillis = current;
        if (delta > 0) onElapsed.accept(delta);
    }

    public void stop() {
        generation++;
        if (task != null) task.cancel(false);
        task = null;
        onElapsed = null;
    }

    @Override
    public void close() {
        stop();
        scheduler.shutdownNow();
    }
}
