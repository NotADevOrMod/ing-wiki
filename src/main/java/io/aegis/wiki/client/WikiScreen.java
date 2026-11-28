package io.aegis.wiki.client;

import static io.aegis.wiki.ui.ArticleLayout.GOLD;
import static io.aegis.wiki.ui.ArticleLayout.GOOD;
import static io.aegis.wiki.ui.ArticleLayout.MUTED;

import io.aegis.wiki.core.Article;
import io.aegis.wiki.core.ArticleSearch;
import io.aegis.wiki.core.ImportResult;
import io.aegis.wiki.core.Tab;
import io.aegis.wiki.core.VersionBadge;
import io.aegis.wiki.core.WikiService;
import io.aegis.wiki.ui.ArticleLayout;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The wiki screen: a browse view (search, recents, tabs, article list) and an article view.
 *
 * <p>Only vanilla widgets handle input (buttons and one text box), and all article drawing goes
 * through {@link FontPainter}, so this class has very little to keep in step with Minecraft.
 */
public final class WikiScreen extends Screen {

    private static final int MAX_PANEL_WIDTH = 380;
    private static final int MARGIN = 12;
    private static final int ROW_HEIGHT = 20;
    private static final int BUTTON_HEIGHT = 18;
    private static final int SCROLL_ROWS_PER_NOTCH = 3;
    private static final String PLACEHOLDER = "Search the wiki...";
    private static final String IMPORT_HINT = "Tip: drag a .aegiswiki file onto this window to import it";
    private static final int BAD = 0xFFFF8A80;
    private static final String STAFF_WARNING = "STAFF ONLY - hide this screen when streaming or screen sharing";

    private final WikiService service;
    private final FontPainter painter = new FontPainter();

    // Browse view
    private Tab tab = Tab.BENDERS;
    private String query = "";
    private int listOffset;
    private int perPage = 1;
    private int recentTop = -1;
    private int dynamicTop;
    private int listTop;
    private List<Article> shown = List.of();
    private EditBox searchBox;
    private final List<Button> dynamicButtons = new ArrayList<>();

    // Article view
    private Article open;
    private List<ArticleLayout.Row> rows = List.of();
    private int firstRow;
    private String notice = "";
    private boolean noticeGood;

    public WikiScreen(WikiService service) {
        super(Component.literal("Wiki"));
        this.service = service;
    }

    // ---- geometry ---------------------------------------------------------------------------

    private int panelWidth() {
        return Math.min(this.width - 2 * MARGIN, MAX_PANEL_WIDTH);
    }

    private int left() {
        return (this.width - panelWidth()) / 2;
    }

    private int top() {
        return MARGIN;
    }

    private int bottom() {
        return this.height - MARGIN;
    }

    private int viewTop() {
        return top() + 46;
    }

    private int viewBottom() {
        return bottom() - 38;
    }

    private int viewHeight() {
        return viewBottom() - viewTop() - 8;
    }

    private int bodyWidth() {
        return panelWidth() - 16;
    }

    // ---- setup ------------------------------------------------------------------------------

    @Override
    protected void init() {
        painter.bind(this.font);
        dynamicButtons.clear();
        searchBox = null;
        if (open == null) {
            initBrowse();
        } else {
            initArticle();
        }
    }

    private void initBrowse() {
        int left = left();
        int width = panelWidth();
        int y = top();

        searchBox = new EditBox(this.font, left, y, width - 86, BUTTON_HEIGHT, Component.literal("Search"));
        searchBox.setMaxLength(48);
        searchBox.setValue(query);
        searchBox.setSuggestion(query.isEmpty() ? PLACEHOLDER : null);
        searchBox.setResponder(this::onQueryChanged);
        addRenderableWidget(searchBox);
        addRenderableWidget(Button.builder(Component.literal("Open folder"), button -> openFolder())
                .bounds(left + width - 82, y, 82, BUTTON_HEIGHT)
                .build());
        setInitialFocus(searchBox);
        y += 24;

        recentTop = -1;
        List<Article> recents = recentArticles();
        if (!recents.isEmpty()) {
            recentTop = y;
            int each = (width - 4) / 2;
            for (int i = 0; i < recents.size(); i++) {
                Article article = recents.get(i);
                String label = painter.fit(article.title(), each - 10);
                addRenderableWidget(Button.builder(Component.literal(label), button -> showArticle(article))
                        .bounds(left + i * (each + 4), y + 11, each, BUTTON_HEIGHT)
                        .build());
            }
            y += 34;
        }

        dynamicTop = y;
        refreshBrowse();
    }

