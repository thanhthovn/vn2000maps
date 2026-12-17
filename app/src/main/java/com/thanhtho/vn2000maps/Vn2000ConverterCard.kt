package com.thanhtho.vn2000maps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun Vn2000ConverterCard() {
    var centralMeridian by remember { mutableStateOf("") }
    var zoneWidth by remember { mutableStateOf("3") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var easting by remember { mutableStateOf("") }
    var northing by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<GisApiResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun convert(path: String, parameters: Map<String, String>, title: String) {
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

    val meridian = centralMeridian.trim().replace(',', '.').toDoubleOrNull()
    val zone = zoneWidth.toIntOrNull()
    val projectionValid = meridian != null && meridian.isFinite() && meridian in 90.0..135.0 && zone in setOf(3, 6)
    val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
    val lon = longitude.trim().replace(',', '.').toDoubleOrNull()
    val x = easting.trim().replace(',', '.').toDoubleOrNull()
    val y = northing.trim().replace(',', '.').toDoubleOrNull()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("CHUYỂN ĐỔI WGS84 ↔ VN2000", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Chọn đúng tham số theo tỉnh và hồ sơ đo đạc.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(centralMeridian, { centralMeridian = it }, label = { Text("Kinh tuyến trục (độ)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(zoneWidth, { zoneWidth = it.filter(Char::isDigit) }, label = { Text("Múi chiếu (độ, 3 hoặc 6)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(latitude, { latitude = it }, label = { Text("Vĩ độ WGS84") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(longitude, { longitude = it }, label = { Text("Kinh độ WGS84") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    convert("wgs84sangvn2000", mapOf("vido" to lat.toString(), "kinhdo" to lon.toString(), "muichieu" to zone.toString(), "kinhtuyentruc" to meridian.toString()), "WGS84 → VN2000")
                },
                enabled = projectionValid && lat != null && lon != null && lat.isFinite() && lat in -90.0..90.0 && lon.isFinite() && lon in -180.0..180.0 && !loading,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Chuyển sang VN2000") }
            HorizontalDivider()
            Text("VN2000 → WGS84", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(easting, { easting = it }, label = { Text("X / Easting (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(northing, { northing = it }, label = { Text("Y / Northing (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    convert("vn2000sangwgs84", mapOf("x" to x.toString(), "y" to y.toString(), "muichieu" to zone.toString(), "kinhtuyentruc" to meridian.toString()), "VN2000 → WGS84")
                },
                enabled = projectionValid && x != null && y != null && x.isFinite() && y.isFinite() && !loading,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Chuyển sang WGS84") }
            if (loading) Text("Đang gọi API…", color = MaterialTheme.colorScheme.primary)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            result?.let {
                HorizontalDivider()
                Text(it.title, fontWeight = FontWeight.SemiBold)
                Text(it.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Kết quả phụ thuộc tham số và dữ liệu dịch vụ vn2000.vn. Hãy kiểm tra với hồ sơ và điểm khống chế trước khi dùng cho công việc pháp lý.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
