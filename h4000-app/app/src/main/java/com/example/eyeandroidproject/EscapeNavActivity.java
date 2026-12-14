package com.example.eyeandroidproject;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.Arrays;

public class EscapeNavActivity extends BaseVoiceActivity {
    
    private Button backButton;
    private Button startNavButton;
    private Button refreshButton;
    private TextView statusText;
    private TextView distanceText;
    private TextView directionText;
    private ImageView navArrow;

    // AR / Camera
    private PreviewView arCameraPreview;
    private ImageView arArrowView;
    private ProcessCameraProvider cameraProvider;

    // Sensors & Location
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private float[] gravityValues;
    private float[] geomagneticValues;
    private float currentAzimuthDeg = 0f;

    private LocationManager locationManager;
    private Location lastLocation;
    // 目标出口坐标（示例，可从Intent传入）
    private double targetLat = 39.9042; // 示例：北京
    private double targetLng = 116.4074;

    // BLE
    private BluetoothLeScanner bleScanner;
    private boolean bleScanning = false;
    private int lastRssi = 0;

    private boolean isNavigating = false;

    private static final int REQ_PERMISSIONS = 2025;
    private static final String[] REQ_PERMS = new String[]{
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_escape_nav);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        initViews();
        setupListeners();
        initSensorsAndLocation();
        initBle();
    }
    
    private void initViews() {
        backButton = findViewById(R.id.backButton);
        startNavButton = findViewById(R.id.startNavButton);
        refreshButton = findViewById(R.id.refreshButton);
        statusText = findViewById(R.id.statusText);
        distanceText = findViewById(R.id.distanceText);
        directionText = findViewById(R.id.directionText);
        navArrow = findViewById(R.id.navArrow);

        arCameraPreview = findViewById(R.id.arCameraPreview);
        arArrowView = findViewById(R.id.arArrowView);
    }
    
    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
        
        startNavButton.setOnClickListener(v -> {
            if (!isNavigating) {
                startNavigation();
            } else {
                stopNavigation();
            }
        });
        
        refreshButton.setOnClickListener(v -> {
            Toast.makeText(this, "正在重新规划路线...", Toast.LENGTH_SHORT).show();
            updateNavigationInfo();
        });
    }

    private void initSensorsAndLocation() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
    }

    private void initBle() {
        BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = bluetoothManager != null ? bluetoothManager.getAdapter() : null;
        if (adapter != null) {
            bleScanner = adapter.getBluetoothLeScanner();
        }
    }
    
    private boolean hasAllPermissions() {
        for (String p : REQ_PERMS) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void requestAllPermissions() {
        ActivityCompat.requestPermissions(this, REQ_PERMS, REQ_PERMISSIONS);
    }
    
    private void startNavigation() {
		try {
			android.content.Intent intent = new android.content.Intent(this, IndoorMapActivity.class);
			startActivity(intent);
		} catch (Exception e) {
			Toast.makeText(this, "启动导航失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
			e.printStackTrace();
		}
    }
    
    private void stopNavigation() {
        isNavigating = false;
        startNavButton.setText("开始导航");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            startNavButton.setBackgroundTintList(getResources().getColorStateList(android.R.color.holo_green_light, null));
        }
        statusText.setText("未导航");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            statusText.setTextColor(getResources().getColor(android.R.color.darker_gray, null));
        }
		navArrow.setVisibility(View.GONE);
		arArrowView.setVisibility(View.GONE);
		if (arCameraPreview != null) arCameraPreview.setVisibility(View.VISIBLE);
        distanceText.setText("距离: --");
        directionText.setText("方向: --");
		stopSensors();
		stopLocationUpdates();
		stopBleScan();
		unbindCamera();
        Toast.makeText(this, "已停止导航", Toast.LENGTH_SHORT).show();
    }
    
    private void updateNavigationInfo() {
		if (lastLocation != null) {
            float[] results = new float[1];
            Location.distanceBetween(lastLocation.getLatitude(), lastLocation.getLongitude(), targetLat, targetLng, results);
			distanceText.setText("距离: " + (int) results[0] + "米");
            float bearingTo = lastLocation.bearingTo(createTargetLocation());
			directionText.setText("方向: " + (int) bearingTo + "°");
            updateArrowRotation(bearingTo);
        } else {
			distanceText.setText("距离: 计算中...");
			directionText.setText("方向: 计算中...");
        }
    }

    private void updateArrowRotation(float bearingToTargetDeg) {
        // 设备朝向与目标方位角的差值，转换为视图旋转角度
        float rotation = (bearingToTargetDeg - currentAzimuthDeg + 360f) % 360f;
        arArrowView.setRotation(rotation);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(arCameraPreview.getSurfaceProvider());
                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                        .build();
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview);
            } catch (Exception e) {
                Toast.makeText(this, "相机启动失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void unbindCamera() {
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
    }

    private void startSensors() {
        if (sensorManager != null) {
            if (accelerometer != null) sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_UI);
            if (magnetometer != null) sensorManager.registerListener(sensorListener, magnetometer, SensorManager.SENSOR_DELAY_UI);
        }
    }

    private void stopSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(sensorListener);
        }
    }

    private final SensorEventListener sensorListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                gravityValues = event.values.clone();
            } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
                geomagneticValues = event.values.clone();
            }
            if (gravityValues != null && geomagneticValues != null) {
                float[] R = new float[9];
                float[] I = new float[9];
                if (SensorManager.getRotationMatrix(R, I, gravityValues, geomagneticValues)) {
                    float[] orientation = new float[3];
                    SensorManager.getOrientation(R, orientation);
                    // 方位角（弧度）转角度并规范到 0-360
                    currentAzimuthDeg = (float) Math.toDegrees(orientation[0]);
                    if (currentAzimuthDeg < 0) currentAzimuthDeg += 360f;
                    if (lastLocation != null) {
                        float bearingTo = lastLocation.bearingTo(createTargetLocation());
                        updateArrowRotation(bearingTo);
                    }
                }
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) { }
    };

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        try {
            // GPS 优先，网络作为补充
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0.5f, locationListener);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 1f, locationListener);
            }
            Location cached = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (cached == null) cached = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (cached != null) {
                lastLocation = cached;
                updateNavigationInfo();
            }
        } catch (Exception ignored) { }
    }

    private void stopLocationUpdates() {
        if (locationManager != null) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            locationManager.removeUpdates(locationListener);
        }
    }

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            lastLocation = location;
            updateNavigationInfo();
        }
    };

    private void startBleScan() {
        if (bleScanner == null) return;
        if (bleScanning) return;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        bleScanner.startScan(bleCallback);
        bleScanning = true;
    }

    private void stopBleScan() {
        if (bleScanner != null && bleScanning) {
            try {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                    // TODO: Consider calling
                    //    ActivityCompat#requestPermissions
                    // here to request the missing permissions, and then overriding
                    //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                    //                                          int[] grantResults)
                    // to handle the case where the user grants the permission. See the documentation
                    // for ActivityCompat#requestPermissions for more details.
                    return;
                }
                bleScanner.stopScan(bleCallback);
            } catch (Exception ignored) {}
        }
        bleScanning = false;
    }

    private final ScanCallback bleCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            lastRssi = result.getRssi();
            // BLE RSSI 可用于室内定位融合，这里简化为展示/参与估计
        }
    };

    private Location createTargetLocation() {
        Location l = new Location("target");
        l.setLatitude(targetLat);
        l.setLongitude(targetLng);
        return l;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSIONS) {
            boolean allGranted = true;
            for (int r : grantResults) {
                if (r != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted && isNavigating) {
                startCamera();
                startSensors();
                startLocationUpdates();
                startBleScan();
            }
        }
    }
}

