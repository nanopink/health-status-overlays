package com.healthstatusoverlays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PreviewMappingTest
{
	private static final double DELTA = 0.000_001d;
	private static final long MILLIS = 1_000_000L;

	@Test
	public void healthPreviewAppearsWhenTheInputCrossesItsThreshold()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.LOW_HEALTH;
		config.lowHealthThreshold = 30;
		config.previewHealthPercent = 31;

		assertEquals(0.0d, effect(config, StatusEffect.LOW_HEALTH), DELTA);

		config.previewHealthPercent = 30;
		assertEquals(
			PlayerStatus.VISIBLE_DANGER_FLOOR,
			effect(config, StatusEffect.LOW_HEALTH),
			DELTA);

		config.previewHealthPercent = 0;
		assertEquals(1.0d, effect(config, StatusEffect.LOW_HEALTH), DELTA);
	}

	@Test
	public void prayerPreviewAppearsWhenTheInputCrossesItsThreshold()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.LOW_PRAYER;
		config.lowPrayerThreshold = 15;
		config.previewPrayerPercent = 16;

		assertEquals(0.0d, effect(config, StatusEffect.LOW_PRAYER), DELTA);

		config.previewPrayerPercent = 15;
		assertEquals(
			PlayerStatus.VISIBLE_DANGER_FLOOR,
			effect(config, StatusEffect.LOW_PRAYER),
			DELTA);

		config.previewPrayerPercent = 0;
		assertEquals(1.0d, effect(config, StatusEffect.LOW_PRAYER), DELTA);
	}

	@Test
	public void poisonAndVenomPreviewDamageScaleTheirPersistentEffects()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.POISON;
		config.previewPoisonDamage = 1;
		double mildPoison = effect(config, StatusEffect.POISON);
		assertEquals(poisonSeverity(1), mildPoison, DELTA);
		assertTrue(mildPoison > 0.42d);
		assertTrue(mildPoison < 1.0d);

		config.previewPoisonDamage = 20;
		assertEquals(1.0d, effect(config, StatusEffect.POISON), DELTA);
		assertTrue(effect(config, StatusEffect.POISON) > mildPoison);

		config.preview = EffectPreview.VENOM;
		config.previewVenomDamage = 6;
		double mildVenom = effect(config, StatusEffect.VENOM);
		assertEquals(venomSeverity(6), mildVenom, DELTA);
		assertTrue(mildVenom > 0.55d);
		assertTrue(mildVenom < 1.0d);

		config.previewVenomDamage = 20;
		assertEquals(1.0d, effect(config, StatusEffect.VENOM), DELTA);
		assertTrue(effect(config, StatusEffect.VENOM) > mildVenom);
	}

	@Test
	public void freezePreviewUsesTheConfiguredRemainingDuration()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.FREEZE;
		config.previewFreezeRemaining = 0;

		assertEquals(0.0d, effect(config, StatusEffect.FREEZE), DELTA);

		config.previewFreezeRemaining = 100;
		assertEquals(1.0d, effect(config, StatusEffect.FREEZE), DELTA);
	}

	@Test
	public void diseasePreviewUsesTheConfiguredSeverity()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.DISEASE;
		config.previewDiseaseSeverity = 37;

		assertEquals(0.37d, effect(config, StatusEffect.DISEASE), DELTA);
		assertFalse(HealthStatusOverlaysPlugin.previewEffects(config, 0).isEmpty());
	}

	@Test
	public void allPreviewCombinesEveryPersistentChannel()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.ALL;
		config.previewDiseaseSeverity = 37;
		config.previewPoisonDamage = 4;
		config.previewVenomDamage = 12;
		config.lowPrayerThreshold = 20;
		config.previewPrayerPercent = 10;
		config.lowHealthThreshold = 50;
		config.previewHealthPercent = 25;
		config.previewFreezeRemaining = 50;

		StatusEffects effects = HealthStatusOverlaysPlugin.previewEffects(config, 0);
		assertEquals(0.37d, effects.get(StatusEffect.DISEASE), DELTA);
		assertEquals(poisonSeverity(4), effects.get(StatusEffect.POISON), DELTA);
		assertEquals(venomSeverity(12), effects.get(StatusEffect.VENOM), DELTA);
		assertEquals(
			PlayerStatus.thresholdDangerStrength(10, 100, 20),
			effects.get(StatusEffect.LOW_PRAYER),
			DELTA);
		assertEquals(
			PlayerStatus.thresholdDangerStrength(25, 100, 50),
			effects.get(StatusEffect.LOW_HEALTH),
			DELTA);
		assertEquals(0.70d, effects.get(StatusEffect.FREEZE), DELTA);
		assertEquals(0.0d, effects.get(StatusEffect.DAMAGE), DELTA);
		assertEquals(0.0d, effects.get(StatusEffect.POISON_TICK), DELTA);
		assertEquals(0.0d, effects.get(StatusEffect.VENOM_TICK), DELTA);
	}

	@Test
	public void replayPulsesUseDamageAndBothToxinTickChannels()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.ALL;
		config.replayPreviewFeedback = true;
		config.previewDamageSize = 15;
		config.previewPoisonDamage = 6;
		config.previewVenomDamage = 10;

		StatusEffects effects = HealthStatusOverlaysPlugin.previewEffects(config, 0);
		assertEquals(previewPeak(config, 15), effects.get(StatusEffect.DAMAGE), DELTA);
		assertEquals(previewToxinPeak(config, 6, false), effects.get(StatusEffect.POISON_TICK), DELTA);
		assertEquals(previewToxinPeak(config, 10, true), effects.get(StatusEffect.VENOM_TICK), DELTA);

		config.preview = EffectPreview.POISON;
		effects = HealthStatusOverlaysPlugin.previewEffects(config, 0);
		assertEquals(previewToxinPeak(config, 6, false), effects.get(StatusEffect.POISON_TICK), DELTA);
		assertEquals(0.0d, effects.get(StatusEffect.VENOM_TICK), DELTA);

		config.preview = EffectPreview.VENOM;
		effects = HealthStatusOverlaysPlugin.previewEffects(config, 0);
		assertEquals(0.0d, effects.get(StatusEffect.POISON_TICK), DELTA);
		assertEquals(previewToxinPeak(config, 10, true), effects.get(StatusEffect.VENOM_TICK), DELTA);
	}

	@Test
	public void damageFeedbackPreviewReplaysEvenWhenReplayToggleIsOff()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.DAMAGE_FEEDBACK;
		config.replayPreviewFeedback = false;
		config.previewDamageSize = 25;

		StatusEffects effects = HealthStatusOverlaysPlugin.previewEffects(config, 0);
		assertEquals(previewPeak(config, 25), effects.get(StatusEffect.DAMAGE), DELTA);
		assertEquals(0.0d, effects.get(StatusEffect.POISON_TICK), DELTA);
		assertEquals(0.0d, effects.get(StatusEffect.VENOM_TICK), DELTA);
	}

	@Test
	public void damageFeedbackPreviewUsesConfiguredSmallHitResponse()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.DAMAGE_FEEDBACK;
		config.previewDamageSize = 1;
		config.damageFeedbackStrength = 100;
		config.damageMinimumResponse = 0;

		double proportional = effect(config, 0, StatusEffect.DAMAGE);
		assertEquals(
			ImpactTracker.impactSeverity(1, 100, 0),
			proportional,
			DELTA);

		config.damageMinimumResponse = 100;
		assertEquals(1.0d, effect(config, 0, StatusEffect.DAMAGE), DELTA);
		assertTrue(proportional < 1.0d);
	}

	@Test
	public void replayHasAQuietIntervalAndRestartsAtTheConfiguredInterval()
	{
		TestConfig config = new TestConfig();
		config.preview = EffectPreview.DAMAGE_FEEDBACK;
		config.replayPreviewFeedback = false;
		config.damageFeedbackDuration = 650;
		config.previewFeedbackInterval = 2;

		assertTrue(effect(config, 0, StatusEffect.DAMAGE) > 0);
		assertEquals(0.0d, effect(config, 650L * MILLIS, StatusEffect.DAMAGE), DELTA);
		assertEquals(0.0d, effect(config, 1_999L * MILLIS, StatusEffect.DAMAGE), DELTA);
		assertTrue(effect(config, 2_000L * MILLIS, StatusEffect.DAMAGE) > 0);
	}

	@Test
	public void requestedDefaultsUseTheTunedWarningAndMaterialValues()
	{
		HealthStatusOverlaysConfig defaults = new HealthStatusOverlaysConfig() { };
		assertEquals(75, defaults.lowHealthThreshold());
		assertEquals(50, defaults.lowPrayerThreshold());
		assertEquals(50, defaults.screenTint());
		assertEquals(25, defaults.motionStrength());
		assertEquals(85, defaults.damageFeedbackStrength());
		assertEquals(5, defaults.damageMinimumResponse());
		assertEquals(0x7f150631, defaults.lowPrayerColor().getRGB());
		assertEquals(245, defaults.lowHealthColor().getAlpha());
		assertEquals(200, defaults.poisonColor().getAlpha());
		assertEquals(205, defaults.venomColor().getAlpha());
		assertEquals(190, defaults.diseaseColor().getAlpha());
		assertEquals(210, defaults.prayerSymbolColor().getAlpha());
		assertEquals(165, defaults.freezeColor().getAlpha());
	}

	@Test
	public void debugPreviewMergesWithoutSuppressingLiveHealth()
	{
		StatusEffects live = new StatusEffects(0, 0, 0, 0, 0.44d, 0);
		StatusEffects preview = new StatusEffects(0, 0.70d, 0, 0, 0, 0.90d);
		StatusEffects merged = live.mergeMax(preview);

		assertEquals(0.44d, merged.get(StatusEffect.LOW_HEALTH), DELTA);
		assertEquals(0.70d, merged.get(StatusEffect.POISON), DELTA);
		assertEquals(0.90d, merged.get(StatusEffect.FREEZE), DELTA);
	}

	private static double effect(TestConfig config, StatusEffect effect)
	{
		return effect(config, 0, effect);
	}

	private static double effect(TestConfig config, long elapsedNanos, StatusEffect effect)
	{
		return HealthStatusOverlaysPlugin.previewEffects(config, elapsedNanos).get(effect);
	}

	private static double previewPeak(TestConfig config, int hitPercent)
	{
		return ImpactTracker.previewStrength(
			0,
			config.damageFeedbackDuration,
			config.previewFeedbackInterval,
			hitPercent,
			config.damageFeedbackStrength,
			config.damageMinimumResponse);
	}

	private static double previewToxinPeak(TestConfig config, int damage, boolean venom)
	{
		double persistent = venom ? venomSeverity(damage) : poisonSeverity(damage);
		double tickSeverity = 0.35d + 0.65d * persistent;
		return tickSeverity * config.damageFeedbackStrength / 100.0d;
	}

	private static double poisonSeverity(int damage)
	{
		return 0.60d + 0.40d * Math.max(0, Math.min(1, (damage - 1) / 19.0d));
	}

	private static double venomSeverity(int damage)
	{
		return 0.55d + 0.45d * Math.sqrt(Math.min(1, damage / 20.0d));
	}

	private static final class TestConfig implements HealthStatusOverlaysConfig
	{
		private EffectPreview preview = EffectPreview.OFF;
		private int lowHealthThreshold = 30;
		private int previewHealthPercent = 10;
		private int lowPrayerThreshold = 15;
		private int previewPrayerPercent = 5;
		private int previewPoisonDamage = 6;
		private int previewVenomDamage = 10;
		private int previewFreezeRemaining = 100;
		private int previewDiseaseSeverity = 48;
		private boolean replayPreviewFeedback;
		private int previewDamageSize = 15;
		private int previewFeedbackInterval = 2;
		private int damageFeedbackDuration = 650;
		private int damageFeedbackStrength = 75;
		private int damageMinimumResponse = 5;

		@Override
		public EffectPreview preview()
		{
			return preview;
		}

		@Override
		public int lowHealthThreshold()
		{
			return lowHealthThreshold;
		}

		@Override
		public int previewHealthPercent()
		{
			return previewHealthPercent;
		}

		@Override
		public int lowPrayerThreshold()
		{
			return lowPrayerThreshold;
		}

		@Override
		public int previewPrayerPercent()
		{
			return previewPrayerPercent;
		}

		@Override
		public int previewPoisonDamage()
		{
			return previewPoisonDamage;
		}

		@Override
		public int previewVenomDamage()
		{
			return previewVenomDamage;
		}

		@Override
		public int previewFreezeRemaining()
		{
			return previewFreezeRemaining;
		}

		@Override
		public int previewDiseaseSeverity()
		{
			return previewDiseaseSeverity;
		}

		@Override
		public boolean replayPreviewFeedback()
		{
			return replayPreviewFeedback;
		}

		@Override
		public int previewDamageSize()
		{
			return previewDamageSize;
		}

		@Override
		public int previewFeedbackInterval()
		{
			return previewFeedbackInterval;
		}

		@Override
		public int damageFeedbackDuration()
		{
			return damageFeedbackDuration;
		}

		@Override
		public int damageFeedbackStrength()
		{
			return damageFeedbackStrength;
		}

		@Override
		public int damageMinimumResponse()
		{
			return damageMinimumResponse;
		}
	}
}
