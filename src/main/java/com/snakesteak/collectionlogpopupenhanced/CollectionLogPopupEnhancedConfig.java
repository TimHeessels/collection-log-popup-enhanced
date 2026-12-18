package com.snakesteak.collectionlogpopupenhanced;

import com.snakesteak.collectionlogpopupenhanced.cox.CoxChatCensorMode;
import com.snakesteak.collectionlogpopupenhanced.overlay.LeftPanelStat;
import com.snakesteak.collectionlogpopupenhanced.overlay.PanelLayout;
import com.snakesteak.collectionlogpopupenhanced.overlay.PanelStyle;
import com.snakesteak.collectionlogpopupenhanced.overlay.RarityEffectsLevel;
import com.snakesteak.collectionlogpopupenhanced.overlay.RightPanelStat;
import com.snakesteak.collectionlogpopupenhanced.overlay.TextRenderMode;
import com.snakesteak.collectionlogpopupenhanced.rarity.PreviewTier;
import com.snakesteak.collectionlogpopupenhanced.rarity.RarityBasis;
import com.snakesteak.collectionlogpopupenhanced.sound.SoundEffect;
import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup("collection-log-popup-enhanced")
public interface CollectionLogPopupEnhancedConfig extends Config
{
	@ConfigSection(
		name = "Preview",
		description = "Preview the popup without an unlock",
		position = 0
	)
	String previewSection = "previewSection";

	@ConfigSection(
		name = "Style",
		description = "Panel style and layout",
		position = 1
	)
	String styleSection = "styleSection";

	@ConfigSection(
		name = "Rarity",
		description = "How an item's rarity tier is decided",
		position = 7
	)
	String raritySection = "raritySection";

	@ConfigSection(
		name = "Custom value tiers",
		description = "Used when 'Use Ground Items value tiers' is off",
		position = 8,
		closedByDefault = true
	)
	String customValueTiersSection = "customValueTiersSection";

	@ConfigSection(
		name = "Statistics",
		description = "Statistics in the popup's bottom corners",
		position = 9
	)
	String overlaySection = "overlaySection";

	@ConfigSection(
		name = "Audio",
		description = "Sounds played on new unlocks",
		position = 2
	)
	String audioSection = "audioSection";

	@ConfigSection(
		name = "Appearance",
		description = "Tune to your liking",
		position = 3
	)
	String appearanceSection = "appearanceSection";

	@ConfigSection(
		name = "Panel colours (Colourful)",
		description = "Border and background colours",
		position = 4
	)
	String coloursSection = "coloursSection";

	@ConfigSection(
		name = "Custom tier colours",
		description = "Used when 'Use Ground Items colours' is off",
		position = 5,
		closedByDefault = true
	)
	String customColoursSection = "customColoursSection";

	@ConfigSection(
		name = "Text colours",
		description = "Caption and statistic text colours",
		position = 6
	)
	String textColoursSection = "textColoursSection";

	@ConfigSection(
		name = "Chambers of Xeric censor",
		description = "Hide CoX purples until the chest is opened",
		position = 10
	)
	String tweaksSection = "tweaksSection";

	@ConfigItem(
		keyName = "previewTier",
		name = "Preview popup",
		description = "Shows a random popup of the chosen tier",
		position = 0,
		section = previewSection
	)
	default PreviewTier previewTier()
	{
		return PreviewTier.NONE;
	}

	@ConfigItem(
		keyName = "rarityBasis",
		name = "Rarity based on",
		description = "Value, wiki comp%, or whichever rates higher",
		position = 0,
		section = raritySection
	)
	default RarityBasis rarityBasis()
	{
		return RarityBasis.COMBINATION;
	}

