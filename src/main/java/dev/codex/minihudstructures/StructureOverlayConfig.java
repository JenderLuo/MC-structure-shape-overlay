package dev.codex.minihudstructures;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class StructureOverlayConfig
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Show filled structure component boxes.")
            .define("enabled", true);

    public static final ModConfigSpec.BooleanValue RENDER_THROUGH = BUILDER
            .comment("Draw boxes through terrain and other blocks.")
            .define("renderThrough", false);

    public static final ModConfigSpec.BooleanValue SERVUX_ENABLED = BUILDER
            .comment("Request structure data from the servux:structures channel on multiplayer servers.")
            .define("servuxEnabled", true);

    public static final ModConfigSpec.ConfigValue<String> FILL_COLOR = BUILDER
            .comment("Filled component color in #RRGGBB or #AARRGGBB format. Opacity controls the final alpha.")
            .define("fillColor", "#FF3B30", StructureOverlayConfig::isValidColor);

    public static final ModConfigSpec.IntValue FILL_OPACITY = BUILDER
            .comment("Filled component opacity in percent.")
            .defineInRange("fillOpacity", 33, 0, 100);

    public static final ModConfigSpec.IntValue SCAN_RADIUS_CHUNKS = BUILDER
            .comment("Chunk radius to scan. Set to 0 to derive it from render distance.")
            .defineInRange("scanRadiusChunks", 0, 0, 32);

    public static final ModConfigSpec.IntValue UPDATE_INTERVAL_TICKS = BUILDER
            .comment("Minimum number of ticks between structure scans.")
            .defineInRange("updateIntervalTicks", 40, 5, 1200);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private StructureOverlayConfig()
    {
    }

    public static int fillArgb()
    {
        return ColorCode.withOpacity(
                ColorCode.parseArgb(FILL_COLOR.get(), 0xFFFF3B30),
                FILL_OPACITY.get()
        );
    }

    private static boolean isValidColor(final Object value)
    {
        return value instanceof String text && ColorCode.isValid(text);
    }
}
