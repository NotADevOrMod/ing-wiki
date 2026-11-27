package io.aegis.wiki.core;

/** Thrown when a .aegiswiki file cannot be used as a pack. The message is safe to show to the player. */
public final class PackFormatException extends Exception {

    private static final long serialVersionUID = 1L;

    public PackFormatException(String message) {
        super(message);
    }
}
