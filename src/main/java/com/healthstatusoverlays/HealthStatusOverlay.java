package com.healthstatusoverlays;

import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class HealthStatusOverlay extends Overlay
{
	private final Client client;
	private final HealthStatusOverlaysPlugin plugin;
	private final HealthStatusOverlaysConfig config;
	private final ProceduralRenderer renderer = new ProceduralRenderer();

	@Inject
	HealthStatusOverlay(Client client, HealthStatusOverlaysPlugin plugin, HealthStatusOverlaysConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.UNDER_WIDGETS);
		setPriority(PRIORITY_LOW);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
		{
			return null;
		}

		long nowNanos = System.nanoTime();
		renderer.render(
			graphics,
			client.getCanvasWidth(),
			client.getCanvasHeight(),
			plugin.getEffects(),
			config,
			nowNanos / 1_000_000_000.0,
			plugin.getGameTickClock(nowNanos));
		return null;
	}

	void clearCache()
	{
		renderer.clearCache();
	}
}
