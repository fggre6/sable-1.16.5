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

    public static void register() {
        // no-op
    }
}