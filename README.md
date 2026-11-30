# Hệ thống cảnh báo mực nước (ESP32 + app)

Node đo ESP32 gửi mực nước lên MQTT, app hiển thị và cảnh báo. Khi vượt ngưỡng 3 lần đọc liên tiếp, node bật còi + đèn tại chỗ và app báo cho người phụ trách.

## Cấu trúc thư mục
```
canh-bao-muc-nuoc/
├── README.md                      <- file này
├── tai-lieu-goc/                  <- mô tả dự án ban đầu (.docx)
├── docs/                          <- tài liệu, hướng dẫn từng bước
│   ├── 01-ke-hoach-tien-hanh.md   <- CÁC BƯỚC TIẾN HÀNH (đọc đầu tiên)
│   ├── 02-phan-cung.md            <- linh kiện, sơ đồ nối chân
│   ├── 03-giao-thuc-mqtt.md       <- định dạng dữ liệu app <-> mạch
│   ├── 04-nap-code-esp32.md       <- cài môi trường, nạp, hiệu chuẩn
│   ├── 05-trien-khai-app.md       <- host app, nối MQTT thật
│   ├── 06-kiem-thu-nghiem-thu.md  <- checklist test và nghiệm thu
│   └── 07-phan-mem.md             <- kiến trúc phần mềm: firmware + app
├── firmware/esp32-cam-bien-muc-nuoc/
│   └── esp32-cam-bien-muc-nuoc.ino <- code nạp cho ESP32
├── app/index.html                 <- app web (bản mẫu)
└── android/                       <- App Android chính thức (Android Studio, Kotlin + Jetpack Compose)
```

## Hướng dẫn mở và chạy App Android
1. Mở **Android Studio**.
2. Chọn **File -> Open** và trỏ tới thư mục `android` trong repo này.
3. Chờ Gradle tải thư viện và đồng bộ xong (Sync Now).
4. Bấm **Run ▶** (Shift + F10) để chạy ứng dụng lên thiết bị thật hoặc máy ảo.

## Trạng thái hiện tại
- [x] App chạy được bằng dữ liệu mẫu, có màn hình ghép nối
- [x] Code ESP32 mẫu (chưa chỉnh theo cảm biến thật)
- [ ] Chưa có mạch, chưa nối MQTT thật

Bắt đầu từ `docs/01-ke-hoach-tien-hanh.md`.
