package dev.azoolotl.godforged.data;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class GodforgedWorldData extends SavedData {
    private static final Codec<GodforgedWorldData> CODEC = Codec.STRING.xmap(
            GodforgedWorldData::new, GodforgedWorldData::getArtifactId);
    private static final SavedDataType<GodforgedWorldData> TYPE = new SavedDataType<>(
            "godforged_world", GodforgedWorldData::new, CODEC, null);
    private String artifactId;
    public GodforgedWorldData() { this(""); }
    private GodforgedWorldData(String artifactId) { this.artifactId = artifactId; }
    public static GodforgedWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    public boolean isArtifactIssued() { return !artifactId.isEmpty(); }
    public String getArtifactId() { return artifactId; }
    public void setArtifactId(String id) {
        String safeId = id == null ? "" : id;
        if (!artifactId.equals(safeId)) { artifactId = safeId; setDirty(); }
    }
}
