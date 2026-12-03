package ru.pingcraft.core;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Повторно вызывает действие, которое мы задержали на входе в {@code MultiPlayerGameMode}.
 * Вызовы идут через обычные публичные методы, а миксин в этот момент пропускает их (bypass).
 */
public final class DelayedInvoker {
	private DelayedInvoker() {
	}

	public static void run(int op, Object[] a) {
		switch (op) {
			case DelayedAction.BREAK_START:
				((MultiPlayerGameMode) a[0]).startDestroyBlock((BlockPos) a[1], (Direction) a[2]);
				break;
			case DelayedAction.BREAK_CONTINUE:
				((MultiPlayerGameMode) a[0]).continueDestroyBlock((BlockPos) a[1], (Direction) a[2]);
				break;
			case DelayedAction.BREAK_STOP:
				((MultiPlayerGameMode) a[0]).stopDestroyBlock();
				break;
			case DelayedAction.BREAK_INSTANT:
				((MultiPlayerGameMode) a[0]).destroyBlock((BlockPos) a[1]);
				break;
			case DelayedAction.USE_ON_BLOCK:
				((MultiPlayerGameMode) a[0]).useItemOn((LocalPlayer) a[1], (InteractionHand) a[2], (BlockHitResult) a[3]);
				break;
			case DelayedAction.USE_ITEM:
				((MultiPlayerGameMode) a[0]).useItem((Player) a[1], (InteractionHand) a[2]);
				break;
			case DelayedAction.INTERACT_ENTITY:
				((MultiPlayerGameMode) a[0]).interact((Player) a[1], (Entity) a[2], (EntityHitResult) a[3], (InteractionHand) a[4]);
				break;
			case DelayedAction.ATTACK:
				((MultiPlayerGameMode) a[0]).attack((Player) a[1], (Entity) a[2]);
				break;
			case DelayedAction.CONTAINER_INPUT:
				((MultiPlayerGameMode) a[0]).handleContainerInput((Integer) a[1], (Integer) a[2], (Integer) a[3], (ContainerInput) a[4], (Player) a[5]);
				break;
			case DelayedAction.INVENTORY_BUTTON:
				((MultiPlayerGameMode) a[0]).handleInventoryButtonClick((Integer) a[1], (Integer) a[2]);
				break;
			case DelayedAction.DROP_ITEM:
				((MultiPlayerGameMode) a[0]).dropItem((LocalPlayer) a[1], (Boolean) a[2]);
				break;
			default:
				break;
		}
	}
}
