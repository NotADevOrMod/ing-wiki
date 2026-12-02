package io.aegis.wiki.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Every article currently available to the screen.
 *
 * <p>Built-in articles ship inside the jar, so they are updated with the mod. Imported
 * {@code .aegiswiki} packs are loaded next, then loose {@code .md} files from the player's config
 * folder. Each stage replaces an earlier article with the same id, so the player's own files always
 * win. Files that cannot be read are skipped and reported in {@link #problems()}.
 */
public final class ArticleLibrary {

    private static final String BUILT_IN_ROOT = "assets/aegis_wiki/packs/";
    public static final String IMPORTS_FOLDER = "imports";

    private static final String[] USER_FOLDERS = {Tab.BENDERS.id(), Tab.INGAME.id()};

    private final Map<String, Article> byId;
    private final List<String> problems;

    private ArticleLibrary(Map<String, Article> byId, List<String> problems) {
        this.byId = byId;
        this.problems = problems;
    }

    public static ArticleLibrary load(ClassLoader loader, Path userRoot) {
        Map<String, Article> byId = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();

        loadBuiltIn(loader, byId, problems);
        loadImports(userRoot.resolve(IMPORTS_FOLDER), byId, problems);
        for (String folder : USER_FOLDERS) {
            loadFolder(userRoot.resolve(folder), byId, problems);
        }
        return new ArticleLibrary(byId, List.copyOf(problems));
    }

    public List<Article> all() {
        return List.copyOf(byId.values());
    }

    /** The articles in a tab, sorted by title ignoring case. */
    public List<Article> inTab(Tab tab) {
        List<Article> out = new ArrayList<>();
        for (Article article : byId.values()) {
            if (article.tab() == tab) {
                out.add(article);
            }
        }
        out.sort(Comparator.comparing(Article::title, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    /** Returns the article with this id, or null. */
    public Article byId(String id) {
        return byId.get(id);
    }

    public List<String> problems() {
        return problems;
    }

    private static void loadBuiltIn(ClassLoader loader, Map<String, Article> byId, List<String> problems) {
        try (InputStream index = loader.getResourceAsStream(BUILT_IN_ROOT + "index.txt")) {
            if (index == null) {
                problems.add("built-in pack: index.txt is missing from the jar");
                return;
            }
            for (String line : new String(index.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String name = line.strip();
                if (name.isEmpty() || name.startsWith("#")) {
                    continue;
                }
                try (InputStream in = loader.getResourceAsStream(BUILT_IN_ROOT + name)) {
                    if (in == null) {
                        problems.add("built-in pack: " + name + " is listed but missing");
                        continue;
                    }
                    add(byId, problems, name, new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        } catch (IOException e) {
            problems.add("built-in pack: " + e.getMessage());
        }
    }

    private static void loadImports(Path folder, Map<String, Article> byId, List<String> problems) {
        if (!Files.isDirectory(folder)) {
            return;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> listing = Files.list(folder)) {
            listing.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(PackImporter.EXTENSION))
                    .sorted()
                    .forEach(files::add);
        } catch (IOException e) {
            problems.add(folder + ": " + e.getMessage());
            return;
        }
        for (Path file : files) {
            String fileName = file.getFileName().toString();
            try {
                PackImporter.Pack pack = PackImporter.read(file);
                for (Article article : pack.articles()) {
                    byId.put(article.id(), article);
                }
                for (String skipped : pack.skipped()) {
                    problems.add(fileName + " > " + skipped);
                }
            } catch (PackFormatException e) {
                problems.add(fileName + ": " + e.getMessage());
            }
        }
    }

    private static void loadFolder(Path folder, Map<String, Article> byId, List<String> problems) {
        if (!Files.isDirectory(folder)) {
            return;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> listing = Files.list(folder)) {
            listing.filter(ArticleLibrary::isArticleFile).sorted().forEach(files::add);
        } catch (IOException e) {
            problems.add(folder + ": " + e.getMessage());
            return;
        }
        for (Path file : files) {
            try {
                add(byId, problems, file.getFileName().toString(), Files.readString(file, StandardCharsets.UTF_8));
            } catch (IOException e) {
                problems.add(file.getFileName() + ": " + e.getMessage());
            }
        }
    }

    /** Loose article files are .md or .txt. Names starting with an underscore are templates and are skipped. */
    private static boolean isArticleFile(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return !name.startsWith("_") && (name.endsWith(".md") || name.endsWith(".txt"));
    }

    private static void add(Map<String, Article> byId, List<String> problems, String fileName, String text) {
        String stem = fileName.substring(fileName.lastIndexOf('/') + 1).replaceFirst("\\.(md|txt)$", "");
        try {
            Article article = ArticleParser.parse(text, stem);
            byId.put(article.id(), article);
        } catch (ArticleFormatException e) {
            problems.add(fileName + ": " + e.getMessage());
        }
    }
}
