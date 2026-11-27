package io.aegis.wiki.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.aegis.wiki.core.WikiService;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Registers the keybind and opens the wiki screen. Everything else lives in the screen and core packages. */
public final class AegisWikiClient implements ClientModInitializer {

    private static final Logger LOG = LoggerFactory.getLogger("AEGIS Wiki");

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        String gameVersion = loader.getModContainer("minecraft")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        WikiService service = new WikiService(AegisWikiClient.class.getClassLoader(), loader.getConfigDir(), gameVersion);

        KeyMapping openKey = new KeyMapping("key.aegis_wiki.open", InputConstants.KEY_M, KeyMapping.Category.MISC);
        KeyMappingHelper.registerKeyMapping(openKey);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                service.reload();
                service.library().problems().forEach(problem -> LOG.warn("Wiki article skipped: {}", problem));
                McCompat.openScreen(client, new WikiScreen(service));
            }
        });

        LOG.info("AEGIS Wiki ready on Minecraft {} ({} articles)", gameVersion, service.library().all().size());
    }
}
