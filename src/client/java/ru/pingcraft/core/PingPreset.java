package ru.pingcraft.core;

import ru.pingcraft.config.PingConfig;

/** Готовые пресеты задержки. */
public enum PingPreset {
	IDEAL("ideal", 0, 0),
	GOOD_WIFI("good_wifi", 60, 10),
	MOBILE("mobile", 250, 15),
	BAD_WIFI("bad_wifi", 600, 20),
	BASEMENT_3G("basement_3g", 1200, 25),
	SATELLITE("satellite", 2000, 30),
	HELL("hell", 3000, 40);

	public final String id;
	public final int pingMs;
	public final int jitterPercent;

	PingPreset(String id, int pingMs, int jitterPercent) {
		this.id = id;
		this.pingMs = pingMs;
		this.jitterPercent = jitterPercent;
	}

	public String translationKey() {
		return "pingcraft.preset." + this.id;
	}

	public void applyTo(PingConfig config) {
		config.pingMs = this.pingMs;
		config.jitterPercent = this.jitterPercent;
		config.preset = this.id;
	}

	public static PingPreset byId(String id) {
		if (id == null) {
			return null;
		}
		for (PingPreset preset : values()) {
			if (preset.id.equalsIgnoreCase(id)) {
				return preset;
			}
		}
		return null;
	}
}
