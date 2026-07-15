package com.healthstatusoverlays;

public enum EffectPreview
{
	OFF("Off"),
	ALL("All effects"),
	LOW_HEALTH("Low health"),
	POISON("Poison"),
	VENOM("Venom"),
	LOW_PRAYER("Low prayer"),
	DISEASE("Disease"),
	FREEZE("Freeze"),
	DAMAGE_FEEDBACK("Damage feedback");

	private final String name;

	EffectPreview(String name)
	{
		this.name = name;
	}

	@Override
	public String toString()
	{
		return name;
	}
}
