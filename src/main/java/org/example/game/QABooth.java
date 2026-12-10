package org.example.game;

public final class QABooth extends Booth {
    public QABooth() { this(GameRules.QA_SECONDS * 1000); }

    QABooth(int durationMillis) { super(Interest.QA, durationMillis); }

    @Override
    protected boolean readyToStart() {
        return guestCount() == 1;
    }
}
