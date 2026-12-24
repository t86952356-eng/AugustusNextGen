package net.augustusnextgen.settings;

import java.util.ArrayList;
import net.augustusnextgen.modules.Module;

/**
 * Lean port of Augustus' SettingGroup: a setting that owns child settings,
 * supports expansion and cascading visibility (used by the NewGUI rows).
 */
public class SettingGroup extends Setting {

   private final ArrayList children = new ArrayList();
   private final ArrayList visibleChildren = new ArrayList();
   private int visibleChildCount;
   private boolean expanded;
   private float labelWidth = -1.0F;
   private int maxChildWidth;

   public SettingGroup(Module module, String str) {
      this(module, str, false, null);
   }

   public SettingGroup(Module module, String str, SettingGroup group) {
      super(module, group, str + "Groupygroupy");
      this.init(module, str, false, group);
   }

   public SettingGroup(Module module, String str, boolean flag) {
      super(module, null, str + "Groupygroupy");
      this.init(module, str, flag, null);
   }

   public SettingGroup(Module module, String str, boolean flag, SettingGroup group) {
      super(module, group, str + "Groupygroupy");
      this.init(module, str, flag, group);
   }

   private void init(Module module, String str, boolean flag, SettingGroup group) {
      this.withDisplayName(str);
      this.expanded = flag;
      if (module != null) {
         ArrayList list = group != null ? group.getChildren() : module.getSettings();
         list.removeIf(obj -> obj instanceof Setting && ((Setting)obj).getName().equals(this.getName()));
         list.add(this);
      }
   }

   @Override
   public void resetToDefault() {
      for (Object object : this.children) {
         if (object instanceof Setting) {
            ((Setting)object).resetToDefault();
         }
      }
   }

   @Override
   public SettingGroup visibleWhen(SettingVisibilityCondition condition) {
      super.visibleWhen(condition);
      return this;
   }

   @Override
   public SettingGroup withVisibility(SettingVisibilityCondition condition) {
      super.withVisibility(condition);
      return this;
   }

   public ArrayList getChildren() {
      return this.children;
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   public void setExpanded(boolean expanded) {
      this.expanded = expanded;
   }

   public boolean hasVisibleChildren() {
      return this.visibleChildCount != 0;
   }

   public ArrayList getVisibleChildren() {
      return this.visibleChildren;
   }

   public int getMaxChildWidth() {
      return this.maxChildWidth;
   }

   @Override
   public void updateVisibility() {
      super.updateVisibility();
      this.visibleChildCount = 0;
      for (Object object : this.children) {
         if (!(object instanceof Setting)) {
            continue;
         }
         Setting setting = (Setting)object;
         setting.setCachedVisible(setting.isVisible());
         if (setting.isVisible() && setting.isCachedVisible()) {
            if (this.visibleChildren.size() <= this.visibleChildCount) {
               this.visibleChildren.add(setting);
            } else {
               this.visibleChildren.set(this.visibleChildCount, setting);
            }
            this.visibleChildCount++;
         }
      }
      for (Object object : this.children) {
         if (object instanceof Setting) {
            ((Setting)object).updateVisibility();
         }
      }
   }

   @Override
   public void randomize() {
      for (Object object : this.children) {
         if (object instanceof Setting) {
            ((Setting)object).randomize();
         }
      }
   }
}
