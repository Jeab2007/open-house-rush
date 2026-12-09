package org.example.ui;

import org.example.game.Game;
import org.junit.jupiter.api.Test;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class GameClockTest {
    // Capture the worker's delivery just as the FX event queue would, then run it on demand.
    private final BlockingQueue<Runnable> pending = new LinkedBlockingQueue<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final AtomicLong now = new AtomicLong(1000);

    private Runnable nextDelivery() throws InterruptedException {
        Runnable next = pending.poll(3, TimeUnit.SECONDS);
        assertNotNull(next, "scheduler did not post a signal");
        return next;
    }

    @Test void resumeDiscardsQueuedSignalAndExcludesPausedTime() throws InterruptedException {
        var game = new Game(new Random(1));
        try (var clock = new GameClock(scheduler, pending::add, now::get)) {
            clock.start(game::advanceMillis);
            Runnable old = nextDelivery();
            now.addAndGet(750);
            clock.sync();
            clock.stop();
            game.pause();
            now.addAndGet(60000);
            game.resume();
            clock.start(game::advanceMillis);
            now.addAndGet(250);
            old.run();
            assertEquals(89250, game.remainingMillis());
            clock.sync();
            assertEquals(89000, game.remainingMillis());
        }
        assertTrue(scheduler.isShutdown());
    }

    @Test void restartIgnoresOldRoundAndDuplicateSignals() throws InterruptedException {
        var oldGame = new Game(new Random(2));
        var fresh = new Game(new Random(3));
        try (var clock = new GameClock(scheduler, pending::add, now::get)) {
            clock.start(oldGame::advanceMillis);
            Runnable stale = nextDelivery();
            now.addAndGet(90000);
            clock.sync();
            assertEquals(Game.State.FINISHED, oldGame.state());
            pending.clear();
            clock.start(fresh::advanceMillis);
            now.addAndGet(1000);
            stale.run();
            assertEquals(90000, fresh.remainingMillis());
            assertEquals(4, fresh.queue().size());
            assertEquals(0, fresh.score());
            clock.sync();
            clock.sync();
            assertEquals(89000, fresh.remainingMillis());
        }
    }
}
