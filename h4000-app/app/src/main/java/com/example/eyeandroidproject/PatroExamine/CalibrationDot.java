package com.example.eyeandroidproject.PatroExamine;

/** Locate one solid magenta disk surrounded by a light, neutral margin. */
final class CalibrationDot {
    private int[] queue=new int[0];
    private boolean[] mask=new boolean[0];

    double[] find(int[] rgb,int w,int h) {
        if (queue.length<w*h) {
            queue=new int[w*h];
            mask=new boolean[w*h];
        }
        for (int i=0;i<w*h;i++) {
            int v=rgb[i], r=(v>>16)&255, g=(v>>8)&255, b=v&255;
            mask[i]=r>105 && b>85 && r-g>55 && b-g>35 && Math.abs(r-b)<110;
        }
        double[] dot=null;
        for (int seed=0;seed<w*h;seed++) {
            if (!mask[seed]) continue;
            int size=0, minX=w,minY=h,maxX=0,maxY=0;
            long sx=0,sy=0;
            queue[size++]=seed;
            mask[seed]=false;
            for (int j=0;j<size;j++) {
                int i=queue[j], x=i%w, y=i/w;
                minX=Math.min(minX,x); minY=Math.min(minY,y);
                maxX=Math.max(maxX,x); maxY=Math.max(maxY,y);
                sx+=x; sy+=y;
                if (x>0 && mask[i-1]) {mask[i-1]=false;queue[size++]=i-1;}
                if (x<w-1 && mask[i+1]) {mask[i+1]=false;queue[size++]=i+1;}
                if (y>0 && mask[i-w]) {mask[i-w]=false;queue[size++]=i-w;}
                if (y<h-1 && mask[i+w]) {mask[i+w]=false;queue[size++]=i+w;}
            }
            int dx=maxX-minX+1, dy=maxY-minY+1;
            if (size<34 || dx>h*.35 || dx<dy*.68 || dy<dx*.68) continue;
            double fill=(double)size/(dx*dy);
            if (fill<.56 || fill>.93) continue;
            double x=(double)sx/size,y=(double)sy/size;
            int margin=0;
            for(int j=0;j<12;j++) {
                double angle=j*Math.PI/6;
                int u=(int)Math.round(x+.76*dx*Math.cos(angle));
                int v=(int)Math.round(y+.76*dy*Math.sin(angle));
                if (u<0 || u>=w || v<0 || v>=h) continue;
                int color=rgb[v*w+u],r=(color>>16)&255,g=(color>>8)&255,b=color&255;
                if(Math.min(r,Math.min(g,b))>100 && Math.max(r,b)-g<52) margin++;
            }
            if (margin<9) continue;
            if (dot!=null) return null;
            dot=new double[]{(x+.5)/w,(y+.5)/h};
        }
        return dot;
    }

    static final class Stable {
        private double[] last;
        private long since,updated;
        private int count;

        void reset() { last=null; count=0; }
        void push(double[] p,long time) {
            if(p==null) { reset(); return; }
            if(last==null || time-updated>250 || Math.hypot(p[0]-last[0],p[1]-last[1])>.006) {
                since=time;
                count=1;
                last=p.clone();
            } else {
                count++;
                last[0]+=(p[0]-last[0])*.32;
                last[1]+=(p[1]-last[1])*.32;
            }
            updated=time;
        }
        double[] read(long now) {
            return count>=4 && updated-since>=350 && now-updated<=240 ? last.clone() : null;
        }
    }
}
