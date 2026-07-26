package com.healthstatusoverlays;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

public class HealthStatusOverlaysPluginLifecycleTest
{
	@Test
	public void startUpDefersClientReadsToClientThread()
	{
		Client client = mock(Client.class);
		ClientThread clientThread = mock(ClientThread.class);
		OverlayManager overlayManager = mock(OverlayManager.class);
		HealthStatusOverlay overlay = mock(HealthStatusOverlay.class);
		HealthStatusOverlaysConfig config = mock(HealthStatusOverlaysConfig.class);
		Player player = mock(Player.class);

		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);

		HealthStatusOverlaysPlugin plugin = new HealthStatusOverlaysPlugin();
		Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(Client.class).toInstance(client);
				bind(ClientThread.class).toInstance(clientThread);
				bind(OverlayManager.class).toInstance(overlayManager);
				bind(HealthStatusOverlay.class).toInstance(overlay);
				bind(HealthStatusOverlaysConfig.class).toInstance(config);
			}
		}).injectMembers(plugin);

		plugin.startUp();

		verify(overlayManager).add(overlay);
		ArgumentCaptor<Runnable> action = ArgumentCaptor.forClass(Runnable.class);
		verify(clientThread).invoke(action.capture());
		verifyNoInteractions(client);

		action.getValue().run();

		verify(client, atLeastOnce()).getTickCount();
		verify(client).getLocalPlayer();
		verify(client).getGameState();
		verify(client, atLeastOnce()).getVarbitValue(anyInt());
	}
}
