package net.augustusnextgen.utils;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Desktop JavaSound clip player; GUI sounds use ClientSounds on Android. */
public class AudioClipPlayer {
   private float volume;
   private Clip clip;

   public void setVolume(float volume) {
      this.volume = Math.max(-79.0F, Math.min(20.0F, volume));
      if (this.clip != null && this.clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
         ((FloatControl) this.clip.getControl(FloatControl.Type.MASTER_GAIN)).setValue(this.volume);
      }
   }

   public void stop() {
      if (this.clip != null && this.clip.isActive()) {
         this.clip.stop();
      }
   }

   public void loop(int count) {
      if (this.clip != null) {
         this.clip.loop(count);
      }
   }

   public void playUrl(URL url, float volume) {
      try {
         this.open(AudioSystem.getAudioInputStream(url), volume);
      } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
         e.printStackTrace();
      }
   }

   public float getVolume() {
      return this.volume;
   }

   public boolean isPlaying() {
      return this.clip != null && this.clip.isActive();
   }

   public void start() {
      if (this.clip != null) {
         this.clip.start();
      }
   }

   public void playFile(File file, float volume) {
      try {
         this.open(AudioSystem.getAudioInputStream(file), volume);
      } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
         e.printStackTrace();
      }
   }

   private void open(javax.sound.sampled.AudioInputStream stream, float volume)
      throws LineUnavailableException, IOException {
      if (this.clip != null && this.clip.isActive()) {
         this.clip.stop();
      }
      this.clip = AudioSystem.getClip();
      this.clip.open(stream);
      this.clip.start();
      setVolume(volume);
   }
}
