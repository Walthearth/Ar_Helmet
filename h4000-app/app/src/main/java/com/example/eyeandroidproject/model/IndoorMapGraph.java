package com.example.eyeandroidproject.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 提供室内平面图数据与路径规划能力（简单 BFS）
 */
public class IndoorMapGraph {

    private final List<IndoorPoi> pois;
    private final Map<String, IndoorPoi> poiMap;
    private final Map<String, List<String>> adjacency;
    private final List<IndoorSegment> segments;

    private IndoorMapGraph(List<IndoorPoi> pois,
                           Map<String, List<String>> adjacency,
                           List<IndoorSegment> segments) {
        this.pois = pois;
        this.adjacency = adjacency;
        this.segments = segments;
        this.poiMap = new HashMap<>();
        for (IndoorPoi poi : pois) {
            poiMap.put(poi.getId(), poi);
        }
    }

    /**
     * 创建演示地图数据
     * @param userLatitude 用户当前位置的纬度（如果为0则使用默认值）
     * @param userLongitude 用户当前位置的经度（如果为0则使用默认值）
     * @return IndoorMapGraph 实例
     */
    public static IndoorMapGraph createDemoGraph(double userLatitude, double userLongitude) {
        List<IndoorPoi> poiList = new ArrayList<>();
        // 基于坐标轴方向（上北下南左西右东）重新设计平面图
        // 坐标系统：X轴从左到右（西到东），Y轴从上到下（北到南）
        // 主入口大厅作为中心参考点（0.5, 0.5），其他点严格按照方向关系定位
        
        // GPS坐标参考点：使用用户当前位置，如果未提供则使用默认值
        double baseLat;
        double baseLng;
        if (userLatitude != 0.0 && userLongitude != 0.0) {
            // 使用用户当前位置作为中心参考点
            baseLat = userLatitude;
            baseLng = userLongitude;
            android.util.Log.i("IndoorMapGraph", 
                String.format("使用用户当前位置作为GPS参考点: (%.6f, %.6f)", baseLat, baseLng));
        } else {
            // 使用默认值（北京天安门广场附近）
            baseLat = 39.9042;
            baseLng = 116.4074;
            android.util.Log.w("IndoorMapGraph", 
                "用户位置未提供，使用默认GPS坐标: (39.9042, 116.4074)");
        }
        
        // GPS坐标计算参数
        // 假设室内地图覆盖范围约为 200米 x 200米
        // 根据当前纬度计算经度的实际距离（经度距离随纬度变化）
        double mapWidthMeters = 200.0; // 地图宽度（米）
        double mapHeightMeters = 200.0; // 地图高度（米）
        double metersPerDegreeLat = 111000.0; // 1度纬度约等于111公里（全球基本一致）
        // 经度距离随纬度变化：在纬度lat度处，1度经度 ≈ 111km * cos(lat)
        double metersPerDegreeLng = 111000.0 * Math.cos(Math.toRadians(baseLat));
        double latStep = mapHeightMeters / metersPerDegreeLat; // 每个归一化单位对应的纬度变化
        double lngStep = mapWidthMeters / metersPerDegreeLng; // 每个归一化单位对应的经度变化
        
        android.util.Log.d("IndoorMapGraph", 
            String.format("GPS坐标计算参数: 地图范围=%.0fx%.0f米, 经度距离系数=%.0f米/度", 
                mapWidthMeters, mapHeightMeters, metersPerDegreeLng));
        
        // 主入口大厅 - 中心参考点
        float centerX = 0.5f;
        float centerY = 0.5f;
        poiList.add(new IndoorPoi("entrance", "主入口大厅", "与室外连接的主入口", 1, centerX, centerY, "入口",
            baseLat, baseLng));
        
        // ========== 东侧区域（X > 0.5，相对于主入口的东方）==========
        // 正东方：迎宾大厅
        poiList.add(new IndoorPoi("lobby", "迎宾大厅", "信息咨询与等待区", 1, 0.65f, centerY, "大厅",
            baseLat, baseLng + (0.65f - centerX) * lngStep));
        // 更东方：中央中庭
        poiList.add(new IndoorPoi("atrium", "中央中庭", "自然采光区域", 1, 0.80f, centerY, "中庭",
            baseLat, baseLng + (0.80f - centerX) * lngStep));
        // 东北方：消防楼梯（东且北）
        poiList.add(new IndoorPoi("stairs", "消防楼梯", "连接上下楼层", 1, 0.80f, 0.30f, "楼梯",
            baseLat - (0.30f - centerY) * latStep, baseLng + (0.80f - centerX) * lngStep));
        // 东南方：应急电梯（东且南）
        poiList.add(new IndoorPoi("elevator", "应急电梯", "消防专用电梯", 1, 0.80f, 0.70f, "电梯",
            baseLat - (0.70f - centerY) * latStep, baseLng + (0.80f - centerX) * lngStep));
        // 正北方且偏东：北侧安全出口（北且东）
        poiList.add(new IndoorPoi("exit_a", "北侧安全出口", "通往地面安全区A", 1, 0.75f, 0.20f, "出口",
            baseLat - (0.20f - centerY) * latStep, baseLng + (0.75f - centerX) * lngStep));
        // 正南方且偏东：南侧安全出口（南且东）
        poiList.add(new IndoorPoi("exit_b", "南侧安全出口", "通往地面安全区B", 1, 0.75f, 0.80f, "出口",
            baseLat - (0.80f - centerY) * latStep, baseLng + (0.75f - centerX) * lngStep));
        
        // ========== 西侧区域（X < 0.5，相对于主入口的西方）==========
        // 正西方：西走廊
        poiList.add(new IndoorPoi("corridor_w", "西走廊", "通往疏散路线", 1, 0.35f, centerY, "走廊",
            baseLat, baseLng + (0.35f - centerX) * lngStep));
        // 西北方：安防监控室（西且北）
        poiList.add(new IndoorPoi("security", "安防监控室", "监控与广播控制", 1, 0.30f, 0.30f, "功能区",
            baseLat - (0.30f - centerY) * latStep, baseLng + (0.30f - centerX) * lngStep));
        // 西南方：配电室（西且南）
        poiList.add(new IndoorPoi("power", "配电室", "应急供电与控制", 1, 0.30f, 0.70f, "功能区",
            baseLat - (0.70f - centerY) * latStep, baseLng + (0.30f - centerX) * lngStep));
        
        // ========== 北侧区域（Y < 0.5，相对于主入口的北方）==========
        // 正北方：医疗救护站
        poiList.add(new IndoorPoi("medical", "医疗救护站", "急救物资存放区", 1, centerX, 0.30f, "功能区",
            baseLat - (0.30f - centerY) * latStep, baseLng));
        
        // ========== 南侧区域（Y > 0.5，相对于主入口的南方）==========
        // 正南方：临时避难间
        poiList.add(new IndoorPoi("shelter", "临时避难间", "短时避险空间", 1, centerX, 0.70f, "功能区",
            baseLat - (0.70f - centerY) * latStep, baseLng));

        Map<String, List<String>> adjacency = new HashMap<>();

        // 从主入口大厅出发的连接
        addBidirectionalEdge(adjacency, "entrance", "lobby");      // 主入口 -> 迎宾大厅（东）
        addBidirectionalEdge(adjacency, "entrance", "corridor_w");  // 主入口 -> 西走廊（西）
        addBidirectionalEdge(adjacency, "entrance", "medical");     // 主入口 -> 医疗救护站（北）
        addBidirectionalEdge(adjacency, "entrance", "shelter");     // 主入口 -> 临时避难间（南）

        // 东侧区域的连接
        addBidirectionalEdge(adjacency, "lobby", "atrium");         // 迎宾大厅 -> 中央中庭（东）
        addBidirectionalEdge(adjacency, "atrium", "stairs");       // 中央中庭 -> 消防楼梯（东北）
        addBidirectionalEdge(adjacency, "atrium", "elevator");     // 中央中庭 -> 应急电梯（东南）
        addBidirectionalEdge(adjacency, "atrium", "medical");      // 中央中庭 -> 医疗救护站（北）
        addBidirectionalEdge(adjacency, "atrium", "shelter");      // 中央中庭 -> 临时避难间（南）
        addBidirectionalEdge(adjacency, "stairs", "exit_a");       // 消防楼梯 -> 北侧安全出口（北）
        addBidirectionalEdge(adjacency, "elevator", "exit_b");     // 应急电梯 -> 南侧安全出口（南）

        // 西侧区域的连接
        addBidirectionalEdge(adjacency, "corridor_w", "security");  // 西走廊 -> 安防监控室（西北）
        addBidirectionalEdge(adjacency, "corridor_w", "power");     // 西走廊 -> 配电室（西南）
        addBidirectionalEdge(adjacency, "corridor_w", "atrium");    // 西走廊 -> 中央中庭（东，连接东西两侧）

        List<IndoorSegment> segments = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : adjacency.entrySet()) {
            String from = entry.getKey();
            for (String to : entry.getValue()) {
                // 避免重复的反向线段
                if (from.compareTo(to) < 0) {
                    segments.add(new IndoorSegment(from, to));
                }
            }
        }

