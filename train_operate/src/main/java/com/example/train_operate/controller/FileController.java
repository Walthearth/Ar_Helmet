package com.example.train_operate.controller;

import com.example.train_operate.service.FileService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;



@RestController
@RequestMapping("/upload")
//@CrossOrigin
@Tag(name = "OSS文件上传接口")
public class FileController {

    @Resource
    private FileService fileService;

    /**
     * Android端图片上传（存储至本地磁盘）
     * @param file
     * @return
     */
    @PostMapping(value = {"/local", "/oss"}, consumes = "multipart/form-data")
    @Operation(summary = "图片上传")
    public Result uploadImage(@RequestPart("file") MultipartFile file){
        return fileService.uploadFileToLocal(file);
    }

    /**
     * 文件上传至阿里云（需JAXB依赖，暂不可用）
     * @param file
     * @return
     */
    // @PostMapping(value = "/oss-cloud", consumes = "multipart/form-data")
    // @Operation(summary = "图片上传至阿里云")
    // public Result ossUpload(@RequestPart("file") MultipartFile file){
    //     return fileService.uploadFileToOss(file);
    // }
}
