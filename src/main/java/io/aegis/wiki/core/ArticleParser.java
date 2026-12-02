package io.aegis.wiki.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads the plain-text article format described in the README.
 *
 * <p>The parser is deliberately strict about structure (a broken table is reported, not guessed at)
 * and relaxed about whitespace, so articles stay easy to write by hand.
 */
public final class ArticleParser {

    private static final int DEFAULT_TIMELINE_TOTAL = 24000;

    private ArticleParser() {}

    public static Article parse(String raw, String fallbackId) throws ArticleFormatException {
        List<String> lines = normalise(raw);

        int index = 0;
        while (index < lines.size() && lines.get(index).isBlank()) {
            index++;
        }
        if (index >= lines.size() || !lines.get(index).strip().equals("---")) {
            throw new ArticleFormatException("the file must start with a --- front matter block");
        }
        index++;

        Map<String, String> meta = new LinkedHashMap<>();
        boolean closed = false;
        for (; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.strip().equals("---")) {
                closed = true;
                index++;
                break;
            }
            if (line.isBlank()) {
                continue;
            }
            int colon = line.indexOf(':');
            if (colon <= 0) {
                throw new ArticleFormatException("line " + (index + 1) + ": expected 'key: value'");
            }
            meta.put(line.substring(0, colon).strip().toLowerCase(Locale.ROOT), line.substring(colon + 1).strip());
        }
        if (!closed) {
            throw new ArticleFormatException("the front matter block is never closed with ---");
        }

        String title = meta.getOrDefault("title", "");
        if (title.isEmpty()) {
            throw new ArticleFormatException("missing 'title'");
        }
        Tab tab = Tab.fromId(meta.get("tab"));
        if (tab == null) {
            throw new ArticleFormatException("'tab' must be 'benders' or 'ingame'");
        }
        String id = meta.getOrDefault("id", fallbackId).strip().toLowerCase(Locale.ROOT);
        if (id.isEmpty()) {
            throw new ArticleFormatException("missing 'id'");
        }

        List<String> tags = new ArrayList<>();
        for (String tag : meta.getOrDefault("tags", "").split(",")) {
            String cleaned = tag.strip().toLowerCase(Locale.ROOT);
            if (!cleaned.isEmpty()) {
                tags.add(cleaned);
            }
        }

        String staff = meta.getOrDefault("staff", "").toLowerCase(Locale.ROOT);
        if (!staff.isEmpty() && !staff.equals("true") && !staff.equals("false")) {
            throw new ArticleFormatException("'staff' must be true or false");
        }
        boolean staffOnly = staff.equals("true");

        String breaks = meta.getOrDefault("linebreaks", "join").toLowerCase(Locale.ROOT);
        if (!breaks.equals("join") && !breaks.equals("keep")) {
            throw new ArticleFormatException("'linebreaks' must be join or keep");
        }

        String verified = meta.getOrDefault("verified", "");
        if (verified.equalsIgnoreCase("unverified")) {
            verified = "";
        }

        String sourceName = "";
        String sourceUrl = "";
        String source = meta.getOrDefault("source", "");
        int bar = source.indexOf('|');
        if (bar >= 0) {
            sourceName = source.substring(0, bar).strip();
            sourceUrl = source.substring(bar + 1).strip();
        } else if (source.startsWith("https://")) {
            sourceUrl = source;
        } else {
            sourceName = source;
        }
        if (!sourceUrl.isEmpty() && !sourceUrl.startsWith("https://")) {
            throw new ArticleFormatException("'source' links must start with https://");
        }

