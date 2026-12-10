package org.example.game;

public final class WorkshopBooth extends Booth {
    public WorkshopBooth() { this(GameRules.WORKSHOP_SECONDS * 1000); }

    WorkshopBooth(int durationMillis) { super(Interest.WORKSHOP, durationMillis); }

    @Override
    protected boolean readyToStart() {
        return guestCount() == GameRules.WORKSHOP_SIZE;
    }
}
