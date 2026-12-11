package dev.azoolotl.godforged.component;

import com.mojang.serialization.Codec;
import dev.azoolotl.godforged.GodforgedMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponentType;

public final class GodforgedComponents {
    public static final DataComponentType<Long> TOTEM_READY_AT = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, GodforgedMod.id("totem_ready_at"),
            DataComponentType.<Long>builder().persistent(Codec.LONG).build());
    public static final DataComponentType<String> ARTIFACT_ID = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, GodforgedMod.id("artifact_id"),
            DataComponentType.<String>builder().persistent(Codec.STRING).build());
    private GodforgedComponents() {}
    public static void initialize() { GodforgedMod.LOGGER.info("Registered GODFORGED components."); }
}