        List<Block> blocks = parseBody(lines, index, breaks.equals("keep"));
        return new Article(id, title, tab, tags, staffOnly, verified, sourceName, sourceUrl, blocks);
    }

    private static List<String> normalise(String raw) {
        String text = raw.startsWith("\uFEFF") ? raw.substring(1) : raw;
        text = text.replace("\r\n", "\n").replace('\r', '\n');
        return Arrays.asList(text.split("\n", -1));
    }

    private static List<Block> parseBody(List<String> lines, int start, boolean keepBreaks) throws ArticleFormatException {
        List<Block> out = new ArrayList<>();
        StringBuilder paragraph = new StringBuilder();
        int index = start;
        while (index < lines.size()) {
            String line = lines.get(index).strip();
            if (line.isEmpty()) {
                flush(out, paragraph);
                index++;
            } else if (line.startsWith("::table")) {
                flush(out, paragraph);
                index = readTable(lines, index, out);
            } else if (line.startsWith("::timeline")) {
                flush(out, paragraph);
                index = readTimeline(lines, index, out);
            } else if (line.startsWith("#")) {
                flush(out, paragraph);
                out.add(new Block.Heading(line.replaceFirst("^#+\\s*", "")));
                index++;
            } else if (line.startsWith("- ")) {
                flush(out, paragraph);
                out.add(new Block.Bullet(line.substring(2).strip()));
                index++;
            } else if (line.startsWith(">")) {
                flush(out, paragraph);
                out.add(new Block.Callout(line.substring(1).strip()));
                index++;
            } else {
                // A backslash at the end of a line forces a line break. With "linebreaks: keep" in the
                // header, every line ends with one automatically. A '\n' stored in the paragraph marks it.
                boolean hardBreak = keepBreaks;
                String content = line;
                if (line.endsWith("\\")) {
                    hardBreak = true;
                    content = line.substring(0, line.length() - 1).stripTrailing();
                }
                if (paragraph.length() > 0 && paragraph.charAt(paragraph.length() - 1) != '\n') {
                    paragraph.append(' ');
                }
                paragraph.append(content);
                if (hardBreak) {
                    paragraph.append('\n');
                }
                index++;
            }
        }
        flush(out, paragraph);
        return out;
    }

    private static void flush(List<Block> out, StringBuilder paragraph) {
        String text = paragraph.toString().stripTrailing();
        paragraph.setLength(0);
        if (!text.isEmpty()) {
            out.add(new Block.Paragraph(text));
        }
    }

    /** The non-blank lines between an opener and its ::end, plus where parsing resumes. */
    private record Section(List<String> lines, int next) {}

    /** Reads a ::table ... ::end block starting at {@code open}; returns the index after ::end. */
    private static int readTable(List<String> lines, int open, List<Block> out) throws ArticleFormatException {
        Section section = readSection(lines, open, "::table");
        List<String> body = section.lines();
        if (body.size() < 2) {
            throw new ArticleFormatException("line " + (open + 1) + ": a table needs a header row and at least one data row");
        }
        List<String> header = cells(body.get(0));
        List<List<String>> rows = new ArrayList<>();
        for (int i = 1; i < body.size(); i++) {
            List<String> row = cells(body.get(i));
            while (row.size() < header.size()) {
                row.add("");
            }
            rows.add(new ArrayList<>(row.subList(0, header.size())));
        }
        out.add(new Block.Table(header, rows));
        return section.next();
    }

    /** Reads a ::timeline [total] ... ::end block; each line is 'label | start | end'. */
    private static int readTimeline(List<String> lines, int open, List<Block> out) throws ArticleFormatException {
        String opener = lines.get(open).strip();
        String totalText = opener.substring("::timeline".length()).strip();
        int total = DEFAULT_TIMELINE_TOTAL;
        if (!totalText.isEmpty()) {
            total = number(totalText, "line " + (open + 1));
            if (total <= 0) {
                throw new ArticleFormatException("line " + (open + 1) + ": the timeline length must be positive");
            }
        }

        Section section = readSection(lines, open, "::timeline");
        if (section.lines().isEmpty()) {
            throw new ArticleFormatException("line " + (open + 1) + ": a timeline needs at least one span");
        }
        List<Block.Span> spans = new ArrayList<>();
        int entry = 0;
        for (String line : section.lines()) {
            entry++;
            String where = "timeline entry " + entry + " (line " + (open + 1) + ")";
            List<String> parts = cells(line);
            if (parts.size() != 3) {
                throw new ArticleFormatException(where + ": expected 'label | start | end'");
            }
            int from = number(parts.get(1), where);
            int to = number(parts.get(2), where);
            if (from < 0 || to > total || from >= to) {
                throw new ArticleFormatException(where + ": span must satisfy 0 <= start < end <= " + total);
            }
            spans.add(new Block.Span(parts.get(0), from, to));
        }
        out.add(new Block.Timeline(total, spans));
        return section.next();
    }

    private static Section readSection(List<String> lines, int open, String name) throws ArticleFormatException {
        List<String> body = new ArrayList<>();
        for (int i = open + 1; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.equals("::end")) {
                return new Section(body, i + 1);
            }
            if (!line.isEmpty()) {
                body.add(line);
            }
        }
        throw new ArticleFormatException("line " + (open + 1) + ": " + name + " is never closed with ::end");
    }

    private static List<String> cells(String line) {
        List<String> out = new ArrayList<>();
        for (String cell : line.split("\\|", -1)) {
            out.add(cell.strip());
        }
        return out;
    }

    private static int number(String text, String where) throws ArticleFormatException {
        try {
            return Integer.parseInt(text.strip());
        } catch (NumberFormatException e) {
            throw new ArticleFormatException(where + ": '" + text + "' is not a whole number");
        }
    }
}
