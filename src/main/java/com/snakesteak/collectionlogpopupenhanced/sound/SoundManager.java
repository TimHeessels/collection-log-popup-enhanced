package com.snakesteak.collectionlogpopupenhanced.sound;

import com.snakesteak.collectionlogpopupenhanced.CollectionLogPopupEnhancedConfig;
import com.snakesteak.collectionlogpopupenhanced.rarity.RarityTier;
import java.io.File;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.RuneLite;
import net.runelite.client.audio.AudioPlayer;

/**
 * Plays a short sound effect when a new collection log item is detected, one clip per
 * {@link RarityTier} - the same tier-cue approach other RuneLite audio plugins use, built on the
 * client's shared {@link AudioPlayer} rather than a plugin-owned audio line.
 *
 * <p>Each tier plays the {@link SoundEffect} chosen for it in the config (its own by default).
 *
 * <p>Users can override any bundled clip by placing a same-named .wav in
 * {@link #SOUNDS_DIR}, mirroring the override pattern core's own Notifier uses for the
 * notification sound.
 *
 * <p>Volume is configured per tier and applied as a playback gain rather than baked into the
 * clips, so a tier's slider governs its override .wav just as it does the bundled one.
 */
@Slf4j
@Singleton
public class SoundManager
{
	private static final File SOUNDS_DIR = new File(RuneLite.RUNELITE_DIR, "collection-log-popup-enhanced/sounds");
	private final AudioPlayer audioPlayer;
	private final CollectionLogPopupEnhancedConfig config;
	private final ScheduledExecutorService executor;

	@Inject
	public SoundManager(AudioPlayer audioPlayer, CollectionLogPopupEnhancedConfig config, ScheduledExecutorService executor)
	{
		this.audioPlayer = audioPlayer;
		this.config = config;
		this.executor = executor;

		if (!SOUNDS_DIR.mkdirs() && !SOUNDS_DIR.isDirectory())
		{
			log.warn("Failed to create custom sounds directory {}", SOUNDS_DIR);
		}
	}

	public void play(RarityTier tier)
	{
		int volume = volume(tier);
		if (!isEnabled(tier) || volume <= 0)
		{
			return;
		}

		playAsync(tier, volume);
	}

	/**
	 * Plays a tier's sound even when that tier's audio is switched off, so a newly chosen sound can be
	 * heard from the config panel. Still silent at volume 0.
	 */
	public void preview(RarityTier tier)
	{
		int volume = volume(tier);
		if (volume > 0)
		{
			playAsync(tier, volume);
		}
	}

	private void playAsync(RarityTier tier, int volume)
	{
		String filename = filenameFor(tier, config);
		float gain = gain(volume);
		// Called from the overlay's render; AudioPlayer reads the file and opens the line synchronously.
		executor.execute(() -> playNow(tier, filename, gain));
	}

	/** The .wav a tier plays: the sound chosen for it in the config, by its bundled filename. */
	static String filenameFor(RarityTier tier, CollectionLogPopupEnhancedConfig config)
	{
		return effect(tier, config).getFilename();
	}

	private static SoundEffect effect(RarityTier tier, CollectionLogPopupEnhancedConfig config)
	{
		switch (tier)
		{
			case COMMON:
				return config.soundEffectCommon();
			case UNCOMMON:
				return config.soundEffectUncommon();
			case RARE:
				return config.soundEffectRare();
			case VERY_RARE:
				return config.soundEffectVeryRare();
			case PET:
			default:
				return config.soundEffectPet();
		}
	}

	private void playNow(RarityTier tier, String filename, float gain)
	{
		try
		{
			File override = new File(SOUNDS_DIR, filename);
			if (override.isFile())
			{
				audioPlayer.play(override, gain);
				return;
			}

			String resource = "/sounds/" + filename;
			if (SoundManager.class.getResource(resource) == null)
			{
				log.debug("No sound bundled for tier {} ({})", tier, resource);
				return;
			}

			audioPlayer.play(SoundManager.class, resource, gain);
		}
		catch (Exception e)
		{
			log.warn("Failed to play {} sound", tier, e);
		}
	}

	// AudioPlayer's gain is a dB attenuation from the clip's mastered volume (0 dB = unchanged),
	// not a 0-1 linear multiplier, so the linear 0-100 config slider is log-scaled to match.
	private static float gain(int volumePercent)
	{
		return 20f * (float) Math.log10(Math.min(100, volumePercent) / 100f);
	}

	private boolean isEnabled(RarityTier tier)
	{
		switch (tier)
		{
			case COMMON:
				return config.soundEnabledCommon();
			case UNCOMMON:
				return config.soundEnabledUncommon();
			case RARE:
				return config.soundEnabledRare();
			case VERY_RARE:
				return config.soundEnabledVeryRare();
			case PET:
				return config.soundEnabledPet();
			default:
				return false;
		}
	}

	private int volume(RarityTier tier)
	{
		switch (tier)
		{
			case COMMON:
				return config.soundVolumeCommon();
			case UNCOMMON:
				return config.soundVolumeUncommon();
			case RARE:
				return config.soundVolumeRare();
			case VERY_RARE:
				return config.soundVolumeVeryRare();
			case PET:
				return config.soundVolumePet();
			default:
				return 0;
		}
	}
}
