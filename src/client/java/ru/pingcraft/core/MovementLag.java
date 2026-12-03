package ru.pingcraft.core;

import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

import java.util.ArrayDeque;

/**
 * Задержка движения: храним состояние клавиш (W/A/S/D, прыжок, приседание, спринт) за последние
 * тики и отдаём игре то, что игрок нажимал {@code delayTicks} тиков назад. Позиция при этом
 * не переписывается, поэтому сервер и клиент не расходятся — ощущается как настоящий лаг.
 */
public final class MovementLag {
	/** Состояние ввода в одном тике. */
	public record State(Input keys, Vec2 move) {
	}

	private static final ArrayDeque<State> BUFFER = new ArrayDeque<>();
	private static final int MAX_TICKS = 1200;

	/** Добавляет текущее состояние и возвращает состояние из прошлого (или null, если задержки нет). */
	public static State pushAndPoll(Input keys, Vec2 move, int delayTicks) {
		if (delayTicks <= 0) {
			BUFFER.clear();
			return null;
		}
		int limit = Math.min(delayTicks, MAX_TICKS) + 1;
		BUFFER.addLast(new State(keys, move));
		while (BUFFER.size() > limit) {
			BUFFER.removeFirst();
		}
		if (BUFFER.size() < limit) {
			return null;
		}
		return BUFFER.peekFirst();
	}

	public static void reset() {
		BUFFER.clear();
	}
}
