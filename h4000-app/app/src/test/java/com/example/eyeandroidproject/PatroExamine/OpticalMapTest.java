package com.example.eyeandroidproject.PatroExamine;

import java.util.TreeMap;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class OpticalMapTest {
    private double[][] grid(double cm) {
        double[][] samples=new double[9][2];
        for(int i=0;i<9;i++){
            double[] point=OpticalMap.TARGETS[i];
            samples[i][0]=.45+.44*(point[0]-.5)+.025*(point[1]-.5);
            samples[i][1]=.48+.35*(point[1]-.5)-.015*(point[0]-.5)+10/cm;
        }
        return samples;
    }

    @Test public void allDistancesWithTiltAndVerticalParallax() {
        TreeMap<Integer,OpticalMap> maps=new TreeMap<>();
        for(int cm:new int[]{60,150}) maps.put(cm,OpticalMap.fit(grid(cm)));
        for(int cm:OpticalMap.DISTANCES){
            OpticalMap map=OpticalMap.at(maps,cm,1);
            double[][] p=grid(cm);
            for(int i=0;i<p.length;i++)
                assertEquals(0,map.error(p[i],OpticalMap.TARGETS[i]),.00001);
        }
    }

    @Test public void noProfilesAndInvalidSamplesAreRejected() {
        assertNull(OpticalMap.at(new TreeMap<>(),100,1));
        assertNull(OpticalMap.fit(new double[9][2]));
        double[][] points=grid(100);
        points[2][1]+=.17;
        assertNull(OpticalMap.fit(points));
        points=grid(100);
        for(double[] p:points) p[0]=1-p[0];
        assertNull(OpticalMap.fit(points));
        points=grid(100);
        points[2][1]=Double.NaN;
        assertNull(OpticalMap.fit(points));
    }

    @Test public void untrainedDistanceUsesInverseDepthAndLeavesSavedProfileAlone() {
        TreeMap<Integer,OpticalMap> maps=new TreeMap<>();
        OpticalMap base=OpticalMap.fit(grid(100));
        maps.put(100,base);
        double[] saved=base.m.clone();
        assertSame(base,OpticalMap.at(maps,100,1));
        assertTrue(OpticalMap.at(maps,40,1).y(.5,.5)<base.y(.5,.5));
        assertTrue(OpticalMap.at(maps,200,1).y(.5,.5)>base.y(.5,.5));
        assertArrayEquals(saved,base.m,0);
    }

    @Test public void detectOnlyOneDiskWithWhiteBorder() {
        CalibrationDot finder=new CalibrationDot();
        for(int radius:new int[]{5,12,30}){
            int[] pixels=new int[640*480];
            Arrays.fill(pixels,0xfffefefe);
            assertNull(finder.find(pixels,640,480));
            for(int center:new int[]{250,400}) {
                for(int y=-radius;y<=radius;y++) for(int x=-radius;x<=radius;x++)
                    if(x*x+y*y<=radius*radius) pixels[(y+175)*640+center+x]=0xffde179c;
                double[] p=finder.find(pixels,640,480);
                if(center==250) assertArrayEquals(new double[]{250.5/640,175.5/480},p,.0001);
                else assertNull(p);
            }
        }
    }

    @Test public void rejectMovementDropoutsAndOldFrames() {
        CalibrationDot.Stable s=new CalibrationDot.Stable();
        for(int t=0;t<=400;t+=100) s.push(new double[]{.45,.5},t);
        assertNotNull(s.read(410));
        assertNull(s.read(650));
        s.push(new double[]{.52,.42},680);
        assertNull(s.read(690));
        s.push(null,720);
        assertNull(s.read(720));
        s.reset();
        assertNull(s.read(730));
    }
}