	@ConfigItem(
		keyName = "useGroundItemsValueTiers",
		name = "Use Ground Items value tiers",
		description = "Use Ground Items' medium/high/insane values as cutoffs",
		position = 1,
		section = raritySection
	)
	default boolean useGroundItemsValueTiers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "valueUncommonThreshold",
		name = "Uncommon at (gp)",
		description = "Minimum value for uncommon",
		position = 0,
		section = customValueTiersSection
	)
	default int valueUncommonThreshold()
	{
		return 100_000;
	}

	@ConfigItem(
		keyName = "valueRareThreshold",
		name = "Rare at (gp)",
		description = "Minimum value for rare",
		position = 1,
		section = customValueTiersSection
	)
	default int valueRareThreshold()
	{
		return 1_000_000;
	}

	@ConfigItem(
		keyName = "valueVeryRareThreshold",
		name = "Very rare at (gp)",
		description = "Minimum value for very rare",
		position = 2,
		section = customValueTiersSection
	)
	default int valueVeryRareThreshold()
	{
		return 10_000_000;
	}

	@ConfigItem(
		keyName = "leftPanelStat",
		name = "Left statistic",
		description = "Statistic in the bottom-left corner",
		position = 0,
		section = overlaySection
	)
	default LeftPanelStat leftPanelStat()
	{
		return LeftPanelStat.KILL_COUNT;
	}

	@ConfigItem(
		keyName = "rightPanelStat",
		name = "Right statistic",
		description = "Statistic in the bottom-right corner",
		position = 1,
		section = overlaySection
	)
	default RightPanelStat rightPanelStat()
	{
		return RightPanelStat.DROP_RATE;
	}

	@ConfigItem(
		keyName = "bulkUnlockSfx",
		name = "Bulk unlock SFX",
		description = "Play one sound when several items unlock at once",
		position = 0,
		section = audioSection
	)
	default boolean bulkUnlockSfx()
	{
		return false;
	}

	@ConfigItem(
		keyName = "soundEnabledCommon",
		name = "Play audio for common unlocks",
		description = "Play a sound on common unlocks",
		position = 1,
		section = audioSection
	)
	default boolean soundEnabledCommon()
	{
		return true;
	}

	@ConfigItem(
		keyName = "soundEffectCommon",
		name = "Common sound",
		description = "Which sound plays on common unlocks. A same-named .wav in the custom sounds folder replaces it.",
		position = 2,
		section = audioSection
	)
	default SoundEffect soundEffectCommon()
	{
		return SoundEffect.COMMON;
	}

	@Range(min = 0, max = 100)
	@ConfigItem(
		keyName = "soundVolumeCommon",
		name = "Common volume",
		description = "Common sound volume",
		position = 3,
		section = audioSection
	)
	default int soundVolumeCommon()
	{
		return 65;
	}

	@ConfigItem(
		keyName = "soundEnabledUncommon",
		name = "Play audio for uncommon unlocks",
		description = "Play a sound on uncommon unlocks",
		position = 4,
		section = audioSection
	)
	default boolean soundEnabledUncommon()
	{
		return true;
	}

	@ConfigItem(
		keyName = "soundEffectUncommon",
		name = "Uncommon sound",
		description = "Which sound plays on uncommon unlocks. A same-named .wav in the custom sounds folder replaces it.",
		position = 5,
		section = audioSection
	)
	default SoundEffect soundEffectUncommon()
	{
		return SoundEffect.UNCOMMON;
	}

	@Range(min = 0, max = 100)
	@ConfigItem(
		keyName = "soundVolumeUncommon",
		name = "Uncommon volume",
		description = "Uncommon sound volume",
		position = 6,
		section = audioSection
	)
	default int soundVolumeUncommon()
	{
		return 65;
	}

	@ConfigItem(
		keyName = "soundEnabledRare",
		name = "Play audio for rare unlocks",
		description = "Play a sound on rare unlocks",
		position = 7,
		section = audioSection
	)
	default boolean soundEnabledRare()
	{
		return true;
	}

	@ConfigItem(
		keyName = "soundEffectRare",
		name = "Rare sound",
		description = "Which sound plays on rare unlocks. A same-named .wav in the custom sounds folder replaces it.",
		position = 8,
		section = audioSection
	)
	default SoundEffect soundEffectRare()
	{
		return SoundEffect.RARE;
	}

	@Range(min = 0, max = 100)
	@ConfigItem(
		keyName = "soundVolumeRare",
		name = "Rare volume",
		description = "Rare sound volume",
		position = 9,
		section = audioSection
	)
	default int soundVolumeRare()
	{
		return 65;
	}

	@ConfigItem(
		keyName = "soundEnabledVeryRare",
		name = "Play audio for very rare unlocks",
		description = "Play a sound on very rare unlocks",
		position = 10,
		section = audioSection
	)
	default boolean soundEnabledVeryRare()
	{
		return true;
	}

	@ConfigItem(
		keyName = "soundEffectVeryRare",
		name = "Very rare sound",
		description = "Which sound plays on very rare unlocks. A same-named .wav in the custom sounds folder replaces it.",
		position = 11,
		section = audioSection
	)
	default SoundEffect soundEffectVeryRare()
	{
		return SoundEffect.VERY_RARE;
	}

	@Range(min = 0, max = 100)
	@ConfigItem(
		keyName = "soundVolumeVeryRare",
		name = "Very rare volume",
		description = "Very rare sound volume",
		position = 12,
		section = audioSection
	)
	default int soundVolumeVeryRare()
	{
		return 65;
	}

	@ConfigItem(
		keyName = "soundEnabledPet",
		name = "Play audio for pets",
		description = "Play a sound on new pets",
		position = 13,
		section = audioSection
	)
	default boolean soundEnabledPet()
	{
		return true;
	}

	@ConfigItem(
		keyName = "soundEffectPet",
		name = "Pet sound",
		description = "Which sound plays on new pets. A same-named .wav in the custom sounds folder replaces it.",
		position = 14,
		section = audioSection
	)
	default SoundEffect soundEffectPet()
	{
		return SoundEffect.PET;
	}

	@Range(min = 0, max = 100)
	@ConfigItem(
		keyName = "soundVolumePet",
		name = "Pet volume",
		description = "Pet sound volume",
		position = 15,
		section = audioSection
	)
	default int soundVolumePet()
	{
		return 65;
	}

	@ConfigItem(
		keyName = "showProgressBar",
		name = "Show progress bar",
		description = "Show overall collection log progress",
		position = 0,
		section = appearanceSection
	)
	default boolean showProgressBar()
	{
		return true;
	}

	@ConfigItem(
		keyName = "overlayDisplaySeconds",
		name = "Overlay display duration (seconds)",
		description = "How long each popup stays on screen",
		position = 1,
		section = appearanceSection
	)
	default int overlayDisplaySeconds()
	{
		return 6;
	}

	@Range(min = 50, max = 200)
	@ConfigItem(
		keyName = "overlayScalePercent",
		name = "Popup scale (%)",
		description = "Size of the popup",
		position = 2,
		section = appearanceSection
	)
	default int overlayScalePercent()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "textRenderMode",
		name = "Text rendering",
		description = "How popup text is rendered",
		position = 3,
		section = appearanceSection
	)
	default TextRenderMode textRenderMode()
	{
		return TextRenderMode.CRISP;
	}

	@Range(min = 0, max = 100)
	@ConfigItem(
		keyName = "backgroundOpacity",
		name = "Background opacity (%)",
		description = "Opacity of the panel body",
		position = 4,
		section = appearanceSection
	)
	default int backgroundOpacity()
	{
		return 100;
	}

	// Floored above 0 so the popup can never be made entirely invisible.
	@Range(min = 10, max = 100)
	@ConfigItem(
		keyName = "foregroundOpacity",
		name = "Border & text opacity (%)",
		description = "Opacity of the border, text and icon",
		position = 5,
		section = appearanceSection
	)
	default int foregroundOpacity()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "rarityEffectsLevel",
		name = "Rarity effects",
		description = "Effects that grow with rarity. Colourful style only",
		position = 6,
		section = appearanceSection
	)
	default RarityEffectsLevel rarityEffects()
	{
		return RarityEffectsLevel.SUBTLE;
	}

	@ConfigItem(
		keyName = "showRarityInCaption",
		name = "Show rarity in title",
		description = "Prefix the title with the tier, e.g. \"Rare Collection Log\"",
		position = 7,
		section = appearanceSection
	)
	default boolean showRarityInCaption()
	{
		return true;
	}

	@ConfigItem(
		keyName = "panelStyle",
		name = "Panel style",
		description = "Tinted by tier, plain OSRS art, or sound only",
		position = 0,
		section = styleSection
	)
	default PanelStyle panelStyle()
	{
		return PanelStyle.COLORFUL;
	}

	@ConfigItem(
		keyName = "panelLayout",
		name = "Layout",
		description = "Full panel with icon below, or one short panel",
		position = 1,
		section = styleSection
	)
	default PanelLayout panelLayout()
	{
		return PanelLayout.EXTENDED;
	}

	@ConfigItem(
		keyName = "useGroundItemsColours",
		name = "Use Ground Items colours",
		description = "Use Ground Items' low to insane colours. Pets keep theirs",
		position = 0,
		section = coloursSection
	)
	default boolean useGroundItemsColours()
	{
		return false;
	}

	@ConfigItem(
		keyName = "colourCommonTier",
		name = "Common",
		description = "Common tier panel colour",
		position = 0,
		section = customColoursSection
	)
	default Color colourCommonTier()
	{
		return new Color(0xFFFFFF);
	}

	@ConfigItem(
		keyName = "colourUncommonTier",
		name = "Uncommon",
		description = "Uncommon tier panel colour",
		position = 1,
		section = customColoursSection
	)
	default Color colourUncommonTier()
	{
		return new Color(0x1888C9);
	}

	@ConfigItem(
		keyName = "colourRareTier",
		name = "Rare",
		description = "Rare tier panel colour",
		position = 2,
		section = customColoursSection
	)
	default Color colourRareTier()
	{
		return new Color(0x8431A6);
	}

	@ConfigItem(
		keyName = "colourVeryRareTier",
		name = "Very rare",
		description = "Very rare tier panel colour",
		position = 3,
		section = customColoursSection
	)
	default Color colourVeryRareTier()
	{
		return new Color(0xB19F3B);
	}

	@ConfigItem(
		keyName = "colourPetTier",
		name = "Pet",
		description = "Panel colour for pets",
		position = 1,
		section = coloursSection
	)
	default Color colourPetTier()
	{
		return new Color(0xDC2367);
	}

	@Range(min = 10, max = 60)
	@ConfigItem(
		keyName = "backgroundDarkness",
		name = "Background darkness (%)",
		description = "Panel background darkness relative to its tier colour",
		position = 2,
		section = coloursSection
	)
	default int backgroundDarkness()
	{
		return 30;
	}

	@ConfigItem(
		keyName = "colourCaption",
		name = "Caption text",
		description = "Colour of the Collection Log title",
		position = 0,
		section = textColoursSection
	)
	default Color colourCaption()
	{
		return new Color(0xFF981F);
	}

	@ConfigItem(
		keyName = "colourStatLabel",
		name = "Statistic labels",
		description = "Colour of the bottom-corner statistic labels",
		position = 1,
		section = textColoursSection
	)
	default Color colourStatLabel()
	{
		return new Color(0xDCDCD6);
	}

	@ConfigItem(
		keyName = "colourStatValue",
		name = "Statistic values",
		description = "Colour of the bottom-corner statistic values",
		position = 2,
		section = textColoursSection
	)
	default Color colourStatValue()
	{
		return new Color(0xFFCD2D);
	}

	@ConfigItem(
		keyName = "delayCoxPopupUntilChest",
		name = "Delay CoX popups until chest",
		description = "Hold CoX purple popups and screenshots until the chest opens",
		position = 0,
		section = tweaksSection
	)
	default boolean delayCoxPopupUntilChest()
	{
		return false;
	}

	@ConfigItem(
		keyName = "coxChatCensor",
		name = "Chatbox censor",
		description = "Show CoX purples in chat as ??? until the chest opens",
		position = 1,
		section = tweaksSection
	)
	default CoxChatCensorMode coxChatCensor()
	{
		return CoxChatCensorMode.OFF;
	}
}
