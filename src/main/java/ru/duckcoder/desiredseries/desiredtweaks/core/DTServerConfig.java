package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.List;

public class DTServerConfig {
        private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

        static {
                BUILDER.push("echo_location");
        }

        public static final ModConfigSpec.IntValue RADIUS_LEVEL_1 = BUILDER
                        .comment("Radius for Echo Location I (in blocks)")
                        .translation("desiredtweaks.configuration.radius_level_1")
                        .defineInRange("echoLocationRadiusLevel1", 16, 1, 64);

        public static final ModConfigSpec.IntValue RADIUS_LEVEL_2 = BUILDER
                        .comment("Radius for Echo Location II (in blocks)")
                        .translation("desiredtweaks.configuration.radius_level_2")
                        .defineInRange("echoLocationRadiusLevel2", 24, 1, 64);

        public static final ModConfigSpec.ConfigValue<List<? extends String>> ORE_RULES = BUILDER
                        .comment("Tree of ores to highlight. Format: name=...; parent=...; id=... or tag=...; color=#HEX")
                        .translation("desiredtweaks.configuration.ore_rules")
                        .defineListAllowEmpty("oreHighlightTree", List.of(
                                        "name=ores; tag=#minecraft:ores; color=#FFFFFF",

                                        "name=coal; parent=ores; id=minecraft:coal_ore,minecraft:deepslate_coal_ore; color=#1F1F1F",
                                        "name=copper; parent=ores; id=minecraft:copper_ore,minecraft:deepslate_copper_ore,minecraft:raw_copper_block; color=#E0734D",
                                        "name=iron; parent=ores; id=minecraft:iron_ore,minecraft:deepslate_iron_ore,minecraft:raw_iron_block; color=#D8AF93",
                                        "name=gold; parent=ores; id=minecraft:gold_ore,minecraft:deepslate_gold_ore,minecraft:nether_gold_ore,minecraft:raw_gold_block; color=#FCEE4B",
                                        "name=redstone; parent=ores; id=minecraft:redstone_ore,minecraft:deepslate_redstone_ore; color=#FF0000",
                                        "name=lapis; parent=ores; id=minecraft:lapis_ore,minecraft:deepslate_lapis_ore; color=#4667E8",
                                        "name=diamond; parent=ores; id=minecraft:diamond_ore,minecraft:deepslate_diamond_ore; color=#4AEDD9",
                                        "name=emerald; parent=ores; id=minecraft:emerald_ore,minecraft:deepslate_emerald_ore; color=#4AED75",
                                        "name=quartz; parent=ores; id=minecraft:nether_quartz_ore; color=#EAE5DE",
                                        "name=debris; parent=ores; id=minecraft:ancient_debris; color=#A65E3E"),
                                        () -> "name=example; parent=ores; id=minecraft:stone; color=#FFFFFF",
                                        o -> o instanceof String);

        static {
                BUILDER.pop();
                BUILDER.push("deafness");
        }

        public static final ModConfigSpec.DoubleValue DEAFNESS_FILTER_I = BUILDER
                        .comment("Low-pass filter intensity for Deafness I (0.0 = mute all highs, 1.0 = no filter)")
                        .translation("desiredtweaks.configuration.deafness_filter_1")
                        .defineInRange("deafnessFilterLevel1", 0.2, 0.0, 1.0);

        public static final ModConfigSpec.DoubleValue DEAFNESS_FILTER_II = BUILDER
                        .comment("Low-pass filter intensity for Deafness II")
                        .translation("desiredtweaks.configuration.deafness_filter_2")
                        .defineInRange("deafnessFilterLevel2", 0.05, 0.0, 1.0);

        public static final ModConfigSpec.IntValue DEAFNESS_STUN_TICKS_I = BUILDER
                        .comment("Duration of mob stun for Deafness I (in ticks)")
                        .translation("desiredtweaks.configuration.deafness_stun_ticks_1")
                        .defineInRange("deafnessStunTicks1", 60, 0, 1200);

        public static final ModConfigSpec.IntValue DEAFNESS_STUN_TICKS_II = BUILDER
                        .comment("Duration of mob stun for Deafness II (in ticks)")
                        .translation("desiredtweaks.configuration.deafness_stun_ticks_2")
                        .defineInRange("deafnessStunTicks2", 100, 0, 1200);

        public static final ModConfigSpec.IntValue SONIC_BOOM_DEAFNESS_DURATION = BUILDER
                        .comment("Duration of Deafness caused by Warden's Sonic Boom (in ticks)")
                        .translation("desiredtweaks.configuration.sonic_boom_deafness_duration")
                        .defineInRange("sonicBoomDeafnessDuration", 200, 0, 1200);

        static {
                BUILDER.pop();
                BUILDER.push("danger_sense");
        }

        public static final ModConfigSpec.IntValue DANGER_SENSE_RADIUS_LEVEL_1 = BUILDER
                        .comment("Line-of-sight radius for Danger Sense I (in blocks)")
                        .translation("desiredtweaks.configuration.danger_sense_radius_1")
                        .defineInRange("dangerSenseRadiusLevel1", 14, 1, 64);

        public static final ModConfigSpec.IntValue DANGER_SENSE_RADIUS_LEVEL_2 = BUILDER
                        .comment("Line-of-sight radius for Danger Sense II (in blocks)")
                        .translation("desiredtweaks.configuration.danger_sense_radius_2")
                        .defineInRange("dangerSenseRadiusLevel2", 22, 1, 64);

        public static final ModConfigSpec.IntValue DANGER_SENSE_WALL_RADIUS = BUILDER
                        .comment("Through-wall sixth-sense radius for Danger Sense (in blocks, 0 to disable)")
                        .translation("desiredtweaks.configuration.danger_sense_wall_radius")
                        .defineInRange("dangerSenseWallRadius", 5, 0, 12);

        public static final ModConfigSpec.ConfigValue<List<? extends String>> DANGER_SENSE_BLOCKS = BUILDER
                        .comment("List of dangerous block IDs or #tags to detect (ores are automatically excluded)")
                        .translation("desiredtweaks.configuration.danger_sense_blocks")
                        .defineListAllowEmpty("dangerSenseBlocks",
                                        List.of("#desiredtweaks:dangerous_blocks"),
                                        () -> "minecraft:tnt",
                                        o -> o instanceof String);

        static {
                BUILDER.pop();
                BUILDER.push("anvil_forging");
        }

        public static final ModConfigSpec.BooleanValue ANVIL_FORGING_PARTICLES_ENABLED = BUILDER
                        .comment("Spawn colored sparks above an anvil when forging or combining items, matching the item's forging tier")
                        .translation("desiredtweaks.configuration.anvil_forging_particles_enabled")
                        .define("anvilForgingParticlesEnabled", true);

        static {
                BUILDER.pop();
        }

        public static final ModConfigSpec SPEC = BUILDER.build();
}
