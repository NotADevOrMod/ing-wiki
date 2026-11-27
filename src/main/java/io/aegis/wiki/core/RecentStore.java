package io.aegis.wiki.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Remembers the last few articles the player opened, newest first. */
public final class RecentStore {

    public static final int LIMIT = 2;

    private final Path file;
    private final List<String> ids = new ArrayList<>();

    public RecentStore(Path file) {
        this.file = file;
        load();
    }

    public List<String> ids() {
        return List.copyOf(ids);
    }

    public void touch(String id) {
        ids.remove(id);
        ids.add(0, id);
        while (ids.size() > LIMIT) {
            ids.remove(ids.size() - 1);
        }
        save();
    }

    private void load() {
        try {
            if (Files.isRegularFile(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String id = line.strip();
                    if (!id.isEmpty() && !ids.contains(id)) {
                        ids.add(id);
                    }
                }
            }
        } catch (IOException e) {
            // Recents are a convenience; an unreadable file just means starting empty.
            ids.clear();
        }
        while (ids.size() > LIMIT) {
            ids.remove(ids.size() - 1);
        }
    }

    private void save() {
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(file, ids, StandardCharsets.UTF_8);
        } catch (IOException e) {
            // Failing to persist recents must never get in the way of reading an article.
        }
    }
}
