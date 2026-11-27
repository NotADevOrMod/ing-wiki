package io.aegis.wiki.core;

/** Thrown when an article file does not follow the article format. */
public final class ArticleFormatException extends Exception {

    private static final long serialVersionUID = 1L;

    public ArticleFormatException(String message) {
        super(message);
    }
}
