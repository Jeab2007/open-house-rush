package org.example.game;

public enum Difficulty {
    EASY(GameRules.ARRIVAL_INTERVAL_SECONDS * 1000, 1), MEDIUM(2000, 2), HARD(1500, 2);

    public static final int SHUFFLE_INTERVAL_SECONDS = 10;
    public static final int SHUFFLE_WARNING_SECONDS = 2;
    public static final int MIN_SHUFFLE_SIZE = 3;
    private final int arrivalIntervalMillis;

    private final int workshopCount;

    Difficulty(int arrivalIntervalMillis, int workshopCount) {
        this.workshopCount = workshopCount;
        this.arrivalIntervalMillis = arrivalIntervalMillis;
    }

    public int arrivalIntervalMillis() { return arrivalIntervalMillis; }
    public int workshopCount() { return workshopCount; }
    public boolean shufflesQueue() { return this == HARD; }
}
