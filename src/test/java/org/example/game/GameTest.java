package org.example.game;

import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;
import static org.example.game.Game.Dispatch.*;

class GameTest {
    private final Game game = new Game(new Random(7));

    private Visitor guest(String name) {
        return game.queue().stream().filter(v -> v.name().equals(name)).findFirst().orElseThrow();
    }

    private void send(String name, Booth booth) {
        assertEquals(ACCEPTED, game.dispatch(guest(name), booth));
    }

    @Test void qaStartsAloneAndFinishesAtFiveSeconds() {
        send("ต้น", game.qa());
        assertTrue(game.qa().isRunning());
        game.advanceMillis(4999);
        assertEquals(0, game.score());
        game.advanceMillis(1);
        assertEquals(10, game.score());
        assertTrue(game.qa().guests().isEmpty());
        send("เมย์", game.qa());
    }

    @Test void workshopReservationsFreezePatienceAndMayCompletesTheGroup() {
        Visitor ploy = guest("พลอย");
        send("พลอย", game.workshop());
        send("ก้อง", game.workshop());
        game.advanceMillis(6000);
        assertEquals(30000, ploy.remainingMillis());
        assertFalse(game.workshop().isRunning());
        assertEquals(2, game.workshop().guests().size());
        assertFalse(game.qa().isRunning());
        send("เมย์", game.workshop());
        send("ต้น", game.qa());
        assertTrue(game.workshop().isRunning());
        assertTrue(game.qa().isRunning());
        game.advanceMillis(5000);
        assertEquals(10, game.score());
        game.advanceMillis(3000);
        assertEquals(40, game.score());
        assertEquals(4, game.completed());
    }

    @Test void busyQaRejectsWithoutRemovingVisitor() {
        send("ต้น", game.qa());
        Visitor may = guest("เมย์");
        assertEquals(BUSY, game.dispatch(may, game.qa()));
        assertTrue(game.queue().contains(may));
    }

    @Test void workshopPaysOnceAndReopens() {
        send("พลอย", game.workshop());
        send("ก้อง", game.workshop());
        send("เมย์", game.workshop());
        Visitor next = guest("ต้น");
        assertEquals(BUSY, game.dispatch(next, game.workshop()));
        assertTrue(game.queue().contains(next));
        game.advanceMillis(7999);
        assertEquals(0, game.score());
        game.advanceMillis(1);
        assertEquals(30, game.score());
        game.advanceMillis(1);
        assertEquals(30, game.score());
        assertFalse(game.workshop().isRunning());
        assertTrue(game.workshop().guests().isEmpty());
    }

    @Test void wrongInterestAndRepeatedDispatchHaveNoSideEffects() {
        Visitor ton = guest("ต้น");
        assertEquals(WRONG_INTEREST, game.dispatch(ton, game.workshop()));
        assertSame(ton, guest("ต้น"));
        assertTrue(game.workshop().guests().isEmpty());
        send("ต้น", game.qa());
        assertEquals(NOT_IN_QUEUE, game.dispatch(ton, game.qa()));
        assertEquals(1, game.qa().guests().size());
    }

    @Test void timeoutCostsFiveOnce() {
        // Reserve two and serve Ton, leaving only May from the original queue.
        send("พลอย", game.workshop());
        send("ก้อง", game.workshop());
        send("ต้น", game.qa());
        Visitor may = guest("เมย์");
        game.advanceMillis(29999);
        int before = game.score();
        int left = game.walkedOut();
        long expiring = game.queue().stream().filter(v -> v.remainingMillis() == 1).count();
        assertTrue(expiring >= 1);
        game.advanceMillis(1);
        assertFalse(game.queue().contains(may));
        assertEquals(before - 5 * expiring, game.score());
        assertEquals(left + expiring, game.walkedOut());
        game.advanceMillis(1);
        assertEquals(before - 5 * expiring, game.score());
        assertEquals(2, game.workshop().guests().size());
    }

    @Test void pauseFreezesRoundQueueBoothAndArrivals() {
        send("ต้น", game.qa());
        game.advanceMillis(2100);
        Visitor may = guest("เมย์");
        game.pause();
        game.advanceMillis(90000);
        assertEquals(87900, game.remainingMillis());
        assertEquals(27900, may.remainingMillis());
        assertEquals(2900, game.qa().remainingMillis());
        assertEquals(3, game.queue().size());
        assertEquals(NOT_PLAYING, game.dispatch(may, game.workshop()));
        game.resume();
        game.advanceMillis(2900);
        assertEquals(10, game.score());
        assertEquals(85000, game.remainingMillis());
    }

    @Test void exactClosingInstantFreezesUnfinishedWorkAndQueue() {
        game.advanceMillis(85000);
        Visitor visitor = game.queue().stream().filter(v -> v.interest() != Interest.WORKSHOP)
                .findFirst().orElseThrow();
        assertEquals(ACCEPTED, game.dispatch(visitor, game.qa()));
        game.advanceMillis(4999);
        int score = game.score();
        int left = game.walkedOut();
        game.advanceMillis(1);
        assertEquals(Game.State.FINISHED, game.state());
        assertEquals(0, game.remainingMillis());
        assertEquals(0, game.completed());
        assertEquals(left, game.walkedOut());
        assertEquals(score, game.score());
        assertEquals(NOT_PLAYING, game.dispatch(visitor, game.qa()));
        game.resume();
        game.advanceMillis(90000);
        assertEquals(score, game.score());
        assertEquals(Game.State.FINISHED, game.state());
    }

    @Test void arrivalReceivesFullPatienceAtItsOwnTimestamp() {
        game.advanceMillis(8999);
        assertEquals(4, game.queue().size());
        game.advanceMillis(1);
        assertEquals(5, game.queue().size());
        Visitor arrival = game.queue().getLast();
        assertEquals(1.0, arrival.patienceFraction());
        game.advanceMillis(4000);
        assertEquals(6, game.queue().size());
    }

    @Test void advancingOneLongFrameMatchesManySmallFrames() {
        Game other = new Game(new Random(7));
        game.advanceMillis(110000);
        for (int i = 0; i < 1100; i++) other.advanceMillis(100);
        assertEquals(other.walkedOut(), game.walkedOut());
        assertEquals(other.queue().stream().map(Visitor::remainingMillis).toList(),
                game.queue().stream().map(Visitor::remainingMillis).toList());
        assertEquals(0, game.remainingMillis());
    }
}
