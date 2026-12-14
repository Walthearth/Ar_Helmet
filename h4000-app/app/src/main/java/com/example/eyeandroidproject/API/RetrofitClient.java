package com.example.eyeandroidproject.API;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.eyeandroidproject.Utils.ServerAddressStore;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    private static Retrofit retrofit = null;
    private static OkHttpClient client;
    private static String lastBaseUrl;

    public static synchronized Retrofit getClient(){
        String currentBaseUrl = ServerAddressStore.getBaseUrl();
        //配置请求拦截器
        if (retrofit == null || lastBaseUrl == null || !lastBaseUrl.equals(currentBaseUrl)){
            lastBaseUrl = currentBaseUrl;
            HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor(new HttpLoggingInterceptor.Logger() {
                @Override
                public void log(@NonNull String message) {
                    // 过滤掉二进制数据，避免乱码
                    if (message.contains("Content-Type: image/") || 
                        message.contains("Content-Type: application/octet-stream") ||
                        message.length() > 1000) {
                        // 对于图片或大文件，只记录基本信息
                        Log.i("TAG", "Binary data omitted to avoid log spam");
                    } else {
                        Log.i("TAG", message);
                    }
                }
            }).setLevel(HttpLoggingInterceptor.Level.BODY);

            client = new OkHttpClient.Builder()
                    .addInterceptor(interceptor)
                    .build();


            Log.i("RetrofitClient", "创建Retrofit实例，baseUrl=" + currentBaseUrl);
            // Retrofit实例
            retrofit = new Retrofit.Builder()
                    .baseUrl(currentBaseUrl)
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(client)
                    .build();
        }

        return retrofit;
    }


    //文件上传请求发送封装
    public static Retrofit getFileUploadClient(){
        // 创建专门用于文件上传的客户端，不记录请求体内容
        HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor(new HttpLoggingInterceptor.Logger() {
            @Override
            public void log(@NonNull String message) {
                // 只记录请求头信息，不记录请求体（避免二进制数据乱码）
                if (!message.contains("Content-Length") && 
                    !message.contains("Content-Type: image/") &&
                    !message.contains("Content-Type: application/octet-stream")) {
                    Log.i("FileUpload", message);
                }
            }
        }).setLevel(HttpLoggingInterceptor.Level.HEADERS); // 只记录头部信息
        
        OkHttpClient fileUploadClient = new OkHttpClient.Builder()
                .addInterceptor(interceptor)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        
        return new Retrofit.Builder()
                .baseUrl(ServerAddressStore.getBaseUrl())
                .addConverterFactory(GsonConverterFactory.create())
                .client(fileUploadClient)
                .build();
    }









}
