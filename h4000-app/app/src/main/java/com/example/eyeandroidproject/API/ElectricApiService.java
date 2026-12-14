package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.Manager.ElectricUpdateRequest;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface ElectricApiService {

    // 电源设备检查记录新增接口
    @POST("electric/addElectric")
    Call<ResponseBody> addElectric(
            @Header("Authorization") String token,
            @Body ElectricUpdateRequest requestBody);

    //电源设备检查记录修改接口
    @PUT("electric/updateElectric")
    Call<ResponseBody> updateElectric(
            @Header("Authorization") String token,
            @Body ElectricUpdateRequest requestBody);
}