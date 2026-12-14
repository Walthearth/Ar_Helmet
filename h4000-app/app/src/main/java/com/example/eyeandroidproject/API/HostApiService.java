package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.Manager.HostUpdateRequest;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface HostApiService {

    // 主机设备检查记录新增接口
    @POST("host/addHost")
    Call<ResponseBody> addHost(
            @Header("Authorization") String token,
            @Body HostUpdateRequest requestBody
    );

    // 主机设备检查记录修改接口
    @PUT("host/updateHost")
    Call<ResponseBody> updateHost(
            @Header("Authorization") String token,
            @Body HostUpdateRequest requestBody
    );


}