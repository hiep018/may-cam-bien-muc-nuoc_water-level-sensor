# Giao thức MQTT giữa mạch và app

`<mã>` là mã ghép nối 6 ký tự (từ địa chỉ MAC của ESP32), ví dụ `A3F9C2`.

| Hướng | Topic | Nội dung |
|---|---|---|
| mạch → app | `nuoc/<mã>/data` | `{"mm":182,"bat":86,"rssi":-72}` |
| app → mạch | `nuoc/<mã>/cmd` | `{"cmd":"thr","lo":100,"hi":300}` |
| app → mạch | `nuoc/<mã>/cmd` | `{"cmd":"mute"}` (tắt còi) |
| app → mạch | `nuoc/<mã>/cmd` | `{"cmd":"read"}` (đọc ngay) |
| mạch → app | `nuoc/<mã>/ack` | `{"ok":true,"cmd":"thr"}` |

- `mm`: mực nước (mm). `bat`: pin (%). `rssi`: cường độ WiFi (dBm).
- Chu kỳ gửi: 15 phút, và ngay khi nhận `read`.
- Quy tắc báo động (làm ở mạch để chạy được cả khi app tắt): vượt ngưỡng 3 lần đọc liên tiếp thì bật còi và đèn; về bình thường thì tự tắt.
- Mất kết nối: app coi trạm mất kết nối nếu quá 45 phút không có gói `data`.
- Khi triển khai thật nên thêm tiền tố riêng cho dự án (ví dụ `tenduan/nuoc/...`) và dùng tài khoản MQTT có mật khẩu.
