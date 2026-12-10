package org.example.game;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.example.game.TableUpgrades.Table.*;
import static org.junit.jupiter.api.Assertions.*;

class TableUpgradesTest {
    @Test void purchaseChargesEachPriceAndRejectsInsufficientFundsOrMaxLevel() {
        TableUpgrades upgrades = new TableUpgrades();
        assertFalse(upgrades.buy(QA));
        upgrades.creditRound(60);
        assertTrue(upgrades.buy(QA));
        assertEquals(0, upgrades.balance());
        assertEquals(1, upgrades.level(QA));
        assertEquals(0, upgrades.level(WORKSHOP));
        assertEquals(0, upgrades.creditRound(-10));
        upgrades.creditRound(3000);

        for (int price : new int[]{110, 180, 270, 380}) {
            long balance = upgrades.balance();
            assertEquals(price, upgrades.nextPrice(QA));
            assertTrue(upgrades.buy(QA));
            assertEquals(balance - price, upgrades.balance());
        }
        for (int price : new int[]{90, 160, 250, 370, 520}) {
            long balance = upgrades.balance();
            assertEquals(price, upgrades.nextPrice(WORKSHOP));
            assertTrue(upgrades.buy(WORKSHOP));
            assertEquals(balance - price, upgrades.balance());
        }
        assertFalse(upgrades.buy(QA));
        assertFalse(upgrades.buy(WORKSHOP));
        assertEquals(670, upgrades.balance());
        assertEquals(4000, upgrades.durationMillis(QA));
        assertEquals(6500, upgrades.durationMillis(WORKSHOP));
    }

    @Test void nextRoundUsesExactReducedTimesAndBothWorkshopsShareTheLevel() {
        TableUpgrades upgrades = new TableUpgrades();
        Game original = new Game(new Random(3), Difficulty.EASY, upgrades);
        upgrades.creditRound(150);
        assertTrue(upgrades.buy(QA));
        assertTrue(upgrades.buy(WORKSHOP));
        assertEquals(5000, original.qa().durationMillis());

        for (Difficulty difficulty : Difficulty.values()) {
            Game game = new Game(new Random(3), difficulty, upgrades);
            assertEquals(4800, game.qa().durationMillis());
            for (Booth workshop : game.booths().subList(1, game.booths().size())) {
                assertEquals(7700, workshop.durationMillis());
            }
            Booth workshop = game.booths().getLast();
            for (Visitor visitor : game.queue()) {
                Booth table = visitor.interest() == Interest.QA ? game.qa() : workshop;
                assertEquals(Game.Dispatch.ACCEPTED, game.dispatch(visitor, table));
            }
            game.advanceMillis(4799);
            assertEquals(0, game.score());
            game.advanceMillis(1);
            assertEquals(10, game.score());
            game.advanceMillis(2899);
            assertEquals(10, game.score());
            game.advanceMillis(1);
            assertEquals(40, game.score());
        }

        TableUpgrades reopened = new TableUpgrades();
        assertEquals(0, reopened.balance());
        assertEquals(5000, reopened.durationMillis(QA));
        assertEquals(8000, reopened.durationMillis(WORKSHOP));
    }
}
