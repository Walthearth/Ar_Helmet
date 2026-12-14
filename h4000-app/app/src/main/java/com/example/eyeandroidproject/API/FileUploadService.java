package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.OV.LoginResponse;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Url;

public interface FileUploadService {

    // 图片上传接口
    @Multipart
    @POST("upload/local")
    Call<LoginResponse<String>> uploadImage(
            @Header("Authorization") String token,
            @Part MultipartBody.Part file
    );
    
    // 列控机柜检测接口
    @POST
    Call<ResponseBody> detectCabinet(
            @Url String url,
            @Body RequestBody body
    );

}
