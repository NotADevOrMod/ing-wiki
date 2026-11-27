package io.aegis.wiki.core;

import java.util.List;

/** One piece of article content. Articles are an ordered list of blocks. */
public sealed interface Block {

    record Heading(String text) implements Block {}

    record Paragraph(String text) implements Block {}

    record Bullet(String text) implements Block {}

    record Callout(String text) implements Block {}

    /** The first row is the header; every data row has exactly as many cells as the header. */
    record Table(List<String> header, List<List<String>> rows) implements Block {}

    /** A labelled stretch of a timeline, measured in ticks. */
    record Span(String label, int start, int end) {}

    record Timeline(int total, List<Span> spans) implements Block {}
}
