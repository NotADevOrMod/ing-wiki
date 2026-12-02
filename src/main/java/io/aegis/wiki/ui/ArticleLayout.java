package io.aegis.wiki.ui;

import io.aegis.wiki.core.Article;
import io.aegis.wiki.core.Block;
import io.aegis.wiki.core.GameClock;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns an article into visual rows.
 *
 * <p>Each row is drawn whole or not at all, so scrolling by rows never cuts a line of text in half.
 */
public final class ArticleLayout {

    /** Height of Minecraft's default font, in GUI pixels. */
    public static final int LINE_HEIGHT = 9;

    public static final int TEXT = 0xFFE4E6EB;
    public static final int MUTED = 0xFF9AA0A6;
    public static final int GOLD = 0xFFFFC857;
    public static final int GOOD = 0xFF6FD08C;

    static final int STEP = LINE_HEIGHT + 2;
    /** Row height when a line holds a 16 pixel item or block icon. */
    static final int ICON_STEP = 18;
    private static final int BAR_HEIGHT = 16;
    private static final int[] PALETTE = {
        0xFF4C8BF5, 0xFF4CAF7A, 0xFFE6A23C, 0xFFB46BDB, 0xFFD9605A, 0xFF4FB3BF
    };

    /** One visual row of an article. */
    public interface Row {
        int height();

        void draw(Painter painter, int x, int y);
    }

    private ArticleLayout() {}

    public static List<Row> build(Article article, int width, Painter painter) {
        List<Row> rows = new ArrayList<>();
        for (Block block : article.blocks()) {
            switch (block) {
                case Block.Heading heading -> {
                    rows.add(new Spacer(4));
                    rows.add(new HeadingRow(painter.fit(heading.text(), width), width));
                }
                case Block.Paragraph paragraph -> {
                    for (String segment : paragraph.text().split("\n", -1)) {
                        for (String line : wrap(segment, width, painter)) {
                            rows.add(new TextRow(line, TEXT, 0, ""));
                        }
                    }
                    rows.add(new Spacer(4));
                }
                case Block.Bullet bullet -> {
                    List<String> lines = wrap(bullet.text(), width - 10, painter);
                    for (int i = 0; i < lines.size(); i++) {
                        rows.add(new TextRow(lines.get(i), TEXT, 10, i == 0 ? "\u2022" : ""));
                    }
                }
                case Block.Callout callout -> {
                    List<String> lines = wrap(callout.text(), width - 14, painter);
                    rows.add(new Spacer(2));
                    for (int i = 0; i < lines.size(); i++) {
                        rows.add(new CalloutRow(lines.get(i), i == 0, i == lines.size() - 1, width));
                    }
                    rows.add(new Spacer(4));
                }
                case Block.Table table -> {
                    addTable(rows, table, width, painter);
                    rows.add(new Spacer(4));
                }
                case Block.Timeline timeline -> {
                    addTimeline(rows, timeline, width);
                    rows.add(new Spacer(4));
                }
            }
        }
        return rows;
    }

    public static int colorFor(int index) {
        return PALETTE[index % PALETTE.length];
    }

    // ---- blocks -----------------------------------------------------------------------------

    private static void addTable(List<Row> rows, Block.Table table, int width, Painter painter) {
        int columns = table.header().size();
        List<List<String>> all = new ArrayList<>();
        all.add(table.header());
        all.addAll(table.rows());

        int[] natural = new int[columns];
        int[] minimum = new int[columns];
        for (int c = 0; c < columns; c++) {
            for (List<String> row : all) {
                String cell = row.get(c);
                natural[c] = Math.max(natural[c], Rich.width(cell, painter) + 2 * TableRow.PAD);
                minimum[c] = Math.max(minimum[c], longestWord(cell, painter) + 2 * TableRow.PAD);
            }
        }
        int[] widths = columnWidths(natural, minimum, width);

        for (int r = 0; r < all.size(); r++) {
            List<List<String>> wrapped = new ArrayList<>();
            for (int c = 0; c < columns; c++) {
                wrapped.add(wrap(all.get(r).get(c), widths[c] - 2 * TableRow.PAD, painter));
            }
            rows.add(new TableRow(wrapped, widths, r == 0, r > 0 && r % 2 == 0));
        }
    }

