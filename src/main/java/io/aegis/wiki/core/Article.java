package io.aegis.wiki.core;

import java.util.List;

/**
 * A parsed wiki article.
 *
 * @param verifiedFor the game version the facts were last checked against; empty when unchecked
 * @param sourceName  display name of where the facts came from; may be empty
 * @param sourceUrl   https link to the full page; empty when there is none
 */
public record Article(
        String id,
        String title,
        Tab tab,
        List<String> tags,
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
                case Block.Heading heading -> out.append(heading.text());
                case Block.Paragraph paragraph -> out.append(paragraph.text());
                case Block.Bullet bullet -> out.append(bullet.text());
                case Block.Callout callout -> out.append(callout.text());
                case Block.Table table -> {
                    table.header().forEach(cell -> out.append(cell).append(' '));
                    table.rows().forEach(row -> row.forEach(cell -> out.append(cell).append(' ')));
                }
                case Block.Timeline timeline -> timeline.spans().forEach(span -> out.append(span.label()).append(' '));
            }
            out.append('\n');
        }
        return out.toString();
    }
}
