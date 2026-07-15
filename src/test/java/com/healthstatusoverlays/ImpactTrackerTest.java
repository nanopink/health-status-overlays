package com.healthstatusoverlays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ImpactTrackerTest
{
	private static final double DELTA = 0.000_001d;
	private static final long MILLIS = 1_000_000L;
	private static final int DURATION_MILLIS = 1_000;

	@Test
	public void firstObservationSeedsHealthWithoutCreatingAnImpact()
	{
		ImpactTracker tracker = new ImpactTracker();

		assertFalse(tracker.observeHealth(72, 99, 100L * MILLIS, DURATION_MILLIS));
		assertEquals(0.0d, tracker.strength(100L * MILLIS, DURATION_MILLIS, 100), DELTA);
		assertEquals(0.0d, tracker.strength(500L * MILLIS, DURATION_MILLIS, 100), DELTA);
	}

	@Test
	public void healthLossCreatesAnImpactScaledByDamageAndConfiguredStrength()
	{
		ImpactTracker tracker = new ImpactTracker();
		tracker.seedHealth(100);

		assertTrue(tracker.observeHealth(90, 100, 250L * MILLIS, DURATION_MILLIS));

		double peak = ImpactTracker.impactSeverity(10, 100);
		assertEquals(peak, tracker.strength(250L * MILLIS, DURATION_MILLIS, 100), DELTA);
		assertEquals(peak * 0.60d, tracker.strength(250L * MILLIS, DURATION_MILLIS, 60), DELTA);
	}

	@Test
	public void impactCurveMakesSmallHitsVisibleButReservesFullStrengthForLethalDamage()
	{
		double smallHit = ImpactTracker.impactSeverity(1, 100);
		double heavyHit = ImpactTracker.impactSeverity(35, 100);
		double nearlyLethal = ImpactTracker.impactSeverity(99, 100);

		double smallResponse = 1 - Math.pow(1 - 0.01d, 3);
		assertEquals(0.05d + 0.95d * smallResponse, smallHit, DELTA);
		assertTrue(smallHit > 0.05d);
		assertTrue(heavyHit > 0.70d);
		assertTrue(heavyHit > smallHit * 2.5d);
		assertTrue(smallHit < nearlyLethal);
		assertTrue(nearlyLethal < 1.0d);
		assertEquals(1.0d, ImpactTracker.impactSeverity(100, 100), DELTA);
		assertEquals(1.0d, ImpactTracker.impactSeverity(150, 100), DELTA);
	}

	@Test
	public void minimumResponseCanFollowHitSizeAloneOrMakeEveryHitLethalStrength()
	{
		double hitSizeOnly = 1 - Math.pow(1 - 0.01d, 3);
		assertEquals(hitSizeOnly,
			ImpactTracker.impactSeverity(1, 100, 0), DELTA);
		assertEquals(1.0d,
			ImpactTracker.impactSeverity(1, 100, 100), DELTA);
		assertEquals(1.0d,
			ImpactTracker.impactSeverity(100, 100, 0), DELTA);

		ImpactTracker proportional = new ImpactTracker();
		proportional.seedHealth(100);
		assertTrue(proportional.observeHealth(99, 100, 0, DURATION_MILLIS, 0));
		assertEquals(hitSizeOnly,
			proportional.strength(0, DURATION_MILLIS, 100), DELTA);

		ImpactTracker maximum = new ImpactTracker();
		maximum.seedHealth(100);
		assertTrue(maximum.observeHealth(99, 100, 0, DURATION_MILLIS, 100));
		assertEquals(1.0d,
			maximum.strength(0, DURATION_MILLIS, 100), DELTA);
	}

	@Test
	public void directDamageTriggerSupportsClassifiedToxinHitsWithoutAHealthBaseline()
	{
		ImpactTracker tracker = new ImpactTracker();

		assertTrue(tracker.triggerDamage(6, 100, 250L * MILLIS, DURATION_MILLIS));
		assertEquals(
			ImpactTracker.impactSeverity(6, 100),
			tracker.strength(250L * MILLIS, DURATION_MILLIS, 100),
			DELTA);
		assertFalse(tracker.triggerDamage(0, 100, 300L * MILLIS, DURATION_MILLIS));
		assertFalse(tracker.triggerDamage(6, 0, 300L * MILLIS, DURATION_MILLIS));
	}

	@Test
	public void healingDoesNotCreateAnImpactAndBecomesTheNextDamageBaseline()
	{
		ImpactTracker tracker = new ImpactTracker();
		tracker.seedHealth(80);

		assertFalse(tracker.observeHealth(95, 100, 0, DURATION_MILLIS));
		assertEquals(0.0d, tracker.strength(0, DURATION_MILLIS, 100), DELTA);
		assertTrue(tracker.observeHealth(90, 100, 2_000L * MILLIS, DURATION_MILLIS));
		assertEquals(
			ImpactTracker.impactSeverity(5, 100),
			tracker.strength(2_000L * MILLIS, DURATION_MILLIS, 100),
			DELTA);
	}

	@Test
	public void resetClearsTheImpactAndRequiresAFreshBaseline()
	{
		ImpactTracker tracker = new ImpactTracker();
		tracker.seedHealth(100);
		assertTrue(tracker.observeHealth(75, 100, 0, DURATION_MILLIS));

		tracker.reset();

		assertEquals(0.0d, tracker.strength(0, DURATION_MILLIS, 100), DELTA);
		assertFalse(tracker.observeHealth(50, 100, 100L * MILLIS, DURATION_MILLIS));
		assertEquals(0.0d, tracker.strength(100L * MILLIS, DURATION_MILLIS, 100), DELTA);
		assertTrue(tracker.observeHealth(40, 100, 200L * MILLIS, DURATION_MILLIS));
	}

	@Test
	public void impactDecaysMonotonicallyAndExpiresExactlyAtItsDuration()
	{
		ImpactTracker tracker = new ImpactTracker();
		tracker.seedHealth(100);
		tracker.observeHealth(70, 100, 1_000L * MILLIS, DURATION_MILLIS);

		double start = tracker.strength(1_000L * MILLIS, DURATION_MILLIS, 100);
		double quarter = tracker.strength(1_250L * MILLIS, DURATION_MILLIS, 100);
		double half = tracker.strength(1_500L * MILLIS, DURATION_MILLIS, 100);
		double threeQuarters = tracker.strength(1_750L * MILLIS, DURATION_MILLIS, 100);

		assertTrue(start > quarter);
		assertTrue(quarter > half);
		assertTrue(half > threeQuarters);
		assertTrue(threeQuarters > 0);
		assertEquals(0.0d, tracker.strength(2_000L * MILLIS, DURATION_MILLIS, 100), DELTA);
		assertEquals(0.0d, tracker.strength(2_500L * MILLIS, DURATION_MILLIS, 100), DELTA);
		assertEquals(0.0d, tracker.strength(999L * MILLIS, DURATION_MILLIS, 100), DELTA);
	}

	@Test
	public void repeatedHitsUnionTheRemainingImpactWithTheNewHit()
	{
		ImpactTracker tracker = new ImpactTracker();
		tracker.seedHealth(100);
		tracker.observeHealth(90, 100, 0, DURATION_MILLIS);

		double firstPeak = ImpactTracker.impactSeverity(10, 100);
		double remaining = firstPeak * ImpactTracker.decay(0.5d);
		assertEquals(remaining, tracker.strength(500L * MILLIS, DURATION_MILLIS, 100), DELTA);

		assertTrue(tracker.observeHealth(80, 100, 500L * MILLIS, DURATION_MILLIS));
		double expectedUnion = 1 - (1 - remaining) * (1 - firstPeak);
		double stackedPeak = tracker.strength(500L * MILLIS, DURATION_MILLIS, 100);
		assertEquals(expectedUnion, stackedPeak, DELTA);
		assertTrue(stackedPeak > firstPeak);
		assertTrue(stackedPeak <= 1.0d);
	}

	@Test
	public void invalidInputsDoNotCreateVisibleStrength()
	{
		ImpactTracker tracker = new ImpactTracker();
		tracker.seedHealth(100);

		assertFalse(tracker.observeHealth(90, 0, 0, DURATION_MILLIS));
		assertFalse(tracker.observeHealth(80, 100, -1, DURATION_MILLIS));
		assertEquals(0.0d, tracker.strength(0, 0, 100), DELTA);
		assertEquals(0.0d, tracker.strength(0, DURATION_MILLIS, 0), DELTA);
		assertEquals(0.0d, ImpactTracker.impactSeverity(0, 100), DELTA);
		assertEquals(0.0d, ImpactTracker.impactSeverity(10, 0), DELTA);
	}

	@Test
	public void previewLoopsThenLeavesAQuietGapBeforeRepeating()
	{
		int durationMillis = 650;
		int intervalSeconds = 2;
		int hitPercent = 15;
		int strengthPercent = 75;
		double expectedPeak = ImpactTracker.impactSeverity(hitPercent, 100) * 0.75d;

		assertEquals(expectedPeak, ImpactTracker.previewStrength(
			0, durationMillis, intervalSeconds, hitPercent, strengthPercent), DELTA);
		assertEquals(expectedPeak * 0.5d, ImpactTracker.previewStrength(
			325L * MILLIS, durationMillis, intervalSeconds, hitPercent, strengthPercent), DELTA);
		assertEquals(0.0d, ImpactTracker.previewStrength(
			650L * MILLIS, durationMillis, intervalSeconds, hitPercent, strengthPercent), DELTA);
		assertEquals(0.0d, ImpactTracker.previewStrength(
			1_999L * MILLIS, durationMillis, intervalSeconds, hitPercent, strengthPercent), DELTA);
		assertEquals(expectedPeak, ImpactTracker.previewStrength(
			2_000L * MILLIS, durationMillis, intervalSeconds, hitPercent, strengthPercent), DELTA);
	}

	@Test
	public void previewEnforcesAQuietGapWhenDurationExceedsTheRequestedInterval()
	{
		int durationMillis = 1_500;
		double expectedPeak = ImpactTracker.impactSeverity(30, 100);

		assertEquals(0.0d, ImpactTracker.previewStrength(
			1_500L * MILLIS, durationMillis, 1, 30, 100), DELTA);
		assertEquals(0.0d, ImpactTracker.previewStrength(
			1_749L * MILLIS, durationMillis, 1, 30, 100), DELTA);
		assertEquals(expectedPeak, ImpactTracker.previewStrength(
			1_750L * MILLIS, durationMillis, 1, 30, 100), DELTA);
	}

	@Test
	public void severityPreviewAppliesStrengthDecayClampingAndLoopTiming()
	{
		int durationMillis = 650;
		int intervalSeconds = 2;
		double severity = 0.80d;

		assertEquals(0.60d, ImpactTracker.previewSeverityStrength(
			0, durationMillis, intervalSeconds, severity, 75), DELTA);
		assertEquals(0.30d, ImpactTracker.previewSeverityStrength(
			325L * MILLIS, durationMillis, intervalSeconds, severity, 75), DELTA);
		assertEquals(0.0d, ImpactTracker.previewSeverityStrength(
			650L * MILLIS, durationMillis, intervalSeconds, severity, 75), DELTA);
		assertEquals(0.0d, ImpactTracker.previewSeverityStrength(
			1_999L * MILLIS, durationMillis, intervalSeconds, severity, 75), DELTA);
		assertEquals(0.60d, ImpactTracker.previewSeverityStrength(
			2_000L * MILLIS, durationMillis, intervalSeconds, severity, 75), DELTA);
		assertEquals(0.75d, ImpactTracker.previewSeverityStrength(
			0, durationMillis, intervalSeconds, 2.0d, 75), DELTA);
		assertEquals(0.0d, ImpactTracker.previewSeverityStrength(
			0, durationMillis, intervalSeconds, Double.NaN, 75), DELTA);
		assertEquals(0.0d, ImpactTracker.previewSeverityStrength(
			0, durationMillis, intervalSeconds, 0.8d, 0), DELTA);
	}
}
