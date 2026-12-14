package com.example.eyeandroidproject.PatroExamine;

import java.io.Serializable;
public final class GuideData {

    private GuideData() {}

    public static class StepItem implements Serializable {
        public final int index;
        public final String name;
        public final String runStatus;
        public final String arGuide;
        public final String criteria;
        public final String evidence;
        public final String image1;
        public final String image2;

        public StepItem(int index,
                        String name,
                        String runStatus,
                        String arGuide,
                        String criteria,
                        String evidence,
                        String image1,
                        String image2) {
            this.index = index;
            this.name = name;
            this.runStatus = runStatus;
            this.arGuide = arGuide;
            this.criteria = criteria;
            this.evidence = evidence;
            this.image1 = image1;
            this.image2 = image2;
        }
    }

    public static class FaultItem implements Serializable {
        public final int index;
        public final String name;
        public final String cause;
        public final String measures;

        public FaultItem(int index, String name, String cause, String measures) {
            this.index = index;
            this.name = name;
            this.cause = cause;
            this.measures = measures;
        }
    }

    public static String getRoutineIntro() {
        return "以下项目，有人值守站每日完成1次，无人值守站和区间中继站每月完成1次。";
    }

    public static String getMaintenanceIntro() {
        return "以下项目每年完成1次。";
    }
}




