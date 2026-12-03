package ru.pingcraft.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.pingcraft.PingCraftClient;
import ru.pingcraft.challenge.RunTracker;
import ru.pingcraft.config.PingConfig;
import ru.pingcraft.core.PingEngine;
import ru.pingcraft.core.PingPreset;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Экран настроек PingCraft. Доступен из паузы, по F7 и из команды.
 */
public final class PingConfigScreen extends Screen {
	private static final PingPreset[] PRESETS = PingPreset.values();

	private final Screen parent;
	private ValueSlider pingSlider;

	public PingConfigScreen(Screen parent) {
		super(Component.translatable("pingcraft.screen.title"));
		this.parent = parent;
	}

	private static PingConfig config() {
		return PingCraftClient.config();
	}

	private static PingEngine engine() {
		return PingCraftClient.engine();
	}

	@Override
	protected void init() {
		PingConfig c = config();
		if (c == null) {
			return;
		}
		int contentWidth = Math.min(440, this.width - 16);
		int columnWidth = (contentWidth - 8) / 2;
		int leftX = (this.width - contentWidth) / 2;
		int rightX = leftX + columnWidth + 8;
		int step = this.height < 300 ? 20 : 24;
		int top = this.height < 300 ? 48 : 52;
		int row1 = top;
		int row2 = top + step;
		int row3 = top + 2 * step;
		int row4 = top + 3 * step;
		int row5 = top + 4 * step;
		int row6 = top + 5 * step;
		int buttonsY = row6 + step;
		int doneY = buttonsY + 24;

		int presetWidth = Math.max(36, (contentWidth - 6 * 4) / 7);
		for (int i = 0; i < PRESETS.length; i++) {
			PingPreset preset = PRESETS[i];
			addRenderableWidget(Button.builder(Component.translatable(preset.translationKey()), b -> {
				preset.applyTo(config());
				config().changed();
				this.rebuildWidgets();
			}).bounds(leftX + i * (presetWidth + 4), 24, presetWidth, 20).build());
		}

		boolean pingLocked = c.lockPingForRun && RunTracker.get().isActive();

		addRenderableWidget(toggle(leftX, row1, columnWidth, "pingcraft.option.enabled", c.enabled, value -> c.enabled = value));

		// пинг: слайдер на весь диапазон + поле точного значения
		int exactWidth = 64;
		ValueSlider slider = slider(leftX, row2, columnWidth - exactWidth - 4, "pingcraft.option.ping", 0, PingConfig.MAX_MS, 10,
			() -> c.pingMs, value -> c.pingMs = value);
		slider.active = !pingLocked;
		this.pingSlider = slider;
		addRenderableWidget(slider);

		EditBox exact = new EditBox(this.font, leftX + columnWidth - exactWidth, row2, exactWidth, 20,
			Component.translatable("pingcraft.option.exact"));
		exact.setMaxLength(6);
		exact.setValue(String.valueOf(c.pingMs));
		exact.setEditable(!pingLocked);
		exact.setResponder(text -> {
			if (text == null || text.isBlank()) {
				return;
			}
			String digits = text.replaceAll("[^0-9]", "");
			if (digits.isEmpty()) {
				return;
			}
			int value;
			try {
				value = Integer.parseInt(digits);
			} catch (NumberFormatException e) {
				return;
			}
			PingConfig cfg = config();
			if (cfg == null) {
				return;
			}
			cfg.pingMs = PingConfig.clamp(value, 0, PingConfig.MAX_MS);
			cfg.preset = "custom";
			cfg.changed();
			if (this.pingSlider != null) {
				this.pingSlider.setSilently(cfg.pingMs);
			}
		});
		addRenderableWidget(exact);

		addRenderableWidget(slider(leftX, row3, columnWidth, "pingcraft.option.jitter", 0, 50, 1,
			() -> c.jitterPercent, value -> c.jitterPercent = value));
		addRenderableWidget(slider(leftX, row4, columnWidth, "pingcraft.option.spike_ping", 100, PingConfig.MAX_MS, 50,
			() -> c.spikePingMs, value -> c.spikePingMs = value));
		addRenderableWidget(toggle(leftX, row5, columnWidth, "pingcraft.option.spikes", c.spikeEnabled, value -> c.spikeEnabled = value));
		addRenderableWidget(toggle(leftX, row6, columnWidth, "pingcraft.option.movement", c.movementLag, value -> c.movementLag = value));

		addRenderableWidget(slider(rightX, row1, columnWidth, "pingcraft.option.spike_interval", 10, 180, 5,
			() -> c.spikeIntervalSec, value -> c.spikeIntervalSec = value));
		addRenderableWidget(slider(rightX, row2, columnWidth, "pingcraft.option.loss", 0, 50, 1,
			() -> c.packetLossPercent, value -> c.packetLossPercent = value));
		addRenderableWidget(slider(rightX, row3, columnWidth, "pingcraft.option.rubber", 0, 100, 5,
			() -> c.rubberBandPercent, value -> c.rubberBandPercent = value));
		addRenderableWidget(toggle(rightX, row4, columnWidth, "pingcraft.option.input_lag", c.inputLag, value -> c.inputLag = value));
		addRenderableWidget(slider(rightX, row5, columnWidth, "pingcraft.option.input_factor", 10, 100, 5,
			() -> c.inputFactorPercent, value -> c.inputFactorPercent = value));
		addRenderableWidget(slider(rightX, row6, columnWidth, "pingcraft.option.movement_factor", 0, 200, 5,
			() -> c.movementFactorPercent, value -> c.movementFactorPercent = value));

		int third = (contentWidth - 16) / 3;
		addRenderableWidget(Button.builder(Component.translatable("pingcraft.button.reset"), b -> {
			config().setDefaults();
			config().changed();
			this.rebuildWidgets();
		}).bounds(leftX, buttonsY, third, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("pingcraft.button.test_spike"), b ->
			engine().testSpike(config().spikePingMs, config().spikeLengthSec)
		).bounds(leftX + third + 8, buttonsY, third, 20).build());
		addRenderableWidget(Button.builder(runButtonText(), b -> {
			RunTracker tracker = RunTracker.get();
			if (tracker.isActive()) {
				tracker.stop(this.minecraft, false);
			} else {
				tracker.start(this.minecraft);
			}
			this.rebuildWidgets();
		}).bounds(leftX + 2 * (third + 8), buttonsY, third, 20).build());

		addRenderableWidget(Button.builder(Component.translatable("pingcraft.button.done"), b -> this.onClose())
			.bounds(this.width / 2 - 100, doneY, 200, 20).build());
	}

