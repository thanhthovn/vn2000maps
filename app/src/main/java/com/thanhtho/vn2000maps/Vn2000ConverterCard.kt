package com.thanhtho.vn2000maps
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun Vn2000ConverterCard() {
    var meridian by remember { mutableStateOf("107.75") }; var scale by remember { mutableStateOf("0.9999") }
    var lat by remember { mutableStateOf("") }; var lon by remember { mutableStateOf("") }
    var east by remember { mutableStateOf("") }; var north by remember { mutableStateOf("") }
    var forward by remember { mutableStateOf<ProjectedCoordinate?>(null) }
    var reverse by remember { mutableStateOf<Pair<Double,Double>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val p=Vn2000Parameters(meridian.replace(',','.').toDoubleOrNull()?:Double.NaN, scaleFactor=scale.replace(',','.').toDoubleOrNull()?:Double.NaN)
    Card(modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("CHUYỂN ĐỔI WGS84 ↔ VN2000",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            OutlinedTextField(meridian,{meridian=it;forward=null;reverse=null},label={Text("Kinh tuyến trục (độ)")},supportingText={Text("Nhập theo tỉnh và hồ sơ đo đạc; không tự suy đoán.")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(scale,{scale=it;forward=null;reverse=null},label={Text("Hệ số tỷ lệ k₀")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
            Text("Phép chiếu TM • X₀ = 500.000 m • Y₀ = 0 m • nhập k₀ theo múi chiếu/hồ sơ",style=MaterialTheme.typography.bodySmall)
            Text("WGS84 → VN2000",fontWeight=FontWeight.SemiBold)
            OutlinedTextField(lat,{lat=it},label={Text("Vĩ độ")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(lon,{lon=it},label={Text("Kinh độ")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
            Button(onClick={try {forward=Vn2000Projection.wgs84ToVn2000(lat.replace(',','.').toDouble(),lon.replace(',','.').toDouble(),p);error=null}catch(e:Exception){forward=null;error=e.message?:"Dữ liệu không hợp lệ"}},modifier=Modifier.fillMaxWidth()){Text("Chuyển sang VN2000")}
            forward?.let { Text("X (Easting): "+String.format(Locale.US,"%.3f",it.x)+" m\nY (Northing): "+String.format(Locale.US,"%.3f",it.y)+" m",fontWeight=FontWeight.Bold) }
            HorizontalDivider()
            Text("VN2000 → WGS84",fontWeight=FontWeight.SemiBold)
            OutlinedTextField(east,{east=it},label={Text("X (Easting, mét)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(north,{north=it},label={Text("Y (Northing, mét)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
            Button(onClick={try {reverse=Vn2000Projection.vn2000ToWgs84(east.replace(',','.').toDouble(),north.replace(',','.').toDouble(),p);error=null}catch(e:Exception){reverse=null;error=e.message?:"Dữ liệu không hợp lệ"}},modifier=Modifier.fillMaxWidth()){Text("Chuyển sang WGS84")}
            reverse?.let { Text("Vĩ độ: "+String.format(Locale.US,"%.8f",it.first)+"\nKinh độ: "+String.format(Locale.US,"%.8f",it.second),fontWeight=FontWeight.Bold) }
            error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
            Text("Dùng phép tính chuyển datum EPSG:4756 mặc định (độ chính xác công bố khoảng 1 m) và phép chiếu Transverse Mercator. Đo địa chính cần đúng kinh tuyến trục/tham số địa phương và kiểm tra với điểm khống chế; không dùng kết quả chưa kiểm định làm hồ sơ pháp lý.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}