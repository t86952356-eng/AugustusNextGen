package net.augustusnextgen.utils.rotation;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Scanner;

public class RotationPatternManager {
   private final ArrayList patternDisplayNames;
   private final HashMap patternsByName = new HashMap();

   public RotationPatternManager(short s, int n, int n2) {
      this.patternDisplayNames = new ArrayList();
   }

   /** Loads only patterns whose resources are actually present in the mod jar. */
   public void loadDefaultPatterns() {
      loadDefaultPattern("heimgesuchtes");
      loadDefaultPattern("legitevening");
      loadDefaultPattern("noisetest2.2dr");
   }

   private void loadDefaultPattern(String name) {
      if (RotationPatternManager.class.getResource("/assets/rotationpatterns/" + name) != null) {
         loadPattern(name);
      }
   }

   private InputStream openPattern(String name) {
      return RotationPatternManager.class.getResourceAsStream("/assets/rotationpatterns/" + name);
   }

   public void loadPattern(String name) {
      InputStream stream = openPattern(name);
      if (stream == null) {
         throw new IllegalStateException("Missing rotation pattern resource: " + name);
      }
      ArrayList yawValues = new ArrayList();
      ArrayList pitchValues = new ArrayList();
      try (Scanner scanner = new Scanner(stream, StandardCharsets.UTF_8)) {
         while (scanner.hasNextLine()) {
            String line = scanner.nextLine();
            if (line.isEmpty()) {
               break;
            }
            yawValues.add(Double.parseDouble(line));
         }
         while (scanner.hasNextLine()) {
            String line = scanner.nextLine();
            if (line.isEmpty()) {
               break;
            }
            pitchValues.add(Double.parseDouble(line));
         }
      }
      this.patternsByName.put(name, new RotationPatternData(yawValues, pitchValues, name));
      this.patternDisplayNames.add(name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase());
   }

   public RotationPatternData getPattern(String name) {
      return (RotationPatternData) this.patternsByName.get(name.toLowerCase());
   }

   public ArrayList getPatternDisplayNames() {
      return this.patternDisplayNames;
   }
}