    private void initArticle() {
        int left = left();
        int width = panelWidth();
        layoutArticle();
        firstRow = Math.min(firstRow, maxFirstRow());

        addRenderableWidget(Button.builder(Component.literal("< Back"), button -> closeArticle())
                .bounds(left, top(), 54, BUTTON_HEIGHT)
                .build());

        int buttonY = bottom() - 20;
        if (open.hasSource()) {
            addRenderableWidget(Button.builder(Component.literal("Open on wiki"), button -> openSource())
                    .bounds(left, buttonY, 96, BUTTON_HEIGHT)
                    .build());
        }
        addRenderableWidget(Button.builder(Component.literal("Up"), button -> scrollBy(-SCROLL_ROWS_PER_NOTCH))
                .bounds(left + width - 76, buttonY, 36, BUTTON_HEIGHT)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Down"), button -> scrollBy(SCROLL_ROWS_PER_NOTCH))
                .bounds(left + width - 38, buttonY, 38, BUTTON_HEIGHT)
                .build());
    }

    // ---- browse view ------------------------------------------------------------------------

    private List<Article> recentArticles() {
        List<Article> out = new ArrayList<>();
        for (String id : service.recents().ids()) {
            Article article = service.library().byId(id);
            if (article != null) {
                out.add(article);
            }
        }
        return out;
    }

    private void openFolder() {
        if (!McCompat.openFolder(service.packRoot())) {
            showNotice(false, "Could not open it here. The folder is config/aegis-wiki in your Minecraft folder.");
        }
    }

    private void onQueryChanged(String text) {
        query = text;
        searchBox.setSuggestion(text.isEmpty() ? PLACEHOLDER : null);
        listOffset = 0;
        refreshBrowse();
    }

    private void selectTab(Tab selected) {
        tab = selected;
        listOffset = 0;
        if (!query.isEmpty()) {
            searchBox.setValue("");
        }
        refreshBrowse();
    }

    /** Rebuilds the tab row, the article list and the pager without touching the search box. */
    private void refreshBrowse() {
        for (Button button : dynamicButtons) {
            removeWidget(button);
        }
        dynamicButtons.clear();

        int left = left();
        int width = panelWidth();
        int y = dynamicTop;

        Tab[] tabs = Tab.values();
        int tabWidth = width / tabs.length;
        for (int i = 0; i < tabs.length; i++) {
            Tab each = tabs[i];
            boolean selected = query.isBlank() && each == tab;
            String label = selected ? "> " + each.label() + " <" : each.label();
            addDynamic(Button.builder(Component.literal(label), button -> selectTab(each))
                    .bounds(left + i * tabWidth, y, tabWidth, BUTTON_HEIGHT)
                    .build());
        }
        y += 22;
        listTop = y;

        shown = query.isBlank()
                ? service.library().inTab(tab)
                : ArticleSearch.search(service.library().all(), query);

        perPage = Math.max(1, (bottom() - 24 - y) / ROW_HEIGHT);
        int maxOffset = Math.max(0, shown.size() - perPage);
        listOffset = Math.min(listOffset, maxOffset);

        int end = Math.min(shown.size(), listOffset + perPage);
        for (int i = listOffset; i < end; i++) {
            Article article = shown.get(i);
            String label = (query.isBlank() ? "" : "[" + article.tab().label() + "] ")
                    + (article.staffOnly() ? "[Staff] " : "") + article.title();
            addDynamic(Button.builder(Component.literal(painter.fit(label, width - 12)), button -> showArticle(article))
                    .bounds(left, y + (i - listOffset) * ROW_HEIGHT, width, ROW_HEIGHT - 2)
                    .build());
        }

        if (shown.size() > perPage) {
            int pagerY = bottom() - BUTTON_HEIGHT;
            addDynamic(Button.builder(Component.literal("Prev"), button -> {
                        listOffset = Math.max(0, listOffset - perPage);
                        refreshBrowse();
                    })
                    .bounds(left, pagerY, 44, BUTTON_HEIGHT)
                    .build());
            addDynamic(Button.builder(Component.literal("Next"), button -> {
                        listOffset = Math.min(maxOffset, listOffset + perPage);
                        refreshBrowse();
                    })
                    .bounds(left + width - 44, pagerY, 44, BUTTON_HEIGHT)
                    .build());
        }
    }

