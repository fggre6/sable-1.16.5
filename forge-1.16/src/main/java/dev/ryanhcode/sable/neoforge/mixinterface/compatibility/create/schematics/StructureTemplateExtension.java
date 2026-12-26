package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics;

import net.minecraft.world.gen.structure.templatesystem.StructureTemplate;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.List;
import java.util.UUID;

public interface StructureTemplateExtension {

    List<SubLevelTemplate> sable$getSubLevels();class SubLevelTemplate {
    private final UUID uuid;
    private final Vector3d position;
    private final Quaterniond orientation;
    private final StructureTemplate template;

    public SubLevelTemplate(UUID uuid, Vector3d position, Quaterniond orientation, StructureTemplate template) {
        this.uuid = uuid;
        this.position = position;
        this.orientation = orientation;
        this.template = template;
    }

    public UUID uuid() { return this.uuid; }

    public Vector3d position() { return this.position; }

    public Quaterniond orientation() { return this.orientation; }

    public StructureTemplate template() { return this.template; }
}
}