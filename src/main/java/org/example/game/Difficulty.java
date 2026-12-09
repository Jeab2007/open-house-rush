package org.example.game;

public enum Difficulty {
    EASY(GameRules.ARRIVAL_INTERVAL_SECONDS * 1000), MEDIUM(3000), HARD(2500);

    public static final int SHUFFLE_INTERVAL_SECONDS = 10;
    public static final int SHUFFLE_WARNING_SECONDS = 2;
    public static final int MIN_SHUFFLE_SIZE = 3;
    private final int arrivalIntervalMillis;

    Difficulty(int arrivalIntervalMillis) {
        this.arrivalIntervalMillis = arrivalIntervalMillis;
    }

    public int arrivalIntervalMillis() { return arrivalIntervalMillis; }
    public boolean shufflesQueue() { return this == HARD; }
}
