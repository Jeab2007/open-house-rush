package org.example.ui;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;

/** Wooden desk, clipboard hardware and tabletop pieces, all drawn in scene coordinates. */
public final class DeskArt {
    static final String INK = "#293437";
    static final String PAPER = "#fff6da";
    static final String BLUE = "#6298ad";
    static final String ORANGE = "#ed9560";

    private DeskArt() {}

    public static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    static Rectangle rect(double x, double y, double w, double h, double radius, String fill) {
        Rectangle r = new Rectangle(x,y,w,h);
        r.setArcWidth(radius); r.setArcHeight(radius);
        r.setFill(Color.web(fill));
        r.setStroke(Color.web(INK)); r.setStrokeWidth(2);
        return r;
    }

    static Circle dot(double x, double y, double radius, String fill) {
        Circle c = new Circle(x,y,radius,Color.web(fill));
        c.setStroke(Color.web(INK)); c.setStrokeWidth(1.5);
        return c;
    }

    static Line line(double x, double y, double endX, double endY, String color, double width) {
        Line line = new Line(x,y,endX,endY);
        line.setStroke(Color.web(color)); line.setStrokeWidth(width);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        return line;
    }

    public static Group gear() {
        Group gear = new Group();
        for (int i = 0; i < 4; i++) {
            Rectangle teeth = rect(8,1,5,20,1,BLUE);
            teeth.setRotate(i * 45);
            gear.getChildren().add(teeth);
        }
        gear.getChildren().addAll(dot(10.5,11,7,BLUE),dot(10.5,11,3,PAPER));
        return gear;
    }

    public static Group clip() {
        return new Group(rect(0,4,88,16,7,"#789089"), rect(12,0,64,12,5,"#c9d2bc"),
                line(23,5,65,5,"#f9efd6",2));
    }

    public static StackPane clipboard(Node content) {
        StackPane board = new StackPane(content);
        board.getStyleClass().add("clipboard");
        Group clip = clip();
        clip.setMouseTransparent(true);
        StackPane.setAlignment(clip, Pos.TOP_CENTER);
        clip.setTranslateY(-27);
        board.getChildren().add(clip);
        return board;
    }

    public static StackPane desk(Node content) {
        StackPane desk = new StackPane();
        desk.getStyleClass().add("wood");
        Pane grain = new Pane();
        grain.setMouseTransparent(true);
        Rectangle edge = new Rectangle();
        edge.widthProperty().bind(grain.widthProperty());
        edge.heightProperty().bind(grain.heightProperty());
        grain.setClip(edge);
        for (int i = 0; i < 11; i++) {
            double y = 33 + i * 79;
            Line seam = line(0,y,1,y,"#d4b78c",1.5);
            seam.endXProperty().bind(grain.widthProperty());
            double x = (i * 137 + 47) % 700;
            grain.getChildren().addAll(seam, line(x,y+8,x+72,y+8,"#d7ba90",2),
                    line(x+86,y+8,x+101,y+8,"#d7ba90",2));
        }
        desk.getChildren().addAll(grain,content);
        return desk;
    }

    public static Group pencil() {
        Polygon tip = new Polygon(0,0,-15,5,0,10);
        tip.setFill(Color.web(PAPER)); tip.setStroke(Color.web(INK)); tip.setStrokeWidth(2);
        return new Group(tip, rect(0,0,100,10,2,"#eeb845"),rect(91,0,15,10,2,"#d57a65"),
                line(3,3,87,3,"#ffe096",1.5));
    }
}
