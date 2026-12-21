package com.snakesteak.collectionlogpopupenhanced;

import com.google.inject.Provides;
import com.snakesteak.collectionlogpopupenhanced.cox.CoxChatCensor;
import com.snakesteak.collectionlogpopupenhanced.cox.CoxChatCensorMode;
import com.snakesteak.collectionlogpopupenhanced.cox.CoxLootParser;
import com.snakesteak.collectionlogpopupenhanced.cox.CoxScreenshot;
import com.snakesteak.collectionlogpopupenhanced.droprate.DropRateResolver;
import com.snakesteak.collectionlogpopupenhanced.droprate.LocalDropRateDatasetLoader;
import com.snakesteak.collectionlogpopupenhanced.killcount.KillCountKind;
import com.snakesteak.collectionlogpopupenhanced.killcount.KillCountTracker;
import com.snakesteak.collectionlogpopupenhanced.overlay.CollectionLogOverlay;
import com.snakesteak.collectionlogpopupenhanced.overlay.PanelStyle;
import com.snakesteak.collectionlogpopupenhanced.rarity.ItemIdResolver;
import com.snakesteak.collectionlogpopupenhanced.rarity.LocalRarityDatasetLoader;
import com.snakesteak.collectionlogpopupenhanced.rarity.PreviewTier;
import com.snakesteak.collectionlogpopupenhanced.rarity.RarityResolver;
import com.snakesteak.collectionlogpopupenhanced.rarity.RarityResult;
import com.snakesteak.collectionlogpopupenhanced.rarity.RarityTier;
import com.snakesteak.collectionlogpopupenhanced.sound.SoundManager;
import com.snakesteak.collectionlogpopupenhanced.valuable.ValuableDropTracker;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ScriptID;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.CommandExecuted;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Collection Log Popup Enhanced"
)
public class CollectionLogPopupEnhancedPlugin extends Plugin
{
	private static final Pattern NEW_COLLECTION_LOG_ITEM = Pattern.compile("New item added to your collection log: (.*)");

	// Dev-only: "::clogtest [count]" shows random items from the rarity dataset; "::clogtest <item
	// name>" runs a specific name through the real detection pipeline, kill count correlation
	// included. Only usable in --developer-mode (the gradle "run" task), not on a hub-installed build.
	private static final String TEST_COMMAND = "clogtest";
	private static final String CONFIG_GROUP = "collection-log-popup-enhanced";

	// Matched against VarClientID.NOTIFICATION_TITLE to tell our notification apart from the combat
	// task and league task ones that share the same widget. Same string ScreenshotPlugin matches on.
	private static final String COLLECTION_LOG_NOTIFICATION_TITLE = "Collection log";

	// Swapped in for the notification title while a held CoX popup is on screen, so the Screenshot
	// plugin - which matches the title to "Collection log" - skips it. See onScriptPreFired.
	private static final String SPOOFED_NOTIFICATION_TITLE = " ";

	// VarbitID.OPTION_COLLECTION_NEW_ITEM value for "chat message only" - the Screenshot plugin then
	// screenshots from the chat line instead of the popup, which happens at raid end regardless.
	private static final int COLLECTION_NEW_ITEM_CHAT_ONLY = 1;

	// OPTION_COLLECTION_NEW_ITEM is a bitmask (0-3), confirmed by toggling both settings with logging on.
	private static final int COLLECTION_NEW_ITEM_CHAT_BIT = 1;
	private static final int COLLECTION_NEW_ITEM_POPUP_BIT = 2;
	// Read on the first tick instead - the varbit reads 0 at LOGGED_IN and briefly syncs through 0.
	private static final int COLLECTION_SETTING_SYNCING = -1;

	// Purple, so these don't read as one of the game's own red notices.
	private static final String WARNING_COLOUR_TAG = "<col=A020F0>";

	private static final String GAME_SETTING_WARNING_PREFIX = WARNING_COLOUR_TAG + "Collection Log Popup Enhanced: please turn on ";
	private static final String CHAT_SETTING_NAME = "'Collection log - New addition notification'";
	private static final String POPUP_SETTING_NAME = "'Collection log - New addition popup'";

	private static final String LOOT_TRACKER_PLUGIN_CLASS = "net.runelite.client.plugins.loottracker.LootTrackerPlugin";
	private static final String LOOT_TRACKER_DISABLED_WARNING = WARNING_COLOUR_TAG + "Collection Log Popup Enhanced: please turn on"
		+ " the Loot Tracker plugin, or valuable drop popups won't show.</col>";

