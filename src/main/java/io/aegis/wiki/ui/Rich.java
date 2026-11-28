package io.aegis.wiki.ui;

import io.aegis.wiki.core.Icon;
import io.aegis.wiki.core.InlineText;

/** Measures and draws a line of text that may contain inline icons. */
final class Rich {

    private Rich() {}

    static int width(String text, Painter painter) {
        int total = 0;
        for (InlineText.Part part : InlineText.parse(text)) {
            switch (part) {
                case InlineText.Part.Text t -> total += painter.width(t.value());
                case InlineText.Part.Glyph g -> total += g.icon().size();
            }
        }
        return total;
    }

    /**
     * Draws the line inside a row of the given height. Text is centred vertically in the row, and
     * icons sit level with the text (small icons) or centred in the row (large icons).
     */
    static void draw(String text, Painter painter, int x, int y, int rowHeight, int argb) {
        int textY = y + 1 + (rowHeight - ArticleLayout.STEP) / 2;
        int cursor = x;
        for (InlineText.Part part : InlineText.parse(text)) {
            switch (part) {
                case InlineText.Part.Text t -> {
                    painter.text(t.value(), cursor, textY, argb);
                    cursor += painter.width(t.value());
                }
                case InlineText.Part.Glyph g -> {
                    Icon icon = g.icon();
                    int iconY = icon.large() ? y + (rowHeight - icon.size()) / 2 : textY;
                    if (!painter.icon(icon, cursor, iconY)) {
                        painter.rect(cursor, iconY, cursor + icon.size(), iconY + icon.size(), 0x40FFFFFF);
                    }
                    cursor += icon.size();
                }
            }
        }
    }

    /** The height a row needs for this line. */
    static int rowHeight(String text) {
        return InlineText.hasLargeIcon(text) ? ArticleLayout.ICON_STEP : ArticleLayout.STEP;
    }
}
