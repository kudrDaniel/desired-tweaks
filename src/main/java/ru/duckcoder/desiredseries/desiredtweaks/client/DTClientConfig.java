package ru.duckcoder.desiredseries.desiredtweaks.client;

import net.neoforged.neoforge.common.ModConfigSpec;

public class DTClientConfig {
        private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

        static {
                BUILDER.push("echo_location");
        }

        public static final ModConfigSpec.EnumValue<RenderMode> RENDER_MODE = BUILDER
                        .comment("Rendering mode for ores: OUTLINE, TEXTURE, or BOTH")
                        .translation("desiredtweaks.configuration.render_mode")
                        .defineEnum("renderMode", RenderMode.BOTH);

        public static final ModConfigSpec.DoubleValue OUTLINE_WIDTH = BUILDER
                        .comment("Width of the outline lines")
                        .translation("desiredtweaks.configuration.outline_width")
                        .defineInRange("outlineWidth", 2.0, 0.1, 10.0);

        public static final ModConfigSpec.DoubleValue TEXTURE_REVEAL_MULT = BUILDER
                        .comment("Multiplier for the radius at which textures become visible (0.0 to 1.0)")
                        .translation("desiredtweaks.configuration.texture_reveal_mult")
                        .defineInRange("textureRevealMultiplier", 0.8, 0.0, 1.0);

        static {
                BUILDER.pop();
                BUILDER.push("deafness");
        }

        public static final ModConfigSpec.DoubleValue VIGNETTE_STRENGTH = BUILDER
                        .comment("Vignette strength for Deafness (1.0 = default)")
                        .translation("desiredtweaks.configuration.vignette_strength")
                        .defineInRange("vignetteStrength", 1.0, 0.0, 2.0);

        public static final ModConfigSpec.DoubleValue TINNITUS_VOLUME = BUILDER
                        .comment("Volume multiplier for the tinnitus ringing sound during Deafness (0.0 = mute, 1.0 = default)")
                        .translation("desiredtweaks.configuration.tinnitus_volume")
                        .defineInRange("tinnitusVolume", 1.0, 0.0, 2.0);

        static {
                BUILDER.pop();
                BUILDER.push("danger_sense");
        }

        public static final ModConfigSpec.DoubleValue DANGER_PARTICLE_DENSITY = BUILDER
                        .comment("Particle density multiplier for Danger Sense clouds (0.2 to 2.0)")
                        .translation("desiredtweaks.configuration.danger_particle_density")
                        .defineInRange("dangerParticleDensity", 1.0, 0.2, 2.0);

        static {
                BUILDER.pop();
                BUILDER.push("treasure_footsteps");
        }

        public static final ModConfigSpec.BooleanValue TREASURE_FOOTSTEPS_ENABLED = BUILDER
                        .comment("Show ghostly footsteps leading to buried treasure when holding a treasure map nearby")
                        .translation("desiredtweaks.configuration.treasure_footsteps_enabled")
                        .define("treasureFootstepsEnabled", true);

        public static final ModConfigSpec.IntValue TREASURE_FOOTSTEPS_RADIUS = BUILDER
                        .comment("Horizontal radius (in blocks) within which ghostly footsteps appear for a treasure map")
                        .translation("desiredtweaks.configuration.treasure_footsteps_radius")
                        .defineInRange("treasureFootstepsRadius", 8, 3, 16);

        public static final ModConfigSpec.EnumValue<TreasureFootstepColor> TREASURE_FOOTSTEPS_COLOR = BUILDER
                        .comment("Color tint of the ghostly treasure footsteps")
                        .translation("desiredtweaks.configuration.treasure_footsteps_color")
                        .defineEnum("treasureFootstepsColor", TreasureFootstepColor.SPECTRAL_CYAN);

        static {
                BUILDER.pop();
                BUILDER.push("anvil_forging");
        }

        public static final ModConfigSpec.BooleanValue ANVIL_FORGING_INDICATOR_ENABLED = BUILDER
                        .comment("Show a colored diamond forging tier indicator in item tooltips for items worked on an anvil")
                        .translation("desiredtweaks.configuration.anvil_forging_indicator_enabled")
                        .define("anvilForgingIndicatorEnabled", true);

        static {
                BUILDER.pop();
        }

        public static final ModConfigSpec SPEC = BUILDER.build();
}
