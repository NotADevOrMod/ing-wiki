package io.aegis.wiki.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Splits a line of article text into plain text and inline icons.
 *
 * <p>Tokens look like {@code {heart}}, {@code {heart:half}}, {@code {shank:empty}},
 * {@code {item:golden_carrot}} and {@code {block:obsidian}}. Names may only contain lowercase
 * letters, digits and underscores, so a token can never point outside the texture folders. Anything
 * that does not match is left as ordinary text, and a backslash in front of the opening brace shows
 * the token literally.
 */
public final class InlineText {

    private static final Pattern TOKEN =
            Pattern.compile("(\\\\)?\\{(heart|shank|item|block)(?::([a-z0-9_]+))?\\}");

    public sealed interface Part {
        record Text(String value) implements Part {}

        record Glyph(Icon icon) implements Part {}
    }

    private InlineText() {}

    public static List<Part> parse(String text) {
        List<Part> parts = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(text);
        int last = 0;
        while (matcher.find()) {
            String literal = text.substring(last, matcher.start());
            if (matcher.group(1) != null) {
                // Escaped: keep the token as visible text, minus the backslash.
                addText(parts, literal + matcher.group().substring(1));
                last = matcher.end();
                continue;
            }
            Icon icon = icon(matcher.group(2), matcher.group(3));
            if (icon == null) {
                continue;
            }
            addText(parts, literal);
            parts.add(new Part.Glyph(icon));
            last = matcher.end();
        }
        addText(parts, text.substring(last));
        return parts;
    }

    /** The text with every icon removed, used for searching. */
    public static String plain(String text) {
        StringBuilder out = new StringBuilder();
        for (Part part : parse(text)) {
            if (part instanceof Part.Text t) {
                out.append(t.value());
            }
        }
        return out.toString();
    }

    public static boolean hasLargeIcon(String text) {
        for (Part part : parse(text)) {
            if (part instanceof Part.Glyph g && g.icon().large()) {
                return true;
            }
        }
        return false;
    }

    private static Icon icon(String kind, String name) {
        return switch (kind) {
            case "heart", "shank" -> {
                String state = name == null ? "full" : name;
                if (!state.equals("full") && !state.equals("half") && !state.equals("empty")) {
                    yield null;
                }
                yield new Icon(kind.equals("heart") ? Icon.Kind.HEART : Icon.Kind.SHANK, state);
            }
            case "item" -> name == null ? null : new Icon(Icon.Kind.ITEM, name);
            case "block" -> name == null ? null : new Icon(Icon.Kind.BLOCK, name);
            default -> null;
        };
    }

    private static void addText(List<Part> parts, String value) {
        if (value.isEmpty()) {
            return;
        }
        if (!parts.isEmpty() && parts.get(parts.size() - 1) instanceof Part.Text previous) {
            parts.set(parts.size() - 1, new Part.Text(previous.value() + value));
        } else {
            parts.add(new Part.Text(value));
        }
    }
}
