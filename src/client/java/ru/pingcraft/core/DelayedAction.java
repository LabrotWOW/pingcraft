package ru.pingcraft.core;

/** Действие, отложенное на несколько тиков — «пакет в пути». */
public final class DelayedAction {
	public static final int BREAK_START = 1;
	public static final int BREAK_CONTINUE = 2;
	public static final int BREAK_STOP = 3;
	public static final int BREAK_INSTANT = 4;
	public static final int USE_ON_BLOCK = 5;
	public static final int USE_ITEM = 6;
	public static final int INTERACT_ENTITY = 7;
	public static final int ATTACK = 8;
	public static final int CONTAINER_INPUT = 9;
	public static final int INVENTORY_BUTTON = 10;
	public static final int DROP_ITEM = 11;

	public final long dueTick;
	public final long sequence;
	public final String key;
	public final int op;
	public final Object[] args;
	public final long epoch;

	public DelayedAction(long dueTick, long sequence, String key, int op, Object[] args, long epoch) {
		this.dueTick = dueTick;
		this.sequence = sequence;
		this.key = key;
		this.op = op;
		this.args = args;
		this.epoch = epoch;
	}
}
