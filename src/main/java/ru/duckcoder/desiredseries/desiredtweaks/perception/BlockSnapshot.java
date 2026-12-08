package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.resources.Identifier;

import java.util.Set;

public record BlockSnapshot(Identifier id, Set<Identifier> tags, boolean falling) {
    public BlockSnapshot(Identifier id, Set<Identifier> tags) {
        this(id, tags, false);
    }
}
