package dev.obscuria.aquamirae.common.region;

import dev.obscuria.aquamirae.common.region.noise.FastNoiseLite;
import dev.obscuria.aquamirae.config.CommonConfig;
import net.minecraft.util.Mth;

/**
 * Deterministic spatial mask that limits Ice Maze generation to rare, organic
 * patches within eligible ocean biomes (e.g. deep_frozen_ocean), preventing
 * modded ocean overhauls (Tectonic, Terralith, Continents, Regions Unexplored)
 * from turning entire oceans into endless ice labyrinths.
 */
public final class IceMazeRegion {

    private static final int REGION_SEED = 0x4943454D; // "ICEM"
    private static final float BASE_FREQUENCY = 0.0012f;
    private static final float TRANSITION_WIDTH = 0.06f;
    private static final float CRACKED_ICE_MARGIN = 0.03f;

    private static final FastNoiseLite REGION_NOISE = createNoise();

    private IceMazeRegion() {}

    private static FastNoiseLite createNoise() {
        var noise = new FastNoiseLite(REGION_SEED);
        noise.SetNoiseType(FastNoiseLite.NoiseType.OpenSimplex2);
        noise.SetFractalType(FastNoiseLite.FractalType.FBm);
        noise.SetFractalOctaves(2);
        noise.SetFractalLacunarity(2.0f);
        noise.SetFractalGain(0.5f);
        return noise;
    }

    /**
     * Returns a smooth [0.0, 1.0] factor indicating how deep inside an Ice Maze
     * region the given world (x, z) coordinate is.
     * 0.0 = open ocean, (0.0, 1.0) = tapered border, 1.0 = full Ice Maze interior.
     */
    public static float sampleFactor(int x, int z) {
        var coverage = CommonConfig.ICE_MAZE_COVERAGE.get();
        if (coverage >= 1.0) return 1.0f;
        if (coverage <= 0.0) return 0.0f;

        var threshold = coverageToThreshold(coverage);
        var sample = sampleRaw(x, z);
        if (sample <= threshold) return 0.0f;

        var t = Mth.clamp((sample - threshold) / TRANSITION_WIDTH, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    public static boolean isRegionAt(int x, int z) {
        return sampleFactor(x, z) > 0.0f;
    }

    public static boolean isCrackedIceRegionAt(int x, int z) {
        var coverage = CommonConfig.ICE_MAZE_COVERAGE.get();
        if (coverage >= 1.0) return true;
        if (coverage <= 0.0) return false;

        var threshold = coverageToThreshold(coverage) - CRACKED_ICE_MARGIN;
        return sampleRaw(x, z) > threshold;
    }

    public static boolean isChunkInRegion(int minX, int minZ) {
        var coverage = CommonConfig.ICE_MAZE_COVERAGE.get();
        if (coverage >= 1.0) return true;
        if (coverage <= 0.0) return false;

        var maxX = minX + 15;
        var maxZ = minZ + 15;
        var midX = minX + 8;
        var midZ = minZ + 8;

        return isCrackedIceRegionAt(minX, minZ)
                || isCrackedIceRegionAt(minX, maxZ)
                || isCrackedIceRegionAt(maxX, minZ)
                || isCrackedIceRegionAt(maxX, maxZ)
                || isCrackedIceRegionAt(midX, midZ);
    }

    private static float sampleRaw(int x, int z) {
        var scale = (float) Math.max(0.25, CommonConfig.ICE_MAZE_REGION_SCALE.get());
        var freq = BASE_FREQUENCY / scale;
        return REGION_NOISE.GetNoise(x * freq, z * freq) * 0.5f + 0.5f;
    }

    /**
     * Maps target area coverage in (0, 1) to a noise threshold using a probit
     * approximation calibrated to 2-octave OpenSimplex2 FBm (mean ~0.5, sigma ~0.165).
     */
    private static float coverageToThreshold(double coverage) {
        double p = Mth.clamp(1.0 - coverage, 0.001, 0.999);
        double z = inverseNormalCdf(p);
        return (float) Mth.clamp(0.5 + z * 0.165, 0.05, 0.95);
    }

    // Beasley-Springer-Moro / Abramowitz-Stegun 26.2.23 rational approximation
    private static double inverseNormalCdf(double p) {
        boolean upper = p > 0.5;
        double q = upper ? 1.0 - p : p;
        double t = Math.sqrt(-2.0 * Math.log(q));
        double c0 = 2.515517;
        double c1 = 0.802853;
        double c2 = 0.010328;
        double d1 = 1.432788;
        double d2 = 0.189269;
        double d3 = 0.001308;
        double z = t - (c0 + c1 * t + c2 * t * t) / (1.0 + d1 * t + d2 * t * t + d3 * t * t * t);
        return upper ? z : -z;
    }
}
