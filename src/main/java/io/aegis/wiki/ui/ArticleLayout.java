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

    private static final int STEP = LINE_HEIGHT + 2;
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
                    for (String line : wrap(paragraph.text(), width, painter)) {
                        rows.add(new TextRow(line, TEXT, 0, ""));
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
        int[] natural = new int[columns];
        for (int c = 0; c < columns; c++) {
            int widest = painter.width(table.header().get(c));
            for (List<String> row : table.rows()) {
                widest = Math.max(widest, painter.width(row.get(c)));
            }
            natural[c] = widest + 2 * TableRow.PAD;
        }

        int sum = 0;
        for (int w : natural) {
            sum += w;
        }
        int[] widths = new int[columns];
        if (sum <= width) {
            int extra = width - sum;
            for (int c = 0; c < columns; c++) {
                widths[c] = natural[c] + extra / columns;
            }
            widths[columns - 1] += extra - (extra / columns) * columns;
        } else {
            for (int c = 0; c < columns; c++) {
                widths[c] = Math.max(24, natural[c] * width / sum);
            }
        }

        rows.add(new TableRow(table.header(), widths, true, false));
        for (int r = 0; r < table.rows().size(); r++) {
            rows.add(new TableRow(table.rows().get(r), widths, false, r % 2 == 1));
        }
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
            } else if (painter.width(line + " " + word) <= maxWidth) {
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
            return STEP;
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            if (!marker.isEmpty()) {
                painter.text(marker, x + 2, y + 1, GOLD);
            }
            painter.text(text, x + indent, y + 1, color);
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
            return STEP + (top ? EDGE : 0) + (bottom ? EDGE : 0);
        }

        @Override
        public void draw(Painter painter, int x, int y) {
            painter.rect(x, y, x + width, y + height(), 0x40FFC857);
            painter.rect(x, y, x + 3, y + height(), GOLD);
            painter.text(text, x + 9, y + (top ? EDGE : 0) + 1, TEXT);
        }
    }

    private record TableRow(List<String> cells, int[] widths, boolean header, boolean shaded) implements Row {
        static final int PAD = 4;

        @Override
        public int height() {
            return STEP + 3;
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
            int cellX = x;
            for (int c = 0; c < widths.length; c++) {
                String text = painter.fit(cells.get(c), widths[c] - 2 * PAD);
                painter.text(text, cellX + PAD, y + 2, header ? GOLD : TEXT);
                cellX += widths[c];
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
