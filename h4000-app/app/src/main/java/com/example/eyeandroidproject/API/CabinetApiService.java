package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.Manager.CabinetUpdateRequest;
import com.example.eyeandroidproject.OV.LoginDTO;
import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.OV.TaskDTO;
import com.example.eyeandroidproject.OV.UserDTO;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface CabinetApiService {

    //添加机柜任务接口
    @POST("cabinet/addCabinet")
    Call<ResponseBody> addCabinet(
            @Header("Authorization") String token,
            @Body CabinetUpdateRequest requestBody);

    //修改机柜任务接口
    @PUT("cabinet/updateCabinet")
    Call<ResponseBody> updateCabinet(
            @Header("Authorization") String token,
            @Body CabinetUpdateRequest requestBody);
}