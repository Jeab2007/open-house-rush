package org.example.ui;

import org.example.game.Game;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class WordsTest {
    @Test void bothMenusAndFeedbackHaveMatchingKeysAndPlaceholders() {
        String base = "org.example.ui.messages";
        var thai = ResourceBundle.getBundle(base,Locale.forLanguageTag("th"));
        var english = ResourceBundle.getBundle(base,Locale.ENGLISH);
        assertEquals(thai.keySet(),english.keySet());
        var placeholders = java.util.regex.Pattern.compile("%[sd]");
        for (String key : thai.keySet()) {
            assertEquals(placeholders.matcher(thai.getString(key)).results().map(m -> m.group()).toList(),
                    placeholders.matcher(english.getString(key)).results().map(m -> m.group()).toList(),key);
        }
        assertEquals("รอเพื่อน 2/3 คน",new Words("th").text("reserved",2,3));
        assertEquals("Waiting for group · 2/3",new Words("en").text("reserved",2,3));
    }

    @Test void everyVisitorHasAReadableEnglishTagAndTheirOriginalThaiName() {
        Game game = new Game(new Random(7));
        Words thai = new Words("th");
        Words english = new Words("en");
        while (game.state() == Game.State.PLAYING) {
            for (var visitor : game.queue()) {
                assertEquals(visitor.name(),thai.name(visitor));
                assertTrue(english.name(visitor).matches("[A-Za-z]+"),visitor.name());
                assertFalse(english.interest(visitor).isBlank());
            }
            game.advanceMillis(1000);
        }
    }
}
