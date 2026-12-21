package com.snakesteak.collectionlogpopupenhanced.valuable;

import com.snakesteak.collectionlogpopupenhanced.CollectionLogPopupEnhancedConfig;
import com.snakesteak.collectionlogpopupenhanced.CollectionLogSlotNames;
import com.snakesteak.collectionlogpopupenhanced.rarity.ValueTiers;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Setter;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.loottracker.LootReceived;

/**
 * Picks valuable items out of Loot Tracker's loot events, leaving out any that a collection log
 * unlock already announced.
 */
@Slf4j
@Singleton
public class ValuableDropTracker
{
	// Long enough for a clog line that arrives after its own loot event to still cancel it.
	static final int FLUSH_AFTER_TICKS = 2;

	private final Client client;
	private final ItemManager itemManager;
	private final ValueTiers valueTiers;
	private final CollectionLogPopupEnhancedConfig config;

	private final List<Pending> pending = new ArrayList<>();
	// Clog unlocks whose loot event has not arrived yet. Consumed once each, never timed out.
	private final List<String> unlockedAwaitingLoot = new ArrayList<>();

	@Setter
	private Consumer<ValuableDrop> listener;

	@Inject
	public ValuableDropTracker(Client client, ItemManager itemManager, ValueTiers valueTiers, CollectionLogPopupEnhancedConfig config)
	{
		this.client = client;
		this.itemManager = itemManager;
		this.valueTiers = valueTiers;
		this.config = config;
	}

	public void reset()
	{
		pending.clear();
		unlockedAwaitingLoot.clear();
	}

	/**
	 * Called for every real collection log unlock line, whether or not valuable drops are enabled -
	 * so turning the option on mid-raid can't pop a CoX purple up a second time at the chest.
	 */
	public void onCollectionLogUnlock(String slotName)
	{
		for (Iterator<Pending> it = pending.iterator(); it.hasNext(); )
		{
			Pending candidate = it.next();
			if (sameItem(slotName, candidate.drop.getItemName()))
			{
				it.remove();
				log.debug("Clog unlock '{}' arrived after its loot event, valuable popup dropped", slotName);
				return;
			}
		}
		unlockedAwaitingLoot.add(slotName);
	}

	@Subscribe
	public void onLootReceived(LootReceived lootReceived)
	{
		// Merged by canonical id: a noted drop and its unnoted twin are one item, and one source can
		// list the same item in several stacks.
		Map<Integer, Long> quantities = new LinkedHashMap<>();
		for (ItemStack stack : lootReceived.getItems())
		{
			int id = itemManager.canonicalize(stack.getId());
			if (id == ItemID.COINS || stack.getQuantity() <= 0)
			{
				continue;
			}
			quantities.merge(id, (long) stack.getQuantity(), Long::sum);
		}

		for (Map.Entry<Integer, Long> entry : quantities.entrySet())
		{
			int id = entry.getKey();
			String name = itemManager.getItemComposition(id).getName();
			if (consumeUnlock(name))
			{
				log.debug("Loot '{}' from {} is a clog unlock already shown, no valuable popup", name, lootReceived.getName());
				continue;
			}

			if (!config.valuableDropPopups())
			{
				continue;
			}

			long quantity = entry.getValue();
			long value = unitPrice(id) * quantity;
			if (value < valueTiers.groundItemsPrice(config.valuableDropMinTier()))
			{
				continue;
			}

			ValuableDrop drop = new ValuableDrop(id, name, (int) Math.min(Integer.MAX_VALUE, quantity), value, lootReceived.getName());
			pending.add(new Pending(drop, client.getTickCount()));
		}
	}

	@Subscribe
	public void onGameTick(GameTick gameTick)
	{
		int now = client.getTickCount();
		for (Iterator<Pending> it = pending.iterator(); it.hasNext(); )
		{
			Pending candidate = it.next();
			if (now - candidate.arrivalTick < FLUSH_AFTER_TICKS)
			{
				continue;
			}
			it.remove();
			if (listener != null && config.valuableDropPopups())
			{
				listener.accept(candidate.drop);
			}
		}
	}

	// Cleared on logout, not on hop: a hop keeps the same character and its unclaimed raid chest.
	@Subscribe
	public void onGameStateChanged(GameStateChanged gameStateChanged)
	{
		GameState state = gameStateChanged.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.CONNECTION_LOST)
		{
			reset();
		}
	}

	private boolean consumeUnlock(String itemName)
	{
		for (Iterator<String> it = unlockedAwaitingLoot.iterator(); it.hasNext(); )
		{
			if (sameItem(it.next(), itemName))
			{
				it.remove();
				return true;
			}
		}
		return false;
	}

	// The slot name can carry " (uncharged)" where the item itself does not - Eye of Ayak.
	static boolean sameItem(String slotName, String itemName)
	{
		if (slotName.equalsIgnoreCase(itemName))
		{
			return true;
		}
		String datasetName = CollectionLogSlotNames.datasetNameOrNull(slotName);
		return datasetName != null && datasetName.equalsIgnoreCase(itemName);
	}

	/**
	 * GE price, falling back to high alch for an item with none - same rule as the rarity tiers.
	 */
	private long unitPrice(int itemId)
	{
		long gePrice = itemManager.getItemPrice(itemId);
		return gePrice > 0 ? gePrice : itemManager.getItemComposition(itemId).getHaPrice();
	}

	@Value
	public static class ValuableDrop
	{
		int itemId;
		String itemName;
		int quantity;
		long value;
		String source;
	}

	@Value
	private static class Pending
	{
		ValuableDrop drop;
		int arrivalTick;
	}
}
