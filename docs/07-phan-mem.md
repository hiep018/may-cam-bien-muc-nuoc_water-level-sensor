# Phần mềm

Hệ thống có 2 phần mềm: **firmware trên ESP32** và **app web**, nói chuyện với nhau qua MQTT (định dạng ở `03-giao-thuc-mqtt.md`).

## 1. Kiến trúc tổng thể
```
 [Cảm biến] -> [ESP32 firmware] --WiFi--> [MQTT broker] --WebSocket--> [App web]
                 |  còi + đèn tại chỗ          ^                          |
                 +-------- nhận lệnh <---------+<---- gửi lệnh ----------+
```
- Mạch **tự quyết định báo động** (còi, đèn), nên vẫn hoạt động khi app tắt hoặc mất mạng.
- App chỉ hiển thị, nhận cảnh báo và gửi lệnh (đổi ngưỡng, tắt còi, đọc ngay).
- Broker là bên trung gian, không chứa logic.

## 2. Firmware ESP32
File: `firmware/esp32-cam-bien-muc-nuoc/esp32-cam-bien-muc-nuoc.ino`. Ngôn ngữ C++ (Arduino), thư viện PubSubClient (MQTT) và ArduinoJson.

### Các khối chính
| Khối | Hàm | Việc làm |
|---|---|---|
| Cấu hình | hằng số đầu file | WiFi, broker, chân nối, chiều cao bể, chu kỳ đọc |
| Đọc cảm biến | `readLevelMm()` | trả mực nước (mm), -1 nếu lỗi. **Đổi theo cảm biến thật** |
| Đo pin | `readBatteryPercent()` | đổi điện áp ADC ra % pin |
| Báo động | `setAlarm()` | bật/tắt còi và đèn, nhớ trạng thái tắt còi |
| Chu trình đọc | `doReading()` | đọc, đếm số lần liên tiếp, quyết định báo động, gửi lên MQTT |
| Gửi dữ liệu | `publishReading()` | gửi `{mm,bat,rssi}` lên `nuoc/<mã>/data` |
| Nhận lệnh | `onMessage()` | xử lý `thr`, `mute`, `read` rồi trả `ack` |
| Kết nối | `connectAll()` | nối WiFi và MQTT, tự nối lại khi rớt |

### Luồng chạy
1. `setup()`: cấu hình chân, tạo mã ghép từ MAC, in ra Serial, nối WiFi/MQTT, đọc và gửi gói đầu tiên (để app hoàn tất ghép nối).
2. `loop()`: giữ kết nối, xử lý lệnh nhận về, cứ đủ 15 phút thì gọi `doReading()`.

### Quy tắc báo động
- Đếm số lần đọc liên tiếp vượt ngưỡng cao (`overCount`) hoặc dưới ngưỡng thấp (`underCount`).
- Đủ 3 lần liên tiếp thì bật còi + đèn. Một lần về bình thường thì đếm lại từ 0 và tự tắt báo động.
- Lần đọc lỗi cảm biến (`-1`) bị bỏ qua, không tính vào đếm.
- Lệnh `mute` chỉ tắt còi; đèn vẫn sáng đến khi nước về bình thường.

### Hạn chế của bản mẫu (cần làm thêm khi triển khai thật)
- Ngưỡng `lo/hi` đang mất khi mạch khởi động lại. Nên lưu vào bộ nhớ flash (thư viện `Preferences`).
- Chưa dùng deep sleep, nên tốn pin hơn. Với pin mặt trời nhỏ cần cho ngủ giữa các lần đọc.
- Chưa có cơ chế chống treo (watchdog) và cập nhật firmware từ xa (OTA).
- Mật khẩu WiFi đang ghi cứng trong code.

## 3. App web
File: `app/index.html` (một file duy nhất: HTML + CSS + JavaScript, không cần cài gì). Chạy được trên điện thoại và máy tính.

