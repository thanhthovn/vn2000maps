# Handoff phát triển VN2000 Maps

## Trạng thái hiện tại

Ứng dụng Android Kotlin/Jetpack Compose đã có bản đồ khảo sát, điểm đo, định vị, đo hình học và tích hợp các endpoint GIS của vn2000.vn. Mã nguồn tích hợp được build thành công bằng :app:assembleDebug trong môi trường phát triển. Chủ dự án tự build APK bằng Android Studio.

## Những phần đã tích hợp

- Tra cứu địa chính: GET /api/thongtindiachinh?vido=…&kinhdo=…
- Tra cứu địa lý: GET /api/thongtindialy?vido=…&kinhdo=…
- Chuyển WGS84 sang VN2000: GET /api/wgs84sangvn2000?vido=…&kinhdo=…&muichieu=…&kinhtuyentruc=…
- Chuyển VN2000 sang WGS84: GET /api/vn2000sangwgs84?x=…&y=…&muichieu=…&kinhtuyentruc=…
- Lấy cao độ: GET /api/docao?vido=…&kinhdo=…
- Tra cứu dân số/mật độ: GET /api/matdodanso?vido=…&kinhdo=…&bankinh_m=…

Các URL mẫu lấy từ trang tài liệu API do người dùng cung cấp. Tham số query được URL-encode. Request chạy trên dispatcher IO, đặt timeout kết nối/đọc và hiển thị lỗi HTTP.

## Điểm vào mã nguồn

- app/src/main/java/com/thanhtho/vn2000maps/MainActivity.kt chứa màn hình chính, điểm đang chọn và GisLookupCard.
- app/src/main/java/com/thanhtho/vn2000maps/GisApi.kt thực hiện HTTP GET và định dạng JSON.
- app/src/main/java/com/thanhtho/vn2000maps/Vn2000ConverterCard.kt gọi hai endpoint chuyển đổi.
- app/src/main/java/com/thanhtho/vn2000maps/MapLibreSurveyMap.kt hiển thị bản đồ, đánh dấu điểm và đa giác.
- app/src/main/java/com/thanhtho/vn2000maps/SurveyGeometry.kt tính diện tích và chu vi.
- app/src/main/java/com/thanhtho/vn2000maps/Vn2000Projection.kt chứa phép chiếu cục bộ còn dùng bởi mã khác hoặc test.

## Cần xác minh tiếp

1. Chạy app trên thiết bị thật, thử từng endpoint và ghi lại phản hồi thành công/lỗi.
2. Đối chiếu schema phản hồi JSON thực tế, sau đó thay hiển thị JSON thô bằng nhãn kết quả thân thiện nếu API có cấu trúc ổn định.
3. Kiểm tra quy ước X/Y và ý nghĩa muichieu/kinhtuyentruc với tài liệu dịch vụ; ví dụ API cho thấy trục chính nhưng chưa xác nhận quy ước cho mọi khu vực.
4. Xem xét lưu tọa độ đang tra cứu khi người dùng chọn một điểm hoặc vị trí thiết bị. Hiện ô tra cứu khởi tạo từ tọa độ đang chọn/điểm cuối/vị trí hiện có, người dùng vẫn có thể sửa.
5. Đánh giá giới hạn đo diện tích cục bộ trước khi quảng bá app cho nghiệp vụ địa chính chính thức.
6. Bổ sung LICENSE nếu muốn người khác tái sử dụng repo công khai.

## Build và làm việc

Mở thư mục repo bằng Android Studio, chờ Gradle Sync rồi chạy cấu hình app. Không cần tạo APK trong quy trình handoff, chủ repo tự build bằng Android Studio.

Các thay đổi API đã được đẩy lên nhánh master trong commit 84a2030 (Integrate GIS API lookups and coordinate conversion). Khi tiếp tục làm việc, kiểm tra git status trước khi sửa và giữ các tệp build cục bộ ngoài commit.