        IndoorMapGraph graph = new IndoorMapGraph(poiList, adjacency, segments);
        
        // 验证所有节点都有GPS坐标
        verifyGpsCoordinates(poiList);
        
        return graph;
    }
    
    /**
     * 验证所有POI节点都有GPS坐标
     * @param poiList POI列表
     */
    private static void verifyGpsCoordinates(List<IndoorPoi> poiList) {
        boolean allHaveGps = true;
        for (IndoorPoi poi : poiList) {
            if (poi.getLatitude() == 0.0 && poi.getLongitude() == 0.0) {
                allHaveGps = false;
                android.util.Log.w("IndoorMapGraph", 
                    String.format("警告: POI '%s' (%s) 没有GPS坐标", poi.getId(), poi.getName()));
            } else {
                android.util.Log.d("IndoorMapGraph", 
                    String.format("POI '%s' (%s) GPS坐标: (%.6f, %.6f)", 
                        poi.getId(), poi.getName(), poi.getLatitude(), poi.getLongitude()));
            }
        }
        if (allHaveGps) {
            android.util.Log.i("IndoorMapGraph", 
                String.format("所有 %d 个POI节点都已配置GPS坐标", poiList.size()));
        }
    }

    private static void addBidirectionalEdge(Map<String, List<String>> graph, String a, String b) {
        graph.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
        graph.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
    }

    public List<IndoorPoi> getPois() {
        return pois;
    }

    public List<IndoorSegment> getSegments() {
        return segments;
    }

    public IndoorPoi getPoiById(String id) {
        return poiMap.get(id);
    }

    public List<IndoorPoi> shortestPath(String startId, String endId) {
        if (!poiMap.containsKey(startId) || !poiMap.containsKey(endId)) {
            return Collections.emptyList();
        }

        Map<String, String> prev = new HashMap<>();
        Set<String> visited = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(startId);
        visited.add(startId);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (current.equals(endId)) break;

            List<String> neighbors = adjacency.getOrDefault(current, Collections.emptyList());
            for (String neighbor : neighbors) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    prev.put(neighbor, current);
                    queue.offer(neighbor);
                }
            }
        }

        if (!visited.contains(endId)) {
            return Collections.emptyList();
        }

        List<IndoorPoi> path = new ArrayList<>();
        String current = endId;
        while (current != null) {
            IndoorPoi poi = poiMap.get(current);
            if (poi != null) {
                path.add(poi);
            }
            current = prev.get(current);
        }
        Collections.reverse(path);
        return path;
    }
}


