package com.example.train_operate.service;

import com.example.train_operate.util.Result;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    Result uploadFileToOss(MultipartFile file);

    Result uploadFileToLocal(MultipartFile file);
}
