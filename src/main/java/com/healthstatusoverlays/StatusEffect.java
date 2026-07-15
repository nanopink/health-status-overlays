package com.healthstatusoverlays;

enum StatusEffect
{
	DISEASE(13),
	POISON(29),
	VENOM(47),
	LOW_PRAYER(71),
	LOW_HEALTH(89),
	FREEZE(113),
	DAMAGE(127),
	POISON_TICK(139),
	VENOM_TICK(151);

	private final int seed;

	StatusEffect(int seed)
	{
		this.seed = seed;
	}

	int getSeed()
	{
		return seed;
	}
}
