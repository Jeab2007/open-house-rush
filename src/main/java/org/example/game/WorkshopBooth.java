package org.example.game;

public final class WorkshopBooth extends Booth {
    public WorkshopBooth() { super(Interest.WORKSHOP, GameRules.WORKSHOP_SECONDS); }

    @Override
    protected boolean readyToStart() {
        return guestCount() == GameRules.WORKSHOP_SIZE;
    }
}
