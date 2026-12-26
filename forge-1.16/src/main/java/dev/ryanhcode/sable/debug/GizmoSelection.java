package dev.ryanhcode.sable.debug;

import net.minecraft.util.Direction;

import java.util.UUID;

public class GizmoSelection {
    private final UUID subLevel;
    private final Direction.Axis axis;

    public GizmoSelection(UUID subLevel, Direction.Axis axis) {
        this.subLevel = subLevel;
        this.axis = axis;
    }

    public UUID subLevel() { return this.subLevel; }

    public Direction.Axis axis() { return this.axis; }

}