    private void addDynamic(Button button) {
        addRenderableWidget(button);
        dynamicButtons.add(button);
    }

    private void drawBrowse() {
        int left = left();
        int width = panelWidth();

        if (recentTop >= 0) {
            painter.text("Recent", left, recentTop + 1, MUTED);
        }

        if (shown.isEmpty()) {
            String message;
            if (!query.isBlank()) {
                message = "No articles match \"" + query.strip() + "\".";
            } else {
                message = "No " + tab.label() + " articles yet. Add .md files to config/aegis-wiki/" + tab.id() + ".";
            }
            painter.text(painter.fit(message, width - 8), left + 4, listTop + 6, MUTED);
        }

        List<String> parts = new ArrayList<>();
        if (shown.size() > perPage) {
            int pages = (shown.size() + perPage - 1) / perPage;
            parts.add("Page " + (listOffset / perPage + 1) + "/" + pages);
        }
        int skipped = service.library().problems().size();
        if (skipped > 0) {
            parts.add(skipped + " file(s) skipped, see the game log");
        }

        String line;
        int color = MUTED;
        if (!notice.isEmpty()) {
            line = notice;
            color = noticeGood ? GOOD : BAD;
        } else if (!parts.isEmpty()) {
            line = String.join("  -  ", parts);
        } else {
            line = IMPORT_HINT;
        }
        String status = painter.fit(line, width - 100);
        painter.text(status, left + (width - painter.width(status)) / 2, bottom() - 13, color);
    }

    // ---- article view -----------------------------------------------------------------------

    private void showArticle(Article article) {
        service.recents().touch(article.id());
        open = article;
        clearNotice();
        firstRow = 0;
        rebuildWidgets();
    }

    private void closeArticle() {
        open = null;
        clearNotice();
        rebuildWidgets();
    }

    private void showNotice(boolean good, String message) {
        notice = message;
        noticeGood = good;
    }

    private void clearNotice() {
        notice = "";
    }

    private void layoutArticle() {
        rows = ArticleLayout.build(open, bodyWidth(), painter);
    }

    private void openSource() {
        URI uri;
        try {
            uri = URI.create(open.sourceUrl());
        } catch (IllegalArgumentException e) {
            showNotice(false, "That link is not valid: " + open.sourceUrl());
            return;
        }
        if (!McCompat.openLink(this, uri)) {
            showNotice(false, "Could not open the link on this version: " + open.sourceUrl());
        }
    }

    /** The first row index that still lets the final row fit, i.e. the furthest the view can scroll. */
    private int maxFirstRow() {
        int budget = viewHeight();
        int used = 0;
        int fitting = 0;
        for (int i = rows.size() - 1; i >= 0; i--) {
            int height = rows.get(i).height();
            if (used + height > budget) {
                break;
            }
            used += height;
            fitting++;
        }
        return Math.max(0, rows.size() - fitting);
    }

    private void scrollBy(int delta) {
        firstRow = Math.max(0, Math.min(maxFirstRow(), firstRow + delta));
    }

