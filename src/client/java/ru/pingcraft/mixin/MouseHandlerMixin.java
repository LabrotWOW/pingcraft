package ru.pingcraft.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.pingcraft.core.PingEngine;

/**
 * Канал B: задержка обзора мышью. Кадры с накопленным движением мыши пропускаются,
 * поэтому камера поворачивается реже, но сразу на весь накопленный угол.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Inject(method = "handleAccumulatedMovement", at = @At("HEAD"), cancellable = true)
	private void pingcraft$holdMouse(CallbackInfo ci) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		Screen screen = client.gui == null ? null : client.gui.screen();
		if (screen != null) {
			// в меню мышь должна работать как обычно
			return;
		}
		if (engine.holdMouse()) {
			ci.cancel();
		}
	}
}
