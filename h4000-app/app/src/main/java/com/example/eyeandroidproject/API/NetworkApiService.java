package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.Manager.NetworkUpdateRequest;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface NetworkApiService {

    // 网络设备检查记录新增接口
    @POST("network/addNetwork")
    Call<ResponseBody> addNetwork(
            @Header("Authorization") String token,
            @Body NetworkUpdateRequest requestBody);

    //网络设备检查记录修改接口
    @PUT("network/updateNetwork")
    Call<ResponseBody> updateNetwork(
            @Header("Authorization") String token,
            @Body NetworkUpdateRequest requestBody);
}