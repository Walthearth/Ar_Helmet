package com.example.eyeandroidproject;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.PointF;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.GeomagneticField;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.widget.ImageButton;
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

import com.example.eyeandroidproject.model.IndoorPoi;
import com.example.eyeandroidproject.ui.ArPathOverlayView;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayList;
import java.util.List;

/**
 * AR 导航页面
 * 主要功能：
 * - 使用 CameraX 打开相机预览，作为 AR 背景层；
 * - 通过传感器（优先旋转矢量）实时获取设备方位角，并做屏幕旋转重映射；
 * - 结合定位计算到目标出口的方位角与距离；
 * - 通过地磁偏角将磁北修正为真北，保证箭头指向准确；
 * - 使用“最短角差 + 低通平滑 + 最大步进限制”，避免跨 0°/360° 或目标附近出现整圈跳变；
 */
public class ArNavigationActivity extends BaseVoiceActivity {

	public static final String EXTRA_ROUTE_POINTS = "extra_route_points";
	public static final String EXTRA_ROUTE_MODE = "extra_route_mode";
	public static final int ROUTE_MODE_DEFAULT = 0;
	public static final int ROUTE_MODE_INDOOR = 1;
	private static final float INDOOR_MAP_SCALE_METERS = 60f;
	private static final float INDOOR_WALK_SPEED_MPS = 1.2f;

	private PreviewView arCameraPreview;
	private ImageView arArrowView;
	private TextView arHintDirection;
	private TextView arHintDistance;
	private TextView arEstimatedTime;
	private TextView arNavHint;
	private TextView arCurrentLocation;
	private TextView arTargetLocation;
	private TextView arNavStatus;
	private ImageButton backButton;
	private ArPathOverlayView arPathOverlay;

	private ProcessCameraProvider cameraProvider;

    // 传感器与朝向状态（orientation state）
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private Sensor rotationVectorSensor;
    private Sensor stepCounterSensor; // 步数计数器传感器
    private Sensor stepDetectorSensor; // 步数检测器传感器
	private float[] gravityValues;
	private float[] geomagneticValues;
	private int lastStepCount = 0; // 上次记录的步数
	private boolean stepCounterAvailable = false; // 步数计数器是否可用
    private float currentAzimuthDeg = 0f;
    private float smoothedAzimuthDeg = 0f; // 低通滤波后的"设备朝向（磁北）"角度，单位：度
    private float declinationDeg = 0f; // 地磁偏角（磁北 -> 真北）
    private Float displayedArrowDeg360 = null; // 箭头已显示的绝对角（范围 [0,360)）
    private Float unwrappedRelativeAngleDeg = null; // 展开的相对角度（可以超出[-180,180]范围，保证连续性）

	private LocationManager locationManager;
	private Location lastLocation;
	private double targetLat = 39.9042;
	private double targetLng = 116.4074;

	private boolean isIndoorMode = false;
	private ArrayList<IndoorPoi> indoorRoutePoints = new ArrayList<>();
	private final List<Float> indoorSegmentDistances = new ArrayList<>();
	private float indoorTotalDistanceMeters = 0f;
	private IndoorPoi indoorStartPoi;
	private IndoorPoi indoorDestinationPoi;
	private int currentRouteSegmentIndex = 0; // 当前所在路径段的索引
	private float progressOnCurrentSegment = 0f; // 在当前段上的进度（0-1）
	private android.os.Handler updateHandler; // 用于定期更新位置和距离

	private static final int REQ_PERMISSIONS = 3025;
	private static final String[] REQ_PERMS = new String[]{
			Manifest.permission.CAMERA,
			Manifest.permission.ACCESS_FINE_LOCATION,
			Manifest.permission.ACCESS_COARSE_LOCATION
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_ar_navigation);

		arCameraPreview = findViewById(R.id.arCameraPreview);
		arArrowView = findViewById(R.id.arArrowView);
		arHintDirection = findViewById(R.id.arHintDirection);
		arHintDistance = findViewById(R.id.arHintDistance);
		arEstimatedTime = findViewById(R.id.arEstimatedTime);
		arNavHint = findViewById(R.id.arNavHint);
		arCurrentLocation = findViewById(R.id.arCurrentLocation);
		arTargetLocation = findViewById(R.id.arTargetLocation);
		arNavStatus = findViewById(R.id.arNavStatus);
		arPathOverlay = findViewById(R.id.arPathOverlay);
		backButton = findViewById(R.id.backButton);

		if (backButton != null) {
		backButton.setOnClickListener(v -> finish());
		}
		
		// 初始化UI显示
		if (arNavStatus != null) {
			arNavStatus.setText("导航中");
		}
		if (arTargetLocation != null) {
			arTargetLocation.setText("安全出口");
		}

        initSensorsAndLocation(); // 初始化传感器与定位服务

		if (getIntent() != null) {
			ArrayList<IndoorPoi> routePoints =
					getIntent().getParcelableArrayListExtra(EXTRA_ROUTE_POINTS);
			int routeMode = getIntent().getIntExtra(EXTRA_ROUTE_MODE, ROUTE_MODE_DEFAULT);
			if (routeMode == ROUTE_MODE_INDOOR && routePoints != null && !routePoints.isEmpty()) {
				setupIndoorRoute(routePoints);
			} else {
				// 允许通过Intent覆盖目标坐标（室外导航）
				if (getIntent().hasExtra("targetLat") && getIntent().hasExtra("targetLng")) {
			try {
				targetLat = getIntent().getDoubleExtra("targetLat", targetLat);
				targetLng = getIntent().getDoubleExtra("targetLng", targetLng);
					} catch (Exception ignored) {
					}
				}
			}
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		if (hasAllPermissions()) {
			startCamera();
			startSensors(); // 室内和室外模式都需要传感器
			// 室内和室外模式都使用GPS定位
			startLocationUpdates();
			if (isIndoorMode) {
				// 室内模式：恢复位置跟踪（用于UI定期更新）
				if (indoorRoutePoints.size() >= 2) {
					startIndoorPositionTracking();
				}
			}
		} else {
			requestAllPermissions();
		}
	}

	@Override
	protected void onPause() {
		super.onPause();
		stopSensors();
		stopLocationUpdates(); // 室内和室外模式都需要停止定位
		if (isIndoorMode) {
			stopIndoorPositionTracking();
		}
		unbindCamera();
	}

	private boolean hasAllPermissions() {
		for (String p : getRequiredPermissions()) {
			if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) return false;
		}
		return true;
	}

	private void requestAllPermissions() {
		ActivityCompat.requestPermissions(this, getRequiredPermissions(), REQ_PERMISSIONS);
	}

	private String[] getRequiredPermissions() {
		// 室内模式也需要GPS定位权限
		return REQ_PERMS;
	}

    // 初始化传感器（优先旋转矢量 TYPE_ROTATION_VECTOR，其次 ACC+MAG）与定位服务
    private void initSensorsAndLocation() {
		sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
            // 尝试获取步数传感器（用于检测用户移动）
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            stepCounterAvailable = (stepCounterSensor != null);
        }
		locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
	}

    // 启动 CameraX 预览：作为背景层，箭头/文字为覆盖层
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
		if (cameraProvider != null) cameraProvider.unbindAll();
	}

    // 注册方位传感器；优先使用融合好的旋转矢量，退化到加速度计+磁力计
    // 室内模式也需要传感器来检测设备旋转，使箭头始终指向目标方向
    private void startSensors() {
        if (sensorManager != null) {
            if (rotationVectorSensor != null) {
                sensorManager.registerListener(sensorListener, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME);
            } else {
                if (accelerometer != null) sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_GAME);
                if (magnetometer != null) sensorManager.registerListener(sensorListener, magnetometer, SensorManager.SENSOR_DELAY_GAME);
            }
            // 注册步数传感器（用于检测用户移动）
            if (isIndoorMode) {
                if (stepCounterSensor != null) {
                    boolean registered = sensorManager.registerListener(sensorListener, stepCounterSensor, SensorManager.SENSOR_DELAY_NORMAL);
                    lastStepCount = 0; // 重置步数计数
                    Log.d("ARNav", "步数计数器传感器注册: " + (registered ? "成功" : "失败"));
                } else if (stepDetectorSensor != null) {
                    boolean registered = sensorManager.registerListener(sensorListener, stepDetectorSensor, SensorManager.SENSOR_DELAY_NORMAL);
                    Log.d("ARNav", "步数检测器传感器注册: " + (registered ? "成功" : "失败"));
                } else {
                    Log.w("ARNav", "设备不支持步数传感器，将无法自动检测用户移动");
                }
            }
        }
	}

	private void stopSensors() {
		if (sensorManager != null) sensorManager.unregisterListener(sensorListener);
	}

    // 传感器监听器：输出设备朝向（方位角）和检测用户移动（步数）
    // 步骤：
    // 1) 获取旋转矩阵（优先使用旋转矢量，次选 ACC+MAG）
    // 2) 根据屏幕方向做坐标系重映射（竖屏/横屏）
    // 3) 计算 orientation -> azimuth（弧度）
    // 4) 平滑并驱动箭头旋转
    // 5) 检测步数变化，更新用户位置
    private final SensorEventListener sensorListener = new SensorEventListener() {
		@Override
		public void onSensorChanged(SensorEvent event) {
            int sensorType = event.sensor.getType();
            
            // 处理步数传感器（用于检测用户移动）
            if (isIndoorMode && (sensorType == Sensor.TYPE_STEP_COUNTER || sensorType == Sensor.TYPE_STEP_DETECTOR)) {
                if (sensorType == Sensor.TYPE_STEP_COUNTER) {
                    // 步数计数器：返回从设备启动以来的总步数
                    int currentStepCount = (int) event.values[0];
                    if (lastStepCount == 0) {
                        // 第一次读取，记录初始值
                        lastStepCount = currentStepCount;
                        Log.d("ARNav", "步数传感器初始化，当前步数: " + currentStepCount);
                    } else {
                        int stepDelta = currentStepCount - lastStepCount;
                        if (stepDelta > 0) {
                            // 检测到步数增加，更新位置
                            // 假设每步约0.6米（根据个人步长调整）
                            float stepLength = 0.6f; // 米/步
                            float moveDistance = stepDelta * stepLength;
                            Log.d("ARNav", "检测到步数变化: " + stepDelta + " 步，移动距离: " + moveDistance + " 米");
                            updateUserPosition(moveDistance);
                            lastStepCount = currentStepCount;
                        }
                    }
                } else if (sensorType == Sensor.TYPE_STEP_DETECTOR) {
                    // 步数检测器：每次检测到一步就触发一次（值为1.0）
                    if (event.values[0] == 1.0f) {
                        // 检测到一步，更新位置
                        float stepLength = 0.6f; // 米/步
                        Log.d("ARNav", "检测到一步，移动距离: " + stepLength + " 米");
                        updateUserPosition(stepLength);
                    }
                }
                return;
            }
            
            // 处理方向传感器
            if (sensorType == Sensor.TYPE_ROTATION_VECTOR) {
                float[] rotationVector = event.values.clone();
                float[] R = new float[9];
                float[] outR = new float[9];
                SensorManager.getRotationMatrixFromVector(R, rotationVector);
                remapForScreenRotation(R, outR);
                float[] orientation = new float[3];
                SensorManager.getOrientation(outR, orientation);
                updateAzimuthAndArrow(orientation[0]);
                return;
            }

            if (sensorType == Sensor.TYPE_ACCELEROMETER) {
                gravityValues = event.values.clone();
            } else if (sensorType == Sensor.TYPE_MAGNETIC_FIELD) {
                geomagneticValues = event.values.clone();
            }
            if (gravityValues != null && geomagneticValues != null) {
                float[] R = new float[9];
                float[] I = new float[9];
                float[] outR = new float[9];
                if (SensorManager.getRotationMatrix(R, I, gravityValues, geomagneticValues)) {
                    remapForScreenRotation(R, outR);
                    float[] orientation = new float[3];
                    SensorManager.getOrientation(outR, orientation);
                    updateAzimuthAndArrow(orientation[0]);
                }
            }
		}

		@Override
		public void onAccuracyChanged(Sensor sensor, int accuracy) { }
	};

    // 更新设备方位角：弧度 -> 角度；
    // 应用低通滤波降低抖动；
    // 若有定位：用"目标方位角 - 真北修正后的设备朝向"更新箭头；
    // 若无定位：以地理北作为参考，仅随设备朝向旋转（给用户即时反馈）。
    private void updateAzimuthAndArrow(float azimuthRad) {
        currentAzimuthDeg = (float) Math.toDegrees(azimuthRad);
        if (currentAzimuthDeg < 0) currentAzimuthDeg += 360f;
        // Low-pass smoothing to reduce jitter
        final float alpha = 0.15f;
        smoothedAzimuthDeg = smoothedAzimuthDeg + alpha * (currentAzimuthDeg - smoothedAzimuthDeg);
        
        if (isIndoorMode) {
            // 室内模式：根据当前段和目标方向更新箭头
            updateIndoorArrowRotation();
        } else {
            // 室外模式：使用GPS定位
        if (lastLocation != null) {
            updateArrowRotation(lastLocation.bearingTo(createTargetLocation()));
        } else {
            // No location yet: arrow points to geographic north relative to device heading
            float targetRotation360 = normalize0to360(360f - smoothedAzimuthDeg);
            applyArrowRotation360(targetRotation360);
            }
        }
    }

    // 将旋转矩阵 remap 到当前屏幕朝向，防止横竖屏导致朝向左右/上下相反
    private void remapForScreenRotation(float[] inR, float[] outR) {
        int x = SensorManager.AXIS_X;
        int y = SensorManager.AXIS_Y;
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        switch (rotation) {
            case android.view.Surface.ROTATION_0:
                x = SensorManager.AXIS_X; y = SensorManager.AXIS_Y; break;
            case android.view.Surface.ROTATION_90:
                x = SensorManager.AXIS_Y; y = SensorManager.AXIS_MINUS_X; break;
            case android.view.Surface.ROTATION_180:
                x = SensorManager.AXIS_MINUS_X; y = SensorManager.AXIS_MINUS_Y; break;
            case android.view.Surface.ROTATION_270:
                x = SensorManager.AXIS_MINUS_Y; y = SensorManager.AXIS_X; break;
        }
        SensorManager.remapCoordinateSystem(inR, x, y, outR);
    }

    // 申请 GPS/网络 定位更新；若存在"最近一次定位"，先用其快速初始化（提升首屏体验）
    // 室内模式和室外模式都使用GPS定位
    private void startLocationUpdates() {
		if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
				ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
			return;
		}
		try {
			if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
				// 室内模式使用更频繁的更新以实时更新距离
				// 更新间隔：室内模式200ms（更频繁），室外模式1000ms
				// 最小距离：室内模式0.1米（更敏感），室外模式0.5米
				long updateInterval = isIndoorMode ? 200L : 1000L;
				float minDistance = isIndoorMode ? 0.1f : 0.5f;
				locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, updateInterval, minDistance, locationListener);
				Log.d("ARNav", String.format("GPS定位已启动: 更新间隔=%dms, 最小距离=%.1f米", updateInterval, minDistance));
			}
			if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
				// 网络定位作为备用，更新频率较低
				locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 1f, locationListener);
				Log.d("ARNav", "网络定位已启动（备用）");
			}
			Location cached = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
			if (cached == null){
				cached = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
			}
            if (cached != null) {
                lastLocation = cached;
                updateDeclination(lastLocation);
                updateNavigationInfo();
            }
		} catch (Exception ignored) {}
	}

	private void stopLocationUpdates() {
		if (locationManager != null) {
			if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
					ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
				return;
			}
			locationManager.removeUpdates(locationListener);
		}
	}

	private final LocationListener locationListener = new LocationListener() {
		@Override
		public void onLocationChanged(@NonNull Location location) {
			// 记录上一次的位置和距离（用于对比）
			Location previousLocation = lastLocation;
			float previousDistance = 0f;
			if (isIndoorMode && indoorDestinationPoi != null && previousLocation != null) {
				double destLat = indoorDestinationPoi.getLatitude();
				double destLng = indoorDestinationPoi.getLongitude();
				if (destLat != 0.0 || destLng != 0.0) {
					float[] results = new float[1];
					Location.distanceBetween(
						previousLocation.getLatitude(), previousLocation.getLongitude(),
						destLat, destLng, results);
					previousDistance = results[0];
				}
			}
			
			// 更新当前位置
			lastLocation = location;
			updateDeclination(location);
			
			// 实时更新导航信息（室内和室外模式都使用）
			// 在主线程中更新UI，确保实时响应
			runOnUiThread(new Runnable() {
				@Override
				public void run() {
					updateNavigationInfo();
				}
			});
			
			// 计算当前距离（用于日志对比）
			float currentDistance = 0f;
			if (isIndoorMode && indoorDestinationPoi != null) {
				double destLat = indoorDestinationPoi.getLatitude();
				double destLng = indoorDestinationPoi.getLongitude();
				if (destLat != 0.0 || destLng != 0.0) {
					float[] results = new float[1];
					Location.distanceBetween(
						location.getLatitude(), location.getLongitude(),
						destLat, destLng, results);
					currentDistance = results[0];
				}
			}
			
			// 记录位置和距离变化
			if (previousLocation != null && previousDistance > 0) {
				float distanceChange = currentDistance - previousDistance;
				String changeDirection = distanceChange < 0 ? "减少" : (distanceChange > 0 ? "增加" : "不变");
				Log.i("ARNav1", String.format("GPS位置更新: 纬度=%.6f, 经度=%.6f, 精度=%.1f米 | 剩余距离: %.2f米 -> %.2f米 (%s %.2f米)",
					location.getLatitude(), location.getLongitude(), location.getAccuracy(),
					previousDistance, currentDistance, changeDirection, Math.abs(distanceChange)));
			} else {
				Log.d("ARNav", String.format("GPS位置更新: 纬度=%.6f, 经度=%.6f, 精度=%.1f米 | 剩余距离: %.2f米", 
					location.getLatitude(), location.getLongitude(), location.getAccuracy(), currentDistance));
			}
		}
	};

    // 刷新提示与箭头：
    // - 距离：使用 Location.distanceBetween 计算直线距离（米）；
    // - 方向：使用 bearingTo（与真北对齐）计算目标方位角；
    // - 箭头：由 updateArrowRotation 结合"地磁偏角修正 + 最短角差 + 平滑"完成。
    private void updateNavigationInfo() {
		if (isIndoorMode) {
			updateIndoorGuidance();
			return;
		}
		if (lastLocation != null) {
			float[] results = new float[1];
			Location.distanceBetween(lastLocation.getLatitude(), lastLocation.getLongitude(), targetLat, targetLng, results);
			float distance = results[0];
			float bearingTo = lastLocation.bearingTo(createTargetLocation());
			Log.i("bearingTo====", String.valueOf(bearingTo));
			
			// 更新距离显示（百度地图风格：大字体显示）
			if (arHintDistance != null) {
				if (distance < 1000) {
					arHintDistance.setText((int) distance + " 米");
				} else {
					arHintDistance.setText(String.format("%.1f 公里", distance / 1000f));
				}
			}
			
			// 更新方向显示（百度地图风格：只显示方向文字）
			if (arHintDirection != null) {
				arHintDirection.setText(humanizeBearing(bearingTo));
			}
			
			// 更新预计时间（假设步行速度 1.2 m/s）
			if (arEstimatedTime != null) {
				int estimatedSeconds = (int) (distance / 1.2f);
				if (estimatedSeconds < 60) {
					arEstimatedTime.setText(estimatedSeconds + "秒");
				} else {
					int minutes = estimatedSeconds / 60;
					int seconds = estimatedSeconds % 60;
					if (seconds > 0) {
						arEstimatedTime.setText(minutes + "分" + seconds + "秒");
					} else {
						arEstimatedTime.setText(minutes + "分钟");
					}
				}
			}
			
			// 更新导航提示
			if (arNavHint != null) {
				if (distance < 10) {
					arNavHint.setText("即将到达目的地");
				} else if (distance < 50) {
					arNavHint.setText("请继续沿箭头方向前进");
				} else {
					arNavHint.setText("请沿箭头方向前进");
				}
			}
			
			// 更新当前位置显示
			if (arCurrentLocation != null) {
				arCurrentLocation.setText(String.format("纬度: %.4f, 经度: %.4f", 
					lastLocation.getLatitude(), lastLocation.getLongitude()));
			}
			
			updateArrowRotation(bearingTo);
		} else {
			if (arHintDirection != null) arHintDirection.setText("--");
			if (arHintDistance != null) arHintDistance.setText("-- 米");
			if (arEstimatedTime != null) arEstimatedTime.setText("计算中...");
			if (arNavHint != null) arNavHint.setText("正在定位...");
			if (arCurrentLocation != null) arCurrentLocation.setText("定位中...");
		}
	}

	private void setupIndoorRoute(ArrayList<IndoorPoi> routePoints) {
		isIndoorMode = true;
		indoorRoutePoints.clear();
		indoorRoutePoints.addAll(routePoints);
		indoorStartPoi = indoorRoutePoints.get(0);
		indoorDestinationPoi = indoorRoutePoints.get(indoorRoutePoints.size() - 1);

		// 验证路径中所有节点都有GPS坐标
		verifyRouteGpsCoordinates(routePoints);

		if (arNavStatus != null) arNavStatus.setText("室内导航");
		if (arTargetLocation != null) arTargetLocation.setText(indoorDestinationPoi.getName());
		if (arCurrentLocation != null) arCurrentLocation.setText("起点：" + indoorStartPoi.getName());

		if (arPathOverlay != null) {
			arPathOverlay.setVisibility(View.VISIBLE);
			arPathOverlay.setNormalizedPoints(convertToPointFs(indoorRoutePoints));
		}
		if (arArrowView != null) {
			arArrowView.setVisibility(View.VISIBLE);
		}

		// 先计算距离
		computeIndoorDistances();
		
		// 初始化当前位置跟踪
		currentRouteSegmentIndex = 0;
		progressOnCurrentSegment = 0f;
		
		// 然后设置路径段距离信息，用于根据距离调整箭头大小
		if (arPathOverlay != null) {
			arPathOverlay.setSegmentDistances(indoorSegmentDistances, indoorTotalDistanceMeters);
		}
		
		updateIndoorGuidance();
		updateIndoorArrowRotation();
		
		// 启动定期更新，模拟用户移动
		startIndoorPositionTracking();
	}

	/**
	 * 验证路径中所有节点都有GPS坐标
	 */
	private void verifyRouteGpsCoordinates(ArrayList<IndoorPoi> routePoints) {
		boolean allHaveGps = true;
		for (IndoorPoi poi : routePoints) {
			if (poi.getLatitude() == 0.0 && poi.getLongitude() == 0.0) {
				allHaveGps = false;
				Log.w("ARNav", String.format("路径节点 '%s' (%s) 没有GPS坐标，将使用归一化坐标计算", 
					poi.getId(), poi.getName()));
			}
		}
		if (allHaveGps) {
			Log.i("ARNav", String.format("路径中所有 %d 个节点都已配置GPS坐标，将使用GPS计算距离和方向", 
				routePoints.size()));
		}
	}

	private void computeIndoorDistances() {
		indoorSegmentDistances.clear();
		indoorTotalDistanceMeters = 0f;
		for (int i = 0; i < indoorRoutePoints.size() - 1; i++) {
			IndoorPoi from = indoorRoutePoints.get(i);
			IndoorPoi to = indoorRoutePoints.get(i + 1);
			
			// 优先使用GPS坐标计算距离，更准确
			float distance = 0f;
			if (from.getLatitude() != 0.0 || from.getLongitude() != 0.0) {
				if (to.getLatitude() != 0.0 || to.getLongitude() != 0.0) {
					// 使用GPS坐标计算实际距离
					float[] results = new float[1];
					Location.distanceBetween(
						from.getLatitude(), from.getLongitude(),
						to.getLatitude(), to.getLongitude(), results);
					distance = results[0];
					Log.v("ARNav", String.format("使用GPS计算段距离: %s -> %s = %.2f米", 
						from.getName(), to.getName(), distance));
				}
			}
			
			// 如果GPS坐标不可用，使用归一化坐标计算（兼容旧数据）
			if (distance == 0f) {
				float dx = to.getNormalizedX() - from.getNormalizedX();
				float dy = to.getNormalizedY() - from.getNormalizedY();
				distance = (float) Math.sqrt(dx * dx + dy * dy) * INDOOR_MAP_SCALE_METERS;
				Log.v("ARNav", String.format("使用归一化坐标计算段距离: %s -> %s = %.2f米", 
					from.getName(), to.getName(), distance));
			}
			
			indoorSegmentDistances.add(distance);
			indoorTotalDistanceMeters += distance;
		}
		Log.d("ARNav", String.format("路径总距离: %.2f米 (共%d段)", 
			indoorTotalDistanceMeters, indoorSegmentDistances.size()));
	}

	private void updateIndoorGuidance() {
		if (!isIndoorMode || indoorRoutePoints.size() < 2) {
			Log.w("ARNav", "updateIndoorGuidance: 不在室内模式或路径点不足");
			return;
		}
		
		// 使用GPS位置实时计算剩余距离
		float remainingDistance = 0f;
		if (lastLocation != null && indoorDestinationPoi != null) {
			// 使用 Location.distanceBetween 计算GPS位置到目的地的实际距离
			double destLat = indoorDestinationPoi.getLatitude();
			double destLng = indoorDestinationPoi.getLongitude();
			
			if (destLat != 0.0 || destLng != 0.0) {
				// 目的地有GPS坐标，使用GPS实时计算距离
				float[] results = new float[1];
				Location.distanceBetween(
					lastLocation.getLatitude(), lastLocation.getLongitude(),
					destLat, destLng, results);
				remainingDistance = results[0];
				
				// 详细日志（仅在距离变化较大时输出，避免日志过多）
				Log.v("ARNav", String.format("GPS实时距离计算: 用户位置(%.6f, %.6f) -> 目的地(%.6f, %.6f), 剩余距离=%.2f米", 
					lastLocation.getLatitude(), lastLocation.getLongitude(),
					destLat, destLng, remainingDistance));
			} else {
				// 目的地没有GPS坐标，使用归一化坐标计算（兼容旧数据）
				IndoorPoi currentPoi = getCurrentPosition();
				if (currentPoi != null) {
					remainingDistance = calculateRemainingDistance(currentPoi);
					Log.w("ARNav", "目的地无GPS坐标，使用归一化坐标计算距离（建议为目的地配置GPS坐标）");
				}
			}
		} else {
			// GPS未定位，使用归一化坐标计算（兼容旧逻辑）
			if (lastLocation == null) {
				Log.w("ARNav", "GPS未定位，使用归一化坐标计算距离（请确保GPS已开启）");
			}
			IndoorPoi currentPoi = getCurrentPosition();
			if (currentPoi != null) {
				remainingDistance = calculateRemainingDistance(currentPoi);
			}
		}
		
		// 更新UI显示剩余距离（实时更新）
		if (arHintDistance != null) {
			// 确保距离显示正确：靠近时减少，远离时增加
			// 使用更精确的显示格式
			if (remainingDistance < 1) {
				// 小于1米，显示为米（保留1位小数）
				arHintDistance.setText(String.format("%.1f 米", remainingDistance));
			} else if (remainingDistance < 1000) {
				// 1-1000米，显示为整数米
				arHintDistance.setText(String.format("%.0f 米", remainingDistance));
			} else {
				// 大于1000米，显示为公里（保留1位小数）
				arHintDistance.setText(String.format("%.1f 公里", remainingDistance / 1000f));
			}
		}
		
		// 更新当前位置显示（实时显示GPS坐标）
		if (arCurrentLocation != null && lastLocation != null) {
			// 显示GPS坐标和精度
			arCurrentLocation.setText(String.format("GPS: %.6f, %.6f (精度: %.1f米)", 
				lastLocation.getLatitude(), lastLocation.getLongitude(), lastLocation.getAccuracy()));
		} else if (arCurrentLocation != null) {
			arCurrentLocation.setText("GPS定位中...");
		}

		if (arEstimatedTime != null) {
			int estimatedSeconds = (int) (remainingDistance / INDOOR_WALK_SPEED_MPS);
			if (estimatedSeconds < 60) {
				arEstimatedTime.setText(estimatedSeconds + "秒");
			} else {
				int minutes = estimatedSeconds / 60;
				int seconds = estimatedSeconds % 60;
				if (seconds > 0) {
					arEstimatedTime.setText(minutes + "分" + seconds + "秒");
				} else {
					arEstimatedTime.setText(minutes + "分钟");
				}
			}
		}

		// 计算目的地相对于当前位置的方向
		IndoorPoi destinationPoi = indoorRoutePoints.get(indoorRoutePoints.size() - 1);
		
		// 优先使用GPS计算方向，否则使用归一化坐标
		if (arHintDirection != null) {
			if (lastLocation != null && destinationPoi != null) {
				double destLat = destinationPoi.getLatitude();
				double destLng = destinationPoi.getLongitude();
				
				if (destLat != 0.0 || destLng != 0.0) {
					// 使用GPS计算方向
					Location destLocation = new Location("destination");
					destLocation.setLatitude(destLat);
					destLocation.setLongitude(destLng);
					float bearing = lastLocation.bearingTo(destLocation);
					// 转换为方向文字
					arHintDirection.setText(humanizeBearing(bearing));
				} else {
					// 使用归一化坐标计算方向
					IndoorPoi currentPoi = getCurrentPosition();
					if (currentPoi != null) {
						float dx = destinationPoi.getNormalizedX() - currentPoi.getNormalizedX();
						float dy = destinationPoi.getNormalizedY() - currentPoi.getNormalizedY();
						arHintDirection.setText(indoorDirectionLabel(dx, dy));
					} else {
						arHintDirection.setText("--");
					}
				}
			} else {
				// GPS未定位，使用归一化坐标
				IndoorPoi currentPoi = getCurrentPosition();
				if (currentPoi != null && destinationPoi != null) {
					float dx = destinationPoi.getNormalizedX() - currentPoi.getNormalizedX();
					float dy = destinationPoi.getNormalizedY() - currentPoi.getNormalizedY();
					arHintDirection.setText(indoorDirectionLabel(dx, dy));
				} else {
					arHintDirection.setText("--");
				}
			}
		}

		// 获取下一个目标点（用于提示）
		IndoorPoi nextTargetPoi = getNextTargetPoi();
		if (arNavHint != null && nextTargetPoi != null) {
			if (currentRouteSegmentIndex >= indoorRoutePoints.size() - 1) {
				arNavHint.setText("即将到达目的地");
			} else {
				arNavHint.setText("前往 " + nextTargetPoi.getName());
			}
		}
	}

	/**
	 * 更新室内导航箭头方向（考虑设备旋转）
	 * 箭头应该始终指向目标方向，无论设备如何旋转
	 */
	private void updateIndoorArrowRotation() {
		if (!isIndoorMode || indoorRoutePoints.size() < 2 || arArrowView == null) return;
		
		float targetBearingDeg = 0f;
		
		// 优先使用GPS计算方向
		if (lastLocation != null && indoorDestinationPoi != null) {
			double destLat = indoorDestinationPoi.getLatitude();
			double destLng = indoorDestinationPoi.getLongitude();
			
			if (destLat != 0.0 || destLng != 0.0) {
				// 使用GPS位置计算方向
				Location destLocation = new Location("destination");
				destLocation.setLatitude(destLat);
				destLocation.setLongitude(destLng);
				targetBearingDeg = lastLocation.bearingTo(destLocation);
				if (targetBearingDeg < 0) targetBearingDeg += 360f;
				
				Log.v("ARNav", String.format("GPS方向计算: 目标方位角=%.1f度", targetBearingDeg));
			} else {
				// 目的地没有GPS坐标，使用归一化坐标计算（兼容旧数据）
				IndoorPoi currentPoi = getCurrentPosition();
				if (currentPoi != null) {
					IndoorPoi destinationPoi = indoorRoutePoints.get(indoorRoutePoints.size() - 1);
					float dx = destinationPoi.getNormalizedX() - currentPoi.getNormalizedX();
					float dy = destinationPoi.getNormalizedY() - currentPoi.getNormalizedY();
					targetBearingDeg = (float) Math.toDegrees(Math.atan2(dx, -dy));
					if (targetBearingDeg < 0) targetBearingDeg += 360f;
				}
			}
		} else {
			// GPS未定位，使用归一化坐标计算（兼容旧逻辑）
			IndoorPoi currentPoi = getCurrentPosition();
			if (currentPoi != null) {
				IndoorPoi destinationPoi = indoorRoutePoints.get(indoorRoutePoints.size() - 1);
				float dx = destinationPoi.getNormalizedX() - currentPoi.getNormalizedX();
				float dy = destinationPoi.getNormalizedY() - currentPoi.getNormalizedY();
				targetBearingDeg = (float) Math.toDegrees(Math.atan2(dx, -dy));
				if (targetBearingDeg < 0) targetBearingDeg += 360f;
			}
		}
		
		// 计算设备朝向角度（已平滑处理）
		float deviceHeadingDeg = smoothedAzimuthDeg;
		
		// 计算相对角度：目标方向相对于设备朝向的角度
		// 这个角度就是箭头需要旋转的角度
		float relativeAngle = targetBearingDeg - deviceHeadingDeg;
		// 归一化到 [-180, 180] 范围
		while (relativeAngle > 180f) relativeAngle -= 360f;
		while (relativeAngle < -180f) relativeAngle += 360f;
		
		// 箭头图标默认指向右下方（约45度），需要调整
		// 相对角度0度表示目标在设备正前方，箭头应该指向上方（-90度）
		// 所以最终旋转角度 = 相对角度 - 90度
		float rotation = relativeAngle - 90f;
		
		// 使用平滑动画更新箭头旋转
		if (displayedArrowDeg360 == null) {
			displayedArrowDeg360 = normalize0to360(rotation);
			arArrowView.setRotation(displayedArrowDeg360);
		} else {
			float targetRotation = normalize0to360(rotation);
			float diff = shortestDeltaDeg(displayedArrowDeg360, targetRotation);
			final float alpha = 0.25f;
			float step = diff * alpha;
			final float maxStep = 12f;
			if (step > maxStep) step = maxStep;
			if (step < -maxStep) step = -maxStep;
			displayedArrowDeg360 = normalize0to360(displayedArrowDeg360 + step);
			arArrowView.setRotation(displayedArrowDeg360);
		}
	}
	
	/**
	 * 获取当前位置（基于当前段和进度）
	 */
	private IndoorPoi getCurrentPosition() {
		if (indoorRoutePoints.isEmpty()) return null;
		if (currentRouteSegmentIndex >= indoorRoutePoints.size() - 1) {
			return indoorRoutePoints.get(indoorRoutePoints.size() - 1);
		}
		
		IndoorPoi from = indoorRoutePoints.get(currentRouteSegmentIndex);
		IndoorPoi to = indoorRoutePoints.get(currentRouteSegmentIndex + 1);
		
		// 在当前段上插值
		float x = from.getNormalizedX() + (to.getNormalizedX() - from.getNormalizedX()) * progressOnCurrentSegment;
		float y = from.getNormalizedY() + (to.getNormalizedY() - from.getNormalizedY()) * progressOnCurrentSegment;
		
		// 创建一个临时POI表示当前位置
		return new IndoorPoi("current", "当前位置", "当前位置", 1, x, y, "当前位置");
	}
	
	/**
	 * 计算剩余距离（从当前位置到目的地的实际距离）
	 * 使用直线距离计算，这样当用户靠近目的地时距离减少，远离时距离增加
	 * 
	 * 计算逻辑：
	 * 1. 计算当前位置和目的地的归一化坐标差值
	 * 2. 使用欧几里得距离公式计算直线距离
	 * 3. 转换为实际距离（米）
	 * 
	 * 当用户沿着路径前进时，当前位置会逐渐接近目的地，直线距离会减少
	 * 当用户后退时，当前位置会远离目的地，直线距离会增加
	 */
	private float calculateRemainingDistance(IndoorPoi currentPoi) {
		if (currentPoi == null || indoorRoutePoints.isEmpty()) {
			Log.w("ARNav", "calculateRemainingDistance: 参数无效");
			return 0f;
		}
		
		IndoorPoi destinationPoi = indoorRoutePoints.get(indoorRoutePoints.size() - 1);
		if (destinationPoi == null) {
			Log.w("ARNav", "calculateRemainingDistance: 目的地POI为null");
			return 0f;
		}
		
		// 计算当前位置到目的地的直线距离（归一化坐标）
		float dx = destinationPoi.getNormalizedX() - currentPoi.getNormalizedX();
		float dy = destinationPoi.getNormalizedY() - currentPoi.getNormalizedY();
		float normalizedDistance = (float) Math.sqrt(dx * dx + dy * dy);
		
		// 转换为实际距离（米）
		float actualDistance = normalizedDistance * INDOOR_MAP_SCALE_METERS;
		
	
		// 确保距离不为负数
		if (actualDistance < 0) {
			actualDistance = 0f;
		}
		
		Log.v("ARNav", String.format("计算剩余距离: 当前位置(%.3f, %.3f) -> 目的地(%.3f, %.3f), 归一化距离=%.3f, 实际距离=%.2f米", 
			currentPoi.getNormalizedX(), currentPoi.getNormalizedY(),
			destinationPoi.getNormalizedX(), destinationPoi.getNormalizedY(),
			normalizedDistance, actualDistance));
		
		return actualDistance;
	}
	
	/**
	 * 获取下一个目标点
	 */
	private IndoorPoi getNextTargetPoi() {
		if (indoorRoutePoints.isEmpty()) return null;
		if (currentRouteSegmentIndex >= indoorRoutePoints.size() - 1) {
			return indoorRoutePoints.get(indoorRoutePoints.size() - 1);
		}
		return indoorRoutePoints.get(currentRouteSegmentIndex + 1);
	}
	
	/**
	 * 启动室内位置跟踪（定期更新UI，但不自动移动位置）
	 * 位置更新应该由实际的位置传感器或用户输入触发
	 */
	private void startIndoorPositionTracking() {
		if (updateHandler != null) {
			updateHandler.removeCallbacksAndMessages(null);
		}
		updateHandler = new android.os.Handler(android.os.Looper.getMainLooper());
		
		// 定期更新UI显示（但不自动移动位置）
		// 位置更新应该由实际的位置传感器或用户输入触发
		updateHandler.post(new Runnable() {
			@Override
			public void run() {
				if (!isIndoorMode || indoorRoutePoints.size() < 2) return;
				
				// 只更新UI显示，不自动移动位置
				updateIndoorGuidance();
				updateIndoorArrowRotation();
				
				// 更新路径覆盖层
				if (arPathOverlay != null) {
					IndoorPoi currentPoi = getCurrentPosition();
					if (currentPoi != null) {
						// 更新路径点，从当前位置开始
						List<PointF> updatedPoints = new ArrayList<>();
						updatedPoints.add(new PointF(currentPoi.getNormalizedX(), currentPoi.getNormalizedY()));
						for (int i = currentRouteSegmentIndex + 1; i < indoorRoutePoints.size(); i++) {
							IndoorPoi poi = indoorRoutePoints.get(i);
							updatedPoints.add(new PointF(poi.getNormalizedX(), poi.getNormalizedY()));
						}
						arPathOverlay.setNormalizedPoints(updatedPoints);
						
						// 更新剩余距离（使用实际距离）
						float remainingDist = calculateRemainingDistance(currentPoi);
						
						// 为了路径覆盖层显示，计算从当前位置到目的地的路径段距离
						// 但使用实际距离作为总距离
						List<Float> remainingDistances = new ArrayList<>();
						if (currentRouteSegmentIndex < indoorSegmentDistances.size()) {
							remainingDistances.add(indoorSegmentDistances.get(currentRouteSegmentIndex) * (1f - progressOnCurrentSegment));
						}
						for (int i = currentRouteSegmentIndex + 1; i < indoorSegmentDistances.size(); i++) {
							remainingDistances.add(indoorSegmentDistances.get(i));
						}
						// 使用实际计算的剩余距离，而不是路径段累加距离
						arPathOverlay.setSegmentDistances(remainingDistances, remainingDist);
					}
				}
				
				// 检查是否到达目的地
				if (currentRouteSegmentIndex >= indoorRoutePoints.size() - 1 && progressOnCurrentSegment >= 0.99f) {
					if (arNavHint != null) {
						arNavHint.setText("已到达目的地");
					}
					return; // 停止更新
				}
				
				// 继续更新UI（每500ms刷新一次显示）
				updateHandler.postDelayed(this, 500);
			}
		});
	}
	
	/**
	 * 更新用户位置（由外部调用，例如位置传感器或用户输入）
	 * @param moveDistanceMeters 移动的距离（米），正数表示前进，负数表示后退
	 */
	public void updateUserPosition(float moveDistanceMeters) {
		if (!isIndoorMode || indoorRoutePoints.size() < 2) {
			Log.w("ARNav", "updateUserPosition: 不在室内模式或路径点不足");
			return;
		}
		
		// 记录更新前的位置和距离
		IndoorPoi oldPoi = getCurrentPosition();
		float oldDistance = oldPoi != null ? calculateRemainingDistance(oldPoi) : 0f;
		
		// 更新当前位置（基于移动距离）
		updateCurrentPosition(moveDistanceMeters);
		
		// 记录更新后的位置和距离
		IndoorPoi newPoi = getCurrentPosition();
		float newDistance = newPoi != null ? calculateRemainingDistance(newPoi) : 0f;
		
		// 计算距离变化
		float distanceChange = newDistance - oldDistance;
		String changeDirection = distanceChange < 0 ? "减少" : (distanceChange > 0 ? "增加" : "不变");
		
		Log.d("ARNav", String.format("位置更新: 移动 %.2f 米, 段索引: %d, 进度: %.3f, 剩余距离: %.2f -> %.2f 米 (%s %.2f 米)", 
			moveDistanceMeters, currentRouteSegmentIndex, progressOnCurrentSegment, 
			oldDistance, newDistance, changeDirection, Math.abs(distanceChange)));
		
		// 验证距离变化是否符合预期
		// 如果用户前进（moveDistanceMeters > 0），距离应该减少或不变（如果路径不是直线）
		// 如果用户后退（moveDistanceMeters < 0），距离应该增加
		if (moveDistanceMeters > 0 && distanceChange > 0.5f) {
			Log.w("ARNav", "警告: 用户前进但剩余距离增加，可能路径计算有问题");
		} else if (moveDistanceMeters < 0 && distanceChange < -0.5f) {
			Log.w("ARNav", "警告: 用户后退但剩余距离减少，可能路径计算有问题");
		}
		
		// 立即更新UI（不使用Handler延迟，确保实时更新）
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				updateIndoorGuidance();
				updateIndoorArrowRotation();
				
				// 更新路径覆盖层
				if (arPathOverlay != null) {
					IndoorPoi currentPoi = getCurrentPosition();
					if (currentPoi != null) {
						// 更新路径点，从当前位置开始
						List<PointF> updatedPoints = new ArrayList<>();
						updatedPoints.add(new PointF(currentPoi.getNormalizedX(), currentPoi.getNormalizedY()));
						for (int i = currentRouteSegmentIndex + 1; i < indoorRoutePoints.size(); i++) {
							IndoorPoi poi = indoorRoutePoints.get(i);
							updatedPoints.add(new PointF(poi.getNormalizedX(), poi.getNormalizedY()));
						}
						arPathOverlay.setNormalizedPoints(updatedPoints);
						
						// 更新剩余距离（使用实际距离）
						float remainingDist = calculateRemainingDistance(currentPoi);
						
						// 为了路径覆盖层显示，计算从当前位置到目的地的路径段距离
						List<Float> remainingDistances = new ArrayList<>();
						if (currentRouteSegmentIndex < indoorSegmentDistances.size()) {
							remainingDistances.add(indoorSegmentDistances.get(currentRouteSegmentIndex) * (1f - progressOnCurrentSegment));
						}
						for (int i = currentRouteSegmentIndex + 1; i < indoorSegmentDistances.size(); i++) {
							remainingDistances.add(indoorSegmentDistances.get(i));
						}
						arPathOverlay.setSegmentDistances(remainingDistances, remainingDist);
					}
				}
			}
		});
	}
	
	/**
	 * 更新当前位置（基于移动距离）
	 * @param moveDistanceMeters 移动的距离（米），正数表示前进，负数表示后退
	 */
	private void updateCurrentPosition(float moveDistanceMeters) {
		if (moveDistanceMeters == 0) return;
		
		if (moveDistanceMeters > 0) {
			// 前进
			if (currentRouteSegmentIndex >= indoorSegmentDistances.size()) return;
			
			float currentSegmentDistance = indoorSegmentDistances.get(currentRouteSegmentIndex);
			float remainingOnSegment = currentSegmentDistance * (1f - progressOnCurrentSegment);
			
			if (moveDistanceMeters >= remainingOnSegment) {
				// 移动到下一段
				moveDistanceMeters -= remainingOnSegment;
				currentRouteSegmentIndex++;
				progressOnCurrentSegment = 0f;
				
				// 如果还有剩余距离，继续移动到下一段
				if (currentRouteSegmentIndex < indoorSegmentDistances.size() && moveDistanceMeters > 0) {
					updateCurrentPosition(moveDistanceMeters);
				}
			} else {
				// 在当前段上移动
				float progressDelta = moveDistanceMeters / currentSegmentDistance;
				progressOnCurrentSegment += progressDelta;
				if (progressOnCurrentSegment > 1f) progressOnCurrentSegment = 1f;
			}
		} else {
			// 后退（负数）
			float absDistance = -moveDistanceMeters;
			
			if (currentRouteSegmentIndex < 0) return;
			
			float currentSegmentDistance = currentRouteSegmentIndex < indoorSegmentDistances.size() 
				? indoorSegmentDistances.get(currentRouteSegmentIndex) : 0f;
			float traveledOnSegment = currentSegmentDistance * progressOnCurrentSegment;
			
			if (absDistance >= traveledOnSegment) {
				// 退回到上一段
				absDistance -= traveledOnSegment;
				currentRouteSegmentIndex--;
				if (currentRouteSegmentIndex >= 0 && currentRouteSegmentIndex < indoorSegmentDistances.size()) {
					progressOnCurrentSegment = 1f;
					// 如果还有剩余距离，继续后退
					if (absDistance > 0) {
						updateCurrentPosition(-absDistance);
					}
				} else {
					// 已经退回到起点
					currentRouteSegmentIndex = 0;
					progressOnCurrentSegment = 0f;
				}
			} else {
				// 在当前段上后退
				float progressDelta = absDistance / currentSegmentDistance;
				progressOnCurrentSegment -= progressDelta;
				if (progressOnCurrentSegment < 0f) progressOnCurrentSegment = 0f;
			}
		}
	}
	
	/**
	 * 停止室内位置跟踪
	 */
	private void stopIndoorPositionTracking() {
		if (updateHandler != null) {
			updateHandler.removeCallbacksAndMessages(null);
			updateHandler = null;
		}
	}

	private List<PointF> convertToPointFs(List<IndoorPoi> pois) {
		List<PointF> points = new ArrayList<>();
		for (IndoorPoi poi : pois) {
			points.add(new PointF(poi.getNormalizedX(), poi.getNormalizedY()));
		}
		return points;
	}

	/**
	 * 根据坐标轴方向（上北下南左西右东）计算方向标签
	 * @param dx 目标相对于起点的X方向差值（>0表示东，<0表示西）
	 * @param dy 目标相对于起点的Y方向差值（>0表示南，<0表示北）
	 * @return 方向文字（如"正北"、"东北"等）
	 */
	private String indoorDirectionLabel(float dx, float dy) {
		// 基于坐标轴方向计算角度：
		// 在屏幕坐标系中：X轴从左到右（西到东），Y轴从上到下（北到南）
		// 使用 atan2(dx, -dy) 计算角度，使0度对应正北方：
		// - dx = 0, dy < 0（目标在正北方）-> atan2(0, -dy) = 0度 ✓
		// - dx > 0, dy = 0（目标在正东方）-> atan2(dx, 0) = 90度 ✓
		// - dx = 0, dy > 0（目标在正南方）-> atan2(0, -dy) = 180度 ✓
		// - dx < 0, dy = 0（目标在正西方）-> atan2(dx, 0) = -90度 = 270度 ✓
		float angle = (float) Math.toDegrees(Math.atan2(dx, -dy));
		// 将角度归一化到 [0, 360) 范围
		if (angle < 0) angle += 360f;
		// 0度 = 北，90度 = 东，180度 = 南，270度 = 西
		return humanizeBearing(angle);
	}

    private void updateArrowRotation(float bearingToTargetDeg) {
        // 将"设备磁北朝向"修正为"真北朝向"
        float trueHeadingDeg = (smoothedAzimuthDeg + declinationDeg + 360f) % 360f;
		Log.i("trueHeadingDeg====", String.valueOf(trueHeadingDeg));
		Log.i("bearingToTargetDeg====", String.valueOf(bearingToTargetDeg));
        // 计算"目标相对设备朝向"的相对角度差（可能是负数）
        float relativeAngle = bearingToTargetDeg - trueHeadingDeg;
		Log.i("relativeAngle====", String.valueOf(relativeAngle));
        // 将相对角度归一化到 [-180, 180] 范围（这是当前帧的包装值）
        while (relativeAngle > 180f) relativeAngle -= 360f;
        while (relativeAngle < -180f) relativeAngle += 360f;

		Log.i("relativeAngle2====", String.valueOf(relativeAngle));
        // 使用展开的角度来保持连续性，避免跨越边界时的跳跃
        if (unwrappedRelativeAngleDeg != null) {
            // 计算从展开角度到当前包装角度的可能候选值
            // 尝试 relativeAngle, relativeAngle + 360, relativeAngle - 360
            float candidate1 = relativeAngle;
            float candidate2 = relativeAngle + 360f;
            float candidate3 = relativeAngle - 360f;
            
            // 选择与上一次展开角度最接近的候选值（保持连续性）
            float diff1 = Math.abs(candidate1 - unwrappedRelativeAngleDeg);
            float diff2 = Math.abs(candidate2 - unwrappedRelativeAngleDeg);
            float diff3 = Math.abs(candidate3 - unwrappedRelativeAngleDeg);
            
            if (diff2 <= diff1 && diff2 <= diff3) {
                unwrappedRelativeAngleDeg = candidate2;
            } else if (diff3 <= diff1 && diff3 <= diff2) {
                unwrappedRelativeAngleDeg = candidate3;
            } else {
                unwrappedRelativeAngleDeg = candidate1;
            }
        } else {
            // 首次设置，直接使用包装值
            unwrappedRelativeAngleDeg = relativeAngle;
        }
        Log.i("unwrappedRelative", String.valueOf(unwrappedRelativeAngleDeg));
        // 将展开的相对角度转换为箭头显示的绝对角度 [0, 360)
        float targetRotation360 = normalize0to360(unwrappedRelativeAngleDeg);
		Log.i("targetRotation360", String.valueOf(targetRotation360));
        applyArrowRotation360(targetRotation360);
    }

    private void applyArrowRotation360(float targetRotation360) {
        if (displayedArrowDeg360 == null) {
            displayedArrowDeg360 = targetRotation360;
            arArrowView.setRotation(displayedArrowDeg360);
            return;
        }
        // Shortest-path delta in [-180,180]
        float diff = shortestDeltaDeg(displayedArrowDeg360, targetRotation360);
		Log.i("diff====", String.valueOf(diff));
        final float alpha = 0.25f; // smoothing factor
        float step = diff * alpha;
        // Clamp per-frame step to avoid visual jumps near wrap-around
        final float maxStep = 12f; // degrees per frame
        if (step > maxStep) step = maxStep;
        if (step < -maxStep) step = -maxStep;
        float newRotation = normalize0to360(displayedArrowDeg360 + step);
        
        // 使用动画实现平滑旋转（类似百度地图的流畅效果）
        if (Math.abs(diff) > 1f) { // 只有当角度变化足够大时才使用动画
            RotateAnimation rotateAnimation = new RotateAnimation(
                displayedArrowDeg360,
                newRotation,
                RotateAnimation.RELATIVE_TO_SELF, 0.5f,
                RotateAnimation.RELATIVE_TO_SELF, 0.5f
            );
            rotateAnimation.setDuration(200); // 200ms动画时长
            rotateAnimation.setInterpolator(new LinearInterpolator());
            rotateAnimation.setFillAfter(true);
            arArrowView.startAnimation(rotateAnimation);
        }
        
        displayedArrowDeg360 = newRotation;
		Log.i("displayedArrowDeg360", String.valueOf(displayedArrowDeg360));
        // 设置最终旋转角度，避免动画结束后角度不对
        arArrowView.setRotation(displayedArrowDeg360);
    }

    // 角度归一化到 [0,360)
    private float normalize0to360(float deg) {
        float a = deg % 360f;
        if (a < 0) a += 360f;
        return a;
    }

    // 计算“最短角差”：从 from → to 的最短旋转角，范围 [-180,180]
    private float shortestDeltaDeg(float fromDeg360, float toDeg360) {
        float diff = (toDeg360 - fromDeg360 + 540f) % 360f - 180f;
        return diff;
    }

	private Location createTargetLocation() {
		Location l = new Location("target");
		l.setLatitude(targetLat);
		l.setLongitude(targetLng);
		return l;
	}

    private void updateDeclination(Location location) {
        try {
            GeomagneticField field = new GeomagneticField(
                    (float) location.getLatitude(),
                    (float) location.getLongitude(),
                    (float) (location.hasAltitude() ? location.getAltitude() : 0.0),
                    System.currentTimeMillis());
            declinationDeg = field.getDeclination();
        } catch (Exception ignored) { declinationDeg = 0f; }
    }

	private String humanizeBearing(float bearingDeg) {
		float b = (bearingDeg % 360 + 360) % 360;
		if (b >= 337.5 || b < 22.5) return "正北";
		if (b < 67.5) return "东北";
		if (b < 112.5) return "正东";
		if (b < 157.5) return "东南";
		if (b < 202.5) return "正南";
		if (b < 247.5) return "西南";
		if (b < 292.5) return "正西";
		return "西北";
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == REQ_PERMISSIONS) {
			boolean allGranted = true;
			for (int r : grantResults) {
				if (r != PackageManager.PERMISSION_GRANTED) { allGranted = false; break; }
			}
			if (allGranted) {
				startCamera();
				if (!isIndoorMode) {
				startSensors();
				startLocationUpdates();
				} else {
					updateIndoorGuidance();
					updateIndoorArrowRotation();
				}
			} else {
				Toast.makeText(this, "缺少权限，无法开启AR导航", Toast.LENGTH_SHORT).show();
				finish();
			}
		}
	}
}


