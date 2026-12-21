package com.example.eyeandroidproject.PatroExamine;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.TreeMap;

final class OpticalProfiles {
    private final SharedPreferences prefs;

    OpticalProfiles(Context context) {
        prefs=context.getSharedPreferences("h4000_optical_v1", Context.MODE_PRIVATE);
    }

    int distance() { return prefs.getInt("distance",100); }
    void distance(int cm) { prefs.edit().putInt("distance",cm).apply(); }

    // Key by stream geometry so changing aspect or orientation cannot silently reuse a profile.
    private String key(String geometry,int cm) { return geometry+"_"+cm; }

    void save(String geometry,int cm,OpticalMap map) {
        StringBuilder data=new StringBuilder();
        for (double v : map.m) data.append(v).append(',');
        prefs.edit().putString(key(geometry,cm),data.toString()).apply();
    }

    TreeMap<Integer,OpticalMap> load(String geometry) {
        TreeMap<Integer,OpticalMap> maps=new TreeMap<>();
        for (int cm:OpticalMap.DISTANCES) {
            String[] fields=prefs.getString(key(geometry,cm),"").split(",");
            if (fields.length!=6) continue;
            try {
                double[] m=new double[6];
                for (int i=0;i<6;i++) {
                    m[i]=Double.parseDouble(fields[i]);
                    if (!Double.isFinite(m[i])) throw new NumberFormatException();
                }
                maps.put(cm,new OpticalMap(m));
            } catch (NumberFormatException ignored) { /* damaged profile: require recalibration */ }
        }
        return maps;
    }
}
