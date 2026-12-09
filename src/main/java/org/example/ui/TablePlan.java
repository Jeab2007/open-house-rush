package org.example.ui;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import static org.example.ui.DeskArt.*;

/** A top-down table with one physical name slot per seat. */
public final class TablePlan extends Pane {
    private final List<Label> names = new ArrayList<>();
    private final List<Rectangle> pockets = new ArrayList<>();
    private final Words words;

    public TablePlan(boolean solo, int seats, Words words) {
        this.words = words;
        setMinSize(280,84); setPrefSize(280,84); setMaxSize(280,84);
        if (solo) {
            getChildren().addAll(dot(90,44,34,INK),dot(90,40,34,BLUE),
                    rect(73,28,32,19,8,PAPER),line(78,35,98,35,INK,2),
                    line(78,40,91,40,INK,2),line(79,48,75,52,INK,2));
            addChair(143,15,78,BLUE);
        } else {
            getChildren().addAll(rect(8,8,264,32,12,INK),rect(8,4,264,32,12,ORANGE),
                    dot(16,12,2,PAPER),dot(264,12,2,PAPER));
            // Three work mats on the bench line up with the seats below.
            double pitch = 260.0 / seats;
            for (int i=0; i<seats; i++) {
                double center = 10 + pitch*(i+0.5);
                getChildren().addAll(rect(center-14,10,28,17,3,PAPER),
                        line(center-8,16,center+7,16,"#ac895e",1.5),
                        line(center-8,21,center+3,21,"#ac895e",1.5));
                double width = Math.min(72,pitch-5);
                addChair(center-width/2,40,width,ORANGE);
            }
        }
        showNames(List.of());
    }

    private void addChair(double x, double y, double width, String color) {
        Rectangle base = rect(0,0,width,28,9,color);
        Rectangle back = rect(4,27,width-8,6,5,color);
        Rectangle pocket = rect(3,3,width-6,22,5,PAPER);
        Label name = label("", "seat-name");
        StackPane slot = new StackPane(pocket,name);
        slot.setAlignment(Pos.CENTER);
        slot.setLayoutX(3); slot.setLayoutY(3);
        slot.setPrefSize(width-6,22);
        Group chair = new Group(base,back,slot);
        chair.setLayoutX(x); chair.setLayoutY(y);
        names.add(name); pockets.add(pocket); getChildren().add(chair);
    }

    public void showNames(List<String> guests) {
        for (int i=0; i<names.size(); i++) {
            boolean occupied = i < guests.size();
            names.get(i).setText(occupied ? guests.get(i) : words.text("seat"));
            Rectangle pocket = pockets.get(i);
            pocket.getStrokeDashArray().clear();
            if (!occupied) pocket.getStrokeDashArray().addAll(3.0,3.0);
            names.get(i).setOpacity(occupied ? 1 : .68);
        }
    }

    public Label seat(int index) { return names.get(index); }
}
