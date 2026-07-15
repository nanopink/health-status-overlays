package com.healthstatusoverlays;

import net.runelite.api.gameval.SpotanimID;

/**
 * Tracks confirmed local-player immobilization without depending on Client or WorldPoint.
 */
public final class FreezeTracker
{
	public static final int ICE_FALLBACK_TICKS = 32;

	public enum FreezeType
	{
		BIND(8, false),
		SNARE(16, false),
		ENTANGLE(24, false),
		ICE_RUSH(8, true),
		ICE_BURST(16, true),
		ICE_BLITZ(24, true),
		ICE_BARRAGE(ICE_FALLBACK_TICKS, true);

		private final int durationTicks;
		private final boolean ice;

		FreezeType(int durationTicks, boolean ice)
		{
			this.durationTicks = durationTicks;
			this.ice = ice;
		}

		public int durationTicks()
		{
			return durationTicks;
		}

		public boolean isIce()
		{
			return ice;
		}
	}

	private FreezeType type;
	private int applicationTick;
	private int expiryTick;
	private int observedTick;
	private long positionKey;

	public void confirmIce(int tick, long positionKey)
	{
		apply(FreezeType.ICE_BARRAGE, tick, positionKey);
	}

	/**
	 * Observes a local-player impact graphic.
	 *
	 * @return true when the graphic started or refined tracked immobilization
	 */
	public boolean observeGraphic(int graphicId, int tick, long positionKey)
	{
		FreezeType observedType = typeForGraphic(graphicId);
		if (observedType == null)
		{
			return false;
		}

		if (!observedType.isIce())
		{
			apply(observedType, tick, positionKey);
			return true;
		}

		if (type == null
			|| !type.isIce()
			|| tick != applicationTick
			|| positionKey != this.positionKey)
		{
			return false;
		}

		apply(observedType, applicationTick, positionKey);
		return true;
	}

	public void advance(int tick, long positionKey)
	{
		advance(tick, positionKey, true, true);
	}

	public void advance(int tick, long positionKey, boolean alive, boolean loggedIn)
	{
		observedTick = tick;
		if (!alive || !loggedIn || type == null || tick < applicationTick || tick >= expiryTick)
		{
			reset();
			return;
		}

		if (tick == applicationTick)
		{
			this.positionKey = positionKey;
			return;
		}

		if (positionKey != this.positionKey)
		{
			reset();
		}
	}

	public void reset()
	{
		type = null;
		applicationTick = 0;
		expiryTick = 0;
		observedTick = 0;
		positionKey = 0L;
	}

	public boolean isActive()
	{
		return type != null;
	}

	public boolean isActive(int tick)
	{
		return type != null && tick >= applicationTick && tick < expiryTick;
	}

	public FreezeType type()
	{
		return type;
	}

	public int applicationTick()
	{
		return applicationTick;
	}

	public int expiryTick()
	{
		return expiryTick;
	}

	public long positionKey()
	{
		return positionKey;
	}

	public int durationTicks()
	{
		return type == null ? 0 : type.durationTicks();
	}

	public int remainingTicks()
	{
		return remainingTicks(observedTick);
	}

	public int remainingTicks(int tick)
	{
		return isActive(tick) ? expiryTick - tick : 0;
	}

	public double strength()
	{
		return strength(observedTick);
	}

	public double strength(int tick)
	{
		if (!isActive(tick))
		{
			return 0.0d;
		}

		return remainingTicks(tick) / (double) type.durationTicks();
	}

	private void apply(FreezeType type, int tick, long positionKey)
	{
		this.type = type;
		applicationTick = tick;
		expiryTick = tick + type.durationTicks();
		observedTick = tick;
		this.positionKey = positionKey;
	}

	private static FreezeType typeForGraphic(int graphicId)
	{
		switch (graphicId)
		{
			case SpotanimID.BIND_IMPACT:
				return FreezeType.BIND;
			case SpotanimID.SNARE_IMPACT:
				return FreezeType.SNARE;
			case SpotanimID.ENTANGLE_IMPACT:
				return FreezeType.ENTANGLE;
			case SpotanimID.ICE_RUSH_IMPACT:
				return FreezeType.ICE_RUSH;
			case SpotanimID.ICE_BLITZ_IMPACT:
				return FreezeType.ICE_BURST;
			case SpotanimID.ICE_BURST_IMPACT:
				return FreezeType.ICE_BLITZ;
			case SpotanimID.ICE_BARRAGE_IMPACT:
				return FreezeType.ICE_BARRAGE;
			default:
				return null;
		}
	}
}
