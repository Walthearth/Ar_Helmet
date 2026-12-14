package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.OV.LoginDTO;
import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.OV.UserDTO;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface UserApiService {


    @GET("posts")
    Call<String> getlist();

    @GET("message/fc/test1")
    Call<String> getUser(@Query("test") String str);


    //用户登录请求
    @POST("user/login")
    Call<LoginResponse<UserDTO>> userLogin(@Body LoginDTO loginDTO);

    //退出登录
    @POST("user/logout")
    Call<ResponseBody> logout(
            @Header("Authorization") String token);


}