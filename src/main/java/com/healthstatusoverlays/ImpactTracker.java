package com.healthstatusoverlays;

/**
 * Tracks local hitpoint loss as a short visual impulse without depending on Client.
 */
final class ImpactTracker
{
	private static final long NANOS_PER_MILLISECOND = 1_000_000L;
	private static final int DEFAULT_MINIMUM_RESPONSE_PERCENT = 5;

	private int previousHealth = -1;
	private long startedNanos = -1;
	private double peak;

	void reset()
	{
		previousHealth = -1;
		startedNanos = -1;
		peak = 0;
	}

	void seedHealth(int health)
	{
		if (previousHealth < 0)
		{
			previousHealth = Math.max(0, health);
		}
	}

	boolean observeHealth(int health, int maximumHealth, long nowNanos, int durationMillis)
	{
		return observeHealth(
			health,
			maximumHealth,
			nowNanos,
			durationMillis,
			DEFAULT_MINIMUM_RESPONSE_PERCENT);
	}

	boolean observeHealth(
		int health,
		int maximumHealth,
		long nowNanos,
		int durationMillis,
		int minimumResponsePercent)
	{
		int boundedHealth = Math.max(0, health);
		if (previousHealth < 0)
		{
			previousHealth = boundedHealth;
			return false;
		}

		int lost = Math.max(0, previousHealth - boundedHealth);
		previousHealth = boundedHealth;
		if (lost <= 0 || maximumHealth <= 0 || nowNanos < 0)
		{
			return false;
		}
		return triggerDamage(
			lost,
			maximumHealth,
			nowNanos,
			durationMillis,
			minimumResponsePercent);
	}

	boolean triggerDamage(int damage, int maximumHealth, long nowNanos, int durationMillis)
	{
		return triggerDamage(
			damage,
			maximumHealth,
			nowNanos,
			durationMillis,
			DEFAULT_MINIMUM_RESPONSE_PERCENT);
	}

	boolean triggerDamage(
		int damage,
		int maximumHealth,
		long nowNanos,
		int durationMillis,
		int minimumResponsePercent)
	{
		if (damage <= 0 || maximumHealth <= 0 || nowNanos < 0 || durationMillis <= 0)
		{
			return false;
		}
		return triggerSeverity(
			impactSeverity(damage, maximumHealth, minimumResponsePercent),
			nowNanos,
			durationMillis);
	}

	boolean triggerSeverity(double severity, long nowNanos, int durationMillis)
	{
		if (!Double.isFinite(severity) || severity <= 0 || nowNanos < 0 || durationMillis <= 0)
		{
			return false;
		}

		double incoming = clamp01(severity);
		double remaining = strength(nowNanos, durationMillis, 100);
		peak = 1 - (1 - remaining) * (1 - incoming);
		startedNanos = nowNanos;
		return true;
	}

	double strength(long nowNanos, int durationMillis, int strengthPercent)
	{
		if (startedNanos < 0 || nowNanos < startedNanos || durationMillis <= 0 || strengthPercent <= 0)
		{
			return 0;
		}

		long durationNanos = durationMillis * NANOS_PER_MILLISECOND;
		long elapsedNanos = nowNanos - startedNanos;
		if (elapsedNanos >= durationNanos)
		{
			return 0;
		}

		double progress = elapsedNanos / (double) durationNanos;
		return clamp01(peak * decay(progress) * boundedPercent(strengthPercent) / 100.0d);
	}

	static double previewStrength(
		long nowNanos,
		int durationMillis,
		int intervalSeconds,
		int hitPercent,
		int strengthPercent)
	{
		return previewStrength(
			nowNanos,
			durationMillis,
			intervalSeconds,
			hitPercent,
			strengthPercent,
			DEFAULT_MINIMUM_RESPONSE_PERCENT);
	}

	static double previewStrength(
		long nowNanos,
		int durationMillis,
		int intervalSeconds,
		int hitPercent,
		int strengthPercent,
		int minimumResponsePercent)
	{
		if (nowNanos < 0 || durationMillis <= 0 || intervalSeconds <= 0 || hitPercent <= 0 || strengthPercent <= 0)
		{
			return 0;
		}

		long durationNanos = durationMillis * NANOS_PER_MILLISECOND;
		long intervalNanos = Math.max(
			durationNanos + 250L * NANOS_PER_MILLISECOND,
			intervalSeconds * 1_000L * NANOS_PER_MILLISECOND);
		long elapsed = nowNanos % intervalNanos;
		if (elapsed >= durationNanos)
		{
			return 0;
		}

		return previewSeverityStrength(
			nowNanos,
			durationMillis,
			intervalSeconds,
			impactSeverity(hitPercent, 100, minimumResponsePercent),
			strengthPercent);
	}

	static double previewSeverityStrength(
		long nowNanos,
		int durationMillis,
		int intervalSeconds,
		double peakSeverity,
		int strengthPercent)
	{
		if (nowNanos < 0 || durationMillis <= 0 || intervalSeconds <= 0
			|| !Double.isFinite(peakSeverity) || peakSeverity <= 0 || strengthPercent <= 0)
		{
			return 0;
		}

		long durationNanos = durationMillis * NANOS_PER_MILLISECOND;
		long intervalNanos = Math.max(
			durationNanos + 250L * NANOS_PER_MILLISECOND,
			intervalSeconds * 1_000L * NANOS_PER_MILLISECOND);
		long elapsed = nowNanos % intervalNanos;
		if (elapsed >= durationNanos)
		{
			return 0;
		}

		double progress = elapsed / (double) durationNanos;
		return clamp01(clamp01(peakSeverity) * decay(progress) * boundedPercent(strengthPercent) / 100.0d);
	}

	static double impactSeverity(int damage, int maximumHealth)
	{
		return impactSeverity(damage, maximumHealth, DEFAULT_MINIMUM_RESPONSE_PERCENT);
	}

	static double impactSeverity(int damage, int maximumHealth, int minimumResponsePercent)
	{
		if (damage <= 0 || maximumHealth <= 0)
		{
			return 0;
		}

		double scaledDamage = clamp01(damage / (double) maximumHealth);
		double heavyHitResponse = 1 - Math.pow(1 - scaledDamage, 3);
		double minimumResponse = boundedPercent(minimumResponsePercent) / 100.0d;
		return minimumResponse
			+ (1 - minimumResponse) * heavyHitResponse;
	}

	static double decay(double progress)
	{
		double bounded = clamp01(progress);
		double smooth = bounded * bounded * (3 - 2 * bounded);
		return 1 - smooth;
	}

	private static int boundedPercent(int value)
	{
		return Math.max(0, Math.min(100, value));
	}

	private static double clamp01(double value)
	{
		return Math.max(0, Math.min(1, value));
	}
}
