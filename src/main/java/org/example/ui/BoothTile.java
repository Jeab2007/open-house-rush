package org.example.ui;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import org.example.game.*;
import java.util.List;
import java.util.function.Consumer;
import static org.example.ui.DeskArt.label;

/** The complete table is one button, including its name slots. */
final class BoothTile extends Button {
    final String title;
    final TablePlan plan;
    private final Booth booth;
    private final int capacity;
    private final Words words;
    private final Label state = label("", "status");
    private final Label stamp = label("", "stamp");
    private final FadeTransition fade = new FadeTransition(Duration.millis(420), stamp);
    private List<Visitor> previous = List.of();
    private boolean running;

    BoothTile(String title, boolean solo, Booth booth, int capacity, Words words, Consumer<Booth> send, boolean compact) {
        this.title = title;
        this.booth = booth;
        this.capacity = capacity;
        this.words = words;
        plan = new TablePlan(solo,capacity,words);
        getStyleClass().addAll("booth",solo ? "solo" : "group-table");
        Label duration = label(words.text("upgrade.time",booth.durationMillis()/1000.0),"duration");
        Region gap = new Region();
        HBox.setHgrow(gap,Priority.ALWAYS);
        HBox head = new HBox(8,label(title,"table-title"),gap,duration);
        head.setAlignment(Pos.CENTER_LEFT);
        stamp.setVisible(false);
        stamp.setMouseTransparent(true);
        stamp.setRotate(-6);
        if (compact) {
            getStyleClass().add("compact");
            plan.setScaleX(.85);
            plan.setScaleY(.85);
        }
        StackPane drawing = new StackPane(new Group(plan),stamp);
        StackPane.setAlignment(stamp,Pos.TOP_RIGHT);
        VBox face = new VBox(2,head,drawing,state);
        face.setFillWidth(true);
        face.prefWidthProperty().bind(widthProperty().subtract(34));
        setGraphic(face);
        setMaxWidth(Double.MAX_VALUE);
        setOnAction(e -> send.accept(booth));
        refresh();
    }

    void refresh() {
        var guests = booth.guests();
        if (!previous.equals(guests)) {
            plan.showNames(guests.stream().map(words::name).toList());
            if (running && guests.isEmpty()) {
                flash("+" + previous.size()*GameRules.COMPLETION_POINTS);
            } else if (capacity > 1 && booth.isRunning() && !running) {
                flash(words.text("full"));
            }
            previous = guests;
        }
        running = booth.isRunning();
        String text = words.text("open");
        if (running) text = words.text("upgrade.active",((booth.remainingMillis()+99)/100)/10.0);
        else if (!guests.isEmpty()) text = words.text("reserved",guests.size(),capacity);
        state.setText(text);
        setAccessibleText(title+" · "+text+" · "+String.join(", ",guests.stream().map(words::name).toList()));
    }

    private void flash(String text) {
        fade.stop();
        stamp.setText(text);
        stamp.setVisible(true);
        stamp.setOpacity(1);
        fade.setDelay(Duration.millis(650));
        fade.setFromValue(1); fade.setToValue(0);
        fade.setOnFinished(e -> stamp.setVisible(false));
        fade.playFromStart();
    }
}
