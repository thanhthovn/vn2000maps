package com.thanhtho.vn2000maps
import kotlin.math.*

data class Vn2000Parameters(val centralMeridianDegrees: Double, val scaleFactor: Double = 0.9999, val falseEasting: Double = 500000.0, val falseNorthing: Double = 0.0)
data class ProjectedCoordinate(val x: Double, val y: Double)

/** EPSG:4756 onshore seven-parameter transformation; published default accuracy is about 1 m. */
object Vn2000Projection {
    private const val A=6378137.0
    private const val F=1.0/298.257223563
    private const val E2=F*(2-F)
    private const val EP2=E2/(1-E2)
    private const val TX=-191.90441429; private const val TY=-39.30318279; private const val TZ=-111.45032835
    private const val RX=-0.00928836; private const val RY=0.01975479; private const val RZ=-0.00427372
    private const val S=1.0+0.252906278e-6

    fun wgs84ToVn2000(latitude:Double, longitude:Double, p:Vn2000Parameters):ProjectedCoordinate {
        validate(latitude,longitude,p)
        val w=geodeticToEcef(latitude,longitude)
        val v=inverseHelmert(w)
        val g=ecefToGeodetic(v)
        return forwardTm(g.first,g.second,p)
    }
    fun vn2000ToWgs84(x:Double,y:Double,p:Vn2000Parameters):Pair<Double,Double> {
        require(x.isFinite()&&y.isFinite()); validate(p)
        val g=inverseTm(x,y,p)
        return ecefToGeodetic(helmert(geodeticToEcef(g.first,g.second)))
    }
    private fun validate(p:Vn2000Parameters) { require(p.centralMeridianDegrees.isFinite()&&p.centralMeridianDegrees in 90.0..135.0); require(p.scaleFactor.isFinite()&&p.scaleFactor in 0.9..1.1) }
    private fun validate(lat:Double,lon:Double,p:Vn2000Parameters) { require(lat.isFinite()&&lat in -90.0..90.0){"Vĩ độ không hợp lệ"}; require(lon.isFinite()&&lon in -180.0..180.0){"Kinh độ không hợp lệ"}; validate(p) }
    // Coordinate-frame rotation convention, VN-2000 geocentric -> WGS84 geocentric.
    private fun helmert(v:DoubleArray):DoubleArray {
        val q=Math.PI/(180.0*3600.0); val rx=RX*q; val ry=RY*q; val rz=RZ*q
        val x=v[0];val y=v[1];val z=v[2]
        return doubleArrayOf(TX+S*(x+rz*y-ry*z),TY+S*(-rz*x+y+rx*z),TZ+S*(ry*x-rx*y+z))
    }
    private fun inverseHelmert(t:DoubleArray):DoubleArray {
        val v=doubleArrayOf(t[0]-TX,t[1]-TY,t[2]-TZ)
        repeat(6){val r=helmert(v);for(i in 0..2)v[i]+=t[i]-r[i]}
        return v
    }
    private fun geodeticToEcef(lat:Double,lon:Double):DoubleArray {
        val a=Math.toRadians(lat);val o=Math.toRadians(lon);val n=A/sqrt(1-E2*sin(a).pow(2))
        return doubleArrayOf(n*cos(a)*cos(o),n*cos(a)*sin(o),n*(1-E2)*sin(a))
    }
    private fun ecefToGeodetic(v:DoubleArray):Pair<Double,Double> {
        val o=atan2(v[1],v[0]);val r=hypot(v[0],v[1]);var a=atan2(v[2],r*(1-E2))
        repeat(10){val n=A/sqrt(1-E2*sin(a).pow(2));a=atan2(v[2]+E2*n*sin(a),r)}
        return Math.toDegrees(a) to Math.toDegrees(o)
    }
    private fun meridian(a:Double):Double {
        val e4=E2*E2;val e6=e4*E2
        return A*((1-E2/4-3*e4/64-5*e6/256)*a-(3*E2/8+3*e4/32+45*e6/1024)*sin(2*a)+(15*e4/256+45*e6/1024)*sin(4*a)-35*e6/3072*sin(6*a))
    }
    private fun forwardTm(latD:Double,lonD:Double,p:Vn2000Parameters):ProjectedCoordinate {
        val a=Math.toRadians(latD);val o=Math.toRadians(lonD);val o0=Math.toRadians(p.centralMeridianDegrees)
        val sn=sin(a);val cs=cos(a);val t=tan(a).pow(2);val c=EP2*cs*cs;val n=A/sqrt(1-E2*sn*sn);val d=cs*(o-o0);val m=meridian(a)
        val x=p.falseEasting+p.scaleFactor*n*(d+(1-t+c)*d.pow(3)/6+(5-18*t+t*t+72*c-58*EP2)*d.pow(5)/120)
        val y=p.falseNorthing+p.scaleFactor*(m+n*tan(a)*(d*d/2+(5-t+9*c+4*c*c)*d.pow(4)/24+(61-58*t+t*t+600*c-330*EP2)*d.pow(6)/720))
        return ProjectedCoordinate(x,y)
    }
    private fun inverseTm(x:Double,y:Double,p:Vn2000Parameters):Pair<Double,Double> {
        val m=(y-p.falseNorthing)/p.scaleFactor
        val mu=m/(A*(1-E2/4-3*E2*E2/64-5*E2*E2*E2/256))
        val e=(1-sqrt(1-E2))/(1+sqrt(1-E2))
        val f=mu+(3*e/2-27*e.pow(3)/32)*sin(2*mu)+(21*e*e/16-55*e.pow(4)/32)*sin(4*mu)+151*e.pow(3)/96*sin(6*mu)+1097*e.pow(4)/512*sin(8*mu)
        val s=sin(f);val c0=cos(f);val t=tan(f).pow(2);val n=A/sqrt(1-E2*s*s);val r=A*(1-E2)/(1-E2*s*s).pow(1.5);val c=EP2*c0*c0
        val d=(x-p.falseEasting)/(n*p.scaleFactor)
        val lat=f-(n*tan(f)/r)*(d*d/2-(5+3*t+10*c-4*c*c-9*EP2)*d.pow(4)/24+(61+90*t+298*c+45*t*t-252*EP2-3*c*c)*d.pow(6)/720)
        val lon=Math.toRadians(p.centralMeridianDegrees)+(d-(1+2*t+c)*d.pow(3)/6+(5-2*c+28*t-3*c*c+8*EP2+24*t*t)*d.pow(5)/120)/c0
        return Math.toDegrees(lat) to Math.toDegrees(lon)
    }
}