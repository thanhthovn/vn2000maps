package com.thanhtho.vn2000maps
import org.junit.Assert.assertEquals
import org.junit.Test
class Vn2000ProjectionTest {
    private val p=Vn2000Parameters(107.75)
    @Test fun forwardInverseRoundTrip() {
        val xy=Vn2000Projection.wgs84ToVn2000(11.95,108.45,p)
        val ll=Vn2000Projection.vn2000ToWgs84(xy.x,xy.y,p)
        assertEquals(11.95,ll.first,1e-7);assertEquals(108.45,ll.second,1e-7)
    }
    @Test fun centralMeridianMapsNearFalseEasting() {
        val xy=Vn2000Projection.wgs84ToVn2000(11.95,107.75,p)
        assertEquals(500000.0,xy.x,1.0)
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsInvalidLatitude() {
        Vn2000Projection.wgs84ToVn2000(95.0,107.0,p)
    }
}