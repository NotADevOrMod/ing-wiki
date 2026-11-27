package io.aegis.wiki.core;

import java.util.Locale;

/** The two kinds of pack the wiki screen shows as tabs. */
public enum Tab {
    BENDERS("benders", "BendersMC"),
    INGAME("ingame", "In-Game");

    private final String id;
    private final String label;

    Tab(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    /** Returns the tab for a front-matter value, or null when it is not a known tab. */
    public static Tab fromId(String raw) {
        if (raw == null) {
            return null;
        }
        String key = raw.trim().toLowerCase(Locale.ROOT);
        for (Tab tab : values()) {
            if (tab.id.equals(key)) {
                return tab;
            }
        }
        return null;
    }
}
