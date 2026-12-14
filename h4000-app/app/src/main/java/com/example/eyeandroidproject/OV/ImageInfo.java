package com.example.eyeandroidproject.OV;

public class ImageInfo {

    private String imageUrl;
    private String uploadTime;


    public ImageInfo(String imageUrl, String uploadTime) {
        this.imageUrl = imageUrl;
        this.uploadTime = uploadTime;
    }

    // Getters and Setters
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getUploadTime() { return uploadTime; }
    public void setUploadTime(String uploadTime) { this.uploadTime = uploadTime; }

}
