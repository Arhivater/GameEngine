package GamePackage;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;

/** The six faces use shared local edges; the square gameplay grid is unchanged. */
final class HexHall {
    static final int FRONT=88, ROOF_DECK=-92;
    private static final int EAVE=-38, FOOT=41;
    private static final double[] U={-64,64,111,66,-66,-111};
    private static final double[] V={FRONT,FRONT,-2,-104,-104,-2};
    private static final int[] WALL={0xa9744c,0x966742,0x8d6546,0xa4744d,0x896144,0xa6754d};
    private static final int[] TILE={0x4168a0,0x385b88,0x456b9a,0x3e608b,0x35557e,0x4a70a1};

    private HexHall() {}

    static void apron(Graphics2D ground, double scale, int edge) {
        var g=(Graphics2D)ground.create();
        g.clipRect(-edge+3,-edge+3,2*edge-6,2*edge-6);
        g.scale(scale,scale);
        // Four cut-corner landings in the square platform. Main steps own the center lane.
        for(int s:new int[]{-1,1}) {
            var half=(Graphics2D)g.create();
            half.scale(s,1);
            poly(half,0x766956,66,-108,113,-108,113,-52,93,-52);
            poly(half,0x8a785f,66,85,113,48,113,108,66,108);
            for(int i=0;i<5;i++) {
                int v=-105+i*10;
                line(half,0x63564d,1.3,70+i*5,v,113,v);
                line(half,0xad977a,1,71+i*5,v+1.6,112,v+1.6);
                v=67+i*8;
                line(half,0x68594e,1.2,90-i*5,v,113,v);
            }
            half.dispose();
        }
        g.dispose();
    }

    private static double inU(int i) { return -9+U[i]*.37; }
    private static double inV(int i) { return -9+V[i]*.37; }

    private static double x(TownHall.Projection p,double u,double v) {
        return p.exactX(u,v);
    }

    private static double y(TownHall.Projection p,double u,double v,double z) {
        return p.exactDepth(u,v)*TownHall.HALL_PITCH+z;
    }

    private static void point(double[] xy,int i,TownHall.Projection p,double u,double v,double z) {
        xy[2*i]=x(p,u,v);
        xy[2*i+1]=y(p,u,v,z);
    }

    private static Graphics2D wallPlane(Graphics2D g,TownHall.Projection p,int i,int j) {
        var wall=(Graphics2D)g.create();
        double len=Math.hypot(U[j]-U[i],V[j]-V[i]);
        wall.transform(new AffineTransform((x(p,U[j],V[j])-x(p,U[i],V[i]))/len,
                (y(p,U[j],V[j],0)-y(p,U[i],V[i],0))/len,0,1,x(p,U[i],V[i]),y(p,U[i],V[i],0)));
        return wall;
    }

    private static void window(Graphics2D g,int center,int z,int damage,TeamLivery owner) {
        box(g,0x3e302d,center-10,z-2,20,25);
        box(g,owner.paint(0x56798b),center-12,z,4,22);
        box(g,owner.paint(0x415e71),center+8,z,4,22);
        box(g,0x2a2527,center-7,z+1,14,20);
        if(damage<2) {
            box(g,0xffcb82,center-5,z+3,10,15);
            box(g,0xe89b50,center-5,z+12,10,6);
            line(g,0x77523a,1.4,center,z+2,center,z+19);
            line(g,0x77523a,1.4,center-5,z+9,center+5,z+9);
        } else poly(g,0x888d82,center-4,z+3,center+4,z+4,center-3,z+11,center+3,z+16,center-4,z+17);
        line(g,0xc39869,2.5,center-11,z+23,center+11,z+23);
    }

