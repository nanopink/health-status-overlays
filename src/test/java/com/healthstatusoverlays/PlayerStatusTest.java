package com.healthstatusoverlays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PlayerStatusTest
{
	private static final double DELTA = 0.000_001d;

	@Test
	public void negativePoisonValuesRepresentImmunity()
	{
		PlayerStatus poisonImmunity = status(-38);
		assertTrue(poisonImmunity.hasPoisonImmunity());
		assertFalse(poisonImmunity.hasVenomImmunity());
		assertEquals(1_140, poisonImmunity.immunityTicks());
		assertFalse(poisonImmunity.isPoisoned());
		assertFalse(poisonImmunity.isVenomed());
		assertEquals(0, poisonImmunity.poisonDamage());

		PlayerStatus venomImmunity = status(-40);
		assertTrue(venomImmunity.hasPoisonImmunity());
		assertTrue(venomImmunity.hasVenomImmunity());
		assertEquals(60, venomImmunity.immunityTicks());
	}

	@Test
	public void poisonDamageRoundsUpByFive()
	{
		assertEquals(1, status(1).poisonDamage());
		assertEquals(1, status(5).poisonDamage());
		assertEquals(2, status(6).poisonDamage());
		assertEquals(20, status(100).poisonDamage());
		assertEquals(0.10d, status(6).poisonStrength(), DELTA);
	}

	@Test
	public void venomStartsAtThresholdAndCapsAtTwentyDamage()
	{
		PlayerStatus belowThreshold = status(999_999);
		assertTrue(belowThreshold.isPoisoned());
		assertFalse(belowThreshold.isVenomed());

		assertEquals(6, status(1_000_000).venomDamage());
		assertEquals(8, status(1_000_001).venomDamage());
		assertEquals(20, status(1_000_007).venomDamage());
		assertEquals(20, status(Integer.MAX_VALUE).venomDamage());
		assertEquals(1.0d, status(Integer.MAX_VALUE).venomStrength(), DELTA);
	}

	@Test
	public void dangerThresholdHasAVisibleFloorAndClamps()
	{
		assertEquals(0.0d,
			PlayerStatus.thresholdDangerStrength(31, 100, 30), DELTA);
		assertEquals(PlayerStatus.VISIBLE_DANGER_FLOOR,
			PlayerStatus.thresholdDangerStrength(30, 100, 30), DELTA);

		double belowThreshold = PlayerStatus.thresholdDangerStrength(15, 100, 30);
		assertTrue(belowThreshold > PlayerStatus.VISIBLE_DANGER_FLOOR);
		assertTrue(belowThreshold < 1.0d);
		assertEquals(1.0d,
			PlayerStatus.thresholdDangerStrength(0, 100, 30), DELTA);
		assertEquals(1.0d,
			PlayerStatus.thresholdDangerStrength(-5, 100, 30), DELTA);
		assertEquals(0.0d,
			PlayerStatus.thresholdDangerStrength(0, 0, 30), DELTA);
		assertEquals(0.0d,
			PlayerStatus.thresholdDangerStrength(0, 100, 0), DELTA);
	}

	@Test
	public void percentageThresholdsWorkAtNonHundredMaximumsWithoutWarningAtFull()
	{
		assertEquals(0.0d,
			PlayerStatus.thresholdDangerStrength(57, 71, 80), DELTA);
		assertTrue(PlayerStatus.thresholdDangerStrength(49, 71, 80)
			> PlayerStatus.VISIBLE_DANGER_FLOOR);

		assertEquals(0.0d,
			PlayerStatus.thresholdDangerStrength(71, 71, 99), DELTA);
		assertTrue(PlayerStatus.thresholdDangerStrength(70, 71, 99)
			>= PlayerStatus.VISIBLE_DANGER_FLOOR);
	}

	@Test
	public void diseaseIsBinaryAndFreezeStrengthIsSanitized()
	{
		PlayerStatus clear = new PlayerStatus(0, 99, 99, 77, 77, 0, Double.NaN);
		assertFalse(clear.isDiseased());
		assertEquals(0.0d, clear.diseaseStrength(), DELTA);
		assertEquals(0.0d, clear.freezeStrength(), DELTA);

		PlayerStatus diseased = new PlayerStatus(0, 99, 99, 77, 77, 1, 4.0d);
		assertTrue(diseased.isDiseased());
		assertEquals(1.0d, diseased.diseaseStrength(), DELTA);
		assertEquals(1.0d, diseased.freezeStrength(), DELTA);
	}

	@Test
	public void snapshotKeepsRawValuesAndUsesPercentageThresholds()
	{
		PlayerStatus snapshot = new PlayerStatus(25, 14, 50, 4, 20, 7, 0.75d);
		assertEquals(25, snapshot.poisonValue());
		assertEquals(14, snapshot.health());
		assertEquals(50, snapshot.maximumHealth());
		assertEquals(4, snapshot.prayer());
		assertEquals(20, snapshot.maximumPrayer());
		assertEquals(7, snapshot.diseaseValue());
		assertTrue(snapshot.lowHealthStrength(30) > PlayerStatus.VISIBLE_DANGER_FLOOR);
		assertTrue(snapshot.lowPrayerStrength(25) > PlayerStatus.VISIBLE_DANGER_FLOOR);
	}

	private static PlayerStatus status(int poisonValue)
	{
		return new PlayerStatus(poisonValue, 99, 99, 77, 77, 0, 0.0d);
	}
}
