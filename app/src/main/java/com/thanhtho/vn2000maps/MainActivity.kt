package com.thanhtho.vn2000maps

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhtho.vn2000maps.ui.theme.VN2000MapsTheme
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.atan2
import kotlin.math.PI

private const val EARTH_RADIUS_M = 6_371_008.8

data class SurveyPoint(
    val latitude: Double,
    val longitude: Double
)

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
    val points = remember { mutableStateListOf<SurveyPoint>() }
    var showAddPoint by remember { mutableStateOf(false) }
    var polygonClosed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Sẵn sàng khảo sát") }

    val area = calculateArea(points, polygonClosed)
    val perimeter = calculatePerimeter(points, polygonClosed)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Header()
            CoordinateCard()
            MapPlaceholder(
                pointCount = points.size,
                polygonClosed = polygonClosed,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            MeasurementSummary(
                area = area,
                perimeter = perimeter,
                pointCount = points.size
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddPoint = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Nhập điểm")
                }
                OutlinedButton(
                    onClick = {
                        if (points.size >= 3) {
                            polygonClosed = !polygonClosed
                            message = if (polygonClosed) "Đã khép kín thửa đất" else "Đã mở đường đo"
                        } else {
                            message = "Cần ít nhất 3 điểm để khép thửa"
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = points.size >= 3
                ) {
                    Text(if (polygonClosed) "Mở thửa" else "Khép thửa")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Danh sách điểm", fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = {
                        points.clear()
                        polygonClosed = false
                        message = "Đã xóa toàn bộ điểm"
                    },
                    enabled = points.isNotEmpty()
                ) {
                    Text("Xóa tất cả")
                }
            }
            if (points.isEmpty()) {
                Text(
                    "Chưa có điểm đo. Chọn “Nhập điểm” để thêm tọa độ WGS84.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(points) { index, point ->
                        PointRow(
                            index = index,
                            point = point,
                            onDelete = {
                                points.removeAt(index)
                                if (points.size < 3) polygonClosed = false
                            }
                        )
                    }
                }
            }
            Text(
                message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            Text(
                "GIS Survey VN • Bản nền khởi tạo",
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }

    if (showAddPoint) {
        AddPointDialog(
            onDismiss = { showAddPoint = false },
            onAdd = { latitude, longitude ->
                points.add(SurveyPoint(latitude, longitude))
                polygonClosed = false
                message = "Đã thêm điểm P${points.size}"
                showAddPoint = false
            }
        )
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "GIS SURVEY VN",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "KHẢO SÁT • ĐO ĐẠC • BẢN ĐỒ",
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFE2F3E8)
        ) {
            Text(
                "● OFFLINE",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                color = Color(0xFF176B3A),
                fontSize = 11.sp,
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("HỆ TỌA ĐỘ HIỆN TẠI", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("WGS84  •  Vĩ độ / Kinh độ", fontSize = 14.sp)
            Text(
                "VN2000: mô-đun chuyển đổi sẽ được tích hợp ở bước tiếp theo",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MapPlaceholder(
    pointCount: Int,
    polygonClosed: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE9EFE8))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "BẢN ĐỒ KHẢO SÁT",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF244A36)
                    )
                }
                Text("⌖", color = Color(0xFF244A36), fontSize = 25.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("▱", fontSize = 48.sp, color = Color(0xFF52765C))
                Text(
                    if (pointCount == 0) "Khu vực bản đồ" else "$pointCount điểm khảo sát",
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF244A36)
                )
                Text(
                    if (polygonClosed) "Thửa đất đã khép kín" else "Bản đồ trực tuyến sẽ hiển thị tại đây",
                    fontSize = 11.sp,
                    color = Color(0xFF52765C)
                )
            }
            Text(
                "MapLibre sẽ được tích hợp ở bước bản đồ",
                fontSize = 10.sp,
                color = Color(0xFF52765C)
            )
        }
    }
}

@Composable
private fun MeasurementSummary(
    area: Double,
    perimeter: Double,
    pointCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricCard(
            title = "DIỆN TÍCH",
            value = if (area > 0) String.format("%.2f m²", area) else "— m²",
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "CHU VI",
            value = if (perimeter > 0) String.format("%.2f m", perimeter) else "— m",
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
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(title, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PointRow(
    index: Int,
    point: SurveyPoint,
    onDelete: () -> Unit
) {
    Card {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("P${index + 1}", fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Vĩ độ: ${"%.7f".format(point.latitude)}", fontSize = 12.sp)
                Text("Kinh độ: ${"%.7f".format(point.longitude)}", fontSize = 12.sp)
            }
            TextButton(onClick = onDelete) { Text("Xóa") }
        }
    }
}

@Composable
private fun AddPointDialog(
    onDismiss: () -> Unit,
    onAdd: (Double, Double) -> Unit
) {
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nhập tọa độ WGS84") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = latitude,
                    onValueChange = { latitude = it; error = null },
                    label = { Text("Vĩ độ (Latitude)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = { longitude = it; error = null },
                    label = { Text("Kinh độ (Longitude)") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
                val lon = longitude.trim().replace(',', '.').toDoubleOrNull()
                when {
                    lat == null || lon == null -> error = "Vui lòng nhập tọa độ hợp lệ."
                    lat !in -90.0..90.0 -> error = "Vĩ độ phải từ -90 đến 90."
                    lon !in -180.0..180.0 -> error = "Kinh độ phải từ -180 đến 180."
                    else -> onAdd(lat, lon)
                }
            }) {
                Text("Thêm điểm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

private fun distanceMeters(a: SurveyPoint, b: SurveyPoint): Double {
    val lat1 = Math.toRadians(a.latitude)
    val lat2 = Math.toRadians(b.latitude)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2) * sin(dLat / 2) +
        cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * EARTH_RADIUS_M * atan2(sqrt(h), sqrt(1 - h))
}

private fun calculatePerimeter(points: List<SurveyPoint>, closed: Boolean): Double {
    if (points.size < 2) return 0.0
    var total = 0.0
    for (i in 0 until points.lastIndex) {
        total += distanceMeters(points[i], points[i + 1])
    }
    if (closed && points.size >= 3) total += distanceMeters(points.last(), points.first())
    return total
}

private fun calculateArea(points: List<SurveyPoint>, closed: Boolean): Double {
    if (!closed || points.size < 3) return 0.0
    val meanLat = Math.toRadians(points.map { it.latitude }.average())
    var sum = 0.0
    for (i in points.indices) {
        val current = points[i]
        val next = points[(i + 1) % points.size]
        val x1 = EARTH_RADIUS_M * Math.toRadians(current.longitude) * cos(meanLat)
        val y1 = EARTH_RADIUS_M * Math.toRadians(current.latitude)
        val x2 = EARTH_RADIUS_M * Math.toRadians(next.longitude) * cos(meanLat)
        val y2 = EARTH_RADIUS_M * Math.toRadians(next.latitude)
        sum += x1 * y2 - x2 * y1
    }
    return kotlin.math.abs(sum) / 2.0
}