    /**
     * Picks column widths. Columns keep their natural width when everything fits. Otherwise each
     * column gets at least its longest word, and the remaining space is shared in proportion to how
     * much more room each column would like, so long text wraps instead of being cut off.
     */
    static int[] columnWidths(int[] natural, int[] minimum, int width) {
        int columns = natural.length;
        int[] widths = new int[columns];
        int naturalSum = 0;
        int minimumSum = 0;
        for (int c = 0; c < columns; c++) {
            naturalSum += natural[c];
            minimumSum += minimum[c];
        }

        if (naturalSum <= width) {
            int extra = width - naturalSum;
            for (int c = 0; c < columns; c++) {
                widths[c] = natural[c] + extra / columns;
            }
            widths[columns - 1] += extra - (extra / columns) * columns;
        } else if (minimumSum >= width) {
            for (int c = 0; c < columns; c++) {
                widths[c] = Math.max(1, minimum[c] * width / minimumSum);
            }
        } else {
            int spare = width - minimumSum;
            int wanted = 0;
            for (int c = 0; c < columns; c++) {
                wanted += natural[c] - minimum[c];
            }
            int used = 0;
            for (int c = 0; c < columns; c++) {
                int share = wanted == 0 ? 0 : (int) ((long) spare * (natural[c] - minimum[c]) / wanted);
                widths[c] = minimum[c] + share;
                used += widths[c];
            }
            widths[columns - 1] += width - used;
        }
        return widths;
    }

    private static int longestWord(String text, Painter painter) {
        int longest = 0;
        for (String word : text.split("\\s+")) {
            longest = Math.max(longest, Rich.width(word, painter));
        }
        return longest;
    }

    private static void addTimeline(List<Row> rows, Block.Timeline timeline, int width) {
        rows.add(new Spacer(2));
        rows.add(new BarRow(timeline, width));
        rows.add(new AxisRow(timeline, width));
        boolean clock = timeline.total() == GameClock.TICKS_PER_DAY;
        for (int i = 0; i < timeline.spans().size(); i++) {
            rows.add(new LegendRow(timeline.spans().get(i), colorFor(i), clock, width));
        }
    }

    // ---- text helpers -----------------------------------------------------------------------

