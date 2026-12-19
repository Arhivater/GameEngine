package GamePackage;

/** Local-space motion of the experimental T1 bell over the existing muster cue. */
final class YardBell {
    private static final double PERIOD=19.5, BODY_SWING=.40, CLAPPER_TRAVEL=.37;
    private static final double LAG=.36;
    static final double CLAPPER_LENGTH=22.6;
    private YardBell() {}

    record Pose(double swing,double tongue,double strike,double spread,int side) {}
    private static final Pose REST=new Pose(0,0,0,0,1);

    private static double ease(double x) {
        double t=Math.clamp(x,0,1);
        return t*t*(3-2*t);
    }

    static Pose at(int age) {
        final int end=4*Mission.SECOND;
        if(age<0 || age>=end) return REST;
        double envelope=ease(age/12.)*ease((end-age)/28.);
        double phase=2*Math.PI*age/PERIOD;
        double body=BODY_SWING*envelope*Math.sin(phase);
        // The clapper follows the casting with a distinct inertial phase.
        // Its relative travel is limited by the inside of the lip.
        double contactPhase=phase-LAG;
        double tongue=body-CLAPPER_TRAVEL*envelope*Math.cos(contactPhase);
        double impact=Math.floor(contactPhase/Math.PI);
        double since=(contactPhase-impact*Math.PI)*PERIOD/(2*Math.PI);
        double spread=Math.clamp(since/8.4,0,1);
        double tail=ease((end-9-age)/12.);
        double strike=age<10 ? 0:envelope*tail*(1-Math.pow(spread,2.4));
        return new Pose(body,tongue,strike,strike==0?0:spread,((int)impact & 1)==0 ? -1:1);
    }
}