	private Component runButtonText() {
		return Component.translatable(RunTracker.get().isActive() ? "pingcraft.button.run_stop" : "pingcraft.button.run_start");
	}

	private ValueSlider slider(int x, int y, int width, String key, int min, int max, int step,
								IntSupplier getter, IntConsumer setter) {
		int initial = PingConfig.clamp(getter.getAsInt(), min, max);
		return new ValueSlider(x, y, width, key, min, max, step, initial, setter);
	}

	private Button toggle(int x, int y, int width, String key, boolean initial, Consumer<Boolean> setter) {
		boolean[] value = {initial};
		return Button.builder(toggleText(key, initial), b -> {
			value[0] = !value[0];
			setter.accept(value[0]);
			b.setMessage(toggleText(key, value[0]));
			if (config() != null) {
				config().changed();
			}
		}).bounds(x, y, width, 20).build();
	}

	private static Component toggleText(String key, boolean value) {
		return Component.translatable(key).append(": ").append(Component.translatable(value ? "pingcraft.on" : "pingcraft.off"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 6, 0xFFFFFF);
		graphics.centeredText(this.font, Component.translatable("pingcraft.screen.subtitle"), this.width / 2, 44, 0xAAAAAA);
		graphics.centeredText(this.font,
			Component.translatable("pingcraft.screen.ping_line", engine().currentPingMs(), config().pingMs, engine().queueSize()),
			this.width / 2, this.height - 16, 0xCCCCCC);
	}

	@Override
	public void onClose() {
		PingConfig c = config();
		if (c != null) {
			c.changed();
		}
		this.minecraft.gui.setScreen(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return this.parent instanceof PauseScreen;
	}

	/** Простой слайдер с целым значением и подписью. */
	private static final class ValueSlider extends AbstractSliderButton {
		private final String labelKey;
		private final int min;
		private final int max;
		private final int step;
		private final IntConsumer setter;

		private ValueSlider(int x, int y, int width, String labelKey, int min, int max, int step, int initial, IntConsumer setter) {
			super(x, y, width, 20, Component.empty(), max == min ? 0.0D : (initial - min) / (double) (max - min));
			this.labelKey = labelKey;
			this.min = min;
			this.max = max;
			this.step = Math.max(1, step);
			this.setter = setter;
			this.updateMessage();
		}

		private int currentValue() {
			int raw = (int) Math.round(this.min + this.value * (this.max - this.min));
			int snapped = this.min + Math.round((raw - this.min) / (float) this.step) * this.step;
			return PingConfig.clamp(snapped, this.min, this.max);
		}

		/** Показывает значение, не вызывая сохранение (для синхронизации с полем ввода). */
		private void setSilently(int value) {
			int clamped = PingConfig.clamp(value, this.min, this.max);
			this.value = this.max == this.min ? 0.0D : (clamped - this.min) / (double) (this.max - this.min);
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable(this.labelKey, this.currentValue()));
		}

		@Override
		protected void applyValue() {
			this.setter.accept(this.currentValue());
		}
	}
}
