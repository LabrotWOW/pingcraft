package ru.pingcraft.mixin;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.pingcraft.core.MovementLag;
import ru.pingcraft.core.PingEngine;

/**
 * Задерживает ввод движения: игра видит нажатия кнопок такими, какими они были {@code ping} мс назад.
 */
@Mixin(ClientInput.class)
public abstract class ClientInputMixin {
	@Shadow
	public Input keyPresses;

	@Shadow
	protected Vec2 moveVector;

	@Inject(method = "tick", at = @At("TAIL"))
	private void pingcraft$delayMovement(CallbackInfo ci) {
		PingEngine engine = PingEngine.get();
		int ticks = engine == null ? 0 : engine.movementDelayTicks();
		MovementLag.State delayed = MovementLag.pushAndPoll(this.keyPresses, this.moveVector, ticks);
		if (delayed != null) {
			this.keyPresses = delayed.keys();
			this.moveVector = delayed.move();
		}
	}
}
