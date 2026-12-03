package ru.pingcraft.hud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import ru.pingcraft.PingCraftClient;
import ru.pingcraft.challenge.RunTracker;
import ru.pingcraft.config.PingConfig;
import ru.pingcraft.core.PingEngine;

/** Индикатор пинга в левом верхнем углу. */
public final class PingHud implements HudElement {
	private static final int GREEN = 0xFF55FF55;
	private static final int YELLOW = 0xFFFFFF55;
	private static final int RED = 0xFFFF5555;
	private static final int GRAY = 0xFFAAAAAA;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft client = Minecraft.getInstance();
		PingEngine engine = PingCraftClient.engine();
		PingConfig config = PingCraftClient.config();
		if (engine == null || config == null || !config.hud || !engine.inWorld() || client.player == null) {
			return;
		}
		int ping = engine.currentPingMs();
		boolean spiking = engine.isSpiking();
		int color = spiking || ping >= 300 ? RED : (ping >= 100 ? YELLOW : GREEN);

		int x = 4;
		int y = 4;
		graphics.text(client.font, Component.translatable("pingcraft.hud.ping", ping), x, y, color);
		y += 10;

		if (config.enabled && (ping > 0 || spiking)) {
			if (spiking) {
				graphics.text(client.font, Component.translatable("pingcraft.hud.spike"), x, y, RED);
				y += 10;
			}
			int queued = engine.queueSize();
			if (queued > 0) {
				graphics.text(client.font, Component.translatable("pingcraft.hud.queue", queued), x, y, GRAY);
				y += 10;
			}
			long lost = engine.lostActions();
			if (lost > 0) {
				graphics.text(client.font, Component.translatable("pingcraft.hud.lost", lost), x, y, GRAY);
				y += 10;
			}
		}

		RunTracker run = RunTracker.get();
		if (config.challenge && run.isActive()) {
			graphics.text(client.font, Component.translatable("pingcraft.hud.run", run.timeString(), run.deaths()), x, y, GRAY);
		}
	}
}
