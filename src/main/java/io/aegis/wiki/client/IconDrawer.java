package io.aegis.wiki.client;

import io.aegis.wiki.core.Icon;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Draws inline icons from the player's own game textures.
 *
 * <p>Icons come from vanilla texture files that already exist in the game (the status bar sprites and
 * the item and block textures), so nothing from Mojang is bundled with the mod. The draw call is looked
 * up by shape rather than by name, for the same reason as {@link McCompat}: the rendering API has been
 * reshuffled between 26.x releases. If anything about it is not what we expect, icons switch off for the
 * session and the article layout shows plain placeholder squares instead of failing.
 */
final class IconDrawer {

    private static final Logger LOG = LoggerFactory.getLogger("AEGIS Wiki");
    private static final String[] PIPELINE_CLASSES = {
        "net.minecraft.client.renderer.RenderPipelines",
        "com.mojang.blaze3d.pipeline.RenderPipelines"
    };
    private static final String HUD = "textures/gui/sprites/hud/";

    private final Map<String, Object> identifiers = new HashMap<>();
    private Object pipeline;
    private Method blit;
    private Method byNamespaceAndPath;
    private Method withDefaultNamespace;
    private boolean ready;
    private boolean failed;

    /** Returns true if the icon was drawn. {@code graphics} is the current frame's GUI drawing object. */
    boolean draw(Object graphics, Icon icon, int x, int y) {
        if (failed) {
            return false;
        }
        try {
            if (!ready) {
                prepare(graphics);
            }
            switch (icon.kind()) {
                case HEART -> {
                    blit(graphics, HUD + "heart/container.png", x, y, 9);
                    if (!icon.name().equals("empty")) {
                        blit(graphics, HUD + "heart/" + icon.name() + ".png", x, y, 9);
                    }
                }
                case SHANK -> {
                    blit(graphics, HUD + "food_empty.png", x, y, 9);
                    if (!icon.name().equals("empty")) {
                        blit(graphics, HUD + "food_" + icon.name() + ".png", x, y, 9);
                    }
                }
                case ITEM -> blit(graphics, "textures/item/" + icon.name() + ".png", x, y, 16);
                case BLOCK -> blit(graphics, "textures/block/" + icon.name() + ".png", x, y, 16);
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            LOG.warn("Inline icons are switched off because the draw call did not match: {}", e.toString());
            return false;
        }
    }

    private void prepare(Object graphics) throws ReflectiveOperationException {
        Object found = null;
        for (String className : PIPELINE_CLASSES) {
            try {
                found = Class.forName(className).getField("GUI_TEXTURED").get(null);
                break;
            } catch (ClassNotFoundException | NoSuchFieldException e) {
                // Try the next known location.
            }
        }
        if (found == null) {
            throw new ClassNotFoundException("RenderPipelines.GUI_TEXTURED");
        }
        pipeline = found;

        for (Method method : graphics.getClass().getMethods()) {
            Class<?>[] types = method.getParameterTypes();
            if (method.getName().equals("blit") && types.length == 10 && types[0].isInstance(pipeline)
                    && types[2] == int.class && types[3] == int.class
                    && types[4] == float.class && types[5] == float.class) {
                blit = method;
                Class<?> identifier = types[1];
                try {
                    withDefaultNamespace = identifier.getMethod("withDefaultNamespace", String.class);
                } catch (NoSuchMethodException e) {
                    byNamespaceAndPath = identifier.getMethod("fromNamespaceAndPath", String.class, String.class);
                }
                break;
            }
        }
        if (blit == null) {
            throw new NoSuchMethodException("GuiGraphicsExtractor.blit with 10 parameters");
        }
        ready = true;
    }

    private void blit(Object graphics, String path, int x, int y, int size) throws ReflectiveOperationException {
        Object identifier = identifiers.get(path);
        if (identifier == null) {
            identifier = withDefaultNamespace != null
                    ? withDefaultNamespace.invoke(null, path)
                    : byNamespaceAndPath.invoke(null, "minecraft", path);
            identifiers.put(path, identifier);
        }
        blit.invoke(graphics, pipeline, identifier, x, y, 0f, 0f, size, size, size, size);
    }
}
