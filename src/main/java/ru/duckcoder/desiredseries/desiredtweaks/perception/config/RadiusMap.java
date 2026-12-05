package ru.duckcoder.desiredseries.desiredtweaks.perception.config;

public record RadiusMap(int level1, int level2) {
    public static final RadiusMap DEFAULT = new RadiusMap(16, 24);
}