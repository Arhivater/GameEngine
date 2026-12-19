package GamePackage;

/** Camera rays for the experimental T1 only; no gameplay collision data. */
final class YardDepth {
    private YardDepth() {}

    // Along a ray at screen (x,y), u=cos*x-sin*d, v=sin*x+cos*d, z=y-pitch*d.
    // Each face bounds the interval of valid d. The closest point is its upper end.
    interface Surface { double front(double x,double y); }

    private record Plane(double x,double y,double d,double limit) {}

    private static Plane plane(TownHall.Projection p,double u,double v,double z,double limit) {
        return new Plane(u*p.cos()+v*p.sin(),z,-u*p.sin()+v*p.cos()-z*TownHall.HALL_PITCH,limit);
    }

    private static Surface solid(TownHall.Projection p,double u,double v,double hu,double hv,
                                 double bottom,double... top) {
        var faces=bounds(p,u,v,hu,hv,bottom,top.length/3);
        for(int i=0;i<top.length;i+=3)
            faces[5+i/3]=plane(p,top[i],top[i+1],-1,top[i+2]+1);
        return interval(faces);
    }

    private static Plane[] bounds(TownHall.Projection p,double u,double v,double hu,double hv,
                                  double bottom,int extra) {
        final double pad=1;
        var faces=new Plane[5+extra];
        faces[0]=plane(p,1,0,0,u+hu+pad);
        faces[1]=plane(p,-1,0,0,-u+hu+pad);
        faces[2]=plane(p,0,1,0,v+hv+pad);
        faces[3]=plane(p,0,-1,0,-v+hv+pad);
        faces[4]=plane(p,0,0,1,bottom+pad);
        return faces;
    }

    private static Surface interval(Plane[] faces) {
        return (x,y)->{
            double lo=Double.NEGATIVE_INFINITY,hi=Double.POSITIVE_INFINITY;
            for(var f:faces) {
                double remaining=f.limit-f.x*x-f.y*y;
                if(f.d>1e-8) hi=Math.min(hi,remaining/f.d);
                else if(f.d<-1e-8) lo=Math.max(lo,remaining/f.d);
                else if(remaining<0) return Double.NEGATIVE_INFINITY;
                if(lo>hi) return Double.NEGATIVE_INFINITY;
            }
            return hi;
        };
    }

    static Surface box(TownHall.Projection p,double u,double v,double hu,double hv,double top,double bottom) {
        return solid(p,u,v,hu,hv,bottom,0,0,-top);
    }

    private static Surface gable(TownHall.Projection p,int u,int v,int hu,int hv,boolean across,
                                 double ridge,double slope,double bottom) {
        return across ? solid(p,u,v,hu,hv,bottom,0,slope,-ridge+slope*v,0,-slope,-ridge-slope*v)
                : solid(p,u,v,hu,hv,bottom,slope,0,-ridge+slope*u,-slope,0,-ridge-slope*u);
    }

    static Surface house(TownHall.Projection p,HallRooms.Room r,boolean across,int span,int length,
                         int eave,int pitch) {
        int ridge=eave-pitch;
        double slope=pitch/(double)span;
        return union(gable(p,r.u(),r.v(),r.halfU(),r.halfV(),across,ridge,slope,41),
                gable(p,r.u(),r.v(),across?length+1:span,across?span:length+1,across,ridge,slope,eave+4));
    }

    static Surface slopedWall(TownHall.Projection p,HallRooms.Room r,double slope,double heightAtZero) {
        return solid(p,r.u(),r.v(),r.halfU(),r.halfV(),41,slope,0,-heightAtZero);
    }

    static Surface slopedRoof(TownHall.Projection p,HallRooms.Room r,double slope,double heightAtZero) {
        var planes=bounds(p,r.u(),r.v(),r.halfU()+2,r.halfV()+3,0,2);
        planes[5]=plane(p,slope,0,-1,-heightAtZero+1);
        planes[6]=plane(p,-slope,0,1,heightAtZero+4);
        return interval(planes);
    }

    static Surface shed(TownHall.Projection p) {
        var r=HallRooms.WORK;
        double b=HallYard.roofHeight(0), m=HallYard.ROOF_SLOPE;
        // A thin roof, not a blocking wedge under the open canopy.
        var planes=bounds(p,(HallYard.ROOF_INNER+r.minU())/2.,r.v(),
                (HallYard.ROOF_INNER-r.minU())/2.,r.halfV(),-5,2);
        planes[5]=plane(p,m,0,-1,-b+1);
        planes[6]=plane(p,-m,0,1,b+4);
        return interval(planes);
    }

    // One projected convex face. Its linear screen-space depth is used for
    // the shop's real woodwork instead of assigning the whole shed one box.
    static Surface polygon(TownHall.Projection p,double... xyz) {
        int count=xyz.length/3;
        var sx=new double[count];var sy=new double[count];var sd=new double[count];
        for(int i=0;i<count;i++) {
            double u=xyz[3*i],v=xyz[3*i+1];
            sx[i]=p.exactX(u,v);sd[i]=p.exactDepth(u,v);
            sy[i]=sd[i]*TownHall.HALL_PITCH+xyz[3*i+2];
        }
        double x1=sx[1]-sx[0],y1=sy[1]-sy[0],x2=sx[2]-sx[0],y2=sy[2]-sy[0];
        double d1=sd[1]-sd[0],d2=sd[2]-sd[0],det=x1*y2-x2*y1;
        if(Math.abs(det)<1e-8) return (x,y)->Double.NEGATIVE_INFINITY;
        double gx=(d1*y2-d2*y1)/det,gy=(x1*d2-x2*d1)/det;
        double minX=java.util.Arrays.stream(sx).min().orElseThrow()-1;
        double maxX=java.util.Arrays.stream(sx).max().orElseThrow()+1;
        double minY=java.util.Arrays.stream(sy).min().orElseThrow()-1;
        double maxY=java.util.Arrays.stream(sy).max().orElseThrow()+1;
        var ex=new double[count];var ey=new double[count];var ec=new double[count];
        for(int i=0;i<count;i++) {
            int j=(i+1)%count;
            double sign=Math.signum(det), dx=sx[j]-sx[i],dy=sy[j]-sy[i];
            ex[i]=-sign*dy;ey[i]=sign*dx;
            ec[i]=-ex[i]*sx[i]-ey[i]*sy[i]+Math.hypot(dx,dy)*.65;
        }
        return (x,y)->{
            if(x<minX||x>maxX||y<minY||y>maxY) return Double.NEGATIVE_INFINITY;
            for(int i=0;i<count;i++) if(ex[i]*x+ey[i]*y+ec[i]<0) return Double.NEGATIVE_INFINITY;
            return sd[0]+gx*(x-sx[0])+gy*(y-sy[0]);
        };
    }

    static Surface union(Surface... surfaces) {
        return (x,y)-> {
            double nearest=Double.NEGATIVE_INFINITY;
            for(var surface:surfaces) nearest=Math.max(nearest,surface.front(x,y));
            return nearest;
        };
    }
}
