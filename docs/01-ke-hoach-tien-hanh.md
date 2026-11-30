# Kế hoạch tiến hành

Đánh dấu `[x]` khi xong từng việc. Mỗi giai đoạn có mục "Đạt khi" để biết đã xong thật chưa.

## Giai đoạn 0 – Chốt yêu cầu
- [ ] Đọc `tai-lieu-goc/`, rà lại các con số: dải đo, sai số, ngưỡng thấp/cao. (Bản gốc ghi dải đo 300–350 mm nhưng ngưỡng cao 300 mm và sai số ±300 mm, cần xác nhận lại.)
- [ ] Chọn cảm biến (siêu âm không tiếp xúc, cảm biến áp suất, hay phao).
- [ ] Chọn cách truyền: WiFi (ESP32) hay LoRa. Nếu điểm đặt không có WiFi, cân nhắc LoRa hoặc 4G.
- [ ] Chốt nơi đặt máy chủ MQTT và nơi host app.
**Đạt khi:** có bảng chốt thông số (dải đo, ngưỡng, chu kỳ đọc, cách truyền).

## Giai đoạn 1 – App bản demo (đã xong)
- [x] Màn hình trạm, biểu đồ, ngưỡng, nhật ký cảnh báo
- [x] Màn hình ghép nối thiết bị bằng mã 6 ký tự
**Đạt khi:** mở `app/index.html` thấy đủ chức năng với dữ liệu mẫu.

## Giai đoạn 2 – Chuẩn bị phần cứng
- [ ] Mua đủ linh kiện theo `docs/02-phan-cung.md`
- [ ] Nối mạch thử trên breadboard
**Đạt khi:** ESP32 lên nguồn, LED và còi chạy thử được.

## Giai đoạn 3 – Nạp code và hiệu chuẩn cảm biến
- [ ] Cài Arduino IDE + thư viện (`docs/04-nap-code-esp32.md`)
- [ ] Sửa hàm `readLevelMm()` cho đúng cảm biến, chỉnh `TANK_HEIGHT_MM`
- [ ] Đo thử với nước thật, đối chiếu bằng thước
**Đạt khi:** số đo trên Serial Monitor lệch thước không quá sai số cho phép.

## Giai đoạn 4 – MQTT
- [ ] Chọn broker (thử: HiveMQ công cộng; thật: Mosquitto/EMQX riêng, có mật khẩu)
- [ ] Dùng MQTT Explorer xem mạch có gửi `nuoc/<mã>/data` không
- [ ] Gửi tay lệnh `thr`, `mute`, `read` xem mạch phản hồi `ack`
**Đạt khi:** hai chiều dữ liệu chạy ổn định quá 1 giờ, không rớt.

## Giai đoạn 5 – Nối app với mạch thật
- [ ] Host app lên web (GitHub Pages, Netlify...), xem `docs/05-trien-khai-app.md`
- [ ] Thêm MQTT WebSocket vào app, gọi `onDeviceMessage()`
- [ ] Ghép nối ESP32 thật bằng mã ghép
**Đạt khi:** đổ nước vào bể thấy số trên app đổi theo.

## Giai đoạn 6 – Thử báo động
- [ ] Chạy checklist `docs/06-kiem-thu-nghiem-thu.md` (vượt ngưỡng, rút nước, mất WiFi, mất nguồn)
**Đạt khi:** mọi mục test đạt.

## Giai đoạn 7 – Đóng hộp và lắp đặt
- [ ] Hộp chống nước, cố định cảm biến, đấu pin + pin mặt trời
- [ ] Đặt tại điểm thật, theo dõi 1–2 tuần
**Đạt khi:** chạy ổn định ngoài thực địa, pin đủ dùng.

## Giai đoạn 8 – Nghiệm thu, bàn giao
- [ ] Đổi mật khẩu broker, xoá mật khẩu WiFi thử khỏi code
- [ ] Bàn giao tài liệu + hướng dẫn thay pin, ghép thiết bị mới
