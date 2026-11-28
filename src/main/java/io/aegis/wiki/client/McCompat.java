package io.aegis.wiki.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Isolates the two Minecraft calls whose names have moved between 26.x releases.
 *
 * <p>Opening a screen has been spelled {@code setScreen}, {@code gui.setScreen} and
 * {@code setScreenAndShow} across recent versions, and the link-confirmation screen changed its
 * parameters. Looking the methods up by name keeps one renamed method from breaking the whole mod:
 * if nothing matches, the wiki logs a clear message instead of failing to load.
 */
final class McCompat {

    private static final Logger LOG = LoggerFactory.getLogger("AEGIS Wiki");
    private static final String[] OPEN_NAMES = {"setScreenAndShow", "setScreen"};

    private McCompat() {}

    static boolean openScreen(Minecraft client, Screen screen) {
        Object gui = readField(client, "gui");
        for (Object target : new Object[] {client, gui}) {
            if (target == null) {
                continue;
            }
            for (String name : OPEN_NAMES) {
                if (invokeInstance(target, name, screen)) {
                    return true;
                }
            }
        }
        LOG.error("Could not find a method to open a screen on this Minecraft version");
        return false;
    }

    /** Opens a link through the game's own confirmation screen. Returns false if that was not possible. */
    static boolean openLink(Screen parent, URI uri) {
        for (Method method : ConfirmLinkScreen.class.getMethods()) {
            if (!method.getName().equals("confirmLinkNow") || !Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            Class<?>[] types = method.getParameterTypes();
            boolean basic = types.length == 2 && types[0].isInstance(parent) && types[1] == URI.class;
            boolean trusted = types.length == 3 && types[0].isInstance(parent) && types[1] == URI.class
                    && types[2] == boolean.class;
            if (!basic && !trusted) {
                continue;
            }
            try {
                if (basic) {
                    method.invoke(null, parent, uri);
                } else {
                    method.invoke(null, parent, uri, true);
                }
                return true;
            } catch (ReflectiveOperationException e) {
                LOG.warn("Opening the link failed", e);
                return false;
            }
        }
        LOG.warn("No link confirmation method found on this Minecraft version");
        return false;
    }

    /**
     * Opens a folder in the system file browser through the game's own helper. Returns false if the
     * helper is not available on this version, so the screen can tell the player where the folder is.
     */
    static boolean openFolder(Path folder) {
        try {
            Object platform = Class.forName("net.minecraft.Util").getMethod("getPlatform").invoke(null);
            Class<?> type = platform.getClass();
            while (!Modifier.isPublic(type.getModifiers()) && type.getSuperclass() != null) {
                type = type.getSuperclass();
            }
            for (Method method : type.getMethods()) {
                if (method.getParameterCount() != 1) {
                    continue;
                }
                String name = method.getName();
                Class<?> parameter = method.getParameterTypes()[0];
                if (name.equals("openPath") && parameter == Path.class) {
                    method.invoke(platform, folder);
                    return true;
                }
                if (name.equals("openFile") && parameter == java.io.File.class) {
                    method.invoke(platform, folder.toFile());
                    return true;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("Opening the folder failed: {}", e.toString());
        }
        return false;
    }

    private static boolean invokeInstance(Object target, String name, Object argument) {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isInstance(argument)) {
                try {
                    method.invoke(target, argument);
                    return true;
                } catch (ReflectiveOperationException e) {
                    LOG.warn("Calling {} failed", name, e);
                    return false;
                }
            }
        }
        return false;
    }

    private static Object readField(Object target, String name) {
        try {
            Field field = target.getClass().getField(name);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
