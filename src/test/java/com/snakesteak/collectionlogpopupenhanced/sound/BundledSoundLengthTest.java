package com.snakesteak.collectionlogpopupenhanced.sound;

import static org.junit.Assert.assertTrue;
import java.io.BufferedInputStream;
import java.io.InputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.Test;

public class BundledSoundLengthTest
{
	private static final String[] BUNDLED_SOUNDS = {"common.wav", "uncommon.wav", "rare.wav", "very_rare.wav", "pet.wav"};

	// Java's Clip over the PulseAudio ALSA plugin (for example RuneLite run through the Bolt flatpak) stops after its
	// first one-second buffer when the clip is longer than one buffer but shorter than two, so a
	// 1.93 s sound played for about half a second. Clips of up to 1 s, or of 2 s and more, play in full.
	@Test
	public void noBundledSoundFallsInTheRangeThatGetsCutOff() throws Exception
	{
		for (String filename : BUNDLED_SOUNDS)
		{
			try (InputStream in = SoundManager.class.getResourceAsStream("/sounds/" + filename);
				AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in)))
			{
				double seconds = audio.getFrameLength() / audio.getFormat().getFrameRate();
				assertTrue(filename + " is " + seconds + " s", seconds <= 1.0 || seconds >= 2.0);
			}
		}
	}
}
