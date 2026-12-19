package GamePackage;

/** Regressions for the old "one front depth per screen column" compositor. */
class YardDepthTest {
    private static double hit(YardDepth.Surface surface,TownHall.Projection p,double u,double v,double z) {
        return surface.front(p.exactX(u,v),p.exactDepth(u,v)*TownHall.HALL_PITCH+z);
    }

    public static void main(String[] args) {
        var pantry=HallRooms.PANTRY;
        int verifiedFront=0,verifiedRear=0,canopyHits=0;
        for(int i=0;i<64;i++) {
            var p=TownHall.Projection.at(i/4.);
            var body=YardDepth.house(p,pantry,true,pantry.halfV()+2,pantry.halfU()+2,-12,26);
            double u=pantry.u(), v=pantry.maxV()+3;
            var step=YardDepth.box(p,u,v,9,3,33,40);
            double sill=hit(step,p,u,v,36), wall=hit(body,p,u,v,36);
            assert Double.isFinite(sill);
            if(p.cos()>.95) {
                assert sill>wall : "A real step must be visible from the door";
                verifiedFront++;
            }
            if(p.cos()<-.95) {
                assert wall>sill : "The back wall must cover the projecting front step";
                verifiedRear++;
            }
            var canopy=YardDepth.shed(p);
            if(p.sin()>.9) {
                double cu=-73,cv=0,top=HallYard.roofHeight(cu);
                assert Double.isFinite(hit(canopy,p,cu,cv,top));
                assert !Double.isFinite(hit(canopy,p,cu,cv,-90)) : "No infinite vertical screen band";
                canopyHits++;
            }
        }
        var toolRoom=HallRooms.TOOL_BAY;
        double m=TownHall.toolRoofHeight(1)-TownHall.toolRoofHeight(0);
        for(double direction:new double[]{4.,12.}) {
            var view=TownHall.Projection.at(direction);
            var toolSteps=HallYard.toolSteps(view).surface();
            var toolWall=YardDepth.slopedWall(view,toolRoom,m,TownHall.toolRoofHeight(0));
            double u=toolRoom.u(),v=toolRoom.maxV()+6,z=HallRooms.TOOL_THRESHOLD+3;
            double near=hit(toolSteps,view,u,v,z), wall=hit(toolWall,view,u,v,z);
            assert Double.isFinite(near);
            assert (direction==4.)==(near>wall) : "Tool steps must be hidden behind the bay";
        }
        assert verifiedFront>0 && verifiedRear>0 && canopyHits>0;
        var front=new TownHall.Projection(1,0);
        var high=YardDepth.box(front,0,-12,7,5,-100,-50);
        var low=YardDepth.box(front,0,14,10,7,18,40);
        assert Double.isFinite(high.front(0,-71)) && !Double.isFinite(low.front(0,-71));
        assert !Double.isFinite(high.front(0,39)) && Double.isFinite(low.front(0,39));
        for(int i=0;i<192;i++)
            for(int phase=0;phase<16;phase++)
                assert TownHall.yardBannerClear(i/12.,phase*3)
                        : "Rear window covered at heading "+i+", wind phase "+phase;
        System.out.println("OK — step behind rear wall, 64 headings, finite canopy and depth changes within one column");
    }
}
