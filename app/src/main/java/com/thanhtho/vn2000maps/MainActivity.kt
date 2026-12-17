package com.thanhtho.vn2000maps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.thanhtho.vn2000maps.ui.theme.VN2000MapsTheme
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VN2000MapsTheme {
                GISSurveyApp()
            }
        }
    }
}

@Composable
private fun GISSurveyApp() {
    val context = LocalContext.current
    val points = remember { mutableStateListOf<SurveyPoint>() }
    var showPointDialog by remember { mutableStateOf(false) }
    var editingPointIndex by remember { mutableStateOf<Int?>(null) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var polygonClosed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Sẵn sàng khảo sát") }
    var cameraTarget by remember { mutableStateOf<SurveyPoint?>(null) }
    var currentLocation by remember { mutableStateOf<SurveyLocation?>(null) }
    var selectedCoordinate by remember { mutableStateOf<SurveyPoint?>(null) }

    var hasLocationPermission by remember {
        mutableStateOf(context.hasSurveyLocationPermission())
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions.values.any { it } ||
            context.hasSurveyLocationPermission()
        message = if (hasLocationPermission) {
            "Đã cấp quyền vị trí. Đang tìm tín hiệu GPS..."
        } else {
            "Chưa được cấp quyền vị trí. Bạn vẫn có thể chạm bản đồ để thêm điểm."
        }
    }

    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) {
            onDispose { }
        } else {
            val locationManager =
                context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val fineGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    currentLocation = SurveyLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracyMeters = location.accuracy,
                        provider = location.provider ?: "unknown"
                    )
                }
            }

            try {
                val enabledProviders = locationManager.getProviders(true)
                val providersToUse = buildList {
                    if (fineGranted && LocationManager.GPS_PROVIDER in enabledProviders) {
                        add(LocationManager.GPS_PROVIDER)
                    }
                    if (LocationManager.NETWORK_PROVIDER in enabledProviders) {
                        add(LocationManager.NETWORK_PROVIDER)
                    }
                }

                providersToUse.forEach { provider ->
                    locationManager.getLastKnownLocation(provider)?.let { lastKnown ->
                        val previous = currentLocation
                        if (previous == null || lastKnown.accuracy < previous.accuracyMeters) {
                            currentLocation = SurveyLocation(
                                latitude = lastKnown.latitude,
                                longitude = lastKnown.longitude,
                                accuracyMeters = lastKnown.accuracy,
                                provider = lastKnown.provider ?: provider
                            )
                        }
                    }
                    locationManager.requestLocationUpdates(
                        provider,
                        1_000L,
                        1f,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            } catch (_: SecurityException) {
                message = "Android chưa cho phép truy cập vị trí."
            } catch (_: IllegalArgumentException) {
                message = "Thiết bị không có nhà cung cấp vị trí khả dụng."
            }

            onDispose {
                locationManager.removeUpdates(listener)
            }
        }
    }

    val area = calculateArea(points, polygonClosed)
    val perimeter = calculatePerimeter(points, polygonClosed)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Header()
            CoordinateCard()

            MapLibreSurveyMap(
                points = points.toList(),
                polygonClosed = polygonClosed,
                currentLocation = currentLocation,
                cameraTarget = cameraTarget,
                onMapTap = { latitude, longitude ->
                    points.add(SurveyPoint(latitude, longitude))
                    selectedCoordinate = SurveyPoint(latitude, longitude)
                    polygonClosed = false
                    message = "Đã thêm điểm P${points.size} từ vị trí chạm bản đồ"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            )

            Text(
                "OpenFreeMap © OpenMapTiles • Dữ liệu © OpenStreetMap contributors",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (!hasLocationPermission) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            val fix = currentLocation
                            if (fix == null) {
                                message = "Đang chờ tín hiệu GPS/vị trí. Hãy bật Dịch vụ vị trí."
                            } else {
                                cameraTarget = SurveyPoint(fix.latitude, fix.longitude)
                                message = "Đã định vị: độ chính xác khoảng ${fix.accuracyMeters.toInt()} m"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (hasLocationPermission) "⌖ Vị trí của tôi" else "Bật GPS")
                }
                OutlinedButton(
                    onClick = {
                        editingPointIndex = null
                        showPointDialog = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Nhập tọa độ")
                }
            }

            currentLocation?.let { fix ->
                Text(
                    "Vị trí hiện tại: ${formatCoordinate(fix.latitude)}, ${formatCoordinate(fix.longitude)}  •  ±${fix.accuracyMeters.toInt()} m",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            } ?: Text(
                if (hasLocationPermission) "Đang chờ vị trí thiết bị..." else "GPS chưa được bật. Có thể tiếp tục thêm điểm bằng cách chạm bản đồ.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )

            Vn2000ConverterCard()
            GisLookupCard(
                coordinate = selectedCoordinate ?: points.lastOrNull()?.let { SurveyPoint(it.latitude, it.longitude) }
                    ?: currentLocation?.let { SurveyPoint(it.latitude, it.longitude) },
                onCoordinateChanged = { selectedCoordinate = it }
            )

            MeasurementSummary(
                area = area,
                perimeter = perimeter,
                pointCount = points.size,
                polygonClosed = polygonClosed
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!polygonClosed) {
                            if (calculateArea(points, true) > 0.01) {
                                polygonClosed = true
                                message = "Đã khép kín thửa đất"
                            } else {
                                message = "Không thể khép thửa: các điểm gần như thẳng hàng"
                            }
                        } else {
                            polygonClosed = false
                            message = "Đã mở đường đo"
                        }
                    },
                    enabled = points.size >= 3,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (polygonClosed) "Mở thửa" else "Khép thửa")
                }
                TextButton(
                    onClick = { showClearConfirmation = true },
                    enabled = points.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Xóa tất cả điểm")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Danh sách điểm", fontWeight = FontWeight.Bold)
                    Text(
                        "${points.size} điểm khảo sát",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (points.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        "Chưa có điểm đo. Chạm trực tiếp lên bản đồ hoặc nhập tọa độ WGS84.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                points.forEachIndexed { index, point ->
                    PointRow(
                        index = index,
                        point = point,
                        onEdit = {
                            editingPointIndex = index
                            showPointDialog = true
                        },
                        onDelete = {
                            points.removeAt(index)
                            if (points.size < 3) polygonClosed = false
                            message = "Đã xóa điểm P${index + 1}"
                        }
                    )
                }
            }

            Text(
                message,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Diện tích hiện vẫn tính bằng mặt phẳng cục bộ để tham khảo. Chưa dùng cho hồ sơ địa chính; cần kiểm định với điểm khống chế trước khi sử dụng.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "GIS Survey VN • Giai đoạn 3",
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }

    if (showPointDialog) {
        val selectedPoint = editingPointIndex?.let(points::getOrNull)
        PointEditorDialog(
            initialPoint = selectedPoint,
            onDismiss = { showPointDialog = false },
            onSave = { latitude, longitude ->
                val updatedPoint = SurveyPoint(latitude, longitude)
                val index = editingPointIndex
                if (index == null) {
                    points.add(updatedPoint)
                    message = "Đã thêm điểm P${points.size}"
                } else if (index in points.indices) {
                    points[index] = updatedPoint
                    message = "Đã cập nhật điểm P${index + 1}"
                }
                polygonClosed = false
                showPointDialog = false
                editingPointIndex = null
            }
        )
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Xóa toàn bộ điểm đo?") },
            text = { Text("Thao tác này sẽ xóa ${points.size} điểm khỏi phiên khảo sát hiện tại.") },
            confirmButton = {
                Button(onClick = {
                    points.clear()
                    polygonClosed = false
                    message = "Đã xóa toàn bộ điểm"
                    showClearConfirmation = false
                }) { Text("Xóa dữ liệu") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text("Giữ lại") }
            }
        )
    }
}

