package com.snakesteak.collectionlogpopupenhanced.rarity;

import com.snakesteak.collectionlogpopupenhanced.CollectionLogPopupEnhancedConfig;
import java.util.Arrays;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;

/**
 * The gp cutoffs for value tiers: the Ground Items plugin's, or this plugin's own when that is off.
 */
@Singleton
public class ValueTiers
{
	private final ConfigManager configManager;
	private final CollectionLogPopupEnhancedConfig config;

	@Inject
	public ValueTiers(ConfigManager configManager, CollectionLogPopupEnhancedConfig config)
	{
		this.configManager = configManager;
		this.config = config;
	}

	/**
	 * The three cutoffs as {uncommon, rare, veryRare}, clamped non-negative and sorted ascending - a
	 * user who types Rare=5m and Very rare=1m still gets monotonic tiers instead of a band that can
	 * never be reached. Read on every call, so an edited threshold applies to the next popup.
	 */
	public int[] clogThresholds()
	{
		int[] thresholds = config.useGroundItemsValueTiers()
			? new int[]{
				groundItemsPrice(GroundItemsTier.MEDIUM),
				groundItemsPrice(GroundItemsTier.HIGH),
				groundItemsPrice(GroundItemsTier.INSANE),
			}
			: new int[]{
				config.valueUncommonThreshold(),
				config.valueRareThreshold(),
				config.valueVeryRareThreshold(),
			};
		for (int i = 0; i < thresholds.length; i++)
		{
			thresholds[i] = Math.max(0, thresholds[i]);
		}
		Arrays.sort(thresholds);
		return thresholds;
	}

	/**
	 * @return the Ground Items price for {@code tier}, or that plugin's default where the user never
	 *         set one - an unset key reads null rather than the default.
	 */
	public int groundItemsPrice(GroundItemsTier tier)
	{
		Integer price = configManager.getConfiguration(GroundItemsTier.CONFIG_GROUP, tier.getPriceKey(), Integer.class);
		return price != null ? Math.max(0, price) : tier.getDefaultPrice();
	}
}
