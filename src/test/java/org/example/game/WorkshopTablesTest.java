package org.example.game;

import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.example.game.Game.Dispatch.*;
import static org.junit.jupiter.api.Assertions.*;

class WorkshopTablesTest {
    @Test void easyOffersOneWorkshopAndRejectsOutsideTables() {
        Game game = new Game(new Random(4),Difficulty.EASY);
        assertEquals(2,game.booths().size());
        assertSame(game.workshop(),game.booths().get(1));
        assertEquals(UNKNOWN_BOOTH,game.dispatch(game.queue().getFirst(),new WorkshopBooth()));
    }

    @Test void bothWorkshopGroupsKeepTheirOwnGuestsTimersAndRewards() {
        for (Difficulty level : new Difficulty[]{Difficulty.MEDIUM,Difficulty.HARD}) {
            // Make all three arrivals eligible for either workshop.
            Random arrivals = new Random(3) {
                @Override public int nextInt(int bound) { return bound - 1; }
            };
            Game game = new Game(arrivals,level);
            game.advanceMillis(13000);
            assertEquals(3,game.booths().size());
            Booth first = game.workshop();
            Booth second = game.booths().get(2);
            var eligible = game.queue().stream().filter(v -> v.interest() != Interest.QA).toList();
            assertTrue(eligible.size() >= 6);
            for (int i=0; i<3; i++) assertEquals(ACCEPTED,game.dispatch(eligible.get(i),first));
            assertEquals(BUSY,game.dispatch(eligible.get(3),first));
            assertEquals(ACCEPTED,game.dispatch(eligible.get(3),second));
            assertEquals(ACCEPTED,game.dispatch(eligible.get(4),second));
            assertFalse(second.isRunning());
            var ton = game.queue().stream().filter(v -> v.name().equals("ต้น")).findFirst().orElseThrow();
            assertEquals(WRONG_INTEREST,game.dispatch(ton,second));
            assertTrue(game.queue().contains(ton));
            game.advanceMillis(1000);
            assertEquals(ACCEPTED,game.dispatch(eligible.get(5),second));
            game.pause();
            game.advanceMillis(5000);
            assertEquals(7000,first.remainingMillis());
            assertEquals(8000,second.remainingMillis());
            game.resume();
            game.advanceMillis(7000);
            assertEquals(30,game.score());
            assertFalse(first.isRunning());
            assertTrue(second.isRunning());
            game.advanceMillis(1000);
            assertEquals(60,game.score());
            assertEquals(6,game.completed());
            game.advanceMillis(1);
            assertEquals(60,game.score());
        }
    }
}
