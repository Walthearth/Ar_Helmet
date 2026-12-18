package com.example.eyeandroidproject.PatroExamine;

import java.util.Map;
import java.util.NavigableMap;

/** Normalized, upright image -> full optical display. Positive y is down. */
final class OpticalMap {
    static final int[] DISTANCES = {40, 60, 80, 100, 120, 150, 200};
    static final double[][] TARGETS = {
            {.50,.50}, {.22,.25}, {.50,.25}, {.78,.25}, {.78,.50},
            {.78,.75}, {.50,.75}, {.22,.75}, {.22,.50}
    };
    final double[] m;

    OpticalMap(double[] coefficients) {
        m = coefficients.clone();
    }

    double x(double x, double y) { return m[0]*x + m[1]*y + m[2]; }
    double y(double x, double y) { return m[3]*x + m[4]*y + m[5]; }

    // Two centered least-squares regressions. Nine samples constrain six parameters.
    static OpticalMap fit(double[][] points) {
        if (points.length != TARGETS.length) return null;
        double cx = 0, cy = 0;
        for (double[] p : points) {
            cx += p[0] / points.length;
            cy += p[1] / points.length;
        }
        double xx=0, xy=0, yy=0, xu=0, yu=0, xv=0, yv=0;
        for (int i=0; i<points.length; i++) {
            double x=points[i][0]-cx, y=points[i][1]-cy;
            double u=TARGETS[i][0]-.5, v=TARGETS[i][1]-.5;
            xx+=x*x; xy+=x*y; yy+=y*y;
            xu+=x*u; yu+=y*u; xv+=x*v; yv+=y*v;
        }
        double det=xx*yy-xy*xy;
        if (!(det > 1e-6)) return null;
        double a=(xu*yy-yu*xy)/det, b=(yu*xx-xu*xy)/det;
        double d=(xv*yy-yv*xy)/det, e=(yv*xx-xv*xy)/det;
        OpticalMap result=new OpticalMap(new double[]{a,b,.5-a*cx-b*cy,d,e,.5-d*cx-e*cy});
        // Reject mirrored, implausibly small, skewed and inconsistent grids.
        if (!(a>.35 && e>.35 && a<10 && e<12 && Math.abs(b)<a*.5 && Math.abs(d)<e*.5)) return null;
        double sum=0;
        for (int i=0; i<points.length; i++) {
            double error=result.error(points[i], TARGETS[i]);
            if (error>.040) return null;
            sum+=error*error;
        }
        return Math.sqrt(sum/points.length)<.023 ? result : null;
    }

    // Error in fractions of the 1080-pixel H4000 display height.
    double error(double[] p, double[] target) {
        return Math.hypot((x(p[0],p[1])-target[0])*16/9, y(p[0],p[1])-target[1]);
    }

    static OpticalMap at(NavigableMap<Integer,OpticalMap> profiles, int cm, double fy) {
        if (profiles.isEmpty()) return null;
        if (profiles.containsKey(cm)) return profiles.get(cm);
        Map.Entry<Integer,OpticalMap> lo=profiles.floorEntry(cm), hi=profiles.ceilingEntry(cm);
        if (lo!=null && hi!=null) {
            double t=(1.0/cm-1.0/lo.getKey())/(1.0/hi.getKey()-1.0/lo.getKey());
            double[] k=lo.getValue().m.clone();
            for (int i=0; i<k.length; i++) k[i]+=t*(hi.getValue().m[i]-k[i]);
            return new OpticalMap(k);
        }
        // Only an estimate outside calibrated distances. Camera about 10 cm above eyes.
        Map.Entry<Integer,OpticalMap> nearest=lo==null ? hi : lo;
        double dy=10*fy*(1.0/nearest.getKey()-1.0/cm);
        double[] k=nearest.getValue().m.clone();
        k[2]+=k[1]*dy;
        k[5]+=k[4]*dy;
        return new OpticalMap(k);
    }
}
