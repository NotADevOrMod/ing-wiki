package io.aegis.wiki.core;

/** The outcome of importing one file, ready to show on screen. */
public record ImportResult(boolean ok, String message) {}
