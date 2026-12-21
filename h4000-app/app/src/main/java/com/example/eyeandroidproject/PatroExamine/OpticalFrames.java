package com.example.eyeandroidproject.PatroExamine;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.util.Size;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;

final class OpticalFrames {
    // Both modes use one analysis-only back camera, no zoom, no PreviewView crop.
    static ImageAnalysis create(int rotation) {
        return new ImageAnalysis.Builder()
                .setResolutionSelector(new ResolutionSelector.Builder()
                        .setResolutionStrategy(new ResolutionStrategy(new Size(640,480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build())
                .setTargetRotation(rotation)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
    }

    static String geometry(ImageProxy frame) {
        return frame.getWidth()+"x"+frame.getHeight()+"r"+frame.getImageInfo().getRotationDegrees();
    }

    static Bitmap upright(ImageProxy image) {
        Bitmap raw=image.toBitmap();
        int rotation=image.getImageInfo().getRotationDegrees();
        if (rotation==0) return raw;
        Matrix transform=new Matrix();
        transform.setRotate(rotation);
        Bitmap result=Bitmap.createBitmap(raw,0,0,raw.getWidth(),raw.getHeight(),transform,true);
        if (result!=raw) raw.recycle();
        return result;
    }
}
