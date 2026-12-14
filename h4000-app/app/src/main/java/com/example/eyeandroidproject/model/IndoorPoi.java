package com.example.eyeandroidproject.model;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * 描述室内地图中的一个兴趣点（房间/节点）
 */
public class IndoorPoi implements Parcelable {

    private final String id;
    private final String name;
    private final String description;
    private final int floor;
    private final float normalizedX; // 0-1
    private final float normalizedY; // 0-1
    private final String category;
    private final double latitude; // GPS纬度
    private final double longitude; // GPS经度

    public IndoorPoi(String id, String name, String description, int floor,
                     float normalizedX, float normalizedY, String category) {
        this(id, name, description, floor, normalizedX, normalizedY, category, 0.0, 0.0);
    }

    public IndoorPoi(String id, String name, String description, int floor,
                     float normalizedX, float normalizedY, String category,
                     double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.floor = floor;
        this.normalizedX = normalizedX;
        this.normalizedY = normalizedY;
        this.category = category;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    protected IndoorPoi(Parcel in) {
        id = in.readString();
        name = in.readString();
        description = in.readString();
        floor = in.readInt();
        normalizedX = in.readFloat();
        normalizedY = in.readFloat();
        category = in.readString();
        latitude = in.readDouble();
        longitude = in.readDouble();
    }

    public static final Creator<IndoorPoi> CREATOR = new Creator<IndoorPoi>() {
        @Override
        public IndoorPoi createFromParcel(Parcel in) {
            return new IndoorPoi(in);
        }

        @Override
        public IndoorPoi[] newArray(int size) {
            return new IndoorPoi[size];
        }
    };

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getFloor() {
        return floor;
    }

    public float getNormalizedX() {
        return normalizedX;
    }

    public float getNormalizedY() {
        return normalizedY;
    }

    public String getCategory() {
        return category;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeString(description);
        dest.writeInt(floor);
        dest.writeFloat(normalizedX);
        dest.writeFloat(normalizedY);
        dest.writeString(category);
        dest.writeDouble(latitude);
        dest.writeDouble(longitude);
    }
}


