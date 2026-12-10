package org.example.ui;

import javafx.animation.*;
import javafx.css.PseudoClass;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import org.example.game.*;
import java.util.*;
import static org.example.ui.DeskArt.label;

public final class GameBoard extends StackPane {
    private final Game game;
    private final Runnable syncTime;
    private final Words words;
    private final Label time = label("","metric");
    private final Label score = label("","metric");
    private final Label count = label("","queue-count");
    private final Label feedback = label("","feedback");
    private final GridPane grid = new GridPane();
    private final Map<Visitor,GuestCard> cards = new HashMap<>();
    private List<Visitor> displayedOrder = List.of();
    private final Label shuffleNotice = label("","shuffle-notice");
    private final Map<Booth,BoothTile> tiles = new LinkedHashMap<>();
    private final StackPane desk;
    private final StackPane breakScreen;
    private final Pane effects = new Pane();
    private final Button pause;
    private final Button resume;
    private Visitor selected;

    public GameBoard(Game game, Runnable syncTime, Runnable togglePause, Runnable leaveRound, Words words) {
        this.game = game;
        this.syncTime = syncTime;
        this.words = words;
        boolean multiWorkshop = game.difficulty().workshopCount() > 1;
        int workshopNumber = 0;
        for (Booth booth : game.booths()) {
            boolean solo = booth == game.qa();
            String title = "Q&A";
            if (!solo) title = multiWorkshop ? "Workshop " + (++workshopNumber) : "Workshop";
            int seats = solo ? 1 : GameRules.WORKSHOP_SIZE;
            tiles.put(booth,new BoothTile(title,solo,booth,seats,words,this::sendSelected,multiWorkshop));
        }
        pause = button("pause","pause",togglePause);
        resume = button("resume","resume",togglePause);
        resume.getStyleClass().add("primary");
        Region space = new Region();
        HBox.setHgrow(space,Priority.ALWAYS);
        HBox header = new HBox(18,label("OPEN HOUSE RUSH","masthead"),space,
                meter("time",time),meter("score",score),pause);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");

        VBox tray = createTray();
        VBox tables = new VBox(multiWorkshop ? 4 : 10,label(words.text("booths"),"section"));
        tables.getChildren().addAll(tiles.values());
        tables.setPrefWidth(352);
        tables.setMinWidth(320);
        HBox floor = new HBox(20,tray,tables);
        floor.getStyleClass().add("floor");
        HBox.setHgrow(tray,Priority.ALWAYS);
        VBox.setVgrow(floor,Priority.ALWAYS);
        feedback.setMaxWidth(Double.MAX_VALUE);
        feedback.setText(words.text("select"));
        desk = DeskArt.desk(new VBox(header,floor,feedback));
        effects.setMouseTransparent(true);
        VBox sign = new VBox(10);
        Label pausedTitle = label(words.text("paused"),"result-title");
        Label pauseNote = label(words.text("pausenote"),"body");
        Button back = new Button(words.text("home"));
        back.getStyleClass().add("secondary");
        Runnable showPauseMenu = () -> {
            sign.getChildren().setAll(pausedTitle,pauseNote,resume,back);
            resume.requestFocus();
        };
        back.setOnAction(e -> {
            Button stay = button("stay","primary",showPauseMenu);
            Button leave = button("leave","secondary",leaveRound);
            HBox choices = new HBox(10,stay,leave);
            choices.setAlignment(Pos.CENTER);
            sign.getChildren().setAll(label(words.text("leave.title"),"section"),
                    label(words.text("leave.note"),"body"),choices);
            stay.requestFocus();
        });
        showPauseMenu.run();
        sign.setAlignment(Pos.CENTER);
        StackPane clipboard = DeskArt.clipboard(sign);
        clipboard.setMaxSize(Region.USE_PREF_SIZE,Region.USE_PREF_SIZE);
        breakScreen = new StackPane(clipboard);
        breakScreen.getStyleClass().add("break-screen");
        breakScreen.setVisible(false);
        getChildren().addAll(desk,effects,breakScreen);
        render();
    }

