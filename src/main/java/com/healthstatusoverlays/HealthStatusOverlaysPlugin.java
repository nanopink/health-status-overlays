package com.healthstatusoverlays;

import com.google.inject.Provides;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.Player;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GraphicChanged;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
	name = "Health & Status Overlays",
	description = "Screen overlays for low health, damage, prayer, poison, venom, disease and freeze",
	tags = {"health", "hp", "hitpoints", "damage", "blood", "prayer", "poison", "venom", "disease", "freeze", "ice", "status", "effects", "overlay", "vignette", "warning", "notifications"}
)
public class HealthStatusOverlaysPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(HealthStatusOverlaysPlugin.class);
	private static final long GAME_TICK_NANOS = 600_000_000L;
	private static final String FROZEN_MESSAGE = "You have been frozen!";
	private static final int[] IMMOBILIZATION_GRAPHICS =
	{
		SpotanimID.BIND_IMPACT,
		SpotanimID.SNARE_IMPACT,
		SpotanimID.ENTANGLE_IMPACT,
		SpotanimID.ICE_RUSH_IMPACT,
		SpotanimID.ICE_BLITZ_IMPACT,
		SpotanimID.ICE_BURST_IMPACT,
		SpotanimID.ICE_BARRAGE_IMPACT
	};
	private static final PlayerStatus EMPTY_STATUS =
		new PlayerStatus(0, 0, 0, 0, 0, 0, 0);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private HealthStatusOverlay overlay;

	@Inject
	private HealthStatusOverlaysConfig config;

	private final FreezeTracker freezeTracker = new FreezeTracker();
	private final ImpactTracker impactTracker = new ImpactTracker();
	private final ImpactTracker poisonTickTracker = new ImpactTracker();
	private final ImpactTracker venomTickTracker = new ImpactTracker();
	private final Set<Integer> activeImmobilizationGraphics = new HashSet<>();
	private volatile PlayerStatus status = EMPTY_STATUS;
	private volatile boolean prayerActive;
	private volatile long previewFeedbackStartedNanos;
	private volatile int animationGameTick;
	private volatile long animationGameTickStartedNanos = -1;

	@Provides
	HealthStatusOverlaysConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(HealthStatusOverlaysConfig.class);
	}

	@Override
	protected void startUp()
	{
		freezeTracker.reset();
		impactTracker.reset();
		poisonTickTracker.reset();
		venomTickTracker.reset();
		activeImmobilizationGraphics.clear();
		long nowNanos = System.nanoTime();
		previewFeedbackStartedNanos = nowNanos;
		overlayManager.add(overlay);
		clientThread.invoke(() ->
		{
			recordGameTick(System.nanoTime());
			refreshStatus();
		});
		log.debug("Health & Status Overlays started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlay.clearCache();
		clearState();
		log.debug("Health & Status Overlays stopped");
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		recordGameTick(System.nanoTime());
		Player player = client.getLocalPlayer();
		boolean loggedIn = client.getGameState() == GameState.LOGGED_IN && player != null;
		freezeTracker.advance(
			client.getTickCount(),
			positionKey(player),
			loggedIn && !player.isDead(),
			loggedIn);
		refreshStatus();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			clearState();
			return;
		}

		recordGameTick(System.nanoTime());
		refreshStatus();
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarpId() == VarPlayerID.POISON || event.getVarpId() == VarPlayerID.DISEASE)
		{
			refreshStatus();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() == Skill.HITPOINTS)
		{
			if (client.getGameState() == GameState.LOGGED_IN && client.getLocalPlayer() != null)
			{
				impactTracker.observeHealth(
					event.getBoostedLevel(),
					client.getRealSkillLevel(Skill.HITPOINTS),
					System.nanoTime(),
					config.damageFeedbackDuration(),
					config.damageMinimumResponse());
			}
			refreshStatus();
		}
		else if (event.getSkill() == Skill.PRAYER)
		{
			refreshStatus();
		}
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		if (event.getActor() != client.getLocalPlayer() || event.getActor() == null)
		{
			return;
		}

		Hitsplat hitsplat = event.getHitsplat();
		if (hitsplat == null)
		{
			return;
		}

		ImpactTracker tracker;
		double severity;
		if (hitsplat.getHitsplatType() == HitsplatID.POISON)
		{
			tracker = poisonTickTracker;
			severity = toxinTickSeverity(hitsplat.getAmount(), false);
		}
		else if (hitsplat.getHitsplatType() == HitsplatID.VENOM)
		{
			tracker = venomTickTracker;
			severity = toxinTickSeverity(hitsplat.getAmount(), true);
		}
		else
		{
			return;
		}

		tracker.triggerSeverity(
			severity,
			System.nanoTime(),
			config.damageFeedbackDuration());
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}

		if (!FROZEN_MESSAGE.equals(Text.removeTags(event.getMessage()).trim()))
		{
			return;
		}

		Player player = client.getLocalPlayer();
		if (player == null || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		freezeTracker.confirmIce(client.getTickCount(), positionKey(player));
		refreshStatus();
	}

	@Subscribe
	public void onGraphicChanged(GraphicChanged event)
	{
		Player player = client.getLocalPlayer();
		if (event.getActor() != player || player == null)
		{
			return;
		}

		int tick = client.getTickCount();
		long position = positionKey(player);
		for (int graphicId : IMMOBILIZATION_GRAPHICS)
		{
			boolean active = player.hasSpotAnim(graphicId);
			if (active && activeImmobilizationGraphics.add(graphicId))
			{
				freezeTracker.observeGraphic(graphicId, tick, position);
			}
			else if (!active)
			{
				activeImmobilizationGraphics.remove(graphicId);
			}
		}
		refreshStatus();
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() == client.getLocalPlayer())
		{
			freezeTracker.reset();
			impactTracker.reset();
			poisonTickTracker.reset();
			venomTickTracker.reset();
			activeImmobilizationGraphics.clear();
			refreshStatus();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!HealthStatusOverlaysConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		if (resetsPreviewFeedback(event.getKey()))
		{
			previewFeedbackStartedNanos = System.nanoTime();
		}
	}

	StatusEffects getEffects()
	{
		long nowNanos = System.nanoTime();
		PlayerStatus snapshot = status;
		double disease = config.diseaseEnabled() && snapshot.isDiseased()
			? snapshot.diseaseStrength()
			: 0;
		double poison = config.poisonEnabled() && snapshot.isPoisoned()
			? poisonSeverity(snapshot.poisonDamage())
			: 0;
		double venom = config.venomEnabled() && snapshot.isVenomed()
			? venomSeverity(snapshot.venomDamage())
			: 0;
		double lowPrayer = config.lowPrayerEnabled()
			&& (!config.prayerActiveOnly() || prayerActive)
			? snapshot.lowPrayerStrength(config.lowPrayerThreshold())
			: 0;
		double lowHealth = config.lowHealthEnabled()
			? snapshot.lowHealthStrength(config.lowHealthThreshold())
			: 0;
		double freeze = config.freezeEnabled() && snapshot.freezeStrength() > 0
			? 0.40 + 0.60 * smoothstep(snapshot.freezeStrength())
			: 0;
		double damage = config.damageFeedbackEnabled()
			? impactTracker.strength(
				nowNanos,
				config.damageFeedbackDuration(),
				config.damageFeedbackStrength())
			: 0;
		double poisonTick = config.damageFeedbackEnabled() && config.poisonEnabled()
			? poisonTickTracker.strength(
				nowNanos,
				config.damageFeedbackDuration(),
				config.damageFeedbackStrength())
			: 0;
		double venomTick = config.damageFeedbackEnabled() && config.venomEnabled()
			? venomTickTracker.strength(
				nowNanos,
				config.damageFeedbackDuration(),
				config.damageFeedbackStrength())
			: 0;

		StatusEffects liveEffects = new StatusEffects(
			disease,
			poison,
			venom,
			lowPrayer,
			lowHealth,
			freeze,
			damage,
			poisonTick,
			venomTick);

		EffectPreview preview = config.preview();
		if (preview == null || preview == EffectPreview.OFF)
		{
			return liveEffects;
		}

		long previewElapsed = Math.max(0, nowNanos - previewFeedbackStartedNanos);
		return liveEffects.mergeMax(previewEffects(config, previewElapsed));
	}

	static StatusEffects previewEffects(HealthStatusOverlaysConfig config, long elapsedNanos)
	{
		EffectPreview preview = config.preview();
		if (preview == null || preview == EffectPreview.OFF)
		{
			return StatusEffects.NONE;
		}

		double disease = 0;
		double poison = 0;
		double venom = 0;
		double lowPrayer = 0;
		double lowHealth = 0;
		double freeze = 0;
		double damage = 0;
		double poisonTick = 0;
		double venomTick = 0;

		if (preview == EffectPreview.ALL || preview == EffectPreview.DISEASE)
		{
			disease = boundedPercent(config.previewDiseaseSeverity());
		}
		if (preview == EffectPreview.ALL || preview == EffectPreview.POISON)
		{
			poison = poisonSeverity(config.previewPoisonDamage());
		}
		if (preview == EffectPreview.ALL || preview == EffectPreview.VENOM)
		{
			venom = venomSeverity(config.previewVenomDamage());
		}
		if (preview == EffectPreview.ALL || preview == EffectPreview.LOW_PRAYER)
		{
			lowPrayer = PlayerStatus.thresholdDangerStrength(
				config.previewPrayerPercent(),
				100,
				config.lowPrayerThreshold());
		}
		if (preview == EffectPreview.ALL || preview == EffectPreview.LOW_HEALTH)
		{
			lowHealth = PlayerStatus.thresholdDangerStrength(
				config.previewHealthPercent(),
				100,
				config.lowHealthThreshold());
		}
		if (preview == EffectPreview.ALL || preview == EffectPreview.FREEZE)
		{
			double remaining = boundedPercent(config.previewFreezeRemaining());
			freeze = remaining > 0 ? 0.40d + 0.60d * smoothstep(remaining) : 0;
		}

		boolean replay = preview == EffectPreview.DAMAGE_FEEDBACK
			|| config.replayPreviewFeedback();
		if (replay)
		{
			if (preview == EffectPreview.ALL || preview == EffectPreview.LOW_HEALTH
				|| preview == EffectPreview.DAMAGE_FEEDBACK)
			{
				damage = previewFeedbackStrength(config, elapsedNanos, config.previewDamageSize());
			}
			if (preview == EffectPreview.ALL || preview == EffectPreview.POISON)
			{
				poisonTick = previewToxinFeedbackStrength(
					config,
					elapsedNanos,
					config.previewPoisonDamage(),
					false);
			}
			if (preview == EffectPreview.ALL || preview == EffectPreview.VENOM)
			{
				venomTick = previewToxinFeedbackStrength(
					config,
					elapsedNanos,
					config.previewVenomDamage(),
					true);
			}
		}

		return new StatusEffects(
			disease,
			poison,
			venom,
			lowPrayer,
			lowHealth,
			freeze,
			damage,
			poisonTick,
			venomTick);
	}

	PlayerStatus getStatus()
	{
		return status;
	}

	double getGameTickClock(long nowNanos)
	{
		return gameTickClock(
			animationGameTick,
			animationGameTickStartedNanos,
			nowNanos);
	}

	static double gameTickClock(int gameTick, long tickStartedNanos, long nowNanos)
	{
		if (tickStartedNanos < 0 || nowNanos <= tickStartedNanos)
		{
			return gameTick;
		}

		double phase = Math.min(0.999_999d, (nowNanos - tickStartedNanos) / (double) GAME_TICK_NANOS);
		return gameTick + phase;
	}

	private void refreshStatus()
	{
		Player player = client.getLocalPlayer();
		if (client.getGameState() != GameState.LOGGED_IN || player == null)
		{
			status = EMPTY_STATUS;
			prayerActive = false;
			return;
		}

		int health = client.getBoostedSkillLevel(Skill.HITPOINTS);
		impactTracker.seedHealth(health);
		status = new PlayerStatus(
			client.getVarpValue(VarPlayerID.POISON),
			health,
			client.getRealSkillLevel(Skill.HITPOINTS),
			client.getBoostedSkillLevel(Skill.PRAYER),
			client.getRealSkillLevel(Skill.PRAYER),
			client.getVarpValue(VarPlayerID.DISEASE),
			freezeTracker.strength(client.getTickCount()));
		prayerActive = hasActivePrayer();
	}

	private boolean hasActivePrayer()
	{
		for (Prayer prayer : Prayer.values())
		{
			if (client.getVarbitValue(prayer.getVarbit()) != 0)
			{
				return true;
			}
		}
		return false;
	}

	private void clearState()
	{
		freezeTracker.reset();
		impactTracker.reset();
		poisonTickTracker.reset();
		venomTickTracker.reset();
		activeImmobilizationGraphics.clear();
		status = EMPTY_STATUS;
		prayerActive = false;
		previewFeedbackStartedNanos = System.nanoTime();
		animationGameTick = 0;
		animationGameTickStartedNanos = -1;
	}

	private void recordGameTick(long nowNanos)
	{
		animationGameTick = client.getTickCount();
		animationGameTickStartedNanos = nowNanos;
	}

	private static long positionKey(Player player)
	{
		if (player == null)
		{
			return 0;
		}

		WorldPoint point = player.getWorldLocation();
		return ((long) point.getPlane() & 0x3L) << 42
			| ((long) point.getX() & 0x1fffffL) << 21
			| (long) point.getY() & 0x1fffffL;
	}

	private static boolean resetsPreviewFeedback(String key)
	{
		return "preview".equals(key)
			|| "replayPreviewFeedback".equals(key)
			|| "previewDamageSize".equals(key)
			|| "previewPoisonDamage".equals(key)
			|| "previewVenomDamage".equals(key)
			|| "previewFeedbackInterval".equals(key)
			|| "damageFeedbackDuration".equals(key)
			|| "damageFeedbackStrength".equals(key)
			|| "damageMinimumResponse".equals(key);
	}

	private static double smoothstep(double value)
	{
		double bounded = Math.max(0, Math.min(1, value));
		return bounded * bounded * (3 - 2 * bounded);
	}

	static double poisonSeverity(int damage)
	{
		if (damage <= 0)
		{
			return 0;
		}
		double progress = Math.max(0, Math.min(1, (damage - 1) / 19.0d));
		return 0.60d + 0.40d * progress;
	}

	static double venomSeverity(int damage)
	{
		return toxinSeverity(damage, 0.55d, 0.45d);
	}

	static double toxinTickSeverity(int damage, boolean venom)
	{
		if (damage <= 0)
		{
			return 0;
		}
		double persistent = venom ? venomSeverity(damage) : poisonSeverity(damage);
		return 0.35d + 0.65d * persistent;
	}

	private static double toxinSeverity(int damage, double floor, double range)
	{
		if (damage <= 0)
		{
			return 0;
		}
		double normalized = Math.max(0, Math.min(1, damage / 20.0d));
		return floor + range * Math.sqrt(normalized);
	}

	private static double boundedPercent(int value)
	{
		return Math.max(0, Math.min(100, value)) / 100.0d;
	}

	private static double previewFeedbackStrength(
		HealthStatusOverlaysConfig config,
		long elapsedNanos,
		int hitPercent)
	{
		return ImpactTracker.previewStrength(
			elapsedNanos,
			config.damageFeedbackDuration(),
			config.previewFeedbackInterval(),
			hitPercent,
			config.damageFeedbackStrength(),
			config.damageMinimumResponse());
	}

	private static double previewToxinFeedbackStrength(
		HealthStatusOverlaysConfig config,
		long elapsedNanos,
		int damage,
		boolean venom)
	{
		return ImpactTracker.previewSeverityStrength(
			elapsedNanos,
			config.damageFeedbackDuration(),
			config.previewFeedbackInterval(),
			toxinTickSeverity(damage, venom),
			config.damageFeedbackStrength());
	}
}
