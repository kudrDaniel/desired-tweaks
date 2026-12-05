package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.resources.Identifier;

import java.util.Set;

public record BlockSnapshot(Identifier id, Set<Identifier> tags) {}