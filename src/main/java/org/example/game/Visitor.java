package org.example.game;

public final class Visitor {
    private final String name;
    private final Interest interest;
    private final long patienceMillis;
    private long remainingMillis;

    Visitor(String name, Interest interest, int patienceSeconds) {
        this.name = name;
        this.interest = interest;
        patienceMillis = patienceSeconds * 1000L;
        remainingMillis = patienceMillis;
    }

    void waitInQueue(long millis) {
        remainingMillis = Math.max(0, remainingMillis - millis);
    }

    public String name() { return name; }
    public Interest interest() { return interest; }
    public long remainingMillis() { return remainingMillis; }
    public double patienceFraction() { return (double) remainingMillis / patienceMillis; }
}
