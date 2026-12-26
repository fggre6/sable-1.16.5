package dev.ryanhcode.sable.physics.config.block_properties;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.resources.JsonReloadListener;
import net.minecraft.profiler.IProfiler;
import net.minecraft.resources.IResourceManager;
import net.minecraft.state.StateContainer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ITag;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collection;
import java.util.Comparator;
import java.util.Map;

public class PhysicsBlockPropertiesDefinitionLoader extends JsonReloadListener {
    public static final String NAME = "physics_block_properties";
    public static final ResourceLocation ID = Sable.sablePath(NAME);

    protected static final Gson GSON = new Gson();
    public static final PhysicsBlockPropertiesDefinitionLoader INSTANCE = new PhysicsBlockPropertiesDefinitionLoader();
    private final ObjectList<PhysicsBlockPropertiesDefinition> definitions = new ObjectArrayList<>();

    private PhysicsBlockPropertiesDefinitionLoader() {
        super(GSON, NAME);
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    protected void apply(final Map<ResourceLocation, JsonElement> map, final IResourceManager resourceManager, final IProfiler profiler) {
        this.definitions.clear();

        for (final Map.Entry<ResourceLocation, JsonElement> entry : map.entrySet()) {
            final ResourceLocation file = entry.getKey();
            try {
                this.definitions.add(PhysicsBlockPropertiesDefinition.fromJson(entry.getValue()));
            } catch (final RuntimeException e) {
                Sable.LOGGER.error("Error while loading physics block properties entry {}: {}", file, e.toString());
            }
        }

        // Sort by priority so higher-priority definitions override lower ones
        this.definitions.sort(Comparator.comparingInt(PhysicsBlockPropertiesDefinition::priority));
        this.applyAll();
    }

    /**
     * Applies a singular physics definition to a block or set of blocks
     */
    public static void applyToBlocks(final PhysicsBlockPropertiesDefinition definition) {
        final ObjectArrayList<Block> blocks = new ObjectArrayList<>(16);

        if (definition.tag()) {
            // Do not call BlockTags.bind(...) during a datapack reload: in 1.16.5 tags
            // are collected before reload listeners run, so late-bound tags throw
            // "used before it was bound". SableTags binds all our tags during mod init,
            // and getTagOrEmpty safely resolves them (or skips unknown tags).
            final ITag<Block> tag = BlockTags.getAllTags().getTagOrEmpty(definition.selector());
            blocks.addAll(tag.getValues());
        } else {
            if (ForgeRegistries.BLOCKS.containsKey(definition.selector())) {
                blocks.add(ForgeRegistries.BLOCKS.getValue(definition.selector()));
            } else {
                Sable.LOGGER.error("Failed to apply physics block properties. Unknown block: {}", definition.selector());
            }
        }

        for (final Block block : blocks) {
            final StateContainer<Block, BlockState> stateDefinition = block.getStateDefinition();
            for (final BlockState state : stateDefinition.getPossibleStates()) {
                ((BlockStateExtension) state).sable$loadProperties(stateDefinition, definition);
            }
        }
    }

    /**
     * Applies all registered physics definitions to blocks
     */
    public void applyAll() {
        for (final PhysicsBlockPropertiesDefinition definition : this.definitions) {
            applyToBlocks(definition);
        }
    }

    public Collection<PhysicsBlockPropertiesDefinition> getDefinitions() {
        return this.definitions;
    }
}