	private static final String COX_CENSOR_PLUGIN_CLASS = "com.coxspecialloothider.CoxSpecialLootHiderPlugin";
	private static final String COX_CENSOR_CONFLICT_WARNING = WARNING_COLOUR_TAG + "Collection Log Popup Enhanced: please turn off"
		+ " the CoX Censor plugin, this plugin already does the same thing.";
	private static final String COX_CHAT_CENSOR_HINT = " To hide CoX loot in chat as well, turn on 'Chatbox censor'"
		+ " under 'Chambers of Xeric censor' in this plugin's settings.";

	// Opening any of these reveals the raid's loot, so a held popup is no longer a spoiler. Private
	// storage and the bank cover leaving the raid without looting the chest.
	private static final int[] COX_LOOT_REVEAL_INTERFACES = {
		InterfaceID.RAIDS_REWARDS,
		InterfaceID.RAIDS_STORAGE_PRIVATE,
		InterfaceID.BANKMAIN,
	};

	// The notification's painted widgets. UNIVERSE, CONTAINER and CONTENT are excluded on purpose -
	// the open animation resizes those, and hiding one stalls it before the screenshot fires.
	private static final int[] NATIVE_POPUP_PAINT_COMPONENTS = {
		InterfaceID.NotificationDisplay.BACKGROUND,
		InterfaceID.NotificationDisplay.FRAME,
		InterfaceID.NotificationDisplay.TITLE,
		InterfaceID.NotificationDisplay.TITLE_TEXT,
		InterfaceID.NotificationDisplay.MAIN,
		InterfaceID.NotificationDisplay.MAIN_TEXT,
	};

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	@Inject
	private RarityResolver rarityResolver;

	@Inject
	private ItemIdResolver itemIdResolver;

	@Inject
	private KillCountTracker killCountTracker;

	@Inject
	private DropRateResolver dropRateResolver;

	@Inject
	private LocalDropRateDatasetLoader localDropRateDatasetLoader;

	@Inject
	private LocalRarityDatasetLoader localRarityDatasetLoader;

	@Inject
	private EventBus eventBus;

	@Inject
	private SoundManager soundManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private CollectionLogOverlay collectionLogOverlay;

	@Inject
	private CollectionLogPopupEnhancedConfig config;

	@Inject
	private CoxChatCensor coxChatCensor;

	@Inject
	private CoxScreenshot coxScreenshot;

	@Inject
	private PluginManager pluginManager;

	@Inject
	private ValuableDropTracker valuableDropTracker;

	private PreviewTier previousPreviewTier = PreviewTier.NONE;

	// The real notification title while it is swapped for SPOOFED_NOTIFICATION_TITLE, else null.
	private String spoofedNotificationTitle;

	// Tracked rather than read from the event, which has no previous value - so the warning fires on entry only.
	private boolean inCoxRaid;

	// Last seen OPTION_COLLECTION_NEW_ITEM, so a menu toggle warns only when it turns a required setting off.
	private int collectionSetting = COLLECTION_SETTING_SYNCING;

	// Login reminders wait for the first tick, so they land below the game's welcome lines.
	private boolean warnOnFirstTick = true;

	@Override
	protected void startUp() throws Exception
	{
		eventBus.register(itemIdResolver);
		eventBus.register(killCountTracker);
		eventBus.register(coxChatCensor);
		eventBus.register(valuableDropTracker);
		valuableDropTracker.setListener(this::handleValuableDrop);
		collectionLogOverlay.setReleasedFullyOpenListener(this::onReleasedPopupFullyOpen);
		overlayManager.add(collectionLogOverlay);
		localDropRateDatasetLoader.load();
		localRarityDatasetLoader.load();
		// RuneLite reuses this instance on re-enable, so a hub install and a re-enable both warn again.
		collectionSetting = COLLECTION_SETTING_SYNCING;
		warnOnFirstTick = true;
		log.debug("Collection Log Popup Enhanced started!");
	}

