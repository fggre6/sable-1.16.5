package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create;

import net.minecraft.util.Direction;

import java.util.EnumSet;

public interface NozzleBlockEntityExtension {
	EnumSet<Direction> sable$getValidDirections();
}