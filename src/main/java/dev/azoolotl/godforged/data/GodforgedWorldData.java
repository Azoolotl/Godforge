package dev.azoolotl.godforged.data;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** World-persistent artifact tokens and per-wielder ally lists. */
public final class GodforgedWorldData extends SavedData {
    private static final Codec<GodforgedWorldData> CODEC =
            Codec.STRING.xmap(GodforgedWorldData::new, data -> data.ids);
    private static final SavedDataType<GodforgedWorldData> TYPE =
            new SavedDataType<>("godforged_world", GodforgedWorldData::new, CODEC, null);

    private String ids;
    private final Map<UUID, Set<UUID>> trustedPlayers = new HashMap<>();

    public GodforgedWorldData() { this(""); }
    private GodforgedWorldData(String serialized) {
        ids = serialized == null ? "" : serialized;
        loadTrustedPlayers();
    }
    public static GodforgedWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    private String token(int index) {
        String[] parts = ids.split("\\|", -1);
        return parts.length > index ? parts[index] : "";
    }
    public String getArtifactId() { return token(0); }
    public String getCrimsonArtifactId() { return token(1); }
    public String getAzureArtifactId() { return token(2); }
    public String getVitalisArtifactId() { return token(3); }
    public String getDominionArtifactId() { return token(5); }
    public String getCataclysmArtifactId() { return token(6); }
    public boolean isArtifactIssued() { return !getArtifactId().isEmpty(); }
    public boolean isCrimsonArtifactIssued() { return !getCrimsonArtifactId().isEmpty(); }
    public boolean isAzureArtifactIssued() { return !getAzureArtifactId().isEmpty(); }
    public boolean isVitalisArtifactIssued() { return !getVitalisArtifactId().isEmpty(); }
    public boolean isDominionArtifactIssued() { return !getDominionArtifactId().isEmpty(); }
    public boolean isCataclysmArtifactIssued() { return !getCataclysmArtifactId().isEmpty(); }

    public void setArtifactId(String id) {
        setArtifactIds(id == null ? "" : id, getCrimsonArtifactId(), getAzureArtifactId(), getVitalisArtifactId(), getDominionArtifactId(), getCataclysmArtifactId());
    }
    public void setCrimsonArtifactId(String id) {
        setArtifactIds(getArtifactId(), id == null ? "" : id, getAzureArtifactId(), getVitalisArtifactId(), getDominionArtifactId(), getCataclysmArtifactId());
    }
    public void setAzureArtifactId(String id) {
        setArtifactIds(getArtifactId(), getCrimsonArtifactId(), id == null ? "" : id, getVitalisArtifactId(), getDominionArtifactId(), getCataclysmArtifactId());
    }
    public void setVitalisArtifactId(String id) {
        setArtifactIds(getArtifactId(), getCrimsonArtifactId(), getAzureArtifactId(), id == null ? "" : id, getDominionArtifactId(), getCataclysmArtifactId());
    }

    public void setDominionArtifactId(String id) {
        setArtifactIds(getArtifactId(), getCrimsonArtifactId(), getAzureArtifactId(), getVitalisArtifactId(), id == null ? "" : id, getCataclysmArtifactId());
    }

    public void setCataclysmArtifactId(String id) {
        setArtifactIds(getArtifactId(), getCrimsonArtifactId(), getAzureArtifactId(), getVitalisArtifactId(),
                getDominionArtifactId(), id == null ? "" : id);
    }

    public boolean isTrusted(UUID owner, UUID target) {
        return owner != null && target != null && trustedPlayers.getOrDefault(owner, Set.of()).contains(target);
    }
    public boolean trust(UUID owner, UUID target) {
        if (owner == null || target == null || owner.equals(target)) return false;
        boolean added = trustedPlayers.computeIfAbsent(owner, ignored -> new HashSet<>()).add(target);
        if (added) writeData();
        return added;
    }
    public boolean untrust(UUID owner, UUID target) {
        if (owner == null || target == null) return false;
        Set<UUID> list = trustedPlayers.get(owner);
        if (list == null || !list.remove(target)) return false;
        if (list.isEmpty()) trustedPlayers.remove(owner);
        writeData();
        return true;
    }
    public void resetArtifacts() { setArtifactIds("", "", "", "", "", ""); }

    private void loadTrustedPlayers() {
        String encoded = token(4);
        if (encoded.isEmpty()) return;
        for (String entry : encoded.split(";")) {
            int separator = entry.indexOf(':');
            if (separator <= 0 || separator == entry.length() - 1) continue;
            try {
                UUID owner = UUID.fromString(entry.substring(0, separator));
                Set<UUID> allies = new HashSet<>();
                for (String raw : entry.substring(separator + 1).split(",")) {
                    try { allies.add(UUID.fromString(raw)); }
                    catch (IllegalArgumentException ignored) { }
                }
                if (!allies.isEmpty()) trustedPlayers.put(owner, allies);
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed persisted entries rather than blocking world loading.
            }
        }
    }
    private String serializeTrustedPlayers() {
        return trustedPlayers.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + ":" + entry.getValue().stream()
                        .sorted().map(UUID::toString).collect(Collectors.joining(",")))
                .collect(Collectors.joining(";"));
    }
    private void setArtifactIds(String godforged, String crimson, String azure, String vitalis, String dominion, String cataclysm) {
        String updated = String.join("|", godforged, crimson, azure, vitalis, serializeTrustedPlayers(), dominion, cataclysm);
        if (!ids.equals(updated)) {
            ids = updated;
            setDirty();
        }
    }
    private void writeData() {
        setArtifactIds(getArtifactId(), getCrimsonArtifactId(), getAzureArtifactId(), getVitalisArtifactId(), getDominionArtifactId(), getCataclysmArtifactId());
    }
}
