package com.snakesteak.collectionlogpopupenhanced.sound;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.snakesteak.collectionlogpopupenhanced.CollectionLogPopupEnhancedConfig;
import com.snakesteak.collectionlogpopupenhanced.rarity.RarityTier;
import org.junit.Test;

public class SoundManagerTest
{
	private static CollectionLogPopupEnhancedConfig defaults()
	{
		CollectionLogPopupEnhancedConfig config = mock(CollectionLogPopupEnhancedConfig.class);
		when(config.soundEffectCommon()).thenReturn(SoundEffect.COMMON);
		when(config.soundEffectUncommon()).thenReturn(SoundEffect.UNCOMMON);
		when(config.soundEffectRare()).thenReturn(SoundEffect.RARE);
		when(config.soundEffectVeryRare()).thenReturn(SoundEffect.VERY_RARE);
		when(config.soundEffectPet()).thenReturn(SoundEffect.PET);
		return config;
	}

	@Test
	public void eachTierPlaysItsOwnSoundByDefault()
	{
		CollectionLogPopupEnhancedConfig config = defaults();
		assertEquals("common.wav", SoundManager.filenameFor(RarityTier.COMMON, config));
		assertEquals("uncommon.wav", SoundManager.filenameFor(RarityTier.UNCOMMON, config));
		assertEquals("rare.wav", SoundManager.filenameFor(RarityTier.RARE, config));
		assertEquals("very_rare.wav", SoundManager.filenameFor(RarityTier.VERY_RARE, config));
		assertEquals("pet.wav", SoundManager.filenameFor(RarityTier.PET, config));
	}

	@Test
	public void aTierPlaysTheSoundChosenForIt()
	{
		CollectionLogPopupEnhancedConfig config = defaults();
		when(config.soundEffectCommon()).thenReturn(SoundEffect.VERY_RARE);
		when(config.soundEffectPet()).thenReturn(SoundEffect.RARE);

		assertEquals("very_rare.wav", SoundManager.filenameFor(RarityTier.COMMON, config));
		assertEquals("rare.wav", SoundManager.filenameFor(RarityTier.PET, config));
		assertEquals("uncommon.wav", SoundManager.filenameFor(RarityTier.UNCOMMON, config));
	}
}
