package org.example.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.random.RandomGenerator;

import static org.example.game.GameRules.*;

public final class Game {
    public enum State { PLAYING, PAUSED, FINISHED }
    public enum Dispatch { ACCEPTED, BUSY, WRONG_INTEREST, NOT_IN_QUEUE, NOT_PLAYING, UNKNOWN_BOOTH }

    private static final List<String> NAMES = List.of("อิง", "นนท์", "ฟ้า", "ภู", "ปัน", "ข้าว", "บัว", "วิน",
            "ฝน", "กล้า", "มิ้น", "กัน", "ใบเตย", "ไผ่", "มุก", "พีท", "แพร", "นัท", "ริว", "ดาว", "เนย");
    private final RandomGenerator random;
    private final Difficulty difficulty;
    private long nextShuffleMillis;
    private final List<Visitor> queue = new ArrayList<>();
    private final Booth qa;
    private final List<Booth> booths;
    private State state = State.PLAYING;
    private long elapsedMillis;
    private long nextArrivalMillis = FIRST_ARRIVAL_SECONDS * 1000L;
    private int arrivals;
    private int completed;
    private int walkedOut;

    public Game(RandomGenerator random) {
        this(random, Difficulty.EASY);
    }

    public Game(RandomGenerator random, Difficulty difficulty) {
        this(random, difficulty, new TableUpgrades());
    }

    public Game(RandomGenerator random, Difficulty difficulty, TableUpgrades upgrades) {
        this.random = random;
        this.difficulty = difficulty;
        qa = new QABooth(upgrades.durationMillis(TableUpgrades.Table.QA));
        int workshopMillis = upgrades.durationMillis(TableUpgrades.Table.WORKSHOP);
        List<Booth> tables = new ArrayList<>();
        tables.add(qa);
        for (int i = 0; i < difficulty.workshopCount(); i++) tables.add(new WorkshopBooth(workshopMillis));
        booths = List.copyOf(tables);
        nextShuffleMillis = difficulty.shufflesQueue() ? Difficulty.SHUFFLE_INTERVAL_SECONDS * 1000L : Long.MAX_VALUE;
        queue.add(new Visitor("พลอย", Interest.WORKSHOP, OPENING_PATIENCE_SECONDS));
        queue.add(new Visitor("ต้น", Interest.QA, OPENING_PATIENCE_SECONDS));
        queue.add(new Visitor("ก้อง", Interest.WORKSHOP, OPENING_PATIENCE_SECONDS));
        queue.add(new Visitor("เมย์", Interest.EITHER, OPENING_PATIENCE_SECONDS));
    }

    public Dispatch dispatch(Visitor visitor, Booth booth) {
        if (state != State.PLAYING) return Dispatch.NOT_PLAYING;
        if (!queue.contains(visitor)) return Dispatch.NOT_IN_QUEUE;
        if (!booths.contains(booth)) return Dispatch.UNKNOWN_BOOTH;
        Dispatch result = booth.admit(visitor);
        if (result == Dispatch.ACCEPTED) queue.remove(visitor);
        return result;
    }

    public void advanceMillis(long millis) {
        if (millis < 0) throw new IllegalArgumentException("negative elapsed time");
        if (state != State.PLAYING || millis == 0) return;
        long target = elapsedMillis + Math.min(millis, remainingMillis());
        // At the closing instant, freeze the round before scoring any event due then.
        long lastActive = Math.min(target, ROUND_SECONDS * 1000L - 1);
        long nextEvent = Math.min(nextArrivalMillis, nextShuffleMillis);
        while (nextEvent <= lastActive) {
            advanceTo(nextEvent);
            if (nextEvent == nextArrivalMillis) {
                addArrival();
                nextArrivalMillis += difficulty.arrivalIntervalMillis();
            }
            if (nextEvent == nextShuffleMillis) {
                shuffleQueue();
                nextShuffleMillis += Difficulty.SHUFFLE_INTERVAL_SECONDS * 1000L;
            }
            nextEvent = Math.min(nextArrivalMillis, nextShuffleMillis);
        }
        advanceTo(lastActive);
        elapsedMillis = target;
        if (remainingMillis() == 0) state = State.FINISHED;
    }

    private void advanceTo(long time) {
        long delta = time - elapsedMillis;
        for (Booth booth : booths) completed += booth.advance(delta);
        Iterator<Visitor> visitors = queue.iterator();
        while (visitors.hasNext()) {
            Visitor visitor = visitors.next();
            visitor.waitInQueue(delta);
            if (visitor.remainingMillis() == 0) {
                visitors.remove();
                walkedOut++;
            }
        }
        elapsedMillis = time;
    }

    private void shuffleQueue() {
        if (queue.size() < Difficulty.MIN_SHUFFLE_SIZE) return;
        List<Visitor> before = List.copyOf(queue);
        Collections.shuffle(queue, random);
        // A random permutation can be the original order, even with several tags.
        if (queue.equals(before)) Collections.rotate(queue, 1);
    }

    public int shuffleWarningSeconds() {
        if (nextShuffleMillis >= ROUND_SECONDS * 1000L) return 0;
        long until = nextShuffleMillis - elapsedMillis;
        if (until > Difficulty.SHUFFLE_WARNING_SECONDS * 1000L) return 0;
        return (int) ((until + 999) / 1000);
    }

    public Difficulty difficulty() { return difficulty; }

    private void addArrival() {
        Interest[] interests = Interest.values();
        Interest interest = interests[random.nextInt(interests.length)];
        int patience = random.nextInt(MIN_PATIENCE_SECONDS, MAX_PATIENCE_SECONDS + 1);
        queue.add(new Visitor(NAMES.get(arrivals++ % NAMES.size()), interest, patience));
    }

    public void pause() { if (state == State.PLAYING) state = State.PAUSED; }
    public void resume() { if (state == State.PAUSED) state = State.PLAYING; }
    public long remainingMillis() { return ROUND_SECONDS * 1000L - elapsedMillis; }
    public State state() { return state; }
    public int completed() { return completed; }
    public int walkedOut() { return walkedOut; }
    public int score() { return completed * COMPLETION_POINTS - walkedOut * WALKOUT_PENALTY; }
    public List<Visitor> queue() { return List.copyOf(queue); }
    public Booth qa() { return qa; }
    public Booth workshop() { return booths.get(1); }
    public List<Booth> booths() { return booths; }
}
