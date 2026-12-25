package net.augustusnextgen.modules;

import java.awt.Color;
import java.util.ArrayList;
import net.augustusnextgen.settings.Setting;
import net.minecraft.client.Minecraft;

/**
 * Lean port of Augustus' Module (the829-line original is config/event/
 * animation heavy). Keeps the exact API surface the ported NewGUI and
 * settings use: name/description/category, toggle state + listeners,
 * settings list, suffix, toggle-sound flag and the onEnable/onDisable/
 * onTick hooks (wired to Fabric client ticks in a later step).
 */
public abstract class Module extends AbstractFeature {

   protected Minecraft mc = Minecraft.getInstance();

   private String name;
   private String description = "";
   private Color color = Color.GREEN;
   private Categorys categorys;
   private boolean toggled;
   private String suffix = "";
   private boolean toggleSoundEnabled = true;
   private final ArrayList settings = new ArrayList();
   private final ArrayList toggleListeners = new ArrayList();

   public Module(String str) {
      this(str, str, Color.GREEN, Categorys.MISC);
   }

   public Module(String str, String str2, Color color2, Categorys categorys2) {
      super(null, str);
      this.name = str;
      this.color = color2;
      this.categorys = categorys2;
   }

   public Module(String str, String str2, boolean hidden, Color color2, Categorys categorys2) {
      this(str, str2, color2, categorys2);
   }

   public String getModuleName() {
      return this.name;
   }

   public void setName(String str) {
      this.name = str;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String str) {
      this.description = str;
   }

   public Categorys getCategorys() {
      return this.categorys;
   }

   public Color getColor() {
      return this.color;
   }

   public void setColor(Color color) {
      this.color = color;
   }

   public ArrayList getSettings() {
      return this.settings;
   }

   public boolean isToggled() {
      return this.toggled;
   }

   public void toggle() {
      this.toggle(!this.toggled);
   }

   /** Sets the requested toggle state and fires hooks/listeners when it changes. */
   public void toggle(boolean flag) {
      if (this.toggled == flag) {
         return;
      }
      this.toggled = flag;
      if (this.toggled) {
         this.onEnable();
      } else {
         this.onDisable();
      }
      for (Object listener : this.toggleListeners) {
         ((ModuleToggleListener)listener).onModuleToggled(this.toggled);
      }
   }

   /** Sets the toggle state explicitly without firing hooks when unchanged. */
   public void setToggled(boolean value) {
      if (this.toggled == value) {
         return;
      }
      this.toggle(value);
   }

   public void setEnabled(boolean value) {
      this.setToggled(value);
   }

   public String getSuffix() {
      return this.suffix;
   }

   public void setSuffix(String suffix) {
      this.suffix = suffix == null ? "" : suffix;
   }

   public ArrayList getToggleListeners() {
      return this.toggleListeners;
   }

   public void addToggleListener(ModuleToggleListener listener) {
      if (listener != null && !this.toggleListeners.contains(listener)) {
         this.toggleListeners.add(listener);
      }
   }

   public void setToggleSoundEnabled(boolean toggleSoundEnabled) {
      this.toggleSoundEnabled = toggleSoundEnabled;
   }

   public boolean isToggleSoundEnabled() {
      return this.toggleSoundEnabled;
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   /** Called every client tick while the module is enabled. */
   public void onTick() {
   }

   /** Called after this module's rotation has been sent by RotationController. */
   public void onRotationApplied() {
   }
}
