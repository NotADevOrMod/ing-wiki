package io.aegis.wiki.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Owns the article library, the recents list and the game version the wiki is running on. */
public final class WikiService {

    private final ClassLoader loader;
    private final Path packRoot;
    private final String gameVersion;
    private final RecentStore recents;
    private ArticleLibrary library;

    public WikiService(ClassLoader loader, Path configDir, String gameVersion) {
        this.loader = loader;
        this.packRoot = configDir.resolve("aegis-wiki");
        this.gameVersion = gameVersion;
        this.recents = new RecentStore(packRoot.resolve("recent.txt"));
        createPackFolders();
        reload();
    }

    /** Re-reads every article, so edits to files show up without restarting the game. */
    public void reload() {
        library = ArticleLibrary.load(loader, packRoot);
    }

    public ArticleLibrary library() {
        return library;
    }

    public RecentStore recents() {
        return recents;
    }

    public String gameVersion() {
        return gameVersion;
    }

    public Path packRoot() {
        return packRoot;
    }

    private void createPackFolders() {
        try {
            for (Tab tab : Tab.values()) {
                Files.createDirectories(packRoot.resolve(tab.id()));
            }
        } catch (IOException e) {
            // Without the folders only the built-in articles are available, which still works.
        }
    }
}