	@Override
	protected void shutDown() throws Exception
	{
		eventBus.unregister(itemIdResolver);
		eventBus.unregister(killCountTracker);
		eventBus.unregister(coxChatCensor);
		eventBus.unregister(valuableDropTracker);
		overlayManager.remove(collectionLogOverlay);
		// shutDown runs on the Swing thread; widgets, varcs and chat belong to the client thread.
		clientThread.invoke(() ->
		{
			coxChatCensor.reveal();
			restoreNotificationTitle();
			// Unregistering stops new messages, but the tracker is a @Singleton - Guice returns this same
			// instance when the plugin is re-enabled, so the stored count has to be dropped explicitly.
			killCountTracker.reset();
			valuableDropTracker.reset();
			itemIdResolver.reset();
			collectionLogOverlay.clear();
			// Only ever undoes this plugin's own hide - never something the game hid.
			setNativePopupPaintHidden(false);
		});
		log.debug("Collection Log Popup Enhanced stopped!");
	}

	/**
	 * Hides the game's own collection log popup. Reasserted every frame - the notification is rebuilt
	 * and resized throughout its open animation, which undoes a one-shot hide.
	 * <p>See "This Plugin: Native Popup & Screenshots" in AGENTS.md before changing what is hidden or
	 * touching the game's popup setting - both silently break users' screenshots.
	 */
	@Subscribe
	public void onBeforeRender(BeforeRender beforeRender)
	{
		// getVarcStrValue throws an NPE every frame while STARTING/UNKNOWN (varc map not built yet).
		if (client.getGameState().getState() < GameState.LOGIN_SCREEN.getState())
		{
			return;
		}

		// A held CoX popup is hidden in every style, Audio only included - showing it would give the
		// loot away before the chest.
		if (isHeldCoxNotification())
		{
			setNativePopupPaintHidden(true);
			return;
		}

		if (config.panelStyle() == PanelStyle.AUDIO_ONLY)
		{
			return;
		}

		if (!COLLECTION_LOG_NOTIFICATION_TITLE.equalsIgnoreCase(client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE)))
		{
			return;
		}

