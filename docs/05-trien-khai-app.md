# Triển khai app và nối MQTT thật

## Vì sao phải host riêng
Bản xem thử trên claude.ai không kết nối được tới máy chủ MQTT bên ngoài. Muốn nhận dữ liệu thật, đưa `app/index.html` lên chỗ host của bạn.

## Cách 1: GitHub Pages (miễn phí)
1. Tạo repo, đẩy cả thư mục `app/` lên.
2. Settings → Pages → chọn nhánh chính, thư mục chứa `index.html`.
3. Mở đường link được cấp. Trang phải chạy bằng HTTPS.

## Nối MQTT qua WebSocket
Trình duyệt không nói MQTT thường được, phải dùng cổng WebSocket của broker (HiveMQ công cộng: `wss://broker.hivemq.com:8884/mqtt`).

1. Thêm thư viện trước thẻ `<script>` của app (kiểm tra phiên bản ổn định mới nhất trước khi dùng):
```html
<script src="https://cdn.jsdelivr.net/npm/mqtt@5.10.1/dist/mqtt.min.js"></script>
```
2. Thêm đoạn nối vào cuối script của app:
```js
var client = mqtt.connect('wss://broker.hivemq.com:8884/mqtt');
client.on('connect', function(){ client.subscribe(['nuoc/+/data','nuoc/+/ack']); });
client.on('message', function(topic, payload){
  var p = topic.split('/'), code = p[1], msg = JSON.parse(payload.toString());
  if (p[2] === 'data') onDeviceMessage(code, msg);
  // p[2] === 'ack': mạch đã nhận lệnh -> cập nhật giao diện
});
// gửi lệnh xuống mạch
function sendCmd(code, obj){ client.publish('nuoc/' + code + '/cmd', JSON.stringify(obj)); }
```
3. Sửa các nút trong app để gọi `sendCmd` thay cho phần giả lập:
   - "Gửi xuống thiết bị" → `sendCmd(code, {cmd:'thr', lo:..., hi:...})`, chỉ đổi ngưỡng khi nhận `ack`.
   - "Tắt còi từ xa" → `sendCmd(code, {cmd:'mute'})`.
   - "Đọc ngay" → `sendCmd(code, {cmd:'read'})`.
4. Tắt công tắc "dữ liệu mẫu" khi chạy thật.

## Việc nên làm thêm
- Lưu danh sách thiết bị đã ghép (localStorage) để tải lại trang không mất.
- Đánh dấu "mất kết nối" khi quá 45 phút không có gói `data`.
- Gửi thông báo ngoài app (Telegram/Zalo/SMS) cho trường hợp không mở app. Việc này cần một máy chủ nhỏ chạy ngầm, vì đóng trang web thì không nhận được tin.
- Khi triển khai thật: broker riêng, có mật khẩu, dùng `wss://`.
