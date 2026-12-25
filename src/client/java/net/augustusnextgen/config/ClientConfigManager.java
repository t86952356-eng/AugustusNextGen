package net.augustusnextgen.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.IdentityHashMap;
import java.util.Map;
import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.ClientManagers;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.settings.BooleanValue;
import net.augustusnextgen.settings.ColorSetting;
import net.augustusnextgen.settings.DoubleValue;
import net.augustusnextgen.settings.KeybindSetting;
import net.augustusnextgen.settings.MultiModeSetting;
import net.augustusnextgen.settings.RangeSetting;
import net.augustusnextgen.settings.Setting;
import net.augustusnextgen.settings.SettingChangeListener;
import net.augustusnextgen.settings.SettingGroup;
import net.augustusnextgen.settings.StringValue;
import net.augustusnextgen.settings.TextInputSetting;
import net.augustusnextgen.utils.file.ClientPaths;

/**
 * Client-owned JSON persistence for module switches and their settings.
 *
 * This deliberately uses the NextGen module/setting objects rather than the
 * legacy Augustus config files. Unknown settings are ignored on load so a
 * newer or older client can still open a config written by another version.
 */
public final class ClientConfigManager {
   private static final String FILE_NAME = "config.json";
   private final Map<Setting, Boolean> watchedSettings = new IdentityHashMap<>();
   private boolean initialized;
   private boolean loading;

   public synchronized void init() {
      if (this.initialized) {
         return;
      }
      this.initialized = true;
      this.load();
      for (Object object : ClientManagers.moduleManager.getModules()) {
         if (object instanceof Module module) {
            this.watchModule(module);
         }
      }
      AugustusNextGen.LOGGER.info("Client config ready: {}", this.getConfigPath());
   }

   public Path getConfigPath() {
      return Paths.get(ClientPaths.CLIENT_DIR).resolve(FILE_NAME);
   }

   /** Loads values without firing the persistence listeners installed by init. */
   public synchronized void load() {
      Path path = this.getConfigPath();
      if (!Files.isRegularFile(path)) {
         return;
      }
      this.loading = true;
      try (BufferedReader reader = Files.newBufferedReader(path)) {
         JsonObject root = ClientFileUtilGson.read(reader);
         if (root == null || !root.has("modules") || !root.get("modules").isJsonObject()) {
            return;
         }
         JsonObject modules = root.getAsJsonObject("modules");
         for (Object object : ClientManagers.moduleManager.getModules()) {
            if (!(object instanceof Module module)) {
               continue;
            }
            JsonElement moduleElement = modules.get(module.getModuleName());
            if (moduleElement == null || !moduleElement.isJsonObject()) {
               continue;
            }
            JsonObject moduleJson = moduleElement.getAsJsonObject();
            if (moduleJson.has("settings") && moduleJson.get("settings").isJsonObject()) {
               this.readSettings(module, moduleJson.getAsJsonObject("settings"));
            }
            if (moduleJson.has("enabled") && moduleJson.get("enabled").isJsonPrimitive()) {
               module.setToggled(moduleJson.get("enabled").getAsBoolean());
            }
         }
      } catch (Exception e) {
         AugustusNextGen.LOGGER.error("Could not load client config: {}", path, e);
      } finally {
         this.loading = false;
      }
   }

