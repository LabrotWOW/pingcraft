package ru.pingcraft.core;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pingcraft.config.PingConfig;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

/**
 * Ядро симулятора пинга: очередь отложенных действий, джиттер, спайки и «отдача» позиции.
 * Вся работа идёт в клиентском потоке, очередь живёт в тиках (1 тик = 50 мс).
 */
public final class PingEngine {
	private static final Logger LOGGER = LoggerFactory.getLogger("pingcraft");
	private static final int TICK_MS = 50;
	public static final int MAX_QUEUE = 5000;
	private static final int MAX_TRAIL = 400;

	private static PingEngine instance;
	private static int bypassDepth;

	private final PingConfig config;
	private final PriorityQueue<DelayedAction> queue = new PriorityQueue<>((a, b) -> a.dueTick != b.dueTick ? Long.compare(a.dueTick, b.dueTick) : Long.compare(a.sequence, b.sequence));
	private final Set<String> pendingKeys = new HashSet<>();
	private final List<Snapshot> trail = new ArrayList<>();
	private final Random random = new Random();

	private long tick;
	private long sequence;
	private long epoch;
	private boolean inWorld;
	private int spikeTicks;
	private int spikePingMs;
	private int nextSpikeInTicks;
	private int nextRollbackInTicks;
	private long lostActions;
	private int lastDelayMs;
	private long lastMouseTick = Long.MIN_VALUE / 2;

	public PingEngine(PingConfig config) {
		this.config = config;
		this.nextSpikeInTicks = nextSpikeIntervalTicks();
		this.nextRollbackInTicks = 160 + random.nextInt(340);
		instance = this;
	}

	public static PingEngine get() {
		return instance;
	}

	public static boolean bypass() {
		return bypassDepth > 0;
	}

	public PingConfig config() {
		return config;
	}

	public long tickCount() {
		return tick;
	}

	// ---------------------------------------------------------------- очередь

	/**
	 * Задерживает действие. Возвращает true, если вызывающий метод должен вернуть «принято»
	 * и не выполнять действие сейчас.
	 */
	public boolean delay(int op, String key, Object... args) {
		if (!inWorld || !config.enabled) {
			return false;
		}
		int ms = effectiveDelayMs();
		if (ms <= 0) {
			return false;
		}
		if (config.packetLossPercent > 0 && random.nextInt(100) < config.packetLossPercent) {
			lostActions++;
			return true;
		}
		if (key != null && !pendingKeys.add(key)) {
			// такое же действие уже ждёт в очереди — второй раз не ставим
			return true;
		}
		if (queue.size() >= MAX_QUEUE) {
			DelayedAction dropped = queue.poll();
			if (dropped != null && dropped.key != null) {
				pendingKeys.remove(dropped.key);
			}
			lostActions++;
		}
		int ticks = Math.max(1, (ms + TICK_MS - 1) / TICK_MS);
		queue.add(new DelayedAction(tick + ticks, sequence++, key, op, args, epoch));
		lastDelayMs = ms;
		return true;
	}

	private void drainQueue() {
		while (!queue.isEmpty() && queue.peek().dueTick <= tick) {
			DelayedAction action = queue.poll();
			if (action.key != null) {
				pendingKeys.remove(action.key);
			}
			if (action.epoch != epoch) {
				continue;
			}
			if (config.packetLossPercent > 0 && random.nextInt(100) < config.packetLossPercent) {
				lostActions++;
				continue;
			}
			bypassDepth++;
			try {
				DelayedInvoker.run(action.op, action.args);
			} catch (Throwable t) {
				LOGGER.error("[PingCraft] Отложенное действие {} не выполнилось: {}", action.op, t.toString());
			} finally {
				bypassDepth--;
			}
		}
	}

	public int queueSize() {
		return queue.size();
	}

	public long lostActions() {
		return lostActions;
	}

	public int lastDelayMs() {
		return lastDelayMs;
	}

	public void clearQueue() {
		queue.clear();
		pendingKeys.clear();
	}

	public void resetStats() {
		lostActions = 0;
		lastDelayMs = 0;
	}

	// ---------------------------------------------------------------- задержка

	public int effectiveDelayMs() {
		if (!config.enabled) {
			return 0;
		}
		boolean spiking = spikeTicks > 0;
		int base = spiking ? spikePingMs : config.pingMs;
		if (base <= 0) {
			return 0;
		}
		int jitter = base * config.jitterPercent / 100;
		int variation = jitter > 0 ? random.nextInt(jitter * 2 + 1) - jitter : 0;
		int ms = base + variation;
		if (spiking && ms < base) {
			ms = base;
		}
		return PingConfig.clamp(ms, 0, PingConfig.MAX_MS);
	}

