package dev.azoolotl.godforged.data;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class GodforgedWorldData extends SavedData {
    private static final Codec<GodforgedWorldData> CODEC = Codec.STRING.xmap(
            GodforgedWorldData::new, data -> data.artifactIds);
    private static final SavedDataType<GodforgedWorldData> TYPE = new SavedDataType<>(
            "godforged_world", GodforgedWorldData::new, CODEC, null);

    // Legacy saves stored only the GODFORGED token. The optional second field
    // adds the Crimson Gem token without invalidating existing worlds.
    private String artifactIds;

    public GodforgedWorldData() { this(""); }
    private GodforgedWorldData(String artifactIds) {
        this.artifactIds = artifactIds == null ? "" : artifactIds;
    }

    public static GodforgedWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public String getArtifactId() {
        int separator = artifactIds.indexOf('|');
        return separator < 0 ? artifactIds : artifactIds.substring(0, separator);
    }

    public String getCrimsonArtifactId() {
        int separator = artifactIds.indexOf('|');
        return separator < 0 ? "" : artifactIds.substring(separator + 1);
    }

    public boolean isArtifactIssued() { return !getArtifactId().isEmpty(); }
    public boolean isCrimsonArtifactIssued() { return !getCrimsonArtifactId().isEmpty(); }

    public void setArtifactId(String id) {
        setIds(id == null ? "" : id, getCrimsonArtifactId());
    }

    public void setCrimsonArtifactId(String id) {
        setIds(getArtifactId(), id == null ? "" : id);
    }

    public void resetArtifacts() { setIds("", ""); }

    private void setIds(String godforged, String crimson) {
        String encoded = godforged.isEmpty() && crimson.isEmpty()
                ? "" : godforged + "|" + crimson;
        if (!artifactIds.equals(encoded)) {
            artifactIds = encoded;
            setDirty();
        }
    }
}
