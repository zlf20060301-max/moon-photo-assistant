package studio.lunafc.moon;
import static java.lang.Math.*;
final class Lunar {
 static final double R=PI/180;
 static double sinD(double x){return sin(x*R);}
 static double cosD(double x){return cos(x*R);}
 // Low precision lunar orbit with principal solar perturbations, in Earth radii.
 static double[] at(long ms,double lat,double lon){
  double d=ms/86400000.0-10956, n=125.1228-.0529538083*d,w=318.0634+.1643573223*d,m=115.3654+13.0649929509*d;
  double s=356.047+.9856002585*d,L=s+282.9404+.0000470935*d,D=n+w+m-L,F=w+m;
  double e=m*R;
  for(int i=0;i<6;i++)e=m*R+.0549*sin(e);
  double x=cos(e)-.0549,y=.998492*sin(e),u=atan2(y,x)/R+w;
  double a=n+atan2(sinD(u)*cosD(5.1454),cosD(u))/R;
  double b=asin(sinD(u)*sinD(5.1454))/R;
  a+=-1.274*sinD(m-2*D)+.658*sinD(2*D)-.186*sinD(s)-.059*sinD(2*m-2*D)-.057*sinD(m-2*D+s)+.053*sinD(m+2*D)+.046*sinD(2*D-s)+.041*sinD(m-s)-.035*sinD(D)-.031*sinD(m+s)-.015*sinD(2*F-2*D)+.011*sinD(m-4*D);
  b+=-.173*sinD(F-2*D)-.055*sinD(m-F-2*D)-.046*sinD(m+F-2*D)+.033*sinD(F+2*D)+.017*sinD(2*m+F);
  double dist=60.2666*hypot(x,y)-.58*cosD(m-2*D)-.46*cosD(2*D),ob=23.4393-.0000003563*d;
  x=dist*cosD(a)*cosD(b);y=dist*sinD(a)*cosD(b);
  double z=dist*sinD(b),q=y*sinD(ob)+z*cosD(ob);
  y=y*cosD(ob)-z*sinD(ob);
  double t=280.46061837+360.98564736629*(d-1.5)+lon;
  double east=-x*sinD(t)+y*cosD(t),h=x*cosD(t)+y*sinD(t),north=q*cosD(lat)-h*sinD(lat),up=q*sinD(lat)+h*cosD(lat)-1;
  return new double[]{(atan2(east,north)/R+360)%360,atan2(up,hypot(north,east))/R};
 }
}
