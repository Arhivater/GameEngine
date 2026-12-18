package GamePackage;
class BladeContinuity {
 public static void main(String[] args) {
  GuardAftermath.BladePose prev=null;
  double max=0;
  for(int n=0;n<=150;n++){
   double t=n/10.0; var p=GuardAftermath.bladePose(t);
   if(p.tip().z()<-.0000001)throw new AssertionError("through soil "+t);
   if(Math.abs(p.hilt().to(p.tip()).length()-24)>.000001)throw new AssertionError("blade length");
   if(prev!=null)max=Math.max(max,prev.tip().to(p.tip()).length());
   if(n%10==0)System.out.printf("%2d hilt %.1f/%.1f/%.1f · tip %.1f/%.1f/%.1f%n",n/10,p.hilt().x(),p.hilt().y(),p.hilt().z(),p.tip().x(),p.tip().y(),p.tip().z());
   prev=p;
  }
  assert max<2: max;
  assert prev.tip().to(new FootmanPose.Point(-13,2,0)).length()<1e-8;
 }
}
