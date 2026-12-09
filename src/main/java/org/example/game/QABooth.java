package org.example.game;

public final class QABooth extends Booth {
    public QABooth() { super(Interest.QA, GameRules.QA_SECONDS); }

    @Override
    protected boolean readyToStart() {
        return guestCount() == 1;
    }
}