    private static void walls(Graphics2D g,TownHall.Projection p,int damage,TeamLivery owner) {
        for(int i=0;i<U.length;i++) {
            int j=(i+1)%U.length;
            if(x(p,U[j],V[j])-x(p,U[i],V[i])<=.001) continue;
            var wall=wallPlane(g,p,i,j);
            int length=(int)Math.ceil(Math.hypot(U[j]-U[i],V[j]-V[i]));
            box(wall,WALL[i],0,EAVE,length,FOOT-EAVE);
            for(int z=EAVE+7;z<19;z+=7) {
                box(wall,shade(WALL[i],(z+56)%18-9),0,z,length,5);
                line(wall,shade(WALL[i],-34),.75,0,z,length,z);
            }
            blocks(wall,0,19,length,FOOT-19,7,shade(0x877967,i%2==0?6:-9));
            box(wall,0x5e493d,0,16,length,4);
            box(wall,0x664737,0,EAVE,length,5);
            line(wall,0xb68756,1.1,0,EAVE+6,length,EAVE+6);
            // Recessed bays; braces are structural and stop at the socket on each wall plane.
            int[] bays=i==0 ? new int[]{22,length-22} : new int[]{length/3,2*length/3};
            for(int u:bays) window(wall,u,-23,damage,owner);
            for(int u:new int[]{4,length-4}) {
                box(wall,0x5a4136,u-3,EAVE,6,FOOT-EAVE);
                line(wall,0xa87d53,1.3,u-1,EAVE+4,u-1,FOOT-3);
            }
            for(int side:new int[]{-1,1}) {
                if(i==0) continue;
                int u=side<0 ? 8:length-8;
                line(wall,0x644633,3.8,u,16,u+side*-12,2);
                line(wall,0xad7e53,.85,u,15,u+side*-12,1);
            }
            wall.dispose();
        }
        // A battered stone toe and buttresses make the silhouette meet the edge of its base.
        for(int i=0;i<6;i++) {
            int j=(i+1)%6;
            double a=outerU(i),b=outerU(j),c=outerV(i),d=outerV(j);
            if(x(p,b,d)-x(p,a,c)<=0) continue;
            var xy=new double[8];
            point(xy,0,p,U[i],V[i],23);
            point(xy,1,p,U[j],V[j],23);
            point(xy,2,p,b,d,FOOT+1);
            point(xy,3,p,a,c,FOOT+1);
            poly(g,shade(0x7d7061,i%2==0?6:-9),xy);
            for(double f:new double[]{.26,.57,.84}) {
                double u0=lerp(U[i],a,f),v0=lerp(V[i],c,f);
                double u1=lerp(U[j],b,f),v1=lerp(V[j],d,f);
                double z=lerp(23,FOOT+1,f);
                line(g,0x64594e,1.2,x(p,u0,v0),y(p,u0,v0,z),x(p,u1,v1),y(p,u1,v1,z));
                for(double k=f; k<1; k+=.16) {
                    double u=lerp(u0,u1,k),v=lerp(v0,v1,k);
                    line(g,0x675a4f,.9,x(p,u,v),y(p,u,v,z),x(p,u,v),y(p,u,v,z+4));
                }
            }
        }
    }

    private static double outerU(int i) { return Math.clamp(U[i]*1.09,-117,117); }
    private static double outerV(int i) { return Math.clamp(V[i]*1.09,-112,96); }

    private static double lerp(double a,double b,double t) { return a+(b-a)*t; }

    private static void roofTile(Graphics2D g,TownHall.Projection p,int i,int j,int c,
                                 double l,double r,double row,double next) {
        double[] xy=new double[8];
        tilePoint(xy,0,p,i,j,l,row);
        tilePoint(xy,1,p,i,j,r,row);
        tilePoint(xy,2,p,i,j,r,next);
        tilePoint(xy,3,p,i,j,l,next);
        poly(g,c,xy);
    }

    private static double roofHeight(double t) {
        return t<=.25 ? lerp(EAVE,-62,t*4) : lerp(-62,ROOF_DECK,(t-.25)/.75);
    }

    private static void tilePoint(double[] xy,int n,TownHall.Projection p,int i,int j,double s,double t) {
        point(xy,n,p,lerp(lerp(U[i],inU(i),t),lerp(U[j],inU(j),t),s),
                lerp(lerp(V[i],inV(i),t),lerp(V[j],inV(j),t),s),roofHeight(t));
    }

    private static void roof(Graphics2D g,TownHall.Projection p,TeamLivery owner,int damage) {
        // Sort the six planar facets, never orbit or mirror the tile pattern.
        Integer[] order={0,1,2,3,4,5};
        java.util.Arrays.sort(order,java.util.Comparator.comparingDouble(i-> {
            int j=(i+1)%6;
            return p.exactDepth(U[i]+U[j]+inU(i)+inU(j),V[i]+V[j]+inV(i)+inV(j));
        }));
        for(int i:order) {
            int j=(i+1)%6;
            for (int band=0;band<2;band++) {
                double start=band==0 ? 0:.25, stop=band==0 ? .25:1;
                double[] corners=new double[8];
                tilePoint(corners,0,p,i,j,0,start);
                tilePoint(corners,1,p,i,j,1,start);
                tilePoint(corners,2,p,i,j,1,stop);
                tilePoint(corners,3,p,i,j,0,stop);
                double cross=(corners[2]-corners[0])*(corners[7]-corners[1])
                        -(corners[3]-corners[1])*(corners[6]-corners[0]);
                if(cross>=-.01) continue;
                int base=owner.paint(shade(TILE[i],band==0?-9:4));
                poly(g,shade(base,-33),corners);
                int rows=band==0 ? 3:6;
                for(int row=0;row<rows;row++) {
                    double t=lerp(start,stop,row/(double)rows),n=lerp(start,stop,(row+1.)/rows);
                    for(int tile=-1;tile<12;tile++) {
                        double l=Math.max(0,(tile+(row%2)*.5)/12.);
                        double r=Math.min(1,(tile+1+(row%2)*.5)/12.);
                        if(r<=l) continue;
                        if(damage==3 && (row+tile*2+i)%13==0) continue;
                        int tint=11-(row*11+tile*7+i*19)%23;
                        roofTile(g,p,i,j,shade(base,tint),l+.001,r-.008,t+.005,n);
                    }
                }
                line(g,shade(base,36),1.6,corners[0],corners[1],corners[6],corners[7]);
                if(band==1)
                    line(g,shade(base,22),1.4,corners[0],corners[1],corners[2],corners[3]);
            }
            double a=x(p,U[i],V[i]),b=x(p,U[j],V[j]);
            if(b>a) {
                double ay=y(p,U[i],V[i],EAVE),by=y(p,U[j],V[j],EAVE);
                poly(g,0x684b39,a,ay,b,by,b,by+4,a,ay+4);
                line(g,0xb98a56,1.25,a,ay+.6,b,by+.6);
            }
        }
        double[] deck=new double[12];
        for(int i=0;i<6;i++) point(deck,i,p,inU(i),inV(i),ROOF_DECK);
        poly(g,0x69543e,deck);
        var board=(Graphics2D)g.create();
        var border=new java.awt.geom.Path2D.Double();
        border.moveTo(deck[0],deck[1]);
        for(int i=1;i<6;i++) border.lineTo(deck[2*i],deck[2*i+1]);
        border.closePath();
        board.clip(border);
        var floor=board;
        for(int v=-46;v<=20;v+=5) {
            line(floor,0x4d4036,.85,x(p,-54,v),y(p,-54,v,ROOF_DECK),
                    x(p,43,v),y(p,43,v,ROOF_DECK));
        }
        floor.dispose();
        for(int i=0;i<6;i++) {
            int j=(i+1)%6;
            line(g,0xa3815d,2.5,deck[2*i],deck[2*i+1],deck[2*j],deck[2*j+1]);
        }
    }

