package net.augustusnextgen.utils.audio;

import net.augustusnextgen.utils.ClientHoliday;
import net.augustusnextgen.utils.HolidayDetector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Sound identifiers and playback through Minecraft's modern sound manager. */
public final class ClientSounds {
   public static final Identifier AUGUSTUS_TEXTURE = id("buttonClick.ogg");
   public static final Identifier AUGUSTUS_TEXTURE2 = id("loginSuccessful.ogg");
   public static final Identifier AUGUSTUS_TEXTURE3 = id("welcome_to_augustus.ogg");
   public static final Identifier GUI_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "ui.button.click");
   public static final Identifier AUGUSTUS_TEXTURE4;
   public static final Identifier AUGUSTUS_TEXTURE5;
   public static final Identifier AUGUSTUS_TEXTURE6 = id("loginFailed.ogg");
   public static final Identifier AUGUSTUS_TEXTURE7 = id("alarm.ogg");
   public static final Identifier AUGUSTUS_TEXTURE8 = id("epsound.ogg");
   public static final Identifier AUGUSTUS_TEXTURE9 = id("levelup.ogg");
   public static final Identifier AUGUSTUS_TEXTURE10 = id("mlg/hitmarker.ogg");
   public static final Identifier AUGUSTUS_TEXTURE11;
   public static final Identifier AUGUSTUS_TEXTURE12 = id("knockknock.ogg");
   public static final Identifier AUGUSTUS_TEXTURE13;
   public static final Identifier AUGUSTUS_TEXTURE14 = id("jumpscare.ogg");

   static {
      boolean halloween = HolidayDetector.getCurrentHoliday() == ClientHoliday.HALLOWEEN;
      AUGUSTUS_TEXTURE4 = halloween ? id("halloweenToggleSound.ogg") : id("toggleSound.ogg");
      AUGUSTUS_TEXTURE11 = halloween ? id("halloweenToggleSound.ogg") : id("toggleSound2.ogg");
      AUGUSTUS_TEXTURE5 = halloween ? id("halloweenToggleSound.ogg") : id("enable.ogg");
      AUGUSTUS_TEXTURE13 = halloween ? id("halloweenToggleSound.ogg") : id("disable.ogg");
   }

   private ClientSounds() {
   }

   private static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("augustus", "sounds/" + path);
   }

   public static void playSound(Identifier location) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.getSoundManager() != null) {
         minecraft.getSoundManager().play(new SimpleSoundInstance(location, SoundSource.MASTER, 1.0F, 1.0F,
            RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
      }
   }
}
