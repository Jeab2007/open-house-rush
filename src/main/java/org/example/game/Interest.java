package org.example.game;

public enum Interest {
    QA("Q&A เท่านั้น"), WORKSHOP("Workshop เท่านั้น"), EITHER("เข้าได้ทั้งสองบูธ");

    private final String label;

    Interest(String label) { this.label = label; }
    public String label() { return label; }
    boolean accepts(Interest activity) { return this == EITHER || this == activity; }
}
