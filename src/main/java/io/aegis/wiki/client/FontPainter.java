package io.aegis.wiki.client;

import io.aegis.wiki.core.Icon;
import io.aegis.wiki.ui.Painter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The only place article drawing meets Minecraft's renderer.
 *
 * <p>Measuring works as soon as a font is bound; drawing works between {@link #begin} calls, which
 * the screen makes once per frame.
 */
final class FontPainter implements Painter {

    private final IconDrawer icons = new IconDrawer();
    private Font font;
    private GuiGraphicsExtractor graphics;

    void bind(Font font) {
        this.font = font;
    }

    void begin(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }

    @Override
    public int width(String text) {
        return font.width(text);
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        graphics.text(font, text, x, y, argb, false);
    }

    @Override
    public void rect(int x1, int y1, int x2, int y2, int argb) {
        graphics.fill(x1, y1, x2, y2, argb);
    }

    @Override
    public boolean icon(Icon icon, int x, int y) {
        return graphics != null && icons.draw(graphics, icon, x, y);
    }
}