    static List<String> wrap(String text, int maxWidth, Painter painter) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (line.length() == 0) {
                line.append(word);
            } else if (Rich.width(line + " " + word, painter) <= maxWidth) {
                line.append(' ').append(word);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }
        if (line.length() > 0 || lines.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    // ---- rows -------------------------------------------------------------------------------

    private record Spacer(int height) implements Row {
        @Override
        public void draw(Painter painter, int x, int y) {}
    }

    private record TextRow(String text, int color, int indent, String marker) implements Row {
        @Override
        public int height() {
            return Rich.rowHeight(text);
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            if (!marker.isEmpty()) {
                painter.text(marker, x + 2, y + 1 + (height() - STEP) / 2, GOLD);
            }
            Rich.draw(text, painter, x + indent, y, height(), color);
        }
    }

    private record HeadingRow(String text, int width) implements Row {
        @Override
        public int height() {
            return STEP + 4;
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            painter.text(text, x, y + 1, GOLD);
            painter.rect(x, y + STEP + 1, x + width, y + STEP + 2, 0x66FFC857);
        }
    }

    private record CalloutRow(String text, boolean top, boolean bottom, int width) implements Row {
        private static final int EDGE = 3;

        @Override
        public int height() {
            return Rich.rowHeight(text) + (top ? EDGE : 0) + (bottom ? EDGE : 0);
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            painter.rect(x, y, x + width, y + height(), 0x40FFC857);
            painter.rect(x, y, x + 3, y + height(), GOLD);
            Rich.draw(text, painter, x + 9, y + (top ? EDGE : 0), Rich.rowHeight(text), TEXT);
        }
    }

    private record TableRow(List<List<String>> cells, int[] widths, boolean header, boolean shaded) implements Row {
        static final int PAD = 4;

        private int lineCount() {
            int most = 1;
            for (List<String> cell : cells) {
                most = Math.max(most, cell.size());
            }
            return most;
        }

        /** The height of line i: tall enough for the tallest cell on that line. */
        private int lineHeight(int line) {
            int tallest = STEP;
            for (List<String> cell : cells) {
                if (line < cell.size()) {
                    tallest = Math.max(tallest, Rich.rowHeight(cell.get(line)));
                }
            }
            return tallest;
        }

        @Override
        public int height() {
            int total = 3;
            for (int line = 0; line < lineCount(); line++) {
                total += lineHeight(line);
            }
            return total;
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            int total = 0;
            for (int w : widths) {
                total += w;
            }
            if (header) {
                painter.rect(x, y, x + total, y + height(), 0xFF2B3A55);
            } else if (shaded) {
                painter.rect(x, y, x + total, y + height(), 0x26FFFFFF);
            }
            int lineY = y + 1;
            for (int line = 0; line < lineCount(); line++) {
                int rowHeight = lineHeight(line);
                int cellX = x;
                for (int c = 0; c < widths.length; c++) {
                    List<String> lines = cells.get(c);
                    if (line < lines.size()) {
                        Rich.draw(lines.get(line), painter, cellX + PAD, lineY, rowHeight, header ? GOLD : TEXT);
                    }
                    cellX += widths[c];
                }
                lineY += rowHeight;
            }
        }
    }

    private record BarRow(Block.Timeline timeline, int width) implements Row {
        @Override
        public int height() {
            return BAR_HEIGHT + 2;
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            painter.rect(x, y, x + width, y + BAR_HEIGHT, 0xFF30343B);
            for (int i = 0; i < timeline.spans().size(); i++) {
                Block.Span span = timeline.spans().get(i);
                int from = x + (int) ((long) span.start() * width / timeline.total());
                int to = x + (int) ((long) span.end() * width / timeline.total());
                painter.rect(from, y, to, y + BAR_HEIGHT, colorFor(i));
                int labelWidth = painter.width(span.label());
                if (labelWidth + 4 <= to - from) {
                    painter.text(span.label(), from + (to - from - labelWidth) / 2,
                            y + (BAR_HEIGHT - LINE_HEIGHT) / 2 + 1, 0xFFFFFFFF);
                }
            }
        }
    }

    private record AxisRow(Block.Timeline timeline, int width) implements Row {
        private static final int MARKS = 4;

        @Override
        public int height() {
            return 4 + STEP;
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            boolean clock = timeline.total() == GameClock.TICKS_PER_DAY;
            for (int mark = 0; mark <= MARKS; mark++) {
                int tick = timeline.total() * mark / MARKS;
                int at = x + (int) ((long) tick * width / timeline.total());
                painter.rect(Math.min(at, x + width - 1), y, Math.min(at, x + width - 1) + 1, y + 3, MUTED);

                String label = clock ? GameClock.format(tick) : String.valueOf(tick);
                int labelWidth = painter.width(label);
                int labelX = mark == 0 ? x : mark == MARKS ? x + width - labelWidth : at - labelWidth / 2;
                painter.text(label, labelX, y + 4, MUTED);
            }
        }
    }

    private record LegendRow(Block.Span span, int color, boolean clock, int width) implements Row {
        @Override
        public int height() {
            return STEP;
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            painter.rect(x, y + 2, x + 6, y + 8, color);
            String ticks = span.start() + "-" + span.end();
            String detail = clock
                    ? ticks + "  (" + GameClock.format(span.start()) + " - " + GameClock.format(span.end()) + ")"
                    : ticks;
            painter.text(painter.fit(span.label() + "  " + detail, width - 10), x + 10, y + 1, TEXT);
        }
    }
}
