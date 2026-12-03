package ru.pingcraft.challenge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pingcraft.PingCraftClient;
import ru.pingcraft.config.PingConfig;
import ru.pingcraft.gui.RunResultScreen;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Режим «забег»: таймер, смерти, вехи прохождения и финальный экран.
 */
public final class RunTracker {
	private static final Logger LOGGER = LoggerFactory.getLogger("pingcraft");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type HISTORY_TYPE = new TypeToken<List<RunRecord>>() {
	}.getType();
	private static final RunTracker INSTANCE = new RunTracker();

	public static final String[] MILESTONE_IDS = {"wood", "stone_tools", "iron", "diamond", "nether", "eye", "end", "dragon"};

	private boolean active;
	private long startMillis;
	private int deaths;
	private boolean wasDead;
	private final Set<String> milestones = new LinkedHashSet<>();
	private boolean dragonSeen;
	private long dragonSeenAt;
	private long lastDragonCheck;
	private List<RunRecord> history = new ArrayList<>();

	private RunTracker() {
	}

	public static RunTracker get() {
		return INSTANCE;
	}

	public boolean isActive() {
		return active;
	}

	public int deaths() {
		return deaths;
	}

	public Set<String> milestones() {
		return milestones;
	}

	public boolean hasMilestone(String id) {
		return milestones.contains(id);
	}

	public void start(Minecraft client) {
		active = true;
		startMillis = System.currentTimeMillis();
		deaths = 0;
		wasDead = false;
		milestones.clear();
		dragonSeen = false;
		PingConfig config = PingCraftClient.config();
		if (config != null) {
			config.challenge = true;
			config.changed();
		}
		LOGGER.info("[PingCraft] Забег начат, пинг {} мс", config == null ? "?" : config.pingMs);
	}

	public void stop(Minecraft client, boolean completed) {
		if (!active) {
			return;
		}
		active = false;
		long durationMs = System.currentTimeMillis() - startMillis;
		PingConfig config = PingCraftClient.config();
		RunRecord record = new RunRecord();
		record.date = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
		record.durationSec = durationMs / 1000;
		record.deaths = deaths;
		record.pingMs = config == null ? 0 : config.pingMs;
		record.completed = completed;
		record.milestones = new ArrayList<>(milestones);
		record.world = worldName(client);
		history.add(record);
		saveHistory();
		if (completed) {
			client.gui.setScreen(new RunResultScreen(record));
		}
	}

	public String timeString() {
		if (!active) {
			return "00:00";
		}
		long seconds = (System.currentTimeMillis() - startMillis) / 1000;
		return String.format("%02d:%02d", seconds / 60, seconds % 60);
	}

	public void tick(Minecraft client) {
		if (!active || client.player == null || client.level == null) {
			return;
		}
		LocalPlayer player = client.player;
		boolean dead = player.isDeadOrDying() || player.getHealth() <= 0.0F;
		if (dead && !wasDead) {
			deaths++;
			wasDead = true;
		} else if (!dead) {
			wasDead = false;
		}

		if (client.player.tickCount % 20 == 0) {
			checkInventory(player);
			checkDimensions(player);
		}
	}

	private void checkInventory(LocalPlayer player) {
		Inventory inventory = player.getInventory();
		int size = inventory.getContainerSize();
		for (int i = 0; i < size; i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			if (!milestones.contains("wood") && isLog(stack)) {
				milestones.add("wood");
			}
			if (!milestones.contains("stone_tools") && isStoneTool(stack)) {
				milestones.add("stone_tools");
			}
			if (!milestones.contains("iron") && stack.is(Items.IRON_INGOT)) {
				milestones.add("iron");
			}
			if (!milestones.contains("diamond") && stack.is(Items.DIAMOND)) {
				milestones.add("diamond");
			}
			if (!milestones.contains("eye") && stack.is(Items.ENDER_EYE)) {
				milestones.add("eye");
			}
		}
	}

	private void checkDimensions(LocalPlayer player) {
		if (player.level().dimension().equals(Level.NETHER) && milestones.add("nether")) {
			LOGGER.info("[PingCraft] Веха: Нижний мир");
		}
		if (player.level().dimension().equals(Level.END)) {
			if (milestones.add("end")) {
				LOGGER.info("[PingCraft] Веха: Край");
			}
			if (dragonSeen && !milestones.contains("dragon")) {
				List<EnderDragon> dragons = player.level().getEntitiesOfClass(EnderDragon.class, player.getBoundingBox().inflate(256.0D));
				if (dragons.isEmpty()) {
					if (dragonSeenAt == 0) {
						dragonSeenAt = System.currentTimeMillis();
					} else if (System.currentTimeMillis() - dragonSeenAt > 5000L) {
						milestones.add("dragon");
						LOGGER.info("[PingCraft] Веха: дракон побеждён");
					}
				} else {
					dragonSeen = true;
					dragonSeenAt = 0;
				}
			}
		}
	}

	private static boolean isLog(ItemStack stack) {
		return stack.is(Items.OAK_LOG) || stack.is(Items.SPRUCE_LOG) || stack.is(Items.BIRCH_LOG)
			|| stack.is(Items.JUNGLE_LOG) || stack.is(Items.ACACIA_LOG) || stack.is(Items.DARK_OAK_LOG)
			|| stack.is(Items.MANGROVE_LOG) || stack.is(Items.CHERRY_LOG) || stack.is(Items.PALE_OAK_LOG);
	}

	private static boolean isStoneTool(ItemStack stack) {
		return stack.is(Items.STONE_PICKAXE) || stack.is(Items.STONE_AXE) || stack.is(Items.STONE_SWORD) || stack.is(Items.STONE_SHOVEL);
	}

	private static String worldName(Minecraft client) {
		if (client.getCurrentServer() != null) {
			return "Multiplayer";
		}
		return client.hasSingleplayerServer() ? "Singleplayer" : "Unknown";
	}

	public List<RunRecord> history() {
		return history;
	}

	public void loadHistory() {
		Path path = historyFile();
		try {
			if (Files.exists(path)) {
				List<RunRecord> loaded = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), HISTORY_TYPE);
				if (loaded != null) {
					history = loaded;
				}
			}
		} catch (Exception e) {
			LOGGER.warn("[PingCraft] История забегов не прочиталась: {}", e.toString());
		}
	}

	private void saveHistory() {
		try {
			Path path = historyFile();
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(history, HISTORY_TYPE), StandardCharsets.UTF_8);
		} catch (IOException e) {
			LOGGER.warn("[PingCraft] История забегов не сохранилась: {}", e.toString());
		}
	}

	private static Path historyFile() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pingcraft-runs.json");
	}

	/** Запись о забеге для сохранения в JSON. */
	public static final class RunRecord {
		public String date = "";
		public String world = "";
		public long durationSec;
		public int deaths;
		public int pingMs;
		public boolean completed;
		public List<String> milestones = new ArrayList<>();
	}
}
