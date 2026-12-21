package com.example.eyeandroidproject.PatroExamine;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.eyeandroidproject.API.RetrofitClient;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.Utils.ServerAddressStore;
import com.google.gson.*;
import java.util.*;
import retrofit2.*;
import retrofit2.http.*;

final class PatrolStore {
    interface Service {
        @GET("task/flows") Call<JsonObject> books(@Header("Authorization") String token);
        @POST("task/flows/records") Call<JsonObject> submit(@Header("Authorization") String token,@Body JsonObject entry);
    }
    final Context context;
    final Service api;
    final UserInfoManager user;
    final SharedPreferences catalog;
    final String scope;

    PatrolStore(Context ctx) {
        context=ctx.getApplicationContext();
        user=new UserInfoManager(context);
        api=RetrofitClient.getClient().create(Service.class);
        scope="flow_"+ServerAddressStore.getBaseUrl().replaceAll("[^A-Za-z0-9]","_")+"_"+user.getUserId();
        catalog=prefs(scope);
    }
    SharedPreferences prefs(String key){return context.getSharedPreferences(key,Context.MODE_PRIVATE);}
    String taskName(String uuid){return scope+"_"+uuid;}
    static String str(JsonObject o,String key){return o.get(key).getAsString();}
    static String label(JsonObject b){return str(b,"name")+"  V1."+(b.get("version").getAsInt()-1);}
    static JsonObject step(JsonObject b,int i){return b.getAsJsonArray("q").get(i).getAsJsonObject();}
    static JsonObject parse(String value){return JsonParser.parseString(value).getAsJsonObject();}
    String create(JsonObject b){
        String uuid=UUID.randomUUID().toString();
        if(!prefs(taskName(uuid)).edit().putString("book",b.toString()).commit())return null;
        if(!catalog.edit().putString("task."+uuid,label(b)).commit()){
            discard(uuid);
            return null;
        }
        return uuid;
    }
    // Keep the cached catalog and all server records. Only this user/server's
    // task-specific preferences are temporary, including older app drafts.
    void discard(String uuid){
        String name=taskName(uuid);
        prefs(name).edit().clear().commit();
        context.deleteSharedPreferences(name);
        catalog.edit().remove("task."+uuid).apply();
    }
    void discardUnfinished(){
        for(String key:catalog.getAll().keySet()){
            if(key.startsWith("task."))discard(key.substring(5));
        }
    }
    static String guidance(JsonObject item){
        String[] labels={"检查内容","AR 引导","识别判据","取证要求"};
        StringBuilder s=new StringBuilder(str(item,"q"));
        for(int i=0;i<labels.length;i++)s.append("\n\n").append(labels[i]).append("　").append(item.getAsJsonArray("guide").get(i).getAsString());
        return s.toString();
    }
    static abstract class Handler implements Callback<JsonObject>{
        abstract void success(JsonElement data);
        abstract void failed(String reason);
        public void onFailure(Call<JsonObject> call,Throwable t){if(!call.isCanceled())failed("无法连接后端");}
        public void onResponse(Call<JsonObject> call,Response<JsonObject> response){
            if(call.isCanceled())return;
            JsonObject r=response.body();
            if(response.isSuccessful()&&r!=null&&r.has("code")&&r.get("code").getAsInt()==200&&r.has("data")&&!r.get("data").isJsonNull())success(r.get("data"));
            else failed(r!=null&&r.has("message")&&r.get("message").isJsonPrimitive()?str(r,"message"):"服务暂不可用");
        }
    }
}
