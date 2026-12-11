package dev.azoolotl.godforged.network;

import dev.azoolotl.godforged.GodforgedMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AbilityRequestPayload(int ability) implements CustomPacketPayload {
    public static final Type<AbilityRequestPayload> TYPE = new Type<>(GodforgedMod.id("ability_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityRequestPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, AbilityRequestPayload::ability, AbilityRequestPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
