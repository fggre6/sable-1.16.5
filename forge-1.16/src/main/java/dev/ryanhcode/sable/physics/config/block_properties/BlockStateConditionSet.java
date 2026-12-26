package dev.ryanhcode.sable.physics.config.block_properties;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.state.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BlockStateConditionSet {
    private final List<BlockStateCondition> blockStateConditions;

    public BlockStateConditionSet(List<BlockStateCondition> blockStateConditions) {
        this.blockStateConditions = blockStateConditions;
    }

    public List<BlockStateCondition> blockStateConditions() { return this.blockStateConditions; }


    public static final Codec<BlockStateConditionSet> CODEC = Codec.STRING.comapFlatMap(BlockStateConditionSet::parse, BlockStateConditionSet::toString).stable();

    public static DataResult<BlockStateConditionSet> parse(final String value) {
        final String[] parts = value.split(",");
        final List<BlockStateCondition> conditions = new ArrayList<>();
        try {
            for (final String part : parts) {
                conditions.add(BlockStateCondition.parse(part));
            }
        } catch (final IllegalArgumentException exception) {
            return DataResult.error(exception.getMessage());
        }
        return DataResult.success(new BlockStateConditionSet(conditions));
    }

    @Override
    public String toString() {
        return String.join(",", this.blockStateConditions.stream().map(BlockStateCondition::toString).collect(Collectors.toList()));
    }

    public boolean matches(final StateContainer<Block, BlockState> stateDefinition, final BlockState state) {
        for (final BlockStateCondition condition : this.blockStateConditions) {
            final Property<?> property = stateDefinition.getProperty(condition.property());
            if (property == null) {
                return false;
            }

            final Comparable<?> expectedValue = property.getValue(condition.value()).orElse(null);
            if (expectedValue == null) {
                return false;
            }

            if (!state.getValue(property).equals(expectedValue)) {
                return false;
            }
        }
        return true;
    }

    public static class BlockStateCondition {
        private final String property;
        private final String value;

        public BlockStateCondition(String property, String value) {
            this.property = property;
            this.value = value;
        }

        public String property() { return this.property; }

        public String value() { return this.value; }

        public static BlockStateCondition parse(final String value) {
            final String[] parts = value.split("=");
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid block state condition: " + value);
            }
            return new BlockStateCondition(parts[0], parts[1]);
        }

        @Override
        public String toString() {
            return this.property + "=" + this.value;
        }
    }

}