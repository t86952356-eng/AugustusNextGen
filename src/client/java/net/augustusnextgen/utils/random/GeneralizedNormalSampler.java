package net.augustusnextgen.utils.random;

import java.util.random.RandomGenerator;

public class GeneralizedNormalSampler {
   private RandomGenerator randomGenerator;
   private double alpha;
   private double beta;
   private double stdDev;
   private GammaDistribution gammaDistribution;

   public void setStdDev(double d) {
      if (this.stdDev != d) {
         this.stdDev = d;
         this.alpha = computeAlpha(d, this.beta);
      }
   }

   public GeneralizedNormalSampler() {
       super();
      this.randomGenerator = new SecureRandomGeneratorAdapter();
      this.stdDev = 1.0;
      this.setBeta(1.0);
   }

   public void setBeta(double d) {
      if (this.beta != d) {
         this.beta = d;
         double d2 = 1.0 / d;
         double d3 = 1.0;
         this.gammaDistribution = new GammaDistribution(this.randomGenerator, d2, d3);
         this.alpha = computeAlpha(this.stdDev, d);
      }
   }

   public double sample(double d) {
      double d3 = Math.pow(this.gammaDistribution.sample(), 1.0 / this.beta);
      double d4 = this.randomGenerator.nextBoolean() ? 1.0 : -1.0;
      return d + this.alpha * d4 * d3;
   }

   private static double computeAlpha(double d, double d2) {
      double d3 = Gamma.gamma(1.0 / d2);
      double d4 = Gamma.gamma(3.0 / d2);
      return Math.sqrt(d * d * d3 / d4);
   }


   /** Gamma sampler equivalent to Commons Math's GammaDistribution(shape, scale). */
   private static final class GammaDistribution {
      private final RandomGenerator random;
      private final double shape;
      private final double scale;

      GammaDistribution(RandomGenerator random, double shape, double scale) {
         this.random = random;
         this.shape = shape;
         this.scale = scale;
      }

      double sample() {
         if (this.shape < 1.0) {
            double u = this.random.nextDouble();
            while (u <= 0.0) {
               u = this.random.nextDouble();
            }
            return sampleGamma(this.shape + 1.0) * Math.pow(u, 1.0 / this.shape) * this.scale;
         }
         return sampleGamma(this.shape) * this.scale;
      }

      private double sampleGamma(double shape) {
         double d = shape - 1.0 / 3.0;
         double c = 1.0 / Math.sqrt(9.0 * d);
         while (true) {
            double x = this.random.nextGaussian();
            double v = 1.0 + c * x;
            if (v <= 0.0) {
               continue;
            }
            v = v * v * v;
            double u = this.random.nextDouble();
            if (u < 1.0 - 0.0331 * x * x * x * x
               || Math.log(u) < 0.5 * x * x + d * (1.0 - v + Math.log(v))) {
               return d * v;
            }
         }
      }
   }

   /** Lanczos gamma approximation for the positive arguments used here. */
   private static final class Gamma {
      private static final double[] COEFFICIENTS = {
         676.5203681218851, -1259.1392167224028, 771.32342877765313,
         -176.61502916214059, 12.507343278686905, -0.13857109526572012,
         9.9843695780195716e-6, 1.5056327351493116e-7
      };

      static double gamma(double value) {
         if (value < 0.5) {
            return Math.PI / (Math.sin(Math.PI * value) * gamma(1.0 - value));
         }
         value -= 1.0;
         double x = 0.99999999999980993;
         for (int i = 0; i < COEFFICIENTS.length; i++) {
            x += COEFFICIENTS[i] / (value + i + 1.0);
         }
         double t = value + COEFFICIENTS.length - 0.5;
         return Math.sqrt(2.0 * Math.PI) * Math.pow(t, value + 0.5) * Math.exp(-t) * x;
      }
   }
}
