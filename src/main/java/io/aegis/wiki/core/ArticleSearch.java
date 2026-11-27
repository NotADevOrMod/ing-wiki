package io.aegis.wiki.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Ranks articles against a typed query. Every word must match somewhere. */
public final class ArticleSearch {

    private static final int TITLE_HIT = 6;
    private static final int TAG_EXACT = 4;
    private static final int TAG_PARTIAL = 3;
    private static final int BODY_HIT = 1;

    private ArticleSearch() {}

    public static List<Article> search(Collection<Article> pool, String query) {
        String[] words = query.strip().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length == 1 && words[0].isEmpty()) {
            return new ArrayList<>(pool);
        }

        record Hit(Article article, int score) {}
        List<Hit> hits = new ArrayList<>();
        for (Article article : pool) {
            int score = score(article, words);
            if (score > 0) {
                hits.add(new Hit(article, score));
            }
        }
        hits.sort(Comparator.comparingInt(Hit::score).reversed()
                .thenComparing(hit -> hit.article().title(), String.CASE_INSENSITIVE_ORDER));

        List<Article> out = new ArrayList<>();
        for (Hit hit : hits) {
            out.add(hit.article());
        }
        return out;
    }

    /** Zero when any word is missing from the article. */
    private static int score(Article article, String[] words) {
        String title = article.title().toLowerCase(Locale.ROOT);
        String body = article.bodyText().toLowerCase(Locale.ROOT);
        int total = 0;
        for (String word : words) {
            int best = 0;
            if (title.contains(word)) {
                best = Math.max(best, TITLE_HIT);
            }
            for (String tag : article.tags()) {
                if (tag.equals(word)) {
                    best = Math.max(best, TAG_EXACT);
                } else if (tag.contains(word)) {
                    best = Math.max(best, TAG_PARTIAL);
                }
            }
            if (best == 0 && body.contains(word)) {
                best = BODY_HIT;
            }
            if (best == 0) {
                return 0;
            }
            total += best;
        }
        return total;
    }
}
