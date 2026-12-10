package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import org.example.game.*;
import org.example.ui.*;
import java.util.Random;
import static org.example.game.GameRules.*;
import org.example.game.TableUpgrades.Table;
import static org.example.ui.DeskArt.label;

public final class Main extends Application {
    private final GameClock clock = new GameClock(Platform::runLater);
    private Scene scene;
    private GameAudio audio;
    private Game game;
    private GameBoard board;
    private final TableUpgrades upgrades = new TableUpgrades();
    private String language = "th";
    private Difficulty difficulty = Difficulty.EASY;
    private Words words = new Words(language);

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage stage) {
        audio = new GameAudio();
        for (String file : new String[]{"kanit/Kanit-Medium.ttf","kanit/Kanit-Bold.ttf","bungee/Bungee-Regular.ttf"}) {
            String url = Main.class.getResource("/org/example/ui/fonts/"+file).toExternalForm();
            Font.loadFont(url,16);
        }
        scene = new Scene(new StackPane(), 1040, 690);
        scene.getStylesheets().add(Main.class.getResource("/org/example/ui/game.css").toExternalForm());
        stage.setTitle("Open House Rush");
        stage.setScene(scene);
        stage.setMinWidth(880); stage.setMinHeight(625);
        showWelcome();
        stage.show();
    }

    private void showWelcome() {
        audio.playMusic(GameAudio.Track.HOME);
        Button settings = action(words.text("settings"),"secondary",this::showSettings);
        settings.setId("settings");
        settings.setGraphic(DeskArt.gear());
        Button shop = action(words.text("upgrade.shop"),"secondary",this::showUpgradeShop);
        shop.setId("upgrade-shop");
        HBox tools = new HBox(12,coinBalance(),shop,settings);
        tools.setAlignment(Pos.CENTER_RIGHT);
        Label title = label("OPEN HOUSE","hero");
        Label rush = label("RUSH","rush");
        Label mode = wrap(words.text("mode.summary",levelName(difficulty),modeDescription()));
        mode.getStyleClass().add("mode-summary");
        VBox brief = new VBox(8,title,rush,label(words.text("brief",ROUND_SECONDS),"subtitle"),
                wrap(words.text("how")),label(words.text("points",COMPLETION_POINTS,WALKOUT_PENALTY),"points"),
                mode,action(words.text("start"),"primary",this::newRound));
        brief.setAlignment(Pos.CENTER_LEFT);
        Button quit = action(words.text("quit"),"secondary",Platform::exit);
        quit.setId("quit");
        showDeskPage(brief,tools,tableGuide(),new HBox(quit));
    }

    private String levelName(Difficulty level) {
        return words.text("level." + level.name());
    }

    private String modeDescription() {
        String interval = java.math.BigDecimal.valueOf(difficulty.arrivalIntervalMillis(),3)
                .stripTrailingZeros().toPlainString();
        String description = words.text("mode.arrivals",interval);
        if (difficulty.shufflesQueue()) {
            description += " · " + words.text("mode.shuffle",Difficulty.SHUFFLE_INTERVAL_SECONDS);
        }
        return description;
    }

    private void showSettings() {
        ToggleGroup languages = new ToggleGroup();
        HBox languageRow = new HBox(8);
        for (String code : new String[]{"th","en"}) {
            RadioButton option = choice(code.equals("th") ? "ไทย" : "English",languages,code.equals(language));
            option.setOnAction(e -> {
                language = code;
                words = new Words(code);
                showSettings();
            });
            languageRow.getChildren().add(option);
        }
        Label description = wrap(modeDescription());
        ToggleGroup levels = new ToggleGroup();
        HBox levelRow = new HBox(8);
        for (Difficulty level : Difficulty.values()) {
            RadioButton option = choice(levelName(level),levels,level == difficulty);
            option.setOnAction(e -> {
                difficulty = level;
                description.setText(modeDescription());
            });
            levelRow.getChildren().add(option);
        }
        CheckBox sound = new CheckBox(words.text("sound"));
        sound.setId("sound-toggle");
        sound.setSelected(audio.isEnabled());
        sound.setOnAction(e -> audio.setEnabled(sound.isSelected()));
        Button done = action(words.text("done"),"primary",this::showWelcome);
        VBox sheet = new VBox(10,label(words.text("settings"),"section"),
                label(words.text("setting.language"),"body"),languageRow,
                label(words.text("setting.level"),"body"),levelRow,description,sound,done);
        sheet.setPrefWidth(360);
        showHomeOverlay(sheet,done);
    }

    private void showUpgradeShop() {
        Button done = action(words.text("done"),"primary",this::showWelcome);
        VBox sheet = new VBox(12,label(words.text("upgrade.shop"),"section"),coinBalance(),
                upgradeRow(Table.QA),upgradeRow(Table.WORKSHOP),wrap(words.text("upgrade.note")),done);
        sheet.setPrefWidth(495);
        showHomeOverlay(sheet,done);
    }

    private VBox upgradeRow(Table table) {
        int level = upgrades.level(table);
        double current = upgrades.durationMillis(table) / 1000.0;
        boolean maxed = upgrades.isMaxed(table);
        String details = maxed ? words.text("upgrade.max",current)
                : words.text("upgrade.preview",current,table.durationMillis(level + 1) / 1000.0);
        VBox info = new VBox(2,label(table.title() + "  ·  "
                + words.text("upgrade.level",level,table.maxLevel()),"body"),label(details,"caption"));
        VBox row = new VBox(5,info);
        row.getStyleClass().add("upgrade-row");
        if (!maxed) {
            Button buy = action(words.text("upgrade.buy",upgrades.nextPrice(table)),"secondary",() -> {
                if (upgrades.buy(table)) showUpgradeShop();
            });
            buy.setId(table == Table.QA ? "buy-qa" : "buy-workshop");
            buy.setDisable(!upgrades.canBuy(table));
            Label unavailable = label(words.text("upgrade.insufficient"),"caption");
            row.getChildren().add(buy);
            if (buy.isDisabled()) row.getChildren().add(unavailable);
        }
        return row;
    }

    private void showHomeOverlay(VBox sheet, Button done) {
        showWelcome();
        var home = scene.getRoot();
        StackPane root = new StackPane();
        scene.setRoot(root);
        home.setDisable(true);
        StackPane paper = DeskArt.clipboard(sheet);
        paper.setMaxSize(Region.USE_PREF_SIZE,Region.USE_PREF_SIZE);
        StackPane overlay = new StackPane(paper);
        overlay.getStyleClass().add("break-screen");
        root.getChildren().addAll(home,overlay);
        done.requestFocus();
    }

    private RadioButton choice(String name, ToggleGroup group, boolean selected) {
        RadioButton option = new RadioButton(name);
        option.setToggleGroup(group);
        option.setSelected(selected);
        option.getStyleClass().add("setting-choice");
        return option;
    }

    private Label wrap(String text) {
        Label label = label(text,"body");
        label.setWrapText(true);
        return label;
    }

    private VBox tableGuide() {
        VBox plan = new VBox(5,label(words.text("diagram"),"section"),
                label("Q&A","mini-title"),new TablePlan(true,1,words),
                label(words.text("rule.qa",upgrades.durationMillis(Table.QA)/1000.0),"caption"),
                label(difficulty.workshopCount() == 1 ? "Workshop" : "Workshop 1 + 2","mini-title"),new TablePlan(false,WORKSHOP_SIZE,words),
                label(words.text("rule.ws",WORKSHOP_SIZE,upgrades.durationMillis(Table.WORKSHOP)/1000.0),"caption"));
        return plan;
    }

    private void showDeskPage(VBox content, HBox tools, VBox plan, HBox... footer) {
        plan.getStyleClass().add("plan-paper");
        plan.setAlignment(Pos.CENTER);
        plan.setRotate(2);
        Group pencil = DeskArt.pencil();
        pencil.setRotate(-15);
        StackPane drawing = new StackPane(plan,pencil);
        StackPane.setAlignment(pencil,Pos.BOTTOM_RIGHT);
        pencil.setTranslateY(6);
        StackPane clipboard = DeskArt.clipboard(content);
        clipboard.setPrefWidth(450);
        HBox papers = new HBox(28,clipboard,drawing);
        papers.setAlignment(Pos.CENTER);
        VBox body = new VBox(18,tools,papers);
        body.getChildren().addAll(footer);
        body.setAlignment(Pos.CENTER);
        body.getStyleClass().add("menu-page");
        body.setMaxWidth(960);
        scene.setRoot(DeskArt.desk(body));
    }

    private Button action(String text, String style, Runnable handler) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        button.setOnAction(e -> handler.run());
        return button;
    }

    private void newRound() {
        clock.stop();
        game = new Game(new Random(),difficulty,upgrades);
        board = new GameBoard(game,clock::sync,this::togglePause,this::leaveRound,words);
        scene.setRoot(board);
        audio.playMusic(GameAudio.Track.ROUND);
        clock.start(this::advance);
    }

    private Label coinBalance() {
        return label(words.text("coins.balance",upgrades.balance()),"duration");
    }

    private void advance(long millis) {
        if (game == null || game.state() != Game.State.PLAYING) return;
        int completedBefore = game.completed();
        int walkedOutBefore = game.walkedOut();
        game.advanceMillis(millis);
        if (game.completed() > completedBefore) audio.activityCompleted();
        if (game.walkedOut() > walkedOutBefore) audio.visitorWalkedOut();
        if (game.state() == Game.State.FINISHED) {
            clock.stop();
            int earned = upgrades.creditRound(game.score());
            showResult(earned);
        } else board.render();
    }

    private void togglePause() {
        if (game.state() == Game.State.PAUSED) {
            game.resume();
            clock.start(this::advance);
        } else {
            clock.sync();
            if (game.state() == Game.State.FINISHED) return;
            clock.stop();
            game.pause();
        }
        board.render();
    }

    private void leaveRound() {
        clock.stop();
        board = null;
        game = null;
        showWelcome();
    }

    private void showResult(int earned) {
        Label total = label(Integer.toString(game.score()),"result-total");
        VBox details = new VBox(9,label("OPEN HOUSE RUSH","mini-title"),label(words.text("ended"),"result-title"),
                label(words.text("final"),"caption"),total,
                label(words.text("coins.earned",earned),"points"),coinBalance(),

                new HBox(10,action(words.text("again"),"primary",this::newRound),
                        action(words.text("home"),"secondary",this::showWelcome)));
        details.setAlignment(Pos.CENTER_LEFT);
        VBox receipt = new VBox(14,label(words.text("receipt"),"section"),
                label(words.text("served"),"body"),
                label("%d × %d   =   +%d".formatted(game.completed(),COMPLETION_POINTS,
                        game.completed()*COMPLETION_POINTS),"receipt-plus"),
                new Separator(),label(words.text("left"),"body"),
                label("%d × −%d   =   −%d".formatted(game.walkedOut(),WALKOUT_PENALTY,
                        game.walkedOut()*WALKOUT_PENALTY),"receipt-minus"));
        receipt.setPrefWidth(295);
        showDeskPage(details,new HBox(),receipt);
    }

    @Override
    public void stop() {
        clock.close();
        if (audio != null) audio.close();
    }
}