		setNativePopupPaintHidden(true);
	}

	/**
	 * Switching to Audio only mid-popup would otherwise leave the game's popup hidden until it closes.
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged configChanged)
	{
		if (!CONFIG_GROUP.equals(configChanged.getGroup()))
		{
			return;
		}

		if ("panelStyle".equals(configChanged.getKey()) && config.panelStyle() == PanelStyle.AUDIO_ONLY)
		{
			clientThread.invoke(() -> setNativePopupPaintHidden(false));
		}
		else if ("panelStyle".equals(configChanged.getKey())
			&& PanelStyle.AUDIO_ONLY.name().equals(configChanged.getOldValue()))
		{
			// Leaving Audio only makes the popup setting required.
			clientThread.invoke(() ->
			{
				if (collectionSetting != COLLECTION_SETTING_SYNCING)
				{
					warnIfGameSettingsMissing(missingGameSettings(collectionSetting));
				}
			});
		}
		else if ("coxChatCensor".equals(configChanged.getKey()))
		{
			// Rebuilt so lines already in the chatbox follow the new setting straight away.
			clientThread.invoke(client::refreshChat);
		}

		if ("soundChoice".equals(configChanged.getKey()))
		{
			// Lets the newly chosen sound be heard straight from the config panel.
			RarityTier soundTier = config.soundChoice().getSoundTier();
			if (soundTier != null)
			{
				soundManager.preview(soundTier);
			}
		}

		if ("valuableDropPopups".equals(configChanged.getKey()) && config.valuableDropPopups())
		{
			clientThread.invoke(this::warnIfLootTrackerDisabled);
		}

		if (isCoxSettingTurnedOn(configChanged) && isCoxCensorEnabled())
		{
			clientThread.invoke(() -> client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
				coxCensorConflictWarning(), null));
		}
	}

	/**
	 * Only switching one on from off counts - "Only mine" to "Everyone's" was already on.
	 */
	private static boolean isCoxSettingTurnedOn(ConfigChanged configChanged)
	{
		switch (configChanged.getKey())
		{
			case "delayCoxPopupUntilChest":
				return Boolean.parseBoolean(configChanged.getNewValue());
			case "coxChatCensor":
				boolean wasOff = configChanged.getOldValue() == null || CoxChatCensorMode.OFF.name().equals(configChanged.getOldValue());
				return wasOff && !CoxChatCensorMode.OFF.name().equals(configChanged.getNewValue());
			default:
				return false;
		}
	}

	/**
	 * CoX Censor (cox-special-loot-hider) does what our CoX settings do, and with both on the popup
	 * shows and the screenshot is taken twice. False when it isn't installed.
	 */
	private boolean isCoxCensorEnabled()
	{
		return isPluginEnabled(COX_CENSOR_PLUGIN_CLASS);
	}

	// Loot Tracker posts the LootReceived events valuable drops are read from; with it off nothing arrives.
	private void warnIfLootTrackerDisabled()
	{
		if (config.valuableDropPopups() && !isPluginEnabled(LOOT_TRACKER_PLUGIN_CLASS))
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", LOOT_TRACKER_DISABLED_WARNING, null);
		}
	}

	private boolean isPluginEnabled(String className)
	{
		return pluginManager.getPlugins().stream()
			.filter(plugin -> className.equals(plugin.getClass().getName()))
			.anyMatch(pluginManager::isPluginEnabled);
	}

	/**
	 * Swaps the notification title while a held CoX popup is in its delay stage, which is when the
	 * Screenshot plugin reads it. Priority 1 runs this ahead of that plugin, so it sees the swapped
	 * title and skips the screenshot - ours is taken at the chest instead (see
	 * #onReleasedPopupFullyOpen). onScriptPostFired puts the title back straight after.
	 */
	@Subscribe(priority = 1)
	public void onScriptPreFired(ScriptPreFired scriptPreFired)
	{
		if (scriptPreFired.getScriptId() != ScriptID.NOTIFICATION_DELAY || spoofedNotificationTitle != null
			|| !isHeldCoxNotification())
		{
			return;
		}

		spoofedNotificationTitle = client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE);
		client.setVarcStrValue(VarClientID.NOTIFICATION_TITLE, SPOOFED_NOTIFICATION_TITLE);
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired scriptPostFired)
	{
		if (scriptPostFired.getScriptId() == ScriptID.NOTIFICATION_DELAY)
		{
			restoreNotificationTitle();
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged gameStateChanged)
	{
		GameState state = gameStateChanged.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			restoreNotificationTitle();
			coxChatCensor.reveal();
		}

		// A hop or reconnect resyncs the varbit too, but only a fresh login warns about it again.
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		{
			collectionSetting = COLLECTION_SETTING_SYNCING;
		}
		if (state == GameState.LOGIN_SCREEN)
		{
			warnOnFirstTick = true;
			inCoxRaid = false;
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged varbitChanged)
	{
		if (varbitChanged.getVarbitId() == VarbitID.OPTION_COLLECTION_NEW_ITEM)
		{
			onCollectionSettingChanged(varbitChanged.getValue());
			return;
		}

		if (varbitChanged.getVarbitId() != VarbitID.RAIDS_CLIENT_INDUNGEON)
		{
			return;
		}

		boolean nowInRaid = varbitChanged.getValue() == 1;
		if (nowInRaid && !inCoxRaid)
		{
			warnIfCoxCensorConflicts();
		}
		inCoxRaid = nowInRaid;
	}

	private void warnIfCoxCensorConflicts()
	{
		if (isAnyCoxSettingOn() && isCoxCensorEnabled())
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", coxCensorConflictWarning(), null);
		}
	}

	private String coxCensorConflictWarning()
	{
		boolean chatCensorOff = config.coxChatCensor() == CoxChatCensorMode.OFF;
		return COX_CENSOR_CONFLICT_WARNING + (chatCensorOff ? COX_CHAT_CENSOR_HINT : "") + "</col>";
	}

	private boolean isAnyCoxSettingOn()
	{
		return config.delayCoxPopupUntilChest() || config.coxChatCensor() != CoxChatCensorMode.OFF;
	}

	private void onCollectionSettingChanged(int value)
	{
		if (collectionSetting == COLLECTION_SETTING_SYNCING)
		{
			return;
		}

		int newlyMissing = missingGameSettings(value) & ~missingGameSettings(collectionSetting);
		collectionSetting = value;
		if (newlyMissing != 0)
		{
			warnIfGameSettingsMissing(missingGameSettings(value));
		}
	}

	/**
	 * Without the chat line no unlock is detected; without the popup the Screenshot plugin captures
	 * before the panel is drawn. Audio only leaves the native popup showing, so it doesn't need it.
	 *
	 * @return the required OPTION_COLLECTION_NEW_ITEM bits that are not set in {@code value}
	 */
	private int missingGameSettings(int value)
	{
		int required = COLLECTION_NEW_ITEM_CHAT_BIT;
		if (config.panelStyle() != PanelStyle.AUDIO_ONLY)
		{
			required |= COLLECTION_NEW_ITEM_POPUP_BIT;
		}
		return required & ~value;
	}

	private void warnIfGameSettingsMissing(int missing)
	{
		boolean chatMissing = (missing & COLLECTION_NEW_ITEM_CHAT_BIT) != 0;
		boolean popupMissing = (missing & COLLECTION_NEW_ITEM_POPUP_BIT) != 0;
		String message;
		if (chatMissing && popupMissing)
		{
			message = CHAT_SETTING_NAME + " and " + POPUP_SETTING_NAME + " in the game settings.";
		}
		else if (chatMissing)
		{
			message = CHAT_SETTING_NAME + " in the game settings, or new unlocks won't be detected.";
		}
		else if (popupMissing)
		{
			message = POPUP_SETTING_NAME + " in the game settings, or unlock screenshots are taken before the popup is drawn.";
		}
		else
		{
			return;
		}
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", GAME_SETTING_WARNING_PREFIX + message + "</col>", null);
	}

	/**
	 * @return true if the game's popup on screen is a CoX purple that ours is holding back until the
	 *         chest
	 */
	private boolean isHeldCoxNotification()
	{
		if (!config.delayCoxPopupUntilChest())
		{
			return false;
		}

		String title = spoofedNotificationTitle != null
			? spoofedNotificationTitle
			: client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE);
		return COLLECTION_LOG_NOTIFICATION_TITLE.equalsIgnoreCase(title)
			&& CoxLootParser.notificationUnique(client.getVarcStrValue(VarClientID.NOTIFICATION_MAIN)) != null;
	}

	private void restoreNotificationTitle()
	{
		if (spoofedNotificationTitle == null)
		{
			return;
		}
		client.setVarcStrValue(VarClientID.NOTIFICATION_TITLE, spoofedNotificationTitle);
		spoofedNotificationTitle = null;
	}

	/**
	 * Stands in for the Screenshot plugin's collection log screenshot that was skipped at raid end.
	 * With the game set to "chat message only" that plugin took its own from the chat line instead,
	 * so another one here would only be a duplicate.
	 */
	private void onReleasedPopupFullyOpen(String itemName)
	{
		if (client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM) == COLLECTION_NEW_ITEM_CHAT_ONLY)
		{
			return;
		}
		coxScreenshot.capture(itemName);
	}

	/**
	 * Dynamic children are toggled too - the frame is drawn as eight of them (its corners and edges),
	 * which keep painting on their own when only the parent is hidden.
	 */
	private void setNativePopupPaintHidden(boolean hidden)
	{
		for (int componentId : NATIVE_POPUP_PAINT_COMPONENTS)
		{
			Widget widget = client.getWidget(componentId);
			if (widget == null)
			{
				continue;
			}

			widget.setHidden(hidden);

			Widget[] children = widget.getDynamicChildren();
			if (children != null)
			{
				for (Widget child : children)
				{
					if (child != null)
					{
						child.setHidden(hidden);
					}
				}
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick gameTick)
	{
		if (collectionSetting == COLLECTION_SETTING_SYNCING)
		{
			collectionSetting = client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM);
			if (warnOnFirstTick)
			{
				warnOnFirstTick = false;
				warnIfGameSettingsMissing(missingGameSettings(collectionSetting));
				warnIfCoxCensorConflicts();
				warnIfLootTrackerDisabled();
			}
		}

		PreviewTier previewTier = config.previewTier();
		if (previewTier != previousPreviewTier)
		{
			// Dismiss whatever's showing/queued so the next state starts clean. A held preview item
			// also carries a stale notificationStartMillis, so its hold/fade timer (see
			// CollectionLogOverlay#advance) would otherwise resume from an unpredictable point.
			collectionLogOverlay.clear();
		}
		previousPreviewTier = previewTier;

		// Fires once when preview mode is enabled; the overlay then holds the item indefinitely (see
		// CollectionLogOverlay#advance), so this doesn't re-fire until preview is toggled or
		// switched. Same pipeline as "::clogtest", driven by config so any user can preview.
		if (previewTier != PreviewTier.NONE && collectionLogOverlay.isIdle())
		{
			if (previewTier == PreviewTier.RANDOM)
			{
				testRandomDatasetItems(1, false);
			}
			else
			{
				testTierPreviewItem(previewTier);
			}
		}
	}

	/**
	 * Releases popups held by the "delay CoX popups until chest" option. A held item is deliberately
	 * session-only: nothing re-shows it after a client restart, which is accepted rather than worth
	 * a logout-release path, since the chest is opened within a minute or two in practice.
	 */
	@Subscribe
	public void onWidgetLoaded(WidgetLoaded widgetLoaded)
	{
		for (int interfaceId : COX_LOOT_REVEAL_INTERFACES)
		{
			if (widgetLoaded.getGroupId() == interfaceId)
			{
				revealCoxLoot();
				return;
			}
		}
	}

	private void revealCoxLoot()
	{
		collectionLogOverlay.releaseHeld();
		coxChatCensor.reveal();
	}

	@Subscribe
	public void onChatMessage(ChatMessage chatMessage)
	{
		if (chatMessage.getType() != ChatMessageType.GAMEMESSAGE && chatMessage.getType() != ChatMessageType.SPAM)
		{
			return;
		}

		Matcher matcher = NEW_COLLECTION_LOG_ITEM.matcher(chatMessage.getMessage());
		if (matcher.matches())
		{
			String itemName = Text.removeTags(matcher.group(1));
			valuableDropTracker.onCollectionLogUnlock(itemName);
			handleNewCollectionLogItem(null, itemName, true);
		}
	}

	@Subscribe
	public void onCommandExecuted(CommandExecuted commandExecuted)
	{
		if (!TEST_COMMAND.equalsIgnoreCase(commandExecuted.getCommand()))
		{
			return;
		}

		String[] args = commandExecuted.getArguments();
		if (args.length == 0)
		{
			testRandomDatasetItems(1, true);
			return;
		}

		if (args.length == 1)
		{
			try
			{
				int count = Integer.parseInt(args[0]);
				if (count <= 0)
				{
					log.debug("Count must be positive.");
					return;
				}
				testRandomDatasetItems(count, true);
				return;
			}
			catch (NumberFormatException e)
			{
				// Not a count - fall through and treat it as an item name instead.
			}
		}

		// Every token is part of the item name, trailing digits included - the log is full of names
		// like "Saradomin page 1", and a trailing number was once read as a kill count override,
		// which silently truncated them to an item that doesn't exist.
		String itemName = String.join(" ", args);
		handleNewCollectionLogItem(null, itemName, true);
	}

	private void testRandomDatasetItems(int count, boolean holdCox)
	{
		List<Integer> itemIds = rarityResolver.randomItemIds(count);
		if (itemIds.isEmpty())
		{
			log.debug("No items available to test with - rarity dataset failed to load.");
			return;
		}
		if (itemIds.size() < count)
		{
			log.debug("Only {} distinct items available - showing all of them.", itemIds.size());
		}

		for (int itemId : itemIds)
		{
			int canonicalId = itemManager.canonicalize(itemId);
			String itemName = itemManager.getItemComposition(canonicalId).getName();
			handleNewCollectionLogItem(canonicalId, itemName, holdCox);
		}
	}

	private void testTierPreviewItem(PreviewTier tier)
	{
		Integer itemId = rarityResolver.randomItemIdForTier(tier);
		if (itemId == null)
		{
			log.debug("No {} tier items available to preview - rarity dataset failed to load, or no item of that tier exists.", tier);
			return;
		}

		int canonicalId = itemManager.canonicalize(itemId);
		String itemName = itemManager.getItemComposition(canonicalId).getName();
		// Preview never holds - the delay is about real loot, and a held preview would sit blank.
		handleNewCollectionLogItem(canonicalId, itemName, false);
	}

	private void handleNewCollectionLogItem(Integer knownItemId, String itemName, boolean holdCox)
	{
		if (knownItemId != null)
		{
			handleResolvedItem(knownItemId, itemName, "known", holdCox);
			return;
		}

		// Resolution is asynchronous - see ItemIdResolver.resolveIdByName javadoc.
		itemIdResolver.resolveIdByName(itemName, (itemId, source) -> handleResolvedItem(itemId, itemName, source.toString(), holdCox));
	}

	private void handleResolvedItem(int itemId, String itemName, String resolvedVia, boolean holdCox)
	{
		RarityResult result = rarityResolver.resolve(itemId, itemName);

		// Read now, right before display, rather than when the chat message first arrived -
		// resolution can be deferred by a tick or more (see ItemIdResolver).
		List<String> candidateSources = rarityResolver.tabsForItemName(itemName);
		KillCountTracker.RecentKill kill = killCountTracker.killCountFor(candidateSources);

		Integer killCount = kill != null ? kill.getKillCount() : null;
		KillCountKind killCountKind = kill != null ? kill.getKind() : null;
		String source = kill != null ? kill.getSource() : null;

		// The drop rate dataset's source names don't always agree with the kill count's source name
		// (e.g. Barrows' kill count source is "Barrows chest", but its drop rate source is "Chest
		// (Barrows)") - so a source-scoped miss falls back to the item-name-wide lookup rather than
		// giving up, same as when there's no known source at all.
		// The source-scoped lookup carries the " (max)" twin's rate too where there is one, so a
		// scaling drop shows both ends rather than just the base (see DropRateResolver.SourceRate).
		DropRateResolver.SourceRate sourceRate = source != null ? dropRateResolver.dropRateFor(source, itemName) : null;
		if (sourceRate == null)
		{
			sourceRate = dropRateResolver.soleSourceRate(itemName);
		}
		Double dropProbability = sourceRate != null && sourceRate.getMaxProbability() == null
			? sourceRate.getProbability()
			: null;
		// A drop from more than one tracked source has no single rate to show - collect every
		// candidate instead so the overlay can display them all (see CollectionLogOverlay).
		// A single source with a rate range lands here too, not just a drop from several sources -
		// both render as a range, so the overlay needs no notion of which case it is.
		List<DropRateResolver.SourceRate> ambiguousDropRates = dropProbability != null
			? List.of()
			: sourceRate != null ? List.of(sourceRate) : dropRateResolver.dropRatesByItemName(itemName);

		log.debug("New collection log item '{}' (id {}, resolved via {}) resolved to {} (kill count {} {}, drop probability {}, ambiguous rates {})",
			itemName, itemId, resolvedVia, result, killCount, killCountKind, dropProbability, ambiguousDropRates);

		boolean held = holdCox && config.delayCoxPopupUntilChest() && CoxLootParser.isUnique(itemName);

		collectionLogOverlay.enqueue(itemName, result.getItemId(), result.getTier(), result.getPrice(), result.isHighAlch(),
			result.getCompPercent(), killCount, killCountKind, source,
			kill != null ? kill.getSecondaryCount() : null, dropProbability, ambiguousDropRates, held);
	}

	private void handleValuableDrop(ValuableDropTracker.ValuableDrop drop)
	{
		String itemName = drop.getItemName();
		RarityResult result = rarityResolver.resolve(drop.getItemId(), itemName);
		// Tiered on the stack's value whatever the rarity basis - a drop has no completion to rank on.
		RarityTier tier = rarityResolver.tierForValue(drop.getValue());

		String lootSource = drop.getSource();
		KillCountTracker.RecentKill kill = lootSource != null ? killCountTracker.killCountFor(List.of(lootSource)) : null;
		DropRateResolver.SourceRate sourceRate = lootSource != null ? dropRateResolver.dropRateFor(lootSource, itemName) : null;
		Double dropProbability = sourceRate != null && sourceRate.getMaxProbability() == null
			? sourceRate.getProbability()
			: null;
		List<DropRateResolver.SourceRate> rangeRates = sourceRate != null && dropProbability == null
			? List.of(sourceRate)
			: List.of();

		log.debug("Valuable drop {} x '{}' (id {}) from {} worth {} -> {} (kill count {}, drop probability {})",
			drop.getQuantity(), itemName, drop.getItemId(), lootSource, drop.getValue(), tier,
			kill != null ? kill.getKillCount() : null, dropProbability);

		collectionLogOverlay.enqueueValuable(itemName, drop.getItemId(), drop.getQuantity(), tier, drop.getValue(),
			result.isHighAlch(), result.getCompPercent(),
			kill != null ? kill.getKillCount() : null, kill != null ? kill.getKind() : null,
			kill != null ? kill.getSource() : null, dropProbability, rangeRates);
	}

	@Provides
	CollectionLogPopupEnhancedConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(CollectionLogPopupEnhancedConfig.class);
	}
}
