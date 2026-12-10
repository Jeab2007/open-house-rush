package org.example.game;

import java.util.EnumMap;

public final class TableUpgrades {
    public enum Table {
        QA("Q&A", GameRules.QA_SECONDS, 200, 60, 110, 180, 270, 380),
        WORKSHOP("Workshop", GameRules.WORKSHOP_SECONDS, 300, 90, 160, 250, 370, 520);

        private final String title;
        private final int baseMillis;
        private final int savingsMillis;
        private final int[] prices;

        Table(String title, int baseSeconds, int savingsMillis, int... prices) {
            this.title = title;
            this.baseMillis = baseSeconds * 1000;
            this.savingsMillis = savingsMillis;
            this.prices = prices;
        }

        public String title() { return title; }
        public int maxLevel() { return prices.length; }
        public int durationMillis(int level) { return baseMillis - level * savingsMillis; }
    }

    private final EnumMap<Table,Integer> levels = new EnumMap<>(Table.class);
    private long coins;

    public int level(Table table) { return levels.getOrDefault(table, 0); }
    public int durationMillis(Table table) { return table.durationMillis(level(table)); }
    public long balance() { return coins; }

    public int creditRound(int score) {
        int reward = Math.max(0, score);
        coins += reward;
        return reward;
    }

    public boolean isMaxed(Table table) {
        return level(table) == table.maxLevel();
    }

    public int nextPrice(Table table) {
        return table.prices[level(table)];
    }

    public boolean canBuy(Table table) {
        return !isMaxed(table) && coins >= nextPrice(table);
    }

    public boolean buy(Table table) {
        if (!canBuy(table)) return false;
        coins -= nextPrice(table);
        levels.put(table, level(table) + 1);
        return true;
    }
}
