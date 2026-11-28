package io.aegis.wiki.core;

import java.util.List;

/**
 * A parsed wiki article.
 *
 * @param staffOnly   true for articles holding staff-only guidance; the screen labels them clearly
 * @param verifiedFor the game version the facts were last checked against; empty when unchecked
 * @param sourceName  display name of where the facts came from; may be empty
 * @param sourceUrl   https link to the full page; empty when there is none
 */
public record Article(
        String id,
        String title,
        Tab tab,
        List<String> tags,
        boolean staffOnly,
        String verifiedFor,
        String sourceName,
        String sourceUrl,
        List<Block> blocks) {

    public Article {
        tags = List.copyOf(tags);
        blocks = List.copyOf(blocks);
    }

    public boolean hasSource() {
        return !sourceUrl.isEmpty();
    }

    /** All readable text in the body, used for searching. */
    public String bodyText() {
        StringBuilder out = new StringBuilder();
        for (Block block : blocks) {
            switch (block) {
                case Block.Heading heading -> out.append(InlineText.plain(heading.text()));
                case Block.Paragraph paragraph -> out.append(InlineText.plain(paragraph.text()));
                case Block.Bullet bullet -> out.append(InlineText.plain(bullet.text()));
                case Block.Callout callout -> out.append(InlineText.plain(callout.text()));
                case Block.Table table -> {
                    table.header().forEach(cell -> out.append(InlineText.plain(cell)).append(' '));
                    table.rows().forEach(row -> row.forEach(cell -> out.append(InlineText.plain(cell)).append(' ')));
                }
                case Block.Timeline timeline -> timeline.spans().forEach(span -> out.append(span.label()).append(' '));
            }
            out.append('\n');
        }
        return out.toString();
    }
}
