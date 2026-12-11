package dev.azoolotl.godforged.data;
import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
public final class GodforgedWorldData extends SavedData {
 private static final Codec<GodforgedWorldData> CODEC=Codec.STRING.xmap(GodforgedWorldData::new,d->d.ids);
 private static final SavedDataType<GodforgedWorldData> TYPE=new SavedDataType<>("godforged_world",GodforgedWorldData::new,CODEC,null);
 private String ids;
 public GodforgedWorldData(){this("");}
 private GodforgedWorldData(String ids){this.ids=ids==null?"":ids;}
 public static GodforgedWorldData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(TYPE);}
 private String token(int i){String[] p=ids.split("\\|",-1);return p.length>i?p[i]:"";}
 public String getArtifactId(){return token(0);}
 public String getCrimsonArtifactId(){return token(1);}
 public String getAzureArtifactId(){return token(2);}
 public boolean isArtifactIssued(){return !getArtifactId().isEmpty();}
 public boolean isCrimsonArtifactIssued(){return !getCrimsonArtifactId().isEmpty();}
 public boolean isAzureArtifactIssued(){return !getAzureArtifactId().isEmpty();}
 public void setArtifactId(String id){setIds(id==null?"":id,getCrimsonArtifactId(),getAzureArtifactId());}
 public void setCrimsonArtifactId(String id){setIds(getArtifactId(),id==null?"":id,getAzureArtifactId());}
 public void setAzureArtifactId(String id){setIds(getArtifactId(),getCrimsonArtifactId(),id==null?"":id);}
 public void resetArtifacts(){setIds("","","");}
 private void setIds(String a,String c,String z){String e=String.join("|",a,c,z);if(!ids.equals(e)){ids=e;setDirty();}}
}