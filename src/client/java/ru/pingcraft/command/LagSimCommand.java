package ru.pingcraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import ru.pingcraft.PingCraftClient;
import ru.pingcraft.config.PingConfig;
import ru.pingcraft.core.PingEngine;
import ru.pingcraft.core.PingPreset;
import ru.pingcraft.gui.PingConfigScreen;

/**
 * Клиентские команды /lagsim для быстрого управления симулятором.
 */
public final class LagSimCommand {
	private LagSimCommand() {
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
		return LiteralArgumentBuilder.literal(name);
	}

	private static RequiredArgumentBuilder<FabricClientCommandSource, Integer> intArg(String name, int min, int max) {
		return RequiredArgumentBuilder.argument(name, IntegerArgumentType.integer(min, max));
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(literal("lagsim")
			.then(literal("ping")
				.then(intArg("ms", 0, 3000).executes(ctx -> {
					int ms = IntegerArgumentType.getInteger(ctx, "ms");
					PingConfig config = PingCraftClient.config();
					config.pingMs = ms;
					config.enabled = true;
					config.preset = "custom";
					config.changed();
					ctx.getSource().sendFeedback(Component.translatable("pingcraft.cmd.ping", ms));
					return 1;
				})))
			.then(literal("spike")
				.then(intArg("ms", 100, 3000)
					.then(intArg("seconds", 1, 10).executes(ctx -> {
						int ms = IntegerArgumentType.getInteger(ctx, "ms");
						int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
						PingCraftClient.engine().testSpike(ms, seconds);
						ctx.getSource().sendFeedback(Component.translatable("pingcraft.cmd.spike", ms, seconds));
						return 1;
					}))))
			.then(literal("preset")
				.then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("id", StringArgumentType.word())
					.executes(ctx -> {
						String id = StringArgumentType.getString(ctx, "id");
						PingPreset preset = PingPreset.byId(id);
						if (preset == null) {
							ctx.getSource().sendError(Component.translatable("pingcraft.cmd.preset_unknown", id));
							return 0;
						}
						preset.applyTo(PingCraftClient.config());
						PingCraftClient.config().changed();
						ctx.getSource().sendFeedback(Component.translatable("pingcraft.cmd.preset", Component.translatable(preset.translationKey())));
						return 1;
					})))
			.then(literal("on").executes(ctx -> toggle(true, ctx.getSource())))
			.then(literal("off").executes(ctx -> toggle(false, ctx.getSource())))
			.then(literal("reload").executes(ctx -> {
				PingConfig config = PingCraftClient.config();
				config.reload();
				ctx.getSource().sendFeedback(Component.translatable("pingcraft.cmd.reload"));
				return 1;
			}))
			.then(literal("reset").executes(ctx -> {
				PingEngine engine = PingCraftClient.engine();
				engine.resetStats();
				ctx.getSource().sendFeedback(Component.translatable("pingcraft.cmd.reset"));
				return 1;
			}))
			.then(literal("gui").executes(ctx -> {
				net.minecraft.client.Minecraft client = ctx.getSource().getClient();
				client.gui.setScreen(new PingConfigScreen(client.gui.screen()));
				return 1;
			})));
	}

	private static int toggle(boolean enabled, FabricClientCommandSource source) {
		PingConfig config = PingCraftClient.config();
		config.enabled = enabled;
		config.changed();
		source.sendFeedback(Component.translatable(enabled ? "pingcraft.cmd.enabled_on" : "pingcraft.cmd.enabled_off"));
		return 1;
	}
}
