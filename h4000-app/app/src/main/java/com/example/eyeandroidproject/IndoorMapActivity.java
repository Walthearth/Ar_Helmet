package com.example.eyeandroidproject;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.eyeandroidproject.model.IndoorMapGraph;
import com.example.eyeandroidproject.model.IndoorPoi;
import com.example.eyeandroidproject.model.IndoorSegment;
import com.example.eyeandroidproject.ui.IndoorMapView;

import java.util.ArrayList;
import java.util.List;

/**
 * 室内平面图选择界面：支持点击地图或列表选择目的地，并发起 AR 导航
 */
public class IndoorMapActivity extends BaseVoiceActivity {

    private IndoorMapView indoorMapView;
    private LinearLayout destinationListContainer;
    private TextView selectedDestinationText;
    private Button startNavButton;

    private IndoorMapGraph mapGraph;
    private IndoorPoi currentPoi;
    private IndoorPoi selectedDestination;
    
    private LocationManager locationManager;
    private Location userLocation;
    private LocationListener locationListener;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_indoor_map);

            indoorMapView = findViewById(R.id.indoorMapView);
            destinationListContainer = findViewById(R.id.destinationListContainer);
            selectedDestinationText = findViewById(R.id.selectedDestinationText);
            startNavButton = findViewById(R.id.startIndoorNavButton);
            ImageButton backButton = findViewById(R.id.backToMainButton);

            if (indoorMapView == null) {
                Toast.makeText(this, "地图视图初始化失败", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            if (destinationListContainer == null) {
                Toast.makeText(this, "目的地列表容器初始化失败", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            // 初始化定位服务
            initLocationService();
            
            // 获取用户当前位置并创建地图
            createMapWithUserLocation();
            
            // 检查地图是否创建成功
            if (mapGraph == null) {
                // createMapWithUserLocation 中已经处理了错误，这里直接返回
                return;
            }

            currentPoi = mapGraph.getPoiById("entrance");
            if (currentPoi == null) {
                Toast.makeText(this, "地图数据初始化失败：找不到入口", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            indoorMapView.setData(mapGraph.getPois(), mapGraph.getSegments());
            indoorMapView.setSelectedPoi(currentPoi);
            indoorMapView.setOnPoiSelectedListener(this::onPoiSelectedFromMap);

            renderDestinations();

            if (backButton != null) {
                backButton.setOnClickListener(v -> finish());
            }
            if (startNavButton != null) {
                startNavButton.setOnClickListener(v -> startIndoorNavigation());
            }
        } catch (Exception e) {
            Toast.makeText(this, "初始化失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
            finish();
        }
    }

    private void renderDestinations() {
        if (destinationListContainer == null || mapGraph == null || currentPoi == null) {
            return;
        }
        destinationListContainer.removeAllViews();
        List<IndoorPoi> poiList = mapGraph.getPois();
        if (poiList == null) {
            return;
        }
        for (IndoorPoi poi : poiList) {
            if (poi == null || poi.getId() == null || poi.getId().equals(currentPoi.getId())) {
                continue;
            }

            Button chip = new Button(this);
            chip.setText(poi.getName() != null ? poi.getName() : "未知位置");
            chip.setAllCaps(false);
            chip.setTextSize(13); // 适配小屏
            chip.setPadding(24, 16, 24, 16);
            try {
                chip.setBackgroundResource(R.drawable.bg_destination_chip);
            } catch (Exception e) {
                // 如果资源不存在，使用默认背景
                chip.setBackgroundColor(0xFF424242);
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    chip.setTextColor(getResources().getColor(android.R.color.white, null));
                }
            } catch (Exception e) {
                chip.setTextColor(0xFFFFFFFF);
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.bottomMargin = (int) (getResources().getDisplayMetrics().density * 8);
            chip.setLayoutParams(params);
            chip.setOnClickListener(v -> {
                selectedDestination = poi;
                if (indoorMapView != null) {
                    indoorMapView.setSelectedPoi(poi);
                }
                if (selectedDestinationText != null) {
                    selectedDestinationText.setText("目的地：" + (poi.getName() != null ? poi.getName() : "未知位置"));
                }
            });
            destinationListContainer.addView(chip);
        }
    }

    private void onPoiSelectedFromMap(IndoorPoi poi) {
        if (poi == null || currentPoi == null) {
            return;
        }
        if (poi.getId() != null && poi.getId().equals(currentPoi.getId())) {
            Toast.makeText(this, "当前位置：" + (poi.getName() != null ? poi.getName() : "未知"), Toast.LENGTH_SHORT).show();
            return;
        }
        selectedDestination = poi;
        if (selectedDestinationText != null) {
            selectedDestinationText.setText("目的地：" + (poi.getName() != null ? poi.getName() : "未知位置"));
        }
    }

    private void startIndoorNavigation() {
        if (selectedDestination == null) {
            Toast.makeText(this, "请选择一个目的地", Toast.LENGTH_SHORT).show();
            return;
        }
        if (mapGraph == null || currentPoi == null || currentPoi.getId() == null || selectedDestination.getId() == null) {
            Toast.makeText(this, "地图数据错误", Toast.LENGTH_SHORT).show();
            return;
        }
        List<IndoorPoi> path = mapGraph.shortestPath(currentPoi.getId(), selectedDestination.getId());
        if (path == null || path.isEmpty()) {
            Toast.makeText(this, "无法规划路线，请检查地图配置", Toast.LENGTH_SHORT).show();
            return;
        }
        if (indoorMapView != null) {
            indoorMapView.setRoute(path);
        }

        Intent intent = new Intent(this, ArNavigationActivity.class);
        intent.putParcelableArrayListExtra(ArNavigationActivity.EXTRA_ROUTE_POINTS, new ArrayList<>(path));
        intent.putExtra(ArNavigationActivity.EXTRA_ROUTE_MODE, ArNavigationActivity.ROUTE_MODE_INDOOR);
        startActivity(intent);
    }
    
    /**
     * 初始化定位服务
     */
    private void initLocationService() {
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (locationManager == null) {
            android.util.Log.w("IndoorMapActivity", "LocationManager不可用");
            return;
        }
        
        // 创建位置监听器
        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                userLocation = location;
                android.util.Log.d("IndoorMapActivity", 
                    String.format("用户位置更新: (%.6f, %.6f), 精度=%.1f米", 
                        location.getLatitude(), location.getLongitude(), location.getAccuracy()));
            }
        };
    }
    
    /**
     * 获取用户当前位置并创建地图
     */
    private void createMapWithUserLocation() {
        double userLat = 0.0;
        double userLng = 0.0;
        
        // 检查定位权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) 
                == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) 
                == PackageManager.PERMISSION_GRANTED) {
            
            // 尝试获取最后已知位置
            try {
                if (locationManager != null) {
                    Location lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                    if (lastKnownLocation == null) {
                        lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                    }
                    
                    if (lastKnownLocation != null) {
                        userLat = lastKnownLocation.getLatitude();
                        userLng = lastKnownLocation.getLongitude();
                        userLocation = lastKnownLocation;
                        android.util.Log.i("IndoorMapActivity", 
                            String.format("获取到用户最后已知位置: (%.6f, %.6f)", userLat, userLng));
                    } else {
                        android.util.Log.w("IndoorMapActivity", "无法获取最后已知位置，将使用默认坐标");
                    }
                    
                    // 请求位置更新（用于后续更新）
                    if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                        locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER, 1000L, 1f, locationListener);
                    } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                        locationManager.requestLocationUpdates(
                            LocationManager.NETWORK_PROVIDER, 2000L, 5f, locationListener);
                    }
                }
            } catch (SecurityException e) {
                android.util.Log.e("IndoorMapActivity", "定位权限异常: " + e.getMessage());
            }
        } else {
            // 请求定位权限
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, 
                            Manifest.permission.ACCESS_COARSE_LOCATION},
                LOCATION_PERMISSION_REQUEST_CODE);
            android.util.Log.w("IndoorMapActivity", "定位权限未授予，将使用默认坐标");
        }
        
        // 创建地图（使用用户位置或默认值）
        mapGraph = IndoorMapGraph.createDemoGraph(userLat, userLng);
        if (mapGraph == null) {
            Toast.makeText(this, "地图数据创建失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, 
                                         @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 权限已授予，重新获取位置并创建地图
                android.util.Log.i("IndoorMapActivity", "定位权限已授予，重新获取位置");
                createMapWithUserLocation();
                // 重新初始化UI
                if (mapGraph != null && currentPoi == null) {
                    currentPoi = mapGraph.getPoiById("entrance");
                    if (currentPoi != null && indoorMapView != null) {
                        indoorMapView.setData(mapGraph.getPois(), mapGraph.getSegments());
                        indoorMapView.setSelectedPoi(currentPoi);
                        renderDestinations();
                    }
                }
            } else {
                android.util.Log.w("IndoorMapActivity", "定位权限被拒绝，使用默认坐标");
                Toast.makeText(this, "定位权限被拒绝，将使用默认位置", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        // 停止位置更新
        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (SecurityException e) {
                android.util.Log.e("IndoorMapActivity", "停止定位更新异常: " + e.getMessage());
            }
        }
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        int i = com.example.eyeandroidproject.Utils.VoiceCommands.itemIndex(cmd);
        if (i >= 0 && i < destinationListContainer.getChildCount()) return press(destinationListContainer.getChildAt(i));
        return super.handleExtraCommand(cmd);
    }
}
