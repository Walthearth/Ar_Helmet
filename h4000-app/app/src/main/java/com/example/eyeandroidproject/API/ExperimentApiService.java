package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.Manager.ExperimentUpdateRequest;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface ExperimentApiService {

    // 系统试验记录新增接口
    @POST("experiment/addExperiment")
    Call<ResponseBody> addExperiment(
            @Header("Authorization") String token,
            @Body ExperimentUpdateRequest requestBody);

    // 系统试验记录修改接口
    @PUT("experiment/updateExperiment")
    Call<ResponseBody> updateExperiment(
            @Header("Authorization") String token,
            @Body ExperimentUpdateRequest requestBody);
}