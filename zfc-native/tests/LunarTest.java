package studio.lunafc.moon;
import static java.lang.Math.*;
public class LunarTest {
 public static void main(String[] args){
  int count=0;
  for(double[] sample: new double[][]{
   {1798542000000L,39.9,116.4,39.294020,-42.288689},
   {1798755456789L,-33.87,151.21,304.913032,58.494123},
   {1798968913578L,0,0,212.069861,61.076276},
   {1799182370367L,67,-149,185.631236,-5.656696},
   {1799395827156L,39.9,116.4,226.518593,9.451092},
   {1799609283945L,-33.87,151.21,127.425553,-24.369765},
   {1799822740734L,0,0,90.667824,-48.655006},
   {1800036197523L,67,-149,35.244992,-6.001249},
   {1800249654312L,39.9,116.4,64.363611,7.172316},
   {1800463111101L,-33.87,151.21,305.801175,1.952456},
   {1800676567890L,0,0,294.008853,40.132836},
   {1800890024679L,67,-149,218.695185,19.809342},
  }){
   double[] actual=Lunar.at((long)sample[0],sample[1],sample[2]);
   double x=toRadians(actual[1]),y=toRadians(sample[4]);
   double error=toDegrees(acos(min(1,sin(x)*sin(y)+cos(x)*cos(y)*cos(toRadians(actual[0]-sample[3])))));
   if(!(actual[0]>=0 && actual[0]<360 && abs(actual[1])<=90 && error<0.15))
    throw new AssertionError("Sample "+count+" angular error "+error);
   count++;
  }
  System.out.println(count+" lunar direction cases passed");
 }
}
