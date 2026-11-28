package io.aegis.wiki.core;

/**
 * A small picture that can sit inside article text, written as {@code {heart}}, {@code {shank:half}},
 * {@code {item:diamond}} or {@code {block:obsidian}}.
 *
 * <p>Icons are never bundled with the mod. They are drawn at runtime from the player's own installed
 * game, so they follow the game version and any resource pack.
 *
 * @param name for hearts and shanks one of {@code full}, {@code half} or {@code empty}; for items and
 *             blocks the lowercase texture name such as {@code golden_carrot}
 */
public record Icon(Kind kind, String name) {

    public enum Kind { HEART, SHANK, ITEM, BLOCK }

    /** Hearts and shanks are drawn at the size of the in-game status bars. */
    public int size() {
        return large() ? 16 : 9;
    }

    /** Item and block icons are 16 pixels and need taller rows than plain text. */
    public boolean large() {
        return kind == Kind.ITEM || kind == Kind.BLOCK;
    }
}
