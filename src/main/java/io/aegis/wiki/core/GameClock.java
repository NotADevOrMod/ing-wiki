package io.aegis.wiki.core;

/** Converts Minecraft day ticks to the in-game clock face (tick 0 is 6:00 AM). */
public final class GameClock {

    public static final int TICKS_PER_DAY = 24000;

    private GameClock() {}

    public static String format(int tick) {
        int hours24 = (6 + Math.floorDiv(tick, 1000)) % 24;
        int minutes = Math.floorMod(tick, 1000) * 60 / 1000;
        int hours12 = hours24 % 12 == 0 ? 12 : hours24 % 12;
        String suffix = hours24 < 12 ? "AM" : "PM";
        return hours12 + ":" + (minutes < 10 ? "0" : "") + minutes + " " + suffix;
    }
}
