# Nạp code cho ESP32

## Cài môi trường
1. Cài Arduino IDE 2.x.
2. File → Preferences → Additional boards manager URLs: thêm
   `https://espressif.github.io/arduino-esp32/package_esp32_index.json`
3. Tools → Board → Boards Manager: cài **esp32 by Espressif Systems**.
4. Tools → Manage Libraries: cài **PubSubClient** và **ArduinoJson** (bản 7 trở lên).
5. Chọn board "ESP32 Dev Module" và đúng cổng COM.

## Nạp
1. Mở `firmware/esp32-cam-bien-muc-nuoc/esp32-cam-bien-muc-nuoc.ino`.
2. Sửa phần `CẤU HÌNH`: `WIFI_SSID`, `WIFI_PASS`, `MQTT_HOST`, chân nối, `TANK_HEIGHT_MM`.
3. Bấm Upload (nếu treo ở "Connecting...", giữ nút BOOT trên mạch).
4. Mở Serial Monitor, tốc độ **115200**. Ghi lại dòng `MA GHEP NOI: XXXXXX`.

## Hiệu chuẩn
1. Sửa `readLevelMm()` cho đúng cảm biến thật.
2. Đổ nước tới các mức biết trước (ví dụ 100, 200, 300 mm), ghi số trên Serial và số đo bằng thước.
3. Nếu lệch đều một khoảng, chỉnh `TANK_HEIGHT_MM`. Nếu lệch theo tỉ lệ, nhân hệ số trong hàm đọc.
4. Lập bảng so sánh và lưu vào `docs/` để nghiệm thu.

## Lỗi thường gặp
- Không lên WiFi: ESP32 chỉ dùng WiFi 2,4 GHz.
- Số đo nhảy lung tung: thêm tụ lọc nguồn, đọc nhiều lần lấy trung vị.
- Không ra mã ghép: kiểm tra tốc độ Serial 115200.
