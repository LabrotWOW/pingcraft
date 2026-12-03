package ru.pingcraft.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.pingcraft.core.DelayedAction;
import ru.pingcraft.core.PingEngine;

/**
 * Канал A: задерживаем клиентские действия игрока на «пинг».
 * Оригинальный вызов повторяется позже из {@link ru.pingcraft.core.DelayedInvoker}.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
	private void pingcraft$startDestroyBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.BREAK_START, "break:" + pos.asLong(), self, pos, direction)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
	private void pingcraft$continueDestroyBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.BREAK_CONTINUE, "breakc:" + pos.asLong(), self, pos, direction)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "stopDestroyBlock", at = @At("HEAD"), cancellable = true)
	private void pingcraft$stopDestroyBlock(CallbackInfo ci) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.BREAK_STOP, null, self)) {
			ci.cancel();
		}
	}

	@Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
	private void pingcraft$destroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.BREAK_INSTANT, "breaki:" + pos.asLong(), self, pos)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void pingcraft$useItemOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.USE_ON_BLOCK, "useon:" + hit.getBlockPos().asLong(), self, player, hand, hit)) {
			cir.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	@Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
	private void pingcraft$useItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.USE_ITEM, "useitem:" + hand, self, player, hand)) {
			cir.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	@Inject(method = "interact", at = @At("HEAD"), cancellable = true)
	private void pingcraft$interact(Player player, Entity entity, EntityHitResult hit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		String key = entity == null ? null : "interact:" + entity.getId();
		if (engine.delay(DelayedAction.INTERACT_ENTITY, key, self, player, entity, hit, hand)) {
			cir.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void pingcraft$attack(Player player, Entity entity, CallbackInfo ci) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		String key = entity == null ? null : "attack:" + entity.getId();
		if (engine.delay(DelayedAction.ATTACK, key, self, player, entity)) {
			ci.cancel();
		}
	}

	@Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
	private void pingcraft$handleContainerInput(int windowId, int slot, int button, ContainerInput input, Player player, CallbackInfo ci) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.CONTAINER_INPUT, null, self, windowId, slot, button, input, player)) {
			ci.cancel();
		}
	}

	@Inject(method = "handleInventoryButtonClick", at = @At("HEAD"), cancellable = true)
	private void pingcraft$handleInventoryButtonClick(int windowId, int button, CallbackInfo ci) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.INVENTORY_BUTTON, null, self, windowId, button)) {
			ci.cancel();
		}
	}

	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void pingcraft$dropItem(LocalPlayer player, boolean dropAll, CallbackInfo ci) {
		PingEngine engine = PingEngine.get();
		if (engine == null || PingEngine.bypass()) {
			return;
		}
		MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
		if (engine.delay(DelayedAction.DROP_ITEM, "drop:" + dropAll, self, player, dropAll)) {
			ci.cancel();
		}
	}
}
