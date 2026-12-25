package net.augustusnextgen.utils.file;

import java.util.Locale;
import net.augustusnextgen.AugustusNextGen;

public final class ClientPaths {
   public static final String CLIENT_DIR;

   static {
      CLIENT_DIR = ClientFileUtil.WORKING_DIR + AugustusNextGen.NAME.toLowerCase(Locale.ROOT);
   }

   private ClientPaths() {
   }

   public static void init() {
   }
}
