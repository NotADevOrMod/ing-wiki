package io.aegis.wiki.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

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

    /**
     * Validates a dropped file and, if it is a good pack, keeps a copy in the imports folder.
     *
     * <p>The copy is what gets loaded from then on, so importing the same file name again updates
     * the pack, and deleting the file from the imports folder removes it.
     */
    public ImportResult importPack(Path file) {
        String fileName = file.getFileName() == null ? "that file" : file.getFileName().toString();
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(PackImporter.EXTENSION)) {
            return new ImportResult(false, fileName + " is not a " + PackImporter.EXTENSION + " file");
        }
        try {
            PackImporter.Pack pack = PackImporter.read(file);
            Path imports = packRoot.resolve(ArticleLibrary.IMPORTS_FOLDER);
            Files.createDirectories(imports);
            Path target = imports.resolve(safeName(fileName));
            boolean alreadyThere = Files.exists(target) && Files.isSameFile(file, target);
            if (!alreadyThere) {
                Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
            }
            reload();

            String message = "Imported \"" + pack.name() + "\": " + pack.articles().size() + " article"
                    + (pack.articles().size() == 1 ? "" : "s");
            if (!pack.skipped().isEmpty()) {
                message += ", " + pack.skipped().size() + " skipped";
            }
            return new ImportResult(true, message);
        } catch (PackFormatException e) {
            return new ImportResult(false, fileName + ": " + e.getMessage());
        } catch (IOException e) {
            return new ImportResult(false, fileName + ": could not be copied into the imports folder");
        }
    }

    private static String safeName(String fileName) {
        String stem = fileName.substring(0, fileName.length() - PackImporter.EXTENSION.length());
        stem = stem.replaceAll("[^A-Za-z0-9._-]", "_");
        if (stem.length() > 60) {
            stem = stem.substring(0, 60);
        }
        if (stem.isBlank() || stem.startsWith(".")) {
            stem = "pack" + stem;
        }
        return stem + PackImporter.EXTENSION;
    }

    private void createPackFolders() {
        try {
            for (Tab tab : Tab.values()) {
                Files.createDirectories(packRoot.resolve(tab.id()));
            }
            Files.createDirectories(packRoot.resolve(ArticleLibrary.IMPORTS_FOLDER));
        } catch (IOException e) {
            // Without the folders only the built-in articles are available, which still works.
        }
    }
}
