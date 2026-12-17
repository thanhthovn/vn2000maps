# VN2000 Maps

Ứng dụng Android hỗ trợ khảo sát tọa độ và đo hình học trên bản đồ, viết bằng Kotlin và Jetpack Compose.

## Chức năng

- Xem bản đồ nền OpenFreeMap với dữ liệu OpenStreetMap.
- Chạm bản đồ để thêm điểm khảo sát, nhập tọa độ WGS84, sửa và xóa điểm.
- Lấy vị trí hiện tại khi được cấp quyền vị trí.
- Tính chiều dài đường đo, chu vi và diện tích đa giác từ các điểm.
- Gọi API GIS vn2000.vn để tra cứu thông tin địa chính, thông tin địa lý, cao độ và dân số/mật độ theo bán kính.
- Chuyển đổi tọa độ WGS84 ↔ VN2000 qua API. Người dùng cần nhập kinh tuyến trục và chọn múi chiếu 3° hoặc 6°.

## Mở và chạy bằng Android Studio

1. Mở thư mục gốc của repo trong Android Studio.
2. Chờ Gradle Sync hoàn tất.
3. Chọn thiết bị Android hoặc emulator rồi nhấn **Run**.
4. Cấp quyền vị trí nếu cần dùng chức năng GPS.

Yêu cầu dự án: Android Studio tương thích với Android Gradle Plugin 9.4.1, JDK 11, Android SDK platform 37 và thiết bị Android 8.0 (API 26) trở lên. Bản đồ và các tra cứu GIS cần kết nối Internet.

## API GIS

Ứng dụng gọi các endpoint GET dưới đây trên https://vn2000.vn/api/:

| Chức năng | Endpoint | Tham số |
| --- | --- | --- |
| Thông tin địa chính | thongtindiachinh | vido, kinhdo |
| Thông tin địa lý | thongtindialy | vido, kinhdo |
| WGS84 sang VN2000 | wgs84sangvn2000 | vido, kinhdo, muichieu, kinhtuyentruc |
| VN2000 sang WGS84 | vn2000sangwgs84 | x, y, muichieu, kinhtuyentruc |
| Cao độ | docao | vido, kinhdo |
| Diện tích/dân số theo bán kính | matdodanso | vido, kinhdo, bankinh_m |

Phản hồi được hiển thị nguyên dạng để app không phụ thuộc vào một schema JSON cụ thể. Tham số chiếu phải phù hợp khu vực và nguồn tọa độ của người dùng.

## Cấu trúc mã nguồn

- MainActivity.kt — màn hình khảo sát, danh sách điểm, vị trí và thẻ tra cứu API.
- MapLibreSurveyMap.kt — bản đồ MapLibre và các lớp điểm/đường/đa giác.
- GisApi.kt — HTTP client cho các endpoint GIS.
- Vn2000ConverterCard.kt — giao diện chuyển đổi tọa độ qua API.
- SurveyGeometry.kt — phép tính hình học cho đường đo và đa giác.
- Vn2000Projection.kt — phép chiếu cục bộ hiện vẫn được giữ trong repo, nhưng giao diện chuyển đổi đang gọi API GIS.

## Giới hạn cần lưu ý

- Kết quả diện tích và chu vi hiện tính trên mặt phẳng cục bộ để tham khảo, chưa thay thế quy trình đo đạc địa chính được kiểm định.
- Phản hồi API GIS chưa được kiểm tra trên thiết bị thực tế trong phiên tích hợp. App hiện trình bày JSON thô, nên có thể cần điều chỉnh cách hiển thị khi đã có mẫu phản hồi chính thức.
- Cần xác minh cách API định nghĩa X/Y, múi chiếu và kinh tuyến trục cho từng khu vực trước khi dùng kết quả trong hồ sơ kỹ thuật.

## Bản quyền

Chưa thấy tệp LICENSE trong repo. Hãy bổ sung giấy phép nếu dự án cần công bố điều khoản sử dụng mã nguồn.
