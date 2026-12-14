package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.OV.checkRecord.InspectionRecordDTO;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Query;

public interface CheckRecordService {
    @GET("task/selectTaskDetailList")
    Call<LoginResponse<InspectionRecordDTO>> getCheckRecordList(
            @Header("Authorization") String token
    );


}