### Màn hình
| Tab | Nội dung |
|---|---|
| Trạm | chọn trạm, mực nước, biểu đồ, chỉnh ngưỡng, đọc ngay, tắt còi từ xa |
| Cảnh báo | nhật ký cảnh báo theo giờ |
| Thiết bị | ghép nối, danh sách thiết bị, bật thông báo, công tắc dữ liệu mẫu |

### Dữ liệu một trạm (`S[]`)
`code` (mã ghép), `name`, `h[]` (lịch sử mực nước), `ts[]` (giờ từng lần đọc), `lo`, `hi` (ngưỡng), `bat`, `sig` (RSSI), `off` (mất kết nối), `acked` (đã xác nhận), `alerted` (hướng báo động đang có).

### Các hàm chính
| Hàm | Việc làm |
|---|---|
| `onDeviceMessage(code, msg)` | **điểm nối với mạch**: nhận gói `data`, cập nhật trạm, hoặc hoàn tất ghép nối nếu mã đang chờ |
| `info(s)` | tính trạng thái: Bình thường / Theo dõi / Báo động |
| `check(s)` | phát hiện báo động mới hoặc hết báo động, ghi nhật ký, kêu/rung/thông báo |
| `notify()`, `beep()` | còi trên máy, rung, thông báo trình duyệt |
| `render()` | vẽ lại toàn bộ giao diện từ dữ liệu |
| `chart()`, `tank()` | vẽ biểu đồ và bể nước bằng SVG |

### Trạng thái của một trạm
```
Bình thường --(vượt ngưỡng 1-2 lần)--> Theo dõi --(đủ 3 lần)--> Báo động
     ^                                     |                        |
     +----------(về bình thường)-----------+------------------------+
Mất kết nối: khi quá 45 phút không có gói data (cờ riêng, không phụ thuộc mực nước)
```
Báo động được người dùng "Xác nhận" thì banner tắt, nhưng nhãn vẫn là "Đã xác nhận" đến khi nước về bình thường.

### Luồng ghép nối
1. Người dùng nhập mã 6 ký tự và tên trạm, app lưu vào `pend` và chờ.
2. Khi `onDeviceMessage` nhận gói của đúng mã đó, app tạo trạm mới và ghi nhật ký.
3. Mã sai định dạng (không phải 6 ký tự 0-9/A-F) hoặc đã ghép rồi thì báo lỗi.

### Chế độ demo và chế độ thật
- Demo: dữ liệu mẫu trong `seed()`, các nút mô phỏng gọi `add()` để giả lập gói từ mạch.
- Thật: tắt demo; dữ liệu đi vào qua MQTT và gọi `onDeviceMessage()` (xem `05-trien-khai-app.md`).
- Các nút gửi lệnh hiện giả lập độ trễ 1 giây; khi nối thật đổi thành `sendCmd()` và chờ `ack`.

## 4. Quy ước
- Mã thiết bị: 6 ký tự hex in hoa. Topic: `nuoc/<mã>/data|cmd|ack`.
- Mực nước tính bằng mm, pin bằng %, RSSI bằng dBm.
- Ngưỡng báo động và số lần liên tiếp (3) phải giống nhau ở mạch và app.
- Thời gian lưu theo mili-giây (`Date.now()`), hiển thị giờ:phút.

## 5. Hướng phát triển
| Việc | Lý do |
|---|---|
| Lưu thiết bị và lịch sử (localStorage hoặc cơ sở dữ liệu) | tải lại trang không mất dữ liệu |
| Máy chủ nhỏ chạy ngầm (Node.js/Python) đăng ký MQTT | lưu lịch sử lâu dài, gửi Telegram/Zalo/SMS khi app đóng |
| Đăng nhập, phân quyền | nhiều người, nhiều khu vực |
| Preferences + deep sleep + watchdog + OTA trên ESP32 | pin bền, chạy ổn định, cập nhật từ xa |
| Bản đồ các trạm | khi có nhiều điểm đo |
| Broker riêng có mật khẩu, `wss://` | bảo mật dữ liệu |
