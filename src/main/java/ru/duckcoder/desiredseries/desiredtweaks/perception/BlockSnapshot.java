package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.resources.Identifier;

import java.util.Set;

/**
 * Снимок блока для целей сканирования: только то, что нужно сервису,
 * без тяги {@code BlockState}/{@code Level} в юнит-тесты.
 *
 * @param id   идентификатор блока
 * @param tags все теги, к которым принадлежит блок
 */
public record BlockSnapshot(Identifier id, Set<Identifier> tags) {}