package org.example.game;

import java.util.HashSet;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DifficultyTest {
    @Test void arrivalsHaveACommonOpeningAndThreeDifferentIntervals() {
        for (var level : Difficulty.values()) {
            Game game = new Game(new Random(3),level);
            game.advanceMillis(8999);
            assertEquals(4,game.queue().size());
            game.advanceMillis(1);
            assertEquals(5,game.queue().size());
            int interval = switch (level) { case EASY -> 4000; case MEDIUM -> 3000; case HARD -> 2500; };
            game.advanceMillis(interval-1);
            assertEquals(5,game.queue().size());
            game.advanceMillis(1);
            assertEquals(6,game.queue().size());
        }
    }

    @Test void hardShuffleOnlyMovesTagsAndSelectedVisitorCanStillEnterBooth() {
        Game game = new Game(new Random(4),Difficulty.HARD);
        game.advanceMillis(9999);
        var before = game.queue();
        var may = before.get(3);
        var patience = before.stream().map(Visitor::remainingMillis).toList();
        game.advanceMillis(1);
        assertNotEquals(before,game.queue());
        assertEquals(new HashSet<>(before),new HashSet<>(game.queue()));
        for (int i = 0; i < before.size(); i++)
            assertEquals(patience.get(i)-1,before.get(i).remainingMillis());
        assertEquals(0,game.score());
        assertEquals(Game.Dispatch.ACCEPTED,game.dispatch(may,game.workshop()));
        assertSame(may,game.workshop().guests().getFirst());
    }

    @Test void hardCountdownPausesAndSkipsSmallQueues() {
        Game game = new Game(new Random(7),Difficulty.HARD);
        var initial = game.queue();
        game.dispatch(initial.get(0),game.workshop());
        game.dispatch(initial.get(1),game.qa());
        game.dispatch(initial.get(2),game.workshop());
        game.advanceMillis(7999);
        assertEquals(0,game.shuffleWarningSeconds());
        game.advanceMillis(1);
        assertEquals(2,game.shuffleWarningSeconds());
        game.pause();
        game.advanceMillis(30000);
        assertEquals(2,game.shuffleWarningSeconds());
        game.resume();
        game.advanceMillis(1000);
        assertEquals(1,game.shuffleWarningSeconds());
        var two = game.queue();
        assertEquals(2,two.size());
        game.advanceMillis(1000);
        assertEquals(two,game.queue());
        assertEquals(0,game.shuffleWarningSeconds());
    }

    @Test void easyAndMediumKeepArrivalOrder() {
        for (var level : new Difficulty[]{Difficulty.EASY,Difficulty.MEDIUM}) {
            Game game = new Game(new Random(3),level);
            game.advanceMillis(9999);
            var order = game.queue();
            assertEquals(0,game.shuffleWarningSeconds());
            game.advanceMillis(1);
            assertEquals(order,game.queue());
        }
    }

    @Test void hardFrameDelaysPreserveAllArrivalsAndShufflesUntilClosing() {
        Game single = new Game(new Random(8),Difficulty.HARD);
        Game stepped = new Game(new Random(8),Difficulty.HARD);
        single.advanceMillis(88000);
        for (int i=0; i<880; i++) stepped.advanceMillis(100);
        assertEquals(0,single.shuffleWarningSeconds());
        assertEquals(stepped.queue().stream().map(Visitor::name).toList(),
                single.queue().stream().map(Visitor::name).toList());
        assertEquals(stepped.score(),single.score());
        single.advanceMillis(5000);
        assertEquals(Game.State.FINISHED,single.state());
        assertEquals(0,single.shuffleWarningSeconds());
    }
}
