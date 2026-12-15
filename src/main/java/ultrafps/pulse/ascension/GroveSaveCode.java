package ultrafps.pulse.ascension;

import java.io.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;import java.util.zip.*;

/** Portable, checksummed codes. Upgrade IDs survive catalog additions and reordering. */
public final class GroveSaveCode {
 public static String encode(AscensionState state)throws IOException {
  state.sanitize();byte[] json=AscensionStore.JSON.toJson(state).getBytes(StandardCharsets.UTF_8);ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  try(GZIPOutputStream gzip=new GZIPOutputStream(buffer)){gzip.write(json);}byte[] payload=buffer.toByteArray();
  return "EA1."+Base64.getUrlEncoder().withoutPadding().encodeToString(payload)+"."+digest(payload);
 }
 public static AscensionState decode(String input)throws IOException {
  if(input==null||input.length()>500000)throw new IOException("That save code is too large");String text=input.strip();String json;
  if(text.startsWith("EA1.")){
   String[] parts=text.split("\\.");if(parts.length!=3)throw new IOException("The save code is incomplete");byte[] payload;
   try{payload=Base64.getUrlDecoder().decode(parts[1]);}catch(IllegalArgumentException error){throw new IOException("The save code contains invalid characters",error);}
   if(!digest(payload).equalsIgnoreCase(parts[2]))throw new IOException("The save code was cut off or changed; copy the complete code");
   try(GZIPInputStream gzip=new GZIPInputStream(new ByteArrayInputStream(payload))){byte[] data=gzip.readNBytes(2_000_001);if(data.length>2_000_000)throw new IOException("The decompressed save is too large");json=new String(data,StandardCharsets.UTF_8);}
  } else if(text.startsWith("{"))json=text;else throw new IOException("Use a complete EA1 save code, or a previous JSON export");
  AscensionState state;try{state=AscensionStore.JSON.fromJson(json,AscensionState.class);}catch(Exception error){throw new IOException("The saved profile could not be read",error);}
  if(state==null||state.schema!=1||state.grove!=null&&state.grove.version!=1)throw new IOException("This code needs a different client version. Your current progress is unchanged.");
  if(state.grove!=null)state.grove.restoreLevels();state.sanitize();return state;
 }
 private static String digest(byte[] data)throws IOException {try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data),0,12);}catch(Exception error){throw new IOException(error);}}
 private GroveSaveCode(){}
}
