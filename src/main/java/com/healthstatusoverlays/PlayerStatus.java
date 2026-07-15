package com.healthstatusoverlays;

/**
 * Immutable snapshot of the raw values used by the status overlay.
 */
public final class PlayerStatus
{
	public static final int VENOM_THRESHOLD = 1_000_000;
	public static final double VISIBLE_DANGER_FLOOR = 0.35d;

	private static final int MAXIMUM_STANDARD_STATUS_DAMAGE = 20;
	private static final int POISON_IMMUNITY_OFFSET = 38;
	private static final int IMMUNITY_TICK_MULTIPLIER = 30;

	private final int poisonValue;
	private final int health;
	private final int maximumHealth;
	private final int prayer;
	private final int maximumPrayer;
	private final int diseaseValue;
	private final double freezeStrength;

	public PlayerStatus(
		int poisonValue,
		int health,
		int maximumHealth,
		int prayer,
		int maximumPrayer,
		int diseaseValue,
		double freezeStrength)
	{
		this.poisonValue = poisonValue;
		this.health = health;
		this.maximumHealth = maximumHealth;
		this.prayer = prayer;
		this.maximumPrayer = maximumPrayer;
		this.diseaseValue = diseaseValue;
		this.freezeStrength = clampStrength(freezeStrength);
	}

	public int poisonValue()
	{
		return poisonValue;
	}

	public int health()
	{
		return health;
	}

	public int maximumHealth()
	{
		return maximumHealth;
	}

	public int prayer()
	{
		return prayer;
	}

	public int maximumPrayer()
	{
		return maximumPrayer;
	}

	public int diseaseValue()
	{
		return diseaseValue;
	}

	public boolean hasPoisonImmunity()
	{
		return poisonValue < 0;
	}

	public boolean hasVenomImmunity()
	{
		return poisonValue < -POISON_IMMUNITY_OFFSET;
	}

	public int immunityTicks()
	{
		if (!hasPoisonImmunity())
		{
			return 0;
		}

		long magnitude = -(long) poisonValue;
		if (hasVenomImmunity())
		{
			magnitude -= POISON_IMMUNITY_OFFSET;
		}

		return saturatingInt(magnitude * IMMUNITY_TICK_MULTIPLIER);
	}

	public boolean isPoisoned()
	{
		return poisonValue > 0 && poisonValue < VENOM_THRESHOLD;
	}

	public boolean isVenomed()
	{
		return poisonValue >= VENOM_THRESHOLD;
	}

	public int poisonDamage()
	{
		if (!isPoisoned())
		{
			return 0;
		}

		return (poisonValue + 4) / 5;
	}

	public int venomDamage()
	{
		if (!isVenomed())
		{
			return 0;
		}

		long damage = ((long) poisonValue - 999_997L) * 2L;
		return (int) Math.min(MAXIMUM_STANDARD_STATUS_DAMAGE, damage);
	}

	public boolean isDiseased()
	{
		return diseaseValue > 0;
	}

	public double poisonStrength()
	{
		return damageStrength(poisonDamage());
	}

	public double venomStrength()
	{
		return damageStrength(venomDamage());
	}

	public double lowHealthStrength(int thresholdPercent)
	{
		return thresholdDangerStrength(health, maximumHealth, thresholdPercent);
	}

	public double lowPrayerStrength(int thresholdPercent)
	{
		return thresholdDangerStrength(prayer, maximumPrayer, thresholdPercent);
	}

	public double diseaseStrength()
	{
		return binaryStrength(isDiseased());
	}

	public double freezeStrength()
	{
		return freezeStrength;
	}

	public static double thresholdDangerStrength(int current, int maximum, int thresholdPercent)
	{
		if (maximum <= 0 || thresholdPercent <= 0)
		{
			return 0.0d;
		}

		int boundedThreshold = Math.min(100, thresholdPercent);
		double threshold = maximum * boundedThreshold / 100.0d;
		if (current > threshold)
		{
			return 0.0d;
		}

		double boundedCurrent = Math.max(0.0d, current);
		double progress = 1.0d - boundedCurrent / threshold;
		double strength = VISIBLE_DANGER_FLOOR
			+ progress * (1.0d - VISIBLE_DANGER_FLOOR);
		return clampStrength(strength);
	}

	public static double binaryStrength(boolean active)
	{
		return active ? 1.0d : 0.0d;
	}

	public static double clampStrength(double strength)
	{
		if (!Double.isFinite(strength) || strength <= 0.0d)
		{
			return 0.0d;
		}

		return Math.min(1.0d, strength);
	}

	private static double damageStrength(int damage)
	{
		return clampStrength(damage / (double) MAXIMUM_STANDARD_STATUS_DAMAGE);
	}

	private static int saturatingInt(long value)
	{
		return value >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
	}
}
