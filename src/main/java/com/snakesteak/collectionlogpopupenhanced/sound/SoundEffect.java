package com.snakesteak.collectionlogpopupenhanced.sound;

/**
 * One of the bundled sound effects, selectable per tier so any tier can play any tier's sound.
 * A same-named .wav in the custom sounds folder still replaces the bundled clip.
 */
public enum SoundEffect
{
	COMMON("Common", "common.wav"),
	UNCOMMON("Uncommon", "uncommon.wav"),
	RARE("Rare", "rare.wav"),
	VERY_RARE("Very rare", "very_rare.wav"),
	PET("Pet", "pet.wav");

	private final String label;
	private final String filename;

	SoundEffect(String label, String filename)
	{
		this.label = label;
		this.filename = filename;
	}

	public String getFilename()
	{
		return filename;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
