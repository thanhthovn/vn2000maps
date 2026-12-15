package com.thanhtho.vn2000maps

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon

private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val POINTS_SOURCE_ID = "survey-points-source"
private const val LINE_SOURCE_ID = "survey-line-source"
private const val POLYGON_SOURCE_ID = "survey-polygon-source"
private const val LOCATION_SOURCE_ID = "device-location-source"

/**
 * MapLibre map hosted in Compose. The map view lifecycle is forwarded explicitly.
 * A tap on the map returns WGS84 latitude/longitude to the survey screen.
 */
@Composable
fun MapLibreSurveyMap(
    points: List<SurveyPoint>,
    polygonClosed: Boolean,
    currentLocation: SurveyLocation?,
    cameraTarget: SurveyPoint?,
    onMapTap: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnMapTap by rememberUpdatedState(onMapTap)

    var mapView by remember { mutableStateOf<MapView?>(null) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            MapLibre.getInstance(viewContext.applicationContext)
            MapView(viewContext).also { view ->
                mapView = view
                view.onCreate(Bundle())
                view.getMapAsync { mapLibreMap ->
                    map = mapLibreMap
                    mapLibreMap.uiSettings.isAttributionEnabled = true
                    mapLibreMap.uiSettings.isCompassEnabled = true
                    mapLibreMap.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(16.0, 107.5))
                        .zoom(5.2)
                        .build()

                    mapLibreMap.setStyle(Style.Builder().fromUri(MAP_STYLE_URL)) { style ->
                        loadedStyle = style
                        addSurveyLayers(style)
                        mapLibreMap.addOnMapClickListener { coordinate ->
                            latestOnMapTap(coordinate.latitude, coordinate.longitude)
                            true
                        }
                    }
                }
            }
        },
        update = { }
    )

    DisposableEffect(lifecycleOwner, mapView) {
        val view = mapView
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view?.onStart()
                Lifecycle.Event.ON_RESUME -> view?.onResume()
                Lifecycle.Event.ON_PAUSE -> view?.onPause()
                Lifecycle.Event.ON_STOP -> view?.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            view?.onStart()
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            view?.onResume()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view?.onPause()
            view?.onStop()
            view?.onDestroy()
            if (mapView === view) mapView = null
            map = null
            loadedStyle = null
        }
    }

    LaunchedEffect(loadedStyle, points, polygonClosed, currentLocation) {
        val style = loadedStyle ?: return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>(POINTS_SOURCE_ID)
            ?.setGeoJson(pointFeatureCollection(points))
        style.getSourceAs<GeoJsonSource>(LINE_SOURCE_ID)
            ?.setGeoJson(lineFeatureCollection(points, polygonClosed))
        style.getSourceAs<GeoJsonSource>(POLYGON_SOURCE_ID)
            ?.setGeoJson(polygonFeatureCollection(points, polygonClosed))
        style.getSourceAs<GeoJsonSource>(LOCATION_SOURCE_ID)
            ?.setGeoJson(locationFeatureCollection(currentLocation))
    }

    LaunchedEffect(cameraTarget, map) {
        val target = cameraTarget ?: return@LaunchedEffect
        map?.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                LatLng(target.latitude, target.longitude),
                17.0
            ),
            650
        )
    }
}

private fun addSurveyLayers(style: Style) {
    style.addSource(GeoJsonSource(POINTS_SOURCE_ID, emptyFeatureCollection()))
    style.addSource(GeoJsonSource(LINE_SOURCE_ID, emptyFeatureCollection()))
    style.addSource(GeoJsonSource(POLYGON_SOURCE_ID, emptyFeatureCollection()))
    style.addSource(GeoJsonSource(LOCATION_SOURCE_ID, emptyFeatureCollection()))

    style.addLayer(
        FillLayer("survey-polygon-fill", POLYGON_SOURCE_ID).withProperties(
            PropertyFactory.fillColor(AndroidColor.parseColor("#668BC34A")),
            PropertyFactory.fillOpacity(0.35f),
            PropertyFactory.fillOutlineColor(AndroidColor.parseColor("#237A4B"))
        )
    )
    style.addLayer(
        LineLayer("survey-line", LINE_SOURCE_ID).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor("#237A4B")),
            PropertyFactory.lineWidth(3.5f)
        )
    )
    style.addLayer(
        CircleLayer("survey-point-circles", POINTS_SOURCE_ID).withProperties(
            PropertyFactory.circleRadius(6.5f),
            PropertyFactory.circleColor(AndroidColor.parseColor("#E65100")),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )
    style.addLayer(
        CircleLayer("device-location-circle", LOCATION_SOURCE_ID).withProperties(
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleColor(AndroidColor.parseColor("#1976D2")),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            PropertyFactory.circleStrokeWidth(2.5f)
        )
    )
}

private fun emptyFeatureCollection(): FeatureCollection =
    FeatureCollection.fromFeatures(emptyArray())

private fun pointFeatureCollection(points: List<SurveyPoint>): FeatureCollection {
    val features = points.map { point ->
        Feature.fromGeometry(Point.fromLngLat(point.longitude, point.latitude))
    }
    return FeatureCollection.fromFeatures(features.toTypedArray())
}

private fun lineFeatureCollection(
    points: List<SurveyPoint>,
    polygonClosed: Boolean
): FeatureCollection {
    if (points.size < 2) return emptyFeatureCollection()
    val coordinates = points.map { Point.fromLngLat(it.longitude, it.latitude) }.toMutableList()
    if (polygonClosed && points.size >= 3) coordinates.add(coordinates.first())
    return FeatureCollection.fromFeature(
        Feature.fromGeometry(LineString.fromLngLats(coordinates))
    )
}

private fun polygonFeatureCollection(
    points: List<SurveyPoint>,
    polygonClosed: Boolean
): FeatureCollection {
    if (!polygonClosed || points.size < 3) return emptyFeatureCollection()
    val ring = points.map { Point.fromLngLat(it.longitude, it.latitude) }.toMutableList()
    ring.add(ring.first())
    return FeatureCollection.fromFeature(
        Feature.fromGeometry(Polygon.fromLngLats(listOf(ring)))
    )
}

private fun locationFeatureCollection(location: SurveyLocation?): FeatureCollection {
    if (location == null) return emptyFeatureCollection()
    return FeatureCollection.fromFeature(
        Feature.fromGeometry(Point.fromLngLat(location.longitude, location.latitude))
    )
}
