package org.example.game;

import java.util.ArrayList;
import java.util.List;

public abstract class Booth {
    private final Interest activity;
    private final int durationMillis;
    private final List<Visitor> guests = new ArrayList<>();
    private long remainingMillis;

    protected Booth(Interest activity, int durationMillis) {
        this.activity = activity;
        this.durationMillis = durationMillis;
    }

    protected abstract boolean readyToStart();

    Game.Dispatch admit(Visitor visitor) {
        if (isRunning()) return Game.Dispatch.BUSY;
        if (!visitor.interest().accepts(activity)) return Game.Dispatch.WRONG_INTEREST;
        guests.add(visitor);
        if (readyToStart()) remainingMillis = durationMillis;
        return Game.Dispatch.ACCEPTED;
    }

    int advance(long millis) {
        if (!isRunning()) return 0;
        remainingMillis = Math.max(0, remainingMillis - millis);
        if (isRunning()) return 0;
        int finished = guests.size();
        guests.clear();
        return finished;
    }

    public boolean isRunning() { return remainingMillis > 0; }
    public long remainingMillis() { return remainingMillis; }
    public int durationMillis() { return durationMillis; }
    public List<Visitor> guests() { return List.copyOf(guests); }
    protected int guestCount() { return guests.size(); }
}
