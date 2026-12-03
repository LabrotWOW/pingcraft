package ru.pingcraft;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pingcraft.challenge.RunTracker;
import ru.pingcraft.command.LagSimCommand;
import ru.pingcraft.config.PingConfig;
import ru.pingcraft.core.PingEngine;
import ru.pingcraft.gui.PingConfigScreen;
import ru.pingcraft.hud.PingHud;

/** Точка входа клиентского мода. */
public final class PingCraftClient implements ClientModInitializer {
	public static final String MOD_ID = "pingcraft";
	public static final String VERSION = "1.0.0";
	public static final Logger LOGGER = LoggerFactory.getLogger("pingcraft");

	private static PingConfig config;
	private static PingEngine engine;
	private static KeyMapping openKey;

	public static PingConfig config() {
		return config;
	}

	public static PingEngine engine() {
		return engine;
	}

	@Override
	public void onInitializeClient() {
		config = PingConfig.load();
		engine = new PingEngine(config);

		LOGGER.info("[PingCraft] Инициализация {}: пинг {} мс, включён: {}, пресет {}", VERSION, config.pingMs, config.enabled, config.preset);

		HudElementRegistry.attachElementBefore(
			VanillaHudElements.CHAT,
			Identifier.fromNamespaceAndPath(MOD_ID, "ping_hud"),
			new PingHud()
		);

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.pingcraft.open",
			InputConstants.Type.KEYBOARD,
			296, // F7
			KeyMapping.Category.MISC
		));

		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> engine.onWorldJoined());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> engine.onWorldLeft());
		ScreenEvents.AFTER_INIT.register(this::onScreenInit);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> LagSimCommand.register(dispatcher));
		RunTracker.get().loadHistory();
	}

	private void onEndTick(Minecraft client) {
		engine.tick(client);
		RunTracker.get().tick(client);
		while (openKey.consumeClick()) {
			client.gui.setScreen(new PingConfigScreen(client.gui.screen()));
		}
	}

	private void onScreenInit(Minecraft client, Screen screen, int width, int height) {
		if (!(screen instanceof PauseScreen pause) || !pause.showsPauseMenu()) {
			return;
		}
		Button button = Button.builder(Component.translatable("pingcraft.pause_button"), b -> client.gui.setScreen(new PingConfigScreen(pause)))
			.bounds(4, height - 26, 138, 20)
			.build();
		Screens.getWidgets(screen).add(button);
	}
}
