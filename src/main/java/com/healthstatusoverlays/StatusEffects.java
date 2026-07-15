package com.healthstatusoverlays;

final class StatusEffects
{
	static final StatusEffects NONE = new StatusEffects(0, 0, 0, 0, 0, 0, 0, 0, 0);

	private final double disease;
	private final double poison;
	private final double venom;
	private final double lowPrayer;
	private final double lowHealth;
	private final double freeze;
	private final double damage;
	private final double poisonTick;
	private final double venomTick;

	StatusEffects(
		double disease,
		double poison,
		double venom,
		double lowPrayer,
		double lowHealth,
		double freeze)
	{
		this(disease, poison, venom, lowPrayer, lowHealth, freeze, 0, 0, 0);
	}

	StatusEffects(
		double disease,
		double poison,
		double venom,
		double lowPrayer,
		double lowHealth,
		double freeze,
		double damage,
		double poisonTick,
		double venomTick)
	{
		this.disease = clamp01(disease);
		this.poison = clamp01(poison);
		this.venom = clamp01(venom);
		this.lowPrayer = clamp01(lowPrayer);
		this.lowHealth = clamp01(lowHealth);
		this.freeze = clamp01(freeze);
		this.damage = clamp01(damage);
		this.poisonTick = clamp01(poisonTick);
		this.venomTick = clamp01(venomTick);
	}

	double get(StatusEffect effect)
	{
		switch (effect)
		{
			case DISEASE:
				return disease;
			case POISON:
				return poison;
			case VENOM:
				return venom;
			case LOW_PRAYER:
				return lowPrayer;
			case LOW_HEALTH:
				return lowHealth;
			case FREEZE:
				return freeze;
			case DAMAGE:
				return damage;
			case POISON_TICK:
				return poisonTick;
			case VENOM_TICK:
				return venomTick;
			default:
				return 0;
		}
	}

	boolean isEmpty()
	{
		return disease == 0
			&& poison == 0
			&& venom == 0
			&& lowPrayer == 0
			&& lowHealth == 0
			&& freeze == 0
			&& damage == 0
			&& poisonTick == 0
			&& venomTick == 0;
	}

	StatusEffects mergeMax(StatusEffects other)
	{
		if (other == null || other.isEmpty())
		{
			return this;
		}
		if (isEmpty())
		{
			return other;
		}

		return new StatusEffects(
			Math.max(disease, other.disease),
			Math.max(poison, other.poison),
			Math.max(venom, other.venom),
			Math.max(lowPrayer, other.lowPrayer),
			Math.max(lowHealth, other.lowHealth),
			Math.max(freeze, other.freeze),
			Math.max(damage, other.damage),
			Math.max(poisonTick, other.poisonTick),
			Math.max(venomTick, other.venomTick));
	}

	static StatusEffects preview(EffectPreview preview)
	{
		if (preview == null)
		{
			return NONE;
		}

		switch (preview)
		{
			case ALL:
				return new StatusEffects(1, 1, 1, 1, 1, 1);
			case DISEASE:
				return new StatusEffects(1, 0, 0, 0, 0, 0);
			case POISON:
				return new StatusEffects(0, 1, 0, 0, 0, 0);
			case VENOM:
				return new StatusEffects(0, 0, 1, 0, 0, 0);
			case LOW_PRAYER:
				return new StatusEffects(0, 0, 0, 1, 0, 0);
			case LOW_HEALTH:
				return new StatusEffects(0, 0, 0, 0, 1, 0);
			case FREEZE:
				return new StatusEffects(0, 0, 0, 0, 0, 1);
			case DAMAGE_FEEDBACK:
				return new StatusEffects(0, 0, 0, 0, 0, 0, 1, 0, 0);
			default:
				return NONE;
		}
	}

	private static double clamp01(double value)
	{
		return Math.max(0, Math.min(1, value));
	}
}
