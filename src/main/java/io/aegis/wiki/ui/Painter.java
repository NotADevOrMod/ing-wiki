package io.aegis.wiki.ui;

import io.aegis.wiki.core.Icon;

/**
 * The few drawing and measuring operations article layout needs.
 *
 * <p>Layout talks to this interface instead of Minecraft, which keeps it free of game code and lets
 * the one class that touches Minecraft's renderer live in a single place.
 */
public interface Painter {

    int width(String text);

    void text(String text, int x, int y, int argb);

    /** Fills the rectangle from (x1, y1) up to but not including (x2, y2). */
    void rect(int x1, int y1, int x2, int y2, int argb);

    /**
     * Draws an inline icon with its top-left corner at (x, y), at {@link Icon#size()} pixels square.
     * Returns false when the icon could not be drawn, so the caller can show a placeholder.
     */
    boolean icon(Icon icon, int x, int y);

    /** Shortens plain text with an ellipsis so it fits in maxWidth pixels. */
    default String fit(String text, int maxWidth) {
        if (width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }
}
