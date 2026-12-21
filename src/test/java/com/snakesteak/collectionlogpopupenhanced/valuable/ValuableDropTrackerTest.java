package com.snakesteak.collectionlogpopupenhanced.valuable;

import com.snakesteak.collectionlogpopupenhanced.CollectionLogPopupEnhancedConfig;
import com.snakesteak.collectionlogpopupenhanced.rarity.ValueTiers;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.http.api.loottracker.LootRecordType;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ValuableDropTrackerTest
{
	private static final int TWISTED_BOW = 20997;
	private static final int TWISTED_BOW_NOTED = 20998;
	private static final int EYE_OF_AYAK = 31115;
	private static final int DEATH_RUNE = 560;

	private Client client;
	private ItemManager itemManager;
	private ValuableDropTracker tracker;
	private final List<ValuableDropTracker.ValuableDrop> shown = new ArrayList<>();
	private int tick;
	private boolean enabled = true;

	@Before
	public void before()
	{
		client = mock(Client.class);
		when(client.getTickCount()).thenAnswer(invocation -> tick);
		itemManager = mock(ItemManager.class);
		when(itemManager.canonicalize(anyInt())).thenAnswer(invocation -> invocation.getArgument(0));
		when(itemManager.canonicalize(TWISTED_BOW_NOTED)).thenReturn(TWISTED_BOW);
		item(TWISTED_BOW, "Twisted bow", 1_500_000_000);
		item(EYE_OF_AYAK, "Eye of Ayak", 30_000_000);
		item(DEATH_RUNE, "Death rune", 200);
		item(ItemID.COINS, "Coins", 1);

		CollectionLogPopupEnhancedConfig config = new CollectionLogPopupEnhancedConfig()
		{
			@Override
			public boolean valuableDropPopups()
			{
				return enabled;
			}
		};
		ValueTiers valueTiers = new ValueTiers(mock(ConfigManager.class), config);
		tracker = new ValuableDropTracker(client, itemManager, valueTiers, config);
		tracker.setListener(shown::add);
	}

	private void item(int id, String name, long price)
	{
		ItemComposition composition = mock(ItemComposition.class);
		when(composition.getName()).thenReturn(name);
		when(itemManager.getItemComposition(id)).thenReturn(composition);
		when(itemManager.getItemPrice(id)).thenReturn(price);
	}

	private void loot(ItemStack... items)
	{
		tracker.onLootReceived(new LootReceived("Great Olm", 0, LootRecordType.EVENT, List.of(items), 1, null));
	}

	private void advanceTicks(int ticks)
	{
		for (int i = 0; i < ticks; i++)
		{
			tick++;
			tracker.onGameTick(new GameTick());
		}
	}

	@Test
	public void valuableLootIsShownAfterTheBuffer()
	{
		loot(new ItemStack(TWISTED_BOW, 1));
		advanceTicks(ValuableDropTracker.FLUSH_AFTER_TICKS - 1);
		assertTrue(shown.isEmpty());
		advanceTicks(1);
		assertEquals(1, shown.size());
		assertEquals("Twisted bow", shown.get(0).getItemName());
		assertEquals("Great Olm", shown.get(0).getSource());
	}

	@Test
	public void clogLineBeforeLootSuppressesIt()
	{
		tracker.onCollectionLogUnlock("Twisted bow");
		loot(new ItemStack(TWISTED_BOW, 1));
		advanceTicks(5);
		assertTrue(shown.isEmpty());
	}

	@Test
	public void clogLineAfterLootCancelsThePendingPopup()
	{
		loot(new ItemStack(TWISTED_BOW, 1));
		advanceTicks(1);
		tracker.onCollectionLogUnlock("Twisted bow");
		advanceTicks(5);
		assertTrue(shown.isEmpty());
	}

	@Test
	public void unlockWaitsForAChestOpenedMuchLater()
	{
		tracker.onCollectionLogUnlock("Twisted bow");
		advanceTicks(500);
		loot(new ItemStack(TWISTED_BOW, 1));
		advanceTicks(5);
		assertTrue(shown.isEmpty());
	}

	@Test
	public void anUnlockIsConsumedOnlyOnce()
	{
		tracker.onCollectionLogUnlock("Twisted bow");
		loot(new ItemStack(TWISTED_BOW, 1));
		advanceTicks(5);
		loot(new ItemStack(TWISTED_BOW, 1));
		advanceTicks(5);
		assertEquals(1, shown.size());
	}

	@Test
	public void unchargedSlotNameMatchesThePlainItem()
	{
		tracker.onCollectionLogUnlock("Eye of Ayak (uncharged)");
		loot(new ItemStack(EYE_OF_AYAK, 1));
		advanceTicks(5);
		assertTrue(shown.isEmpty());
	}

	@Test
	public void belowTheMinimumTierIsIgnored()
	{
		loot(new ItemStack(DEATH_RUNE, 100));
		advanceTicks(5);
		assertTrue(shown.isEmpty());
	}

	@Test
	public void stackValueCountsAndNotedStacksMerge()
	{
		loot(new ItemStack(DEATH_RUNE, 3000), new ItemStack(DEATH_RUNE, 2000), new ItemStack(TWISTED_BOW_NOTED, 1));
		advanceTicks(5);
		assertEquals(2, shown.size());
		assertEquals(5000, shown.get(0).getQuantity());
		assertEquals(1_000_000, shown.get(0).getValue());
		assertEquals(TWISTED_BOW, shown.get(1).getItemId());
	}

	@Test
	public void coinsAreNeverShown()
	{
		loot(new ItemStack(ItemID.COINS, 50_000_000));
		advanceTicks(5);
		assertTrue(shown.isEmpty());
	}

	@Test
	public void disabledStillConsumesUnlocks()
	{
		enabled = false;
		tracker.onCollectionLogUnlock("Twisted bow");
		loot(new ItemStack(TWISTED_BOW, 1));
		enabled = true;
		loot(new ItemStack(TWISTED_BOW, 1));
		advanceTicks(5);
		assertEquals(1, shown.size());
	}
}