	public int currentPingMs() {
		return spikeTicks > 0 ? spikePingMs : config.pingMs;
	}

	/** Задержка движения в тиках (0 — выключена). */
	public int movementDelayTicks() {
		if (!inWorld || !config.enabled || !config.movementLag) {
			return 0;
		}
		int ms = currentPingMs() * config.movementFactorPercent / 100;
		if (ms <= 0) {
			return 0;
		}
		return Math.min(1200, Math.max(1, (ms + TICK_MS - 1) / TICK_MS));
	}

	public boolean isSpiking() {
		return spikeTicks > 0;
	}

	public void setPing(int ms) {
		config.pingMs = PingConfig.clamp(ms, 0, PingConfig.MAX_MS);
		config.preset = "custom";
		lastDelayMs = 0;
	}

	public void testSpike(int ms, int seconds) {
		spikePingMs = PingConfig.clamp(ms, 100, PingConfig.MAX_MS);
		spikeTicks = PingConfig.clamp(seconds, 1, 10) * 20;
	}

	private void updateSpike() {
		if (spikeTicks > 0) {
			spikeTicks--;
			if (spikeTicks == 0) {
				nextSpikeInTicks = nextSpikeIntervalTicks();
			}
			return;
		}
		if (!config.spikeEnabled) {
			return;
		}
		if (nextSpikeInTicks > 0) {
			nextSpikeInTicks--;
			return;
		}
		spikePingMs = config.spikePingMs;
		spikeTicks = config.spikeLengthSec * 20;
	}

	private int nextSpikeIntervalTicks() {
		int base = config.spikeIntervalSec * 20;
		return Math.max(40, base + random.nextInt(41) - 20);
	}

	// ---------------------------------------------------------------- мышь

	/** true — кадр с накопленным движением мыши нужно «придержать». */
	public boolean holdMouse() {
		if (!inWorld || !config.enabled) {
			return false;
		}
		int ms = config.inputLagMs();
		if (ms < 100) {
			return false;
		}
		int lagTicks = Math.max(1, ms / TICK_MS);
		if (tick - lastMouseTick < lagTicks) {
			return true;
		}
		lastMouseTick = tick;
		return false;
	}

	// ---------------------------------------------------------------- отдача позиции

	private void updateTrail(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		Vec3 pos = mc.player.position();
		trail.add(new Snapshot(pos.x, pos.y, pos.z));
		if (trail.size() > MAX_TRAIL) {
			trail.remove(0);
		}
	}

	private void updateRollback(Minecraft mc) {
		if (nextRollbackInTicks > 0) {
			nextRollbackInTicks--;
			return;
		}
		nextRollbackInTicks = 160 + random.nextInt(340);
		if (config.rubberBandPercent <= 0 || mc.player == null || mc.level == null) {
			return;
		}
		if (mc.player.isDeadOrDying() || mc.player.isSpectator() || !mc.player.isAlive()) {
			return;
		}
		int lagTicks = Math.max(1, config.pingMs / TICK_MS);
		if (trail.size() <= lagTicks) {
			return;
		}
		Snapshot old = trail.get(trail.size() - 1 - lagTicks);
		Vec3 now = mc.player.position();
		if (now.distanceToSqr(old.x, old.y, old.z) < 1.0D) {
			return;
		}
		if (random.nextInt(100) >= config.rubberBandPercent) {
			return;
		}
		try {
			mc.player.setPos(old.x, old.y, old.z);
		} catch (Exception e) {
			LOGGER.warn("[PingCraft] Отдача позиции не удалась: {}", e.toString());
		}
	}

	// ---------------------------------------------------------------- события

	public void tick(Minecraft mc) {
		tick++;
		if (!config.enabled) {
			if (!queue.isEmpty() || !pendingKeys.isEmpty()) {
				clearQueue();
			}
			return;
		}
		updateSpike();
		drainQueue();
		updateTrail(mc);
		updateRollback(mc);
	}

	public void onWorldJoined() {
		inWorld = true;
		epoch++;
		clearQueue();
		trail.clear();
		MovementLag.reset();
		resetStats();
		spikeTicks = 0;
		nextSpikeInTicks = nextSpikeIntervalTicks();
		nextRollbackInTicks = 160 + random.nextInt(340);
		lastMouseTick = Long.MIN_VALUE / 2;
	}

	public void onWorldLeft() {
		inWorld = false;
		epoch++;
		clearQueue();
		trail.clear();
		MovementLag.reset();
		spikeTicks = 0;
	}

	public boolean inWorld() {
		return inWorld;
	}

	private static final class Snapshot {
		final double x;
		final double y;
		final double z;

		Snapshot(double x, double y, double z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}
}
