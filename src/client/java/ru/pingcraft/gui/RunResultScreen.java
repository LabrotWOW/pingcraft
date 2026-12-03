package ru.pingcraft.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.pingcraft.challenge.RunTracker;

/**
 * Итоговый экран забега: время, смерти, пинг и список вех.
 */
public final class RunResultScreen extends Screen {
	private final RunTracker.RunRecord record;

	public RunResultScreen(RunTracker.RunRecord record) {
		super(Component.translatable("pingcraft.run.title"));
		this.record = record;
	}

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.translatable("pingcraft.button.done"), b -> this.onClose())
			.bounds(this.width / 2 - 100, this.height - 40, 200, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		int centerX = this.width / 2;
		int y = Math.max(16, this.height / 2 - 120);
		graphics.centeredText(this.font, this.title, centerX, y, 0xFFFFFF);
		y += 22;
		graphics.centeredText(this.font, Component.translatable("pingcraft.run.ping", this.record.pingMs), centerX, y, 0xFFFF55);
		y += 18;
		graphics.centeredText(this.font,
			Component.translatable("pingcraft.run.summary", time(this.record.durationSec), this.record.deaths, this.record.world),
			centerX, y, 0xCCCCCC);
		y += 26;
		for (String id : RunTracker.MILESTONE_IDS) {
			boolean done = this.record.milestones.contains(id);
			graphics.centeredText(this.font,
				Component.translatable("pingcraft.milestone." + id).append(" ")
					.append(Component.translatable(done ? "pingcraft.milestone.done" : "pingcraft.milestone.not_done")),
				centerX, y, done ? 0x55FF55 : 0x888888);
			y += 12;
		}
	}

	private static String time(long seconds) {
		return String.format("%02d:%02d", seconds / 60, seconds % 60);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(null);
	}
}
