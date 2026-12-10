package com.tripmind.app;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class AiClient {
    public interface Callback { void done(List<String> ids,String insight,String error); }
    public static void generate(String baseUrl,String prompt,int budget,int people,Callback callback){new Thread(()->{
        try{JSONObject payload=new JSONObject();payload.put("prompt",prompt);payload.put("budget",budget);payload.put("people",people);
            JSONArray catalog=new JSONArray();for(TripPlanner.Place p:TripPlanner.PLACES){JSONObject item=new JSONObject();item.put("id",p.id);item.put("name",p.name);item.put("category",p.category);item.put("estimatedPrice",p.estimatedPrice);catalog.put(item);}payload.put("catalog",catalog);
            HttpURLConnection c=(HttpURLConnection)new URL(baseUrl.replaceAll("/+$","")+"/api/plan").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(8000);c.setReadTimeout(35000);c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/json; charset=utf-8");byte[] data=payload.toString().getBytes(StandardCharsets.UTF_8);try(OutputStream out=c.getOutputStream()){out.write(data);}
            int status=c.getResponseCode();StringBuilder raw=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(status<400?c.getInputStream():c.getErrorStream(),StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null)raw.append(line);}c.disconnect();
            if(status!=200)throw new Exception(new JSONObject(raw.toString()).optString("error","HTTP "+status));
            JSONObject result=new JSONObject(raw.toString());JSONArray list=result.getJSONArray("placeIds");List<String> ids=new ArrayList<>();for(int i=0;i<list.length();i++)ids.add(list.getString(i));
            callback.done(ids,result.optString("insight","Rekomendasi dipilih oleh AI."),null);
        }catch(Exception e){callback.done(null,null,e.getMessage()==null?"Koneksi gagal":e.getMessage());}
    }).start();}
}
