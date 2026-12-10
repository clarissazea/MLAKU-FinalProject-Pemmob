package com.tripmind.app;
import android.graphics.Bitmap;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
/** Only sends a photo after explicit UI confirmation; no API key in APK. */
public final class VisionClient {
 public interface Callback {void done(String placeId,String message);}
 public static void identify(String base,Bitmap image,Callback callback){new Thread(()->{HttpURLConnection c=null;try{
  ByteArrayOutputStream data=new ByteArrayOutputStream();image.compress(Bitmap.CompressFormat.JPEG,75,data);
  if(data.size()>3_000_000)throw new IOException("Foto terlalu besar. Pilih gambar lebih kecil.");
  JSONObject payload=new JSONObject();payload.put("image",Base64.encodeToString(data.toByteArray(),Base64.NO_WRAP));JSONArray catalog=new JSONArray();for(TripPlanner.Place place:TripPlanner.PLACES){JSONObject p=new JSONObject();p.put("id",place.id);p.put("name",place.name);catalog.put(p);}payload.put("catalog",catalog);
  c=(HttpURLConnection)new URL(base.replaceAll("/+$","")+"/api/vision").openConnection();c.setConnectTimeout(8000);c.setReadTimeout(35000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream out=c.getOutputStream()){out.write(payload.toString().getBytes(StandardCharsets.UTF_8));}
  int status=c.getResponseCode();if(status!=200){String detail="HTTP "+status;try(BufferedReader reader=new BufferedReader(new InputStreamReader(c.getErrorStream(),StandardCharsets.UTF_8))){StringBuilder error=new StringBuilder();String line;while((line=reader.readLine())!=null)error.append(line);detail=new JSONObject(error.toString()).optString("error",detail);}catch(Exception ignored){}throw new IOException(detail);}StringBuilder body=new StringBuilder();try(BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)body.append(line);}JSONObject result=new JSONObject(body.toString());String id=result.optString("placeId","");if(TripPlanner.find(id)==null)id="";callback.done(id,result.optString("message","Belum dapat mengenali foto."));
 }catch(java.net.ConnectException|java.net.UnknownHostException e){callback.done("","Server AI tidak terhubung. Jalankan backend dan periksa alamatnya di Activity → Pengaturan AI.");}catch(java.net.SocketTimeoutException e){callback.done("","Server AI terlalu lama merespons. Periksa koneksi dan coba lagi.");}catch(Exception e){callback.done("","Identifikasi belum berhasil. "+(e.getMessage()==null?"Periksa backend dan Gemini.":e.getMessage()));}finally{if(c!=null)c.disconnect();}},"Mlaku-vision").start();}
}