    private void drawArticle() {
        int left = left();
        int width = panelWidth();
        int top = top();

        painter.text(painter.fit(open.title(), width - 62), left + 60, top + 5, GOLD);

        VersionBadge badge = VersionBadge.of(open, service.gameVersion());
        int badgeColor = switch (badge.kind()) {
            case VERIFIED -> GOOD;
            case OUTDATED, UNVERIFIED -> GOLD;
            case NONE -> MUTED;
        };
        String note = badge.kind() == VersionBadge.Kind.NONE ? open.tab().label() + " article" : badge.text();

        if (open.staffOnly()) {
            painter.text(painter.fit(STAFF_WARNING, width), left, top + 22, BAD);
            if (badge.kind() != VersionBadge.Kind.NONE) {
                painter.text(painter.fit(note, width), left, top + 32, badgeColor);
            } else if (!open.tags().isEmpty()) {
                painter.text(painter.fit("Tags: " + String.join(", ", open.tags()), width), left, top + 32, MUTED);
            }
        } else {
            painter.text(painter.fit(note, width), left, top + 22, badgeColor);
            if (!open.tags().isEmpty()) {
                painter.text(painter.fit("Tags: " + String.join(", ", open.tags()), width), left, top + 32, MUTED);
            }
        }

        int viewTop = viewTop();
        int viewBottom = viewBottom();
        painter.rect(left, viewTop, left + width, viewBottom, 0xB0101418);

        int y = viewTop + 4;
        int limit = viewBottom - 4;
        for (int i = firstRow; i < rows.size(); i++) {
            ArticleLayout.Row row = rows.get(i);
            if (y + row.height() > limit) {
                break;
            }
            row.draw(painter, left + 6, y);
            y += row.height();
        }

        drawScrollbar(left + width - 5, viewTop + 2, viewBottom - 2);

        if (!open.sourceName().isEmpty()) {
            painter.text(painter.fit("Source: " + open.sourceName(), width - 96 - 8 - 80),
                    left + 102, bottom() - 20 + 5, MUTED);
        }
        if (!notice.isEmpty()) {
            painter.text(painter.fit(notice, width), left, bottom() - 34, noticeGood ? GOOD : BAD);
        }
    }

    private void drawScrollbar(int x, int trackTop, int trackBottom) {
        int maxFirst = maxFirstRow();
        if (maxFirst == 0) {
            return;
        }
        int trackHeight = trackBottom - trackTop;
        int visibleRows = rows.size() - maxFirst;
        int thumbHeight = Math.max(12, trackHeight * visibleRows / rows.size());
        int thumbTop = trackTop + (trackHeight - thumbHeight) * firstRow / maxFirst;
        painter.rect(x, trackTop, x + 3, trackBottom, 0x40FFFFFF);
        painter.rect(x, thumbTop, x + 3, thumbTop + thumbHeight, GOLD);
    }

    // ---- Screen overrides -------------------------------------------------------------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        painter.begin(graphics);
        if (open == null) {
            drawBrowse();
        } else {
            drawArticle();
        }
    }

    /**
     * Mouse wheel scrolling. Deliberately declared without @Override: if a future Minecraft changes
     * this signature the wheel quietly stops working, while the Up/Down and Prev/Next buttons keep
     * the screen fully usable.
     */
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int direction = scrollY > 0 ? -1 : scrollY < 0 ? 1 : 0;
        if (direction == 0) {
            return false;
        }
        if (open != null) {
            scrollBy(direction * SCROLL_ROWS_PER_NOTCH);
            return true;
        }
        int maxOffset = Math.max(0, shown.size() - perPage);
        int next = Math.max(0, Math.min(maxOffset, listOffset + direction));
        if (next != listOffset) {
            listOffset = next;
            refreshBrowse();
        }
        return true;
    }

    /**
     * Imports .aegiswiki files dropped onto the window. Declared without @Override for the same
     * reason as {@link #mouseScrolled}: if Minecraft changes this signature, dropping stops working
     * but packs copied into config/aegis-wiki/imports are still loaded.
     */
    public void onFilesDrop(List<Path> paths) {
        int imported = 0;
        String last = "";
        for (Path path : paths) {
            ImportResult result = service.importPack(path);
            if (result.ok()) {
                imported++;
            }
            last = result.message();
        }
        if (paths.isEmpty()) {
            return;
        }
        showNotice(imported > 0, paths.size() == 1 ? last : "Imported " + imported + " of " + paths.size() + " files");
        if (open == null) {
            refreshBrowse();
        }
    }

    /** Escape steps back from an article to the list before it closes the screen. */
    @Override
    public void onClose() {
        if (open != null) {
            closeArticle();
            return;
        }
        super.onClose();
    }
}
