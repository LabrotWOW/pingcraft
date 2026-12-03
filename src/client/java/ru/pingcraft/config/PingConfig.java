package ru.pingcraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Настройки PingCraft. Хранятся в {@code config/pingcraft.json} и применяются на лету.
 */
public final class PingConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("pingcraft");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Верхняя граница задержки — 60 секунд. Ставится любое значение от 0 до этого лимита. */
	public static final int MAX_MS = 60000;

	public boolean enabled = true;
	public int pingMs = 250;
	public int jitterPercent = 10;

	public boolean spikeEnabled = true;
	public int spikePingMs = 1500;
	public int spikeIntervalSec = 45;
	public int spikeLengthSec = 3;

	public int packetLossPercent = 0;

	public boolean inputLag = true;
	public int inputFactorPercent = 50;

	/** Задерживать ходьбу, прыжки, приседание и спринт так же, как остальные действия. */
	public boolean movementLag = true;
	/** Множитель задержки движения в процентах от пинга. */
	public int movementFactorPercent = 100;

	public int rubberBandPercent = 30;

	public boolean hud = true;
	public boolean challenge = false;
	public boolean lockPingForRun = false;

	public String preset = "custom";

	private transient Runnable changeListener;

	public static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("pingcraft.json");
	}

	public static PingConfig load() {
		Path path = file();
		PingConfig config = new PingConfig();
		try {
			if (Files.exists(path)) {
				String json = Files.readString(path, StandardCharsets.UTF_8);
				PingConfig loaded = GSON.fromJson(json, PingConfig.class);
				if (loaded != null) {
					config = loaded;
					// поля, появившиеся в новых версиях, включаем по умолчанию
					if (!json.contains("\"movementLag\"")) {
						config.movementLag = true;
					}
					if (!json.contains("\"movementFactorPercent\"")) {
						config.movementFactorPercent = 100;
					}
				}
			}
		} catch (Exception e) {
			LOGGER.warn("[PingCraft] Не удалось прочитать {}: {}", path, e.toString());
		}
		config.sanitize();
		return config;
	}

	public void save() {
		try {
			Path path = file();
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			LOGGER.warn("[PingCraft] Не удалось сохранить настройки: {}", e.toString());
		}
	}

	public void setChangeListener(Runnable listener) {
		this.changeListener = listener;
	}

	/** Вызывается после каждого изменения из GUI или команды. */
	public void changed() {
		sanitize();
		save();
		if (changeListener != null) {
			changeListener.run();
		}
	}

	public void sanitize() {
		pingMs = clamp(pingMs, 0, MAX_MS);
		jitterPercent = clamp(jitterPercent, 0, 50);
		spikePingMs = clamp(spikePingMs, 100, MAX_MS);
		spikeIntervalSec = clamp(spikeIntervalSec, 10, 180);
		spikeLengthSec = clamp(spikeLengthSec, 1, 10);
		packetLossPercent = clamp(packetLossPercent, 0, 50);
		inputFactorPercent = clamp(inputFactorPercent, 10, 100);
		movementFactorPercent = clamp(movementFactorPercent, 0, 200);
		rubberBandPercent = clamp(rubberBandPercent, 0, 100);
	}

	public static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	/** Значения по умолчанию (как при первом запуске). */
	public void setDefaults() {
		enabled = true;
		pingMs = 250;
		jitterPercent = 10;
		spikeEnabled = true;
		spikePingMs = 1500;
		spikeIntervalSec = 45;
		spikeLengthSec = 3;
		packetLossPercent = 0;
		inputLag = true;
		inputFactorPercent = 50;
		movementLag = true;
		movementFactorPercent = 100;
		rubberBandPercent = 30;
		hud = true;
		challenge = false;
		preset = "custom";
	}

	/** Перечитать файл с диска, не подменяя сам объект настроек. */
	public void reload() {
		PingConfig loaded = load();
		enabled = loaded.enabled;
		pingMs = loaded.pingMs;
		jitterPercent = loaded.jitterPercent;
		spikeEnabled = loaded.spikeEnabled;
		spikePingMs = loaded.spikePingMs;
		spikeIntervalSec = loaded.spikeIntervalSec;
		spikeLengthSec = loaded.spikeLengthSec;
		packetLossPercent = loaded.packetLossPercent;
		inputLag = loaded.inputLag;
		inputFactorPercent = loaded.inputFactorPercent;
		movementLag = loaded.movementLag;
		movementFactorPercent = loaded.movementFactorPercent;
		rubberBandPercent = loaded.rubberBandPercent;
		hud = loaded.hud;
		challenge = loaded.challenge;
		lockPingForRun = loaded.lockPingForRun;
		preset = loaded.preset;
		changed();
	}

	/** Суммарная задержка мыши в миллисекундах. */
	public int inputLagMs() {
		if (!inputLag) {
			return 0;
		}
		return Math.min(MAX_MS, pingMs * inputFactorPercent / 100);
	}

	/** Задержка движения в миллисекундах (0 — выключена). */
	public int movementLagMs() {
		if (!movementLag) {
			return 0;
		}
		return Math.min(MAX_MS, pingMs * movementFactorPercent / 100);
	}
}
