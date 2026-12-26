package dev.ryanhcode.sable.index;

import dev.ryanhcode.sable.Sable;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ITag;
import net.minecraft.tags.ItemTags;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.block.Block;

public class SableTags {
    public static final ITag.INamedTag<EntityType<?>> RETAIN_IN_SUB_LEVEL = EntityTypeTags.bind(
            Sable.sablePath("retain_in_sub_level").toString()
    );
    public static final ITag.INamedTag<EntityType<?>> DESTROY_WITH_SUB_LEVEL = EntityTypeTags.bind(
            Sable.sablePath("destroy_with_sub_level").toString()
    );
    public static final ITag.INamedTag<EntityType<?>> DESTROY_WHEN_LEAVING_PLOT = EntityTypeTags.bind(
            Sable.sablePath("destroy_when_leaving_plot").toString()
    );

    public static final ITag.INamedTag<Block> ALWAYS_CHUNK_RENDERING = BlockTags.bind(
            Sable.sablePath("always_chunk_rendering").toString()
    );

    public static final ITag.INamedTag<Block> BOUNCY = BlockTags.bind(
            Sable.sablePath("bouncy").toString()
    );

    public static final ITag.INamedTag<Item> PADDLES = ItemTags.bind(
            Sable.sablePath("paddles").toString()
    );

    public static final ITag.INamedTag<Block> SILENT_ASSEMBLY_REMOVAL = BlockTags.bind(
            Sable.sablePath("silent_assembly_removal").toString()
    );

    // Block tags referenced by data-driven physics_block_properties definitions.
    // These must be bound during mod init (before datapack reload) so that they are
    // present in the tag collection when the reload listener resolves them.
    public static final ITag.INamedTag<Block> END_STONES = BlockTags.bind(Sable.sablePath("end_stones").toString());
    public static final ITag.INamedTag<Block> FRAGILE = BlockTags.bind(Sable.sablePath("fragile").toString());
    public static final ITag.INamedTag<Block> FRICTIVE = BlockTags.bind(Sable.sablePath("frictive").toString());
    public static final ITag.INamedTag<Block> HALF_VOLUME = BlockTags.bind(Sable.sablePath("half_volume").toString());
    public static final ITag.INamedTag<Block> HEAVY = BlockTags.bind(Sable.sablePath("heavy").toString());
    public static final ITag.INamedTag<Block> LIGHT = BlockTags.bind(Sable.sablePath("light").toString());
    public static final ITag.INamedTag<Block> NORMAL = BlockTags.bind(Sable.sablePath("normal").toString());
    public static final ITag.INamedTag<Block> NORMAL_SLABS = BlockTags.bind(Sable.sablePath("normal_slabs").toString());
    public static final ITag.INamedTag<Block> DIODE = BlockTags.bind(Sable.sablePath("diode").toString());
    public static final ITag.INamedTag<Block> PISTONS = BlockTags.bind(Sable.sablePath("pistons").toString());
    public static final ITag.INamedTag<Block> QUARTER_VOLUME = BlockTags.bind(Sable.sablePath("quarter_volume").toString());
    public static final ITag.INamedTag<Block> SLIPPERY = BlockTags.bind(Sable.sablePath("slippery").toString());
    public static final ITag.INamedTag<Block> SUPER_HEAVY = BlockTags.bind(Sable.sablePath("super_heavy").toString());
    public static final ITag.INamedTag<Block> SUPER_LIGHT = BlockTags.bind(Sable.sablePath("super_light").toString());
    public static final ITag.INamedTag<Block> WEIGHTLESS = BlockTags.bind(Sable.sablePath("weightless").toString());

    public static void register() {
        // no-op
    }
}