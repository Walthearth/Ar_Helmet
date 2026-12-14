package com.example.eyeandroidproject.API;

import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.OV.guide.FaultInstructionDTO;
import com.example.eyeandroidproject.OV.guide.GuideStepDTO;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;

public interface GuideApiService {

    @GET("DailyInspectionJudgment/listDailyInspectionJudgment")
    Call<LoginResponse<List<GuideStepDTO>>> getDailyInspectionSteps(
            @Header("Authorization") String token
    );

    @GET("CentralizedMaintenanceGuidelines/listDailyInspectionJudgment")
    Call<LoginResponse<List<GuideStepDTO>>> getCentralizedMaintenanceSteps(
            @Header("Authorization") String token
    );

    @GET("FaultDiagnosisInstruction/getAllInstruction")
    Call<LoginResponse<List<FaultInstructionDTO>>> getFaultInstructions(
            @Header("Authorization") String token
    );
}


