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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhtho.vn2000maps.ui.theme.VN2000MapsTheme
import java.util.Locale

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
    var showPointDialog by remember { mutableStateOf(false) }
    var editingPointIndex by remember { mutableStateOf<Int?>(null) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var polygonClosed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Sẵn sàng khảo sát") }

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
            MapPlaceholder(
                pointCount = points.size,
                polygonClosed = polygonClosed,
                modifier = Modifier.fillMaxWidth().height(190.dp)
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
                Button(
                    onClick = {
                        editingPointIndex = null
                        showPointDialog = true
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("+ Nhập điểm") }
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
                ) { Text(if (polygonClosed) "Mở thửa" else "Khép thửa") }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Danh sách điểm", fontWeight = FontWeight.Bold)
                    Text(
                        "${points.size} điểm đã nhập",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { showClearConfirmation = true },
                    enabled = points.isNotEmpty()
                ) { Text("Xóa tất cả") }
            }

            if (points.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        "Chưa có dữ liệu khảo sát. Nhấn “Nhập điểm” để thêm tọa độ WGS84.",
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
                "Lưu ý: diện tích hiện tính trên mặt phẳng cục bộ để tham khảo, chưa dùng cho hồ sơ địa chính.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "GIS Survey VN • Giai đoạn 1",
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
            color = Color(0xFFE3F3E8)
        ) {
            Text(
                "● GIAI ĐOẠN 1",
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                color = Color(0xFF176B3A),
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
                "HỆ TỌA ĐỘ NHẬP LIỆU",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("WGS84 • Vĩ độ / Kinh độ", fontWeight = FontWeight.SemiBold)
            Text(
                "VN2000 sẽ được cấu hình ở giai đoạn chuyển đổi hệ tọa độ.",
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
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE8F0E8))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = Color.White.copy(alpha = 0.94f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        "KHU VỰC KHẢO SÁT",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = Color(0xFF244A36),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text("⌖", color = Color(0xFF244A36), fontSize = 25.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⌖", fontSize = 42.sp, color = Color(0xFF52765C))
                Text(
                    if (pointCount == 0) "Sẵn sàng tạo dữ liệu đo" else "$pointCount điểm khảo sát",
                    color = Color(0xFF244A36),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (polygonClosed) "Đường bao thửa đã khép kín" else "Bản đồ nền sẽ được tích hợp ở giai đoạn 2",
                    color = Color(0xFF52765C),
                    fontSize = 11.sp
                )
            }
            Text(
                "BẢN XEM TRƯỚC • CHƯA PHẢI BẢN ĐỒ THỰC",
                color = Color(0xFF52765C),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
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