private fun Context.hasSurveyLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "GIS SURVEY VN",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "KHẢO SÁT  •  ĐO ĐẠC  •  BẢN ĐỒ",
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                "● GIAI ĐOẠN 3",
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CoordinateCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "HỆ TỌA ĐỘ BẢN ĐỒ",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("WGS84 • Vĩ độ / Kinh độ", fontWeight = FontWeight.SemiBold)
            Text(
                "Chạm bản đồ để thêm điểm. Bản đồ nền đường phố tải qua Internet.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MeasurementSummary(
    area: Double,
    perimeter: Double,
    pointCount: Int,
    polygonClosed: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricCard(
            title = "DIỆN TÍCH",
            value = if (polygonClosed) formatMeasurement(area, "m²") else "—",
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = if (polygonClosed) "CHU VI" else "CHIỀU DÀI",
            value = if (perimeter > 0.0) formatMeasurement(perimeter, "m") else "—",
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "SỐ ĐIỂM",
            value = pointCount.toString(),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GisLookupCard(
    coordinate: SurveyPoint?,
    onCoordinateChanged: (SurveyPoint) -> Unit
) {
    val scope = rememberCoroutineScope()
    var latitude by remember(coordinate) { mutableStateOf(coordinate?.latitude?.let(::formatCoordinate).orEmpty()) }
    var longitude by remember(coordinate) { mutableStateOf(coordinate?.longitude?.let(::formatCoordinate).orEmpty()) }
    var result by remember { mutableStateOf<GisApiResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun query(path: String, parameters: Map<String, String>, title: String) {
        scope.launch {
            loading = true
            error = null
            try {
                result = GisApi.lookup(path, parameters, title)
            } catch (exception: Exception) {
                error = exception.message ?: "Không thể kết nối API GIS."
            } finally {
                loading = false
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TRA CỨU DỮ LIỆU GIS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Dùng tọa độ WGS84 để tra cứu thông tin từ vn2000.vn.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(latitude, { latitude = it }, label = { Text("Vĩ độ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(longitude, { longitude = it }, label = { Text("Kinh độ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
            val lon = longitude.trim().replace(',', '.').toDoubleOrNull()
            val valid = lat != null && lon != null && lat.isFinite() && lat in -90.0..90.0 && lon.isFinite() && lon in -180.0..180.0
            if (coordinate != null) {
                TextButton(onClick = {
                    latitude = formatCoordinate(coordinate.latitude)
                    longitude = formatCoordinate(coordinate.longitude)
                }) { Text("Dùng tọa độ điểm đang chọn") }
            }
            if (!valid && (latitude.isNotBlank() || longitude.isNotBlank())) {
                Text("Nhập vĩ độ từ -90 đến 90 và kinh độ từ -180 đến 180.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            val latString = lat?.toString().orEmpty()
            val lonString = lon?.toString().orEmpty()
            Button(
                onClick = { query("thongtindiachinh", mapOf("vido" to latString, "kinhdo" to lonString), "Thông tin địa chính") },
                enabled = valid && !loading,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tra cứu địa chính") }
            Button(
                onClick = { query("thongtindialy", mapOf("vido" to latString, "kinhdo" to lonString), "Thông tin địa lý") },
                enabled = valid && !loading,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tra cứu địa lý") }
            Button(
                onClick = { query("docao", mapOf("vido" to latString, "kinhdo" to lonString), "Cao độ") },
                enabled = valid && !loading,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Lấy cao độ") }
            var radius by remember { mutableStateOf("500") }
            OutlinedTextField(radius, { radius = it.filter(Char::isDigit) }, label = { Text("Bán kính dân số (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { query("matdodanso", mapOf("vido" to latString, "kinhdo" to lonString, "bankinh_m" to radius), "Diện tích và dân số trong bán kính $radius m") },
                enabled = valid && radius.toIntOrNull() != null && !loading,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tra cứu dân số và mật độ") }
            if (loading) CircularProgressIndicator()
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            result?.let { response ->
                HorizontalDivider()
                Text(response.title, fontWeight = FontWeight.SemiBold)
                Text(response.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                title,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PointRow(
    index: Int,
    point: SurveyPoint,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "P${index + 1}",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Vĩ độ: ${formatCoordinate(point.latitude)}", fontSize = 12.sp)
                Text(
                    "Kinh độ: ${formatCoordinate(point.longitude)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onEdit) { Text("Sửa") }
            TextButton(onClick = onDelete) { Text("Xóa") }
        }
    }
}

@Composable
private fun PointEditorDialog(
    initialPoint: SurveyPoint?,
    onDismiss: () -> Unit,
    onSave: (Double, Double) -> Unit
) {
    var latitude by remember(initialPoint) {
        mutableStateOf(initialPoint?.latitude?.toString().orEmpty())
    }
    var longitude by remember(initialPoint) {
        mutableStateOf(initialPoint?.longitude?.toString().orEmpty())
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialPoint == null) "Thêm điểm khảo sát" else "Chỉnh sửa điểm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Nhập tọa độ theo hệ WGS84 (độ thập phân).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = latitude,
                    onValueChange = { latitude = it; error = null },
                    label = { Text("Vĩ độ (Latitude)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = { longitude = it; error = null },
                    label = { Text("Kinh độ (Longitude)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
                val lon = longitude.trim().replace(',', '.').toDoubleOrNull()
                when {
                    lat == null || lon == null -> error = "Vui lòng nhập đủ hai tọa độ hợp lệ."
                    !lat.isFinite() || lat !in -90.0..90.0 ->
                        error = "Vĩ độ phải nằm trong khoảng -90 đến 90."
                    !lon.isFinite() || lon !in -180.0..180.0 ->
                        error = "Kinh độ phải nằm trong khoảng -180 đến 180."
                    else -> onSave(lat, lon)
                }
            }) {
                Text(if (initialPoint == null) "Thêm điểm" else "Lưu thay đổi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

private fun formatCoordinate(value: Double): String =
    String.format(Locale.US, "%.7f", value)

private fun formatMeasurement(value: Double, unit: String): String =
    "${String.format(Locale.US, "%,.2f", value)} $unit"