   /** Writes a complete snapshot using a temporary file and atomic rename when supported. */
   public synchronized void save() {
      if (this.loading) {
         return;
      }
      Path path = this.getConfigPath();
      Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
      JsonObject root = new JsonObject();
      root.addProperty("version", 1);
      JsonObject modules = new JsonObject();
      for (Object object : ClientManagers.moduleManager.getModules()) {
         if (object instanceof Module module) {
            modules.add(module.getModuleName(), this.writeModule(module));
         }
      }
      root.add("modules", modules);
      try {
         Files.createDirectories(path.getParent());
         try (BufferedWriter writer = Files.newBufferedWriter(temporary)) {
            ClientFileUtilGson.write(writer, root);
         }
         try {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException e) {
         AugustusNextGen.LOGGER.error("Could not save client config: {}", path, e);
         try {
            Files.deleteIfExists(temporary);
         } catch (IOException ignored) {
         }
      }
   }

   private JsonObject writeModule(Module module) {
      JsonObject result = new JsonObject();
      result.addProperty("enabled", module.isToggled());
      JsonObject settings = new JsonObject();
      for (Object object : module.getSettings()) {
         if (object instanceof Setting setting) {
            this.writeSetting(settings, setting);
         }
      }
      result.add("settings", settings);
      return result;
   }

   private void writeSetting(JsonObject parent, Setting setting) {
      JsonElement value = this.serializeSetting(setting);
      if (value != null) {
         parent.add(setting.getName(), value);
      }
   }

   private JsonElement serializeSetting(Setting setting) {
      if (setting instanceof SettingGroup group) {
         JsonObject result = new JsonObject();
         for (Object object : group.getChildren()) {
            if (object instanceof Setting child) {
               this.writeSetting(result, child);
            }
         }
         return result;
      }
      if (setting instanceof RangeSetting range) {
         JsonObject result = new JsonObject();
         result.addProperty("min", range.getMinValue());
         result.addProperty("max", range.getMaxValue());
         return result;
      }
      if (setting instanceof BooleanValue value) {
         return new JsonPrimitive(value.getValue());
      }
      if (setting instanceof DoubleValue value) {
         return new JsonPrimitive(value.getValue());
      }
      if (setting instanceof StringValue value) {
         return new JsonPrimitive(value.getSelectedValue());
      }
      if (setting instanceof KeybindSetting value) {
         return new JsonPrimitive(value.getKeyCode());
      }
      if (setting instanceof TextInputSetting value) {
         return new JsonPrimitive(value.getValue());
      }
      if (setting instanceof ColorSetting value) {
         return new JsonPrimitive(value.getColorInt());
      }
      if (setting instanceof MultiModeSetting value) {
         JsonArray result = new JsonArray();
         for (boolean enabled : value.getEnabledStates()) {
            result.add(enabled);
         }
         return result;
      }
      return null;
   }

   private void readSettings(Module module, JsonObject values) {
      for (Object object : module.getSettings()) {
         if (object instanceof Setting setting) {
            this.readSetting(setting, values.get(setting.getName()));
         }
      }
   }

   private void readSetting(Setting setting, JsonElement value) {
      if (value == null || value.isJsonNull()) {
         return;
      }
      try {
         if (setting instanceof SettingGroup group && value.isJsonObject()) {
            for (Object object : group.getChildren()) {
               if (object instanceof Setting child) {
                  this.readSetting(child, value.getAsJsonObject().get(child.getName()));
               }
            }
         } else if (setting instanceof RangeSetting range && value.isJsonObject()) {
            JsonObject rangeJson = value.getAsJsonObject();
            if (rangeJson.has("min")) {
               range.setMinValue(rangeJson.get("min").getAsDouble());
            }
            if (rangeJson.has("max")) {
               range.setMaxValue(rangeJson.get("max").getAsDouble());
            }
         } else if (setting instanceof BooleanValue bool && value.isJsonPrimitive()) {
            bool.setValue(value.getAsBoolean());
         } else if (setting instanceof DoubleValue number && value.isJsonPrimitive()) {
            number.setValue(value.getAsDouble());
         } else if (setting instanceof StringValue string && value.isJsonPrimitive()) {
            String selected = value.getAsString();
            String[] options = string.getOptions();
            if (options.length == 0 || java.util.Arrays.asList(options).contains(selected)) {
               string.setSelectedValue(selected);
            }
         } else if (setting instanceof KeybindSetting keybind && value.isJsonPrimitive()) {
            keybind.setKeyCode(value.getAsInt());
         } else if (setting instanceof TextInputSetting text && value.isJsonPrimitive()) {
            text.setValue(value.getAsString());
         } else if (setting instanceof ColorSetting color && value.isJsonPrimitive()) {
            color.setColorInt(value.getAsInt());
         } else if (setting instanceof MultiModeSetting multi && value.isJsonArray()) {
            JsonArray array = value.getAsJsonArray();
            for (int i = 0; i < array.size() && i < multi.getEnabledStates().length; i++) {
               multi.setEnabledState(i, array.get(i).getAsBoolean());
            }
         }
      } catch (Exception e) {
         AugustusNextGen.LOGGER.warn("Ignoring invalid client config value for {}.{}",
            setting.getParentModuleName(), setting.getName(), e);
      }
   }

   private void watchModule(Module module) {
      module.addToggleListener(flag -> this.save());
      for (Object object : module.getSettings()) {
         if (object instanceof Setting setting) {
            this.watchSetting(setting);
         }
      }
   }

   private void watchSetting(Setting setting) {
      if (this.watchedSettings.put(setting, Boolean.TRUE) != null) {
         return;
      }
      SettingChangeListener previous = setting.changeListener;
      setting.changeListener = () -> {
         try {
            if (previous != null) {
               previous.onChanged();
            }
         } finally {
            this.save();
         }
      };
      if (setting instanceof SettingGroup group) {
         for (Object object : group.getChildren()) {
            if (object instanceof Setting child) {
               this.watchSetting(child);
            }
         }
      } else if (setting instanceof RangeSetting range) {
         this.watchSetting(range.min);
         this.watchSetting(range.max);
      }
   }

   /** Small adapter keeps Gson usage in one place and avoids exposing a mutable Gson instance. */
   private static final class ClientFileUtilGson {
      private static JsonObject read(BufferedReader reader) {
         return net.augustusnextgen.utils.file.ClientFileUtil.GSON.fromJson(reader, JsonObject.class);
      }

      private static void write(BufferedWriter writer, JsonObject value) throws IOException {
         net.augustusnextgen.utils.file.ClientFileUtil.GSON.toJson(value, writer);
         writer.flush();
      }
   }
}
