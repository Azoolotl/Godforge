package dev.azoolotl.godforged.component;

import com.mojang.serialization.Codec;
import dev.azoolotl.godforged.GodforgedMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponentType;

public final class GodforgedComponents {
    public static final DataComponentType<Long> TOTEM_READY_AT = register("totem_ready_at");
    public static final DataComponentType<String> ARTIFACT_ID = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, GodforgedMod.id("artifact_id"),
            DataComponentType.<String>builder().persistent(Codec.STRING).build());
    public static final DataComponentType<Long> ASCENSION_READY_AT = register("ascension_ready_at");
    public static final DataComponentType<Long> PUNISHMENT_READY_AT = register("punishment_ready_at");
    public static final DataComponentType<Long> CRIMSON_PURSUIT_READY_AT = register("crimson_pursuit_ready_at");
    public static final DataComponentType<Long> CRIMSON_CATACLYSM_READY_AT = register("crimson_cataclysm_ready_at");

    private static DataComponentType<Long> register(String path) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GodforgedMod.id(path),
                DataComponentType.<Long>builder().persistent(Codec.LONG).build());
    }

    private GodforgedComponents() {}
    public static void initialize() { GodforgedMod.LOGGER.info("Registered GODFORGED components."); }
}
