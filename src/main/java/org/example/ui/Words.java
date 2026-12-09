package org.example.ui;

import org.example.game.Visitor;
import java.util.Locale;
import java.util.ResourceBundle;

/** The chosen language belongs to the view; the same Visitor plays in either language. */
public final class Words {
    private final Locale locale;
    private final ResourceBundle messages;

    public Words(String language) {
        locale = Locale.forLanguageTag(language);
        messages = ResourceBundle.getBundle("org.example.ui.messages", locale);
    }

    public String text(String key, Object... values) {
        String pattern = messages.getString(key);
        return values.length == 0 ? pattern : String.format(locale, pattern, values);
    }

    public String name(Visitor visitor) {
        String key = "name." + visitor.name();
        return messages.containsKey(key) ? text(key) : visitor.name();
    }

    public String interest(Visitor visitor) {
        return text("interest." + visitor.interest().name());
    }
}
