package net.augustusnextgen.settings;

public interface SelectableOption {
   boolean isSelected();

   default boolean isVisible() {
      return true;
   }

   void setSelected(boolean selected);

   String getName();
}
