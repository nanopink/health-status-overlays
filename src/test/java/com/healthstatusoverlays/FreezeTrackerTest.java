package com.healthstatusoverlays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.runelite.api.gameval.SpotanimID;
import org.junit.Test;

public class FreezeTrackerTest
{
	private static final double DELTA = 0.000_001d;
	private static final long START_POSITION = 0x1234L;

	@Test
	public void chatConfirmationStartsThirtyTwoTickIceFallback()
	{
		FreezeTracker tracker = new FreezeTracker();
		tracker.confirmIce(100, START_POSITION);

		assertTrue(tracker.isActive());
		assertEquals(FreezeTracker.FreezeType.ICE_BARRAGE, tracker.type());
		assertEquals(32, tracker.durationTicks());
		assertEquals(132, tracker.expiryTick());
		assertEquals(32, tracker.remainingTicks());
		assertEquals(1.0d, tracker.strength(), DELTA);
	}

	@Test
	public void iceGraphicCannotStartTrackingByItself()
	{
		FreezeTracker tracker = new FreezeTracker();

		assertFalse(tracker.observeGraphic(SpotanimID.ICE_RUSH_IMPACT, 100, START_POSITION));
		assertFalse(tracker.isActive());
	}

	@Test
	public void sameTickIceGraphicRefinesFallbackDuration()
	{
		assertIceRefinement(SpotanimID.ICE_RUSH_IMPACT,
			FreezeTracker.FreezeType.ICE_RUSH, 8);
		assertIceRefinement(SpotanimID.ICE_BLITZ_IMPACT,
			FreezeTracker.FreezeType.ICE_BURST, 16);
		assertIceRefinement(SpotanimID.ICE_BURST_IMPACT,
			FreezeTracker.FreezeType.ICE_BLITZ, 24);
		assertIceRefinement(SpotanimID.ICE_BARRAGE_IMPACT,
			FreezeTracker.FreezeType.ICE_BARRAGE, 32);
	}

	@Test
	public void iceRefinementRequiresMatchingTickAndPosition()
	{
		FreezeTracker late = new FreezeTracker();
		late.confirmIce(100, START_POSITION);
		assertFalse(late.observeGraphic(SpotanimID.ICE_RUSH_IMPACT, 101, START_POSITION));
		assertEquals(32, late.durationTicks());

		FreezeTracker elsewhere = new FreezeTracker();
		elsewhere.confirmIce(100, START_POSITION);
		assertFalse(elsewhere.observeGraphic(SpotanimID.ICE_RUSH_IMPACT, 100, START_POSITION + 1));
		assertEquals(32, elsewhere.durationTicks());
	}

	@Test
	public void standardBindGraphicsStartDirectly()
	{
		assertDirectBind(SpotanimID.BIND_IMPACT,
			FreezeTracker.FreezeType.BIND, 8);
		assertDirectBind(SpotanimID.SNARE_IMPACT,
			FreezeTracker.FreezeType.SNARE, 16);
		assertDirectBind(SpotanimID.ENTANGLE_IMPACT,
			FreezeTracker.FreezeType.ENTANGLE, 24);
	}

	@Test
	public void movementClearsOnlyAfterApplicationTick()
	{
		FreezeTracker tracker = new FreezeTracker();
		tracker.observeGraphic(SpotanimID.ENTANGLE_IMPACT, 100, START_POSITION);

		tracker.advance(100, START_POSITION + 1);
		assertTrue(tracker.isActive());
		assertEquals(START_POSITION + 1, tracker.positionKey());

		tracker.advance(101, START_POSITION + 1);
		assertTrue(tracker.isActive());

		tracker.advance(102, START_POSITION + 2);
		assertFalse(tracker.isActive());
	}

	@Test
	public void expiryDeathLogoutAndResetClearTracking()
	{
		FreezeTracker tracker = new FreezeTracker();
		tracker.observeGraphic(SpotanimID.BIND_IMPACT, 100, START_POSITION);
		tracker.advance(107, START_POSITION);
		assertTrue(tracker.isActive());
		assertEquals(1, tracker.remainingTicks());
		tracker.advance(108, START_POSITION);
		assertFalse(tracker.isActive());

		tracker.confirmIce(200, START_POSITION);
		tracker.advance(200, START_POSITION, false, true);
		assertFalse(tracker.isActive());

		tracker.confirmIce(300, START_POSITION);
		tracker.advance(300, START_POSITION, true, false);
		assertFalse(tracker.isActive());

		tracker.confirmIce(400, START_POSITION);
		tracker.reset();
		assertFalse(tracker.isActive());
		assertEquals(0.0d, tracker.strength(), DELTA);
	}

	private static void assertIceRefinement(
		int graphicId,
		FreezeTracker.FreezeType expectedType,
		int expectedDuration)
	{
		FreezeTracker tracker = new FreezeTracker();
		tracker.confirmIce(100, START_POSITION);

		assertTrue(tracker.observeGraphic(graphicId, 100, START_POSITION));
		assertEquals(expectedType, tracker.type());
		assertEquals(expectedDuration, tracker.durationTicks());
		assertEquals(100 + expectedDuration, tracker.expiryTick());
	}

	private static void assertDirectBind(
		int graphicId,
		FreezeTracker.FreezeType expectedType,
		int expectedDuration)
	{
		FreezeTracker tracker = new FreezeTracker();

		assertTrue(tracker.observeGraphic(graphicId, 100, START_POSITION));
		assertEquals(expectedType, tracker.type());
		assertEquals(expectedDuration, tracker.durationTicks());
	}
}
