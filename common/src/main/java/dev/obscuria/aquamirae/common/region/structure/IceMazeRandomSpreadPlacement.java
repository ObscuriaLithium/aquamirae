package dev.obscuria.aquamirae.common.region.structure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.obscuria.aquamirae.common.region.IceMazeRegion;
import dev.obscuria.aquamirae.registry.AquamiraeStructurePlacements;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

public class IceMazeRandomSpreadPlacement extends RandomSpreadStructurePlacement {

    public static final MapCodec<IceMazeRandomSpreadPlacement> CODEC;

    @SuppressWarnings("all")
    public IceMazeRandomSpreadPlacement(
            Vec3i locateOffset, FrequencyReductionMethod frequencyReductionMethod,
            float frequency, int salt, Optional<ExclusionZone> exclusionZone,
            int spacing, int separation, RandomSpreadType spreadType
    ) {
        super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone, spacing, separation, spreadType);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        if (!super.isPlacementChunk(state, chunkX, chunkZ)) return false;
        return IceMazeRegion.isRegionAt(
                SectionPos.sectionToBlockCoord(chunkX, 8),
                SectionPos.sectionToBlockCoord(chunkZ, 8));
    }

    @Override
    public StructurePlacementType<IceMazeRandomSpreadPlacement> type() {
        return AquamiraeStructurePlacements.ICE_MAZE_RANDOM_SPREAD;
    }

    static {
        CODEC = RecordCodecBuilder.mapCodec(builder ->
                placementCodec(builder).and(builder.group(
                        ExtraCodecs.POSITIVE_INT.fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing),
                        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
                        RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR).forGetter(RandomSpreadStructurePlacement::spreadType)
                )).apply(builder, IceMazeRandomSpreadPlacement::new));
    }
}
