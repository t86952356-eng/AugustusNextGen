package net.augustusnextgen.utils.random;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

public class SecureRandomGeneratorAdapter extends SecureRandom implements RandomGenerator {
   public void setSeed(int[] ints) {
   }

   public void setSeed(int n) {
   }
}
