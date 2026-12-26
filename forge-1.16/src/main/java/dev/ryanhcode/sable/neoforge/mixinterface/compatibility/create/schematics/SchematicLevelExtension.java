package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.List;
import java.util.UUID;

public interface SchematicLevelExtension {
    List<SchematicSubLevel> sable$getSubLevels();class SchematicSubLevel {
    private final UUID uuid;
    private final Vector3d position;
    private final Quaterniond orientation;
    private final SchematicLevel level;

    public SchematicSubLevel(UUID uuid, Vector3d position, Quaterniond orientation, SchematicLevel level) {
        this.uuid = uuid;
        this.position = position;
        this.orientation = orientation;
        this.level = level;
    }

    public UUID uuid() { return this.uuid; }

    public Vector3d position() { return this.position; }

    public Quaterniond orientation() { return this.orientation; }

    public SchematicLevel level() { return this.level; }
 }
}