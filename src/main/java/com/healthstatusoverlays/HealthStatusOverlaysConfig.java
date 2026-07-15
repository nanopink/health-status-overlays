package com.healthstatusoverlays;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(HealthStatusOverlaysConfig.GROUP)
public interface HealthStatusOverlaysConfig extends Config
{
	String GROUP = "healthstatusoverlays";

	@ConfigSection(
		name = "Appearance",
		description = "Controls the shared contour, status escalation, tint, and ambient material motion. Freeze details remain fixed in place.",
		position = 0
	)
	String appearanceSection = "appearance";

	@ConfigSection(
		name = "Health",
		description = "Controls the persistent pressure, heartbeat, and blood shown while hitpoints are low.",
		position = 1
	)
	String healthSection = "health";

	@ConfigSection(
		name = "Health Damage",
		description = "Controls the brief visual response when the local player loses hitpoints.",
		position = 2
	)
	String healthDamageSection = "healthDamage";

	@ConfigSection(
		name = "Poison",
		description = "Controls the contaminated edge shown while poisoned.",
		position = 3
	)
	String poisonSection = "poison";

	@ConfigSection(
		name = "Venom",
		description = "Controls the dangerous toxin effect shown while envenomed.",
		position = 4
	)
	String venomSection = "venom";

	@ConfigSection(
		name = "Disease",
		description = "Controls the staining and mottling shown while diseased.",
		position = 5
	)
	String diseaseSection = "disease";

	@ConfigSection(
		name = "Prayer",
		description = "Controls the warning shown when prayer points are low.",
		position = 6
	)
	String prayerSection = "prayer";

	@ConfigSection(
		name = "Freeze",
		description = "Controls frost shown for confirmed local-player binds and freezes.",
		position = 7
	)
	String freezeSection = "freeze";

	@ConfigSection(
		name = "Debug preview",
		description = "Previews effect severity and damage feedback without changing game state.",
		position = 8,
		closedByDefault = true
	)
	String debugPreviewSection = "debugPreview";

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "effectIntensity",
		name = "Intensity",
		description = "Overall opacity of every effect. Zero hides the overlay.",
		position = 0,
		section = appearanceSection
	)
	default int effectIntensity()
	{
		return 65;
	}

	@Range(min = 4, max = 50)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "edgeDepth",
		name = "Edge depth",
		description = "Maximum percentage of the shorter canvas edge reached by the contour.",
		position = 1,
		section = appearanceSection
	)
	default int edgeDepth()
	{
		return 18;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "dangerEscalation",
		name = "Status escalation",
		description = "How sharply persistent effects separate mild warnings from critical states. Zero is linear; 100 keeps mild states calmer and makes severe states rise faster. It does not change damage-hit feedback or maximum opacity.",
		position = 2,
		section = appearanceSection
	)
	default int dangerEscalation()
	{
		return 65;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "screenTint",
		name = "Screen tint",
		description = "Full-screen tint at the worst severity. Low health uses a dedicated threshold-to-brink curve. Zero keeps the center clear and 100 permits full opacity.",
		position = 3,
		section = appearanceSection
	)
	default int screenTint()
	{
		return 50;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "motionStrength",
		name = "Ambient motion",
		description = "Continuous texture drift for non-freeze effects. Prayer marks retain a minimum game-tick fall speed, Freeze remains fixed, and transient feedback can still fade.",
		position = 4,
		section = appearanceSection
	)
	default int motionStrength()
	{
		return 25;
	}

	@ConfigItem(
		keyName = "lowHealthEnabled",
		name = "Low health",
		description = "Show an oxblood pressure contour when hitpoints reach the threshold.",
		position = 0,
		section = healthSection
	)
	default boolean lowHealthEnabled()
	{
		return true;
	}

	@Range(min = 1, max = 99)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "lowHealthThreshold",
		name = "Threshold",
		description = "Hitpoint percentage at which the effect begins.",
		position = 1,
		section = healthSection
	)
	default int lowHealthThreshold()
	{
		return 75;
	}

	@Alpha
	@ConfigItem(
		keyName = "lowHealthColor",
		name = "Color",
		description = "Pressure contour color and maximum alpha.",
		position = 2,
		section = healthSection
	)
	default Color lowHealthColor()
	{
		return new Color(154, 28, 34, 245);
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "healthPulseStrength",
		name = "Heartbeat strength",
		description = "Strength of the low-health heartbeat. It modulates only the textured pressure layer; the base warning, tint, and blood remain steady.",
		position = 3,
		section = healthSection
	)
	default int healthPulseStrength()
	{
		return 12;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "healthPulseEscalation",
		name = "Heartbeat urgency",
		description = "How quickly heartbeat timing increases as health falls. Zero keeps wider game-tick spacing longer; 100 shortens it sooner. At the brink it pulses once per game tick. This changes timing, not strength.",
		position = 4,
		section = healthSection
	)
	default int healthPulseEscalation()
	{
		return 50;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "healthSplatter",
		name = "Blood coverage",
		description = "Maximum number and opacity of fixed, persistent blood splatters. Increasing coverage adds decals without moving or resizing existing ones.",
		position = 5,
		section = healthSection
	)
	default int healthSplatter()
	{
		return 50;
	}

	@ConfigItem(
		keyName = "poisonEnabled",
		name = "Poison",
		description = "Show organic pitting and a contaminated edge while poisoned.",
		position = 0,
		section = poisonSection
	)
	default boolean poisonEnabled()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "poisonColor",
		name = "Color",
		description = "Poison texture color and maximum alpha.",
		position = 1,
		section = poisonSection
	)
	default Color poisonColor()
	{
		return new Color(99, 146, 47, 200);
	}

	@ConfigItem(
		keyName = "venomEnabled",
		name = "Venom",
		description = "Show thorn-like branching veins while envenomed.",
		position = 0,
		section = venomSection
	)
	default boolean venomEnabled()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "venomColor",
		name = "Color",
		description = "Venom texture color and maximum alpha.",
		position = 1,
		section = venomSection
	)
	default Color venomColor()
	{
		return new Color(35, 92, 61, 205);
	}

	@ConfigItem(
		keyName = "diseaseEnabled",
		name = "Disease",
		description = "Show slow ochre stains and mottling while diseased.",
		position = 0,
		section = diseaseSection
	)
	default boolean diseaseEnabled()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "diseaseColor",
		name = "Color",
		description = "Disease texture color and maximum alpha.",
		position = 1,
		section = diseaseSection
	)
	default Color diseaseColor()
	{
		return new Color(164, 126, 52, 190);
	}

	@ConfigItem(
		keyName = "lowPrayerEnabled",
		name = "Low prayer",
		description = "Show a purple vignette with pale four-point Prayer marks when prayer points are low.",
		position = 0,
		section = prayerSection
	)
	default boolean lowPrayerEnabled()
	{
		return true;
	}

	@ConfigItem(
		keyName = "prayerActiveOnly",
		name = "Warn only with active prayer",
		description = "Only warn about low prayer while at least one prayer is active.",
		position = 1,
		section = prayerSection
	)
	default boolean prayerActiveOnly()
	{
		return true;
	}

	@Range(min = 1, max = 99)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "lowPrayerThreshold",
		name = "Threshold",
		description = "Prayer percentage at which the effect begins.",
		position = 2,
		section = prayerSection
	)
	default int lowPrayerThreshold()
	{
		return 50;
	}

	@Alpha
	@ConfigItem(
		keyName = "lowPrayerColor",
		name = "Vignette color",
		description = "Low-prayer vignette color and maximum alpha.",
		position = 3,
		section = prayerSection
	)
	default Color lowPrayerColor()
	{
		return new Color(0x15, 0x06, 0x31, 0x7f);
	}

	@Alpha
	@ConfigItem(
		keyName = "prayerSymbolColor",
		name = "Prayer mark color",
		description = "Falling four-point Prayer mark color and maximum alpha.",
		position = 4,
		section = prayerSection
	)
	default Color prayerSymbolColor()
	{
		return new Color(0xf4, 0xfe, 0xf9, 210);
	}

	@ConfigItem(
		keyName = "freezeEnabled",
		name = "Freeze",
		description = "Show a stable frost haze and faceted ice crystals after a confirmed local-player bind or freeze.",
		position = 0,
		section = freezeSection
	)
	default boolean freezeEnabled()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "freezeColor",
		name = "Color",
		description = "Frost color and maximum alpha.",
		position = 1,
		section = freezeSection
	)
	default Color freezeColor()
	{
		return new Color(96, 166, 216, 165);
	}

	@ConfigItem(
		keyName = "damageFeedbackEnabled",
		name = "Damage feedback",
		description = "Show a brief visual response when the local player receives damage.",
		position = 0,
		section = healthDamageSection
	)
	default boolean damageFeedbackEnabled()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "damageFeedbackStrength",
		name = "Damage strength",
		description = "Maximum transient response for a lethal hit. Lower values scale every hit response down.",
		position = 1,
		section = healthDamageSection
	)
	default int damageFeedbackStrength()
	{
		return 85;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "damageMinimumResponse",
		name = "Small-hit response",
		description = "Minimum response reserved for very small normal hits. Zero follows hit size alone; 100 makes every hit react like a lethal hit.",
		position = 2,
		section = healthDamageSection
	)
	default int damageMinimumResponse()
	{
		return 5;
	}

	@Range(min = 200, max = 1500)
	@Units(Units.MILLISECONDS)
	@ConfigItem(
		keyName = "damageFeedbackDuration",
		name = "Damage duration",
		description = "How long transient damage feedback remains visible.",
		position = 3,
		section = healthDamageSection
	)
	default int damageFeedbackDuration()
	{
		return 600;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "damageFlash",
		name = "Damage screen flash",
		description = "Full-screen flash opacity for a lethal hit. Zero disables it and 100 permits full opacity.",
		position = 4,
		section = healthDamageSection
	)
	default int damageFlash()
	{
		return 50;
	}

	@ConfigItem(
		keyName = "preview",
		name = "Preview effect",
		description = "Preview one effect or every effect while its appearance is tuned.",
		position = 0,
		section = debugPreviewSection
	)
	default EffectPreview preview()
	{
		return EffectPreview.OFF;
	}

	@Range(min = 1, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "previewHealthPercent",
		name = "Health",
		description = "Health percentage used by the low-health preview.",
		position = 1,
		section = debugPreviewSection
	)
	default int previewHealthPercent()
	{
		return 10;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "previewPrayerPercent",
		name = "Prayer",
		description = "Prayer percentage used by the low-prayer preview.",
		position = 2,
		section = debugPreviewSection
	)
	default int previewPrayerPercent()
	{
		return 5;
	}

	@Range(min = 1, max = 20)
	@ConfigItem(
		keyName = "previewPoisonDamage",
		name = "Poison damage",
		description = "Next poison damage value used by the poison preview.",
		position = 3,
		section = debugPreviewSection
	)
	default int previewPoisonDamage()
	{
		return 6;
	}

	@Range(min = 6, max = 20)
	@ConfigItem(
		keyName = "previewVenomDamage",
		name = "Venom damage",
		description = "Next venom damage value used by the venom preview.",
		position = 4,
		section = debugPreviewSection
	)
	default int previewVenomDamage()
	{
		return 10;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "previewFreezeRemaining",
		name = "Freeze remaining",
		description = "Remaining freeze duration used by the freeze preview.",
		position = 5,
		section = debugPreviewSection
	)
	default int previewFreezeRemaining()
	{
		return 100;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "previewDiseaseSeverity",
		name = "Disease severity",
		description = "Severity used by the disease preview.",
		position = 6,
		section = debugPreviewSection
	)
	default int previewDiseaseSeverity()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "replayPreviewFeedback",
		name = "Replay status hits",
		description = "Repeat matching hit or toxin-tick feedback for persistent previews. Damage feedback preview always replays.",
		position = 7,
		section = debugPreviewSection
	)
	default boolean replayPreviewFeedback()
	{
		return false;
	}

	@Range(min = 1, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "previewDamageSize",
		name = "Preview damage size",
		description = "Generic hit size as a percentage of maximum health for low-health and damage-feedback previews.",
		position = 8,
		section = debugPreviewSection
	)
	default int previewDamageSize()
	{
		return 15;
	}

	@Range(min = 1, max = 10)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "previewFeedbackInterval",
		name = "Replay interval",
		description = "Requested time between previews. A longer feedback duration is allowed to finish before replaying.",
		position = 9,
		section = debugPreviewSection
	)
	default int previewFeedbackInterval()
	{
		return 2;
	}
}
