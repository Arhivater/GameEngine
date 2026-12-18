package GamePackage;
class BladeContinuity {
 public static void main(String[] args) {
  GuardAftermath.BladePose prev=null;
  var contact=GuardAftermath.bladePose(GuardAftermath.CONTACT_FRAME);
  double max=0;
  for(int n=0;n<=150;n++){
   double t=n/10.0; var p=GuardAftermath.bladePose(t);
   if(p.tip().z()<-.0000001)throw new AssertionError("through soil "+t);
   if(Math.abs(p.hilt().to(p.tip()).length()-24)>.000001)throw new AssertionError("blade length");
   if(t<GuardAftermath.CONTACT_FRAME){
    if(p.tip().z()<=0)throw new AssertionError("early contact "+t);
    int k=(int)t;
    var hand=GuardAftermath.deathPose(k).right.hand().scale(1-t+k)
       .add(GuardAftermath.deathPose(k+1).right.hand().scale(t-k));
    if(p.hilt().to(hand).length()>1e-8)throw new AssertionError("airborne grip drift "+t);
   } else if(p.tip().to(contact.tip()).length()>1e-8
          ||p.hilt().to(contact.hilt()).length()>1e-8
          ||p.pommel().to(contact.pommel()).length()>1e-8)
    throw new AssertionError("planted sword moved or rotated "+t);
   if(prev!=null){
    max=Math.max(max,prev.tip().to(p.tip()).length());
    var axis= p.hilt().to(p.tip()).unit();
    var last=prev.hilt().to(prev.tip()).unit();
    if(axis.to(last).length()>.04)throw new AssertionError("angular snap "+t);
   }
   if(t>=GuardAftermath.CONTACT_FRAME){
    for(int view=11;view<=14;view++){
     double yaw=Math.PI*view/8;
     var edge=p.hilt().to(p.tip());
     double screenX=1.5*(edge.x()*Math.sin(yaw)+edge.y()*Math.cos(yaw));
     if(screenX<18)throw new AssertionError("rear silhouette too short "+view+"/"+t);
    }
   }
   if(n%10==0)System.out.printf("%2d hilt %.1f/%.1f/%.1f · tip %.1f/%.1f/%.1f%n",n/10,p.hilt().x(),p.hilt().y(),p.hilt().z(),p.tip().x(),p.tip().y(),p.tip().z());
   prev=p;
  }
  assert max<2: max;
 }
}