    private static final double[] FRONT_U={61,106,116,116,106,31,31,66};
    private static final double[] FRONT_V={88,-2,-2,103,114,114,94,94};
    private static final double[] REAR_U={63,106,116,116,105,0,0};
    private static final double[] REAR_V={-104,-2,-2,-103,-115,-115,-104};

    private static boolean inside(double x,double y,double[] us,double[] vs) {
        boolean hit=false;
        for(int i=0,j=us.length-1;i<us.length;j=i++) {
            if ((vs[i]>y)!=(vs[j]>y) && x<(us[j]-us[i])*(y-vs[i])/(vs[j]-vs[i])+us[i]) hit=!hit;
        }
        return hit;
    }

    /** Plan coverage sampled by the art probe, not the simulation's collision test. */
    static boolean occupies(double u,double v) {
        double[] us=new double[U.length],vs=new double[V.length];
        for (int i=0;i<us.length;i++) {
            us[i]=outerU(i);
            vs[i]=outerV(i);
        }
        return inside(u,v,us,vs) || inside(Math.abs(u),v,FRONT_U,FRONT_V)
                || inside(Math.abs(u),v,REAR_U,REAR_V) || (Math.abs(u)<31 && v>=FRONT);
    }

    private static void cornerWing(Graphics2D g,TownHall.Projection p,int sign,boolean front) {
        double[] us=front ? FRONT_U:REAR_U, vs=front ? FRONT_V:REAR_V;
        int n=us.length, top=front ? 27:19;
        double[] polygon=new double[n*2];
        for (int i=0;i<n;i++) point(polygon,i,p,us[i]*sign,vs[i],top);
        double winding=0;
        for (int i=0;i<n;i++) {
            int j=(i+1)%n;
            winding+=us[i]*vs[j]-us[j]*vs[i];
        }
        for (int i=0;i<n;i++) {
            int j=(i+1)%n;
            double xa=polygon[2*i],ya=polygon[2*i+1],xb=polygon[2*j],yb=polygon[2*j+1];
            if ((xb-xa)*winding*sign>=0) continue;
            poly(g,front ? 0x746454:0x706459,xa,ya,xb,yb,xb,yb+FOOT-top,xa,ya+FOOT-top);
            line(g,0x51473f,1.3,xa,ya+FOOT-top,xb,yb+FOOT-top);
            line(g,0x95836b,.9,xa,ya+7,xb,yb+7);
        }
        poly(g,front ? 0x997d54:0x8f8070,polygon);
        var clipped=(Graphics2D)g.create();
        var outline=new java.awt.geom.Path2D.Double();
        outline.moveTo(polygon[0],polygon[1]);
        for (int i=1;i<n;i++) outline.lineTo(polygon[i*2],polygon[i*2+1]);
        outline.closePath();
        clipped.clip(outline);
        for (int v=front ? 0:-114; v<=(front ? 114:0); v+=6) {
            line(clipped,front ? 0x72583e:0x6f6256,1,x(p,0,v),y(p,0,v,top),
                    x(p,116*sign,v),y(p,116*sign,v,top));
        }
        clipped.dispose();
        // Caps share the same vertices as the supported terrace walls.
        for(int i=2;i<n-2;i++) {
            int j=i+1;
            line(g,0xb0966e,1.4,polygon[i*2],polygon[i*2+1],polygon[j*2],polygon[j*2+1]);
        }
    }

    static void paint(Graphics2D g,TownHall.Projection p,TeamLivery owner,int damage) {
        // The clipped-corner galleries physically rise out of the platform rather than sitting as props on it.
        for (int sign : new int[]{-1,1}) {
            cornerWing(g,p,sign,false);
            cornerWing(g,p,sign,true);
        }
        walls(g,p,damage,owner);
        roof(g,p,owner,damage);
    }
}