    private VBox createTray() {
        grid.setHgap(12); grid.setVgap(14);
        for (int i=0; i<2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            grid.getColumnConstraints().add(column);
        }
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll,Priority.ALWAYS);
        Region gap = new Region();
        HBox.setHgrow(gap,Priority.ALWAYS);
        HBox head = new HBox(label(words.text("queue"),"section"),gap,count);
        head.setAlignment(Pos.CENTER_LEFT);
        VBox tray = new VBox(12,head,scroll);
        if (game.difficulty().shufflesQueue()) tray.getChildren().add(shuffleNotice);
        tray.getStyleClass().add("tray");
        tray.setMinWidth(0);
        return tray;
    }

    private Button button(String key,String style,Runnable action) {
        Button b = new Button(words.text(key));
        b.getStyleClass().add(style);
        b.setOnAction(e -> action.run());
        return b;
    }

    private VBox meter(String key,Label value) {
        VBox box = new VBox(label(words.text(key),"meter-title"),value);
        box.getStyleClass().add("meter");
        return box;
    }

    private void select(Visitor visitor) {
        syncTime.run();
        if (game.state()!=Game.State.PLAYING || !cards.containsKey(visitor)) return;
        selected = visitor;
        feedback.setText(words.text("chosen",words.name(visitor)));
        render();
    }

    private void sendSelected(Booth booth) {
        syncTime.run();
        if (game.state()!=Game.State.PLAYING) return;
        if (selected==null) {
            feedback.setText(words.text("select"));
            return;
        }
        BoothTile tile = tiles.get(booth);
        String name = words.name(selected);
        GuestCard card = cards.get(selected);
        Point2D start = centerOnDesk(card);
        Game.Dispatch result = game.dispatch(selected,booth);
        String message = switch (result) {
            case ACCEPTED -> words.text("sent",name,tile.title);
            case WRONG_INTEREST -> words.text("wrong",name,words.interest(selected));
            case BUSY -> words.text("busy",name);
            case NOT_IN_QUEUE -> words.text("gone",name);
            default -> words.text("blocked");
        };
        if (result==Game.Dispatch.ACCEPTED) selected=null;
        feedback.setText(message);
        render();
        if (result==Game.Dispatch.ACCEPTED) {
            animateTag(name,start,tile.plan.seat(booth.guests().size()-1));
        } else {
            TranslateTransition shake = new TranslateTransition(Duration.millis(55),card);
            shake.setFromX(0); shake.setToX(5); shake.setAutoReverse(true); shake.setCycleCount(4);
            shake.play();
        }
    }

    private Point2D centerOnDesk(Node node) {
        Bounds bounds = node.localToScene(node.getBoundsInLocal());
        return effects.sceneToLocal(bounds.getCenterX(),bounds.getCenterY());
    }

    private void animateTag(String name,Point2D start,Node seat) {
        Point2D end = centerOnDesk(seat);
        Label tag = label(name,"flying-tag");
        effects.getChildren().add(tag);
        tag.applyCss(); tag.autosize();
        tag.relocate(start.getX()-tag.getWidth()/2,start.getY()-tag.getHeight()/2);
        TranslateTransition slide = new TranslateTransition(Duration.millis(280),tag);
        slide.setToX(end.getX()-start.getX()); slide.setToY(end.getY()-start.getY());
        slide.setOnFinished(e -> effects.getChildren().remove(tag));
        slide.play();
    }

    public void render() {
        var waiting = game.queue();
        if (selected!=null && !waiting.contains(selected)) {
            feedback.setText(words.text("gone",words.name(selected)));
            selected=null;
        }
        boolean paused = game.state()==Game.State.PAUSED;
        if (paused!=breakScreen.isVisible()) {
            desk.setDisable(paused);
            breakScreen.setVisible(paused);
            if (paused) {
                effects.getChildren().clear();
                resume.requestFocus();
            }
            else {
                feedback.setText(words.text("resumed"));
                pause.requestFocus();
            }
        }
        long sec = (game.remainingMillis()+999)/1000;
        time.setText("%d:%02d".formatted(sec/60,sec%60));
        score.setText(Integer.toString(game.score()));
        count.setText(words.text("count",waiting.size()));
        if (game.difficulty().shufflesQueue()) {
            int seconds = game.shuffleWarningSeconds();
            shuffleNotice.setText(seconds > 0
                    ? words.text("shuffle.warning",seconds,Difficulty.MIN_SHUFFLE_SIZE)
                    : words.text("shuffle.rule",Difficulty.SHUFFLE_INTERVAL_SECONDS,Difficulty.MIN_SHUFFLE_SIZE));
            shuffleNotice.pseudoClassStateChanged(PseudoClass.getPseudoClass("imminent"),seconds > 0);
        }
        if (!displayedOrder.equals(waiting) || grid.getChildren().isEmpty()) {
            displayedOrder = waiting;
            cards.keySet().retainAll(waiting);
            grid.getChildren().clear();
            for (int i=0; i<waiting.size(); i++) {
                GuestCard card = cards.computeIfAbsent(waiting.get(i),GuestCard::new);
                grid.add(card,i%2,i/2);
            }
            if (waiting.isEmpty()) grid.add(label(words.text("empty"),"caption"),0,0,2,1);
        }
        cards.forEach((visitor,card) -> card.refresh(visitor==selected));
        tiles.values().forEach(BoothTile::refresh);
    }

    private final class GuestCard extends Button {
        private final Visitor visitor;
        private final Label selectedMark = label("","selected-mark");
        private final Label patience = label("","patience");
        private final ProgressBar bar = new ProgressBar();

        GuestCard(Visitor visitor) {
            this.visitor = visitor;
            setOnAction(e -> select(visitor));
            getStyleClass().add("guest");
            Circle hole = DeskArt.dot(0,0,4,"#cbbba1");
            Region gap = new Region();
            HBox.setHgrow(gap,Priority.ALWAYS);
            HBox pin = new HBox(hole,gap,selectedMark);
            pin.setAlignment(Pos.CENTER_LEFT);
            pin.setMinHeight(17);
            Label interest = label(words.interest(visitor),"interest");
            interest.getStyleClass().add(visitor.interest().name().toLowerCase(Locale.ROOT));
            bar.setMaxWidth(Double.MAX_VALUE);
            VBox face = new VBox(3,pin,label(words.name(visitor),"guest-name"),interest,patience,bar);
            face.prefWidthProperty().bind(widthProperty().subtract(30));
            setGraphic(face);
            setMaxWidth(Double.MAX_VALUE);
        }

        void refresh(boolean chosen) {
            selectedMark.setText(chosen ? "✓ " + words.text("selected") : "");
            patience.setText(words.text("wait",(visitor.remainingMillis()+999)/1000));
            bar.setProgress(visitor.patienceFraction());
            pseudoClassStateChanged(PseudoClass.getPseudoClass("chosen"),chosen);
            bar.pseudoClassStateChanged(PseudoClass.getPseudoClass("urgent"),visitor.remainingMillis()<=5000);
            setAccessibleText(words.name(visitor)+" · "+words.interest(visitor)+" · "+patience.getText()+" "+selectedMark.getText());
        }
    }
}
