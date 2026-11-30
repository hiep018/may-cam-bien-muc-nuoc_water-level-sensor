# Phần cứng

## Danh sách linh kiện (mỗi node)
| Linh kiện | Ghi chú |
|---|---|
| ESP32 DevKit | có WiFi, đủ chân ADC |
| Cảm biến mực nước | ví dụ JSN-SR04T (siêu âm chống nước). Đổi theo chốt ở giai đoạn 0 |
| Còi buzzer 5V + LED + trở 330 Ω | báo động tại chỗ |
| Pin 18650 + mạch sạc TP4056 (có bảo vệ) | nguồn |
| Pin mặt trời 5–6 V | nếu đặt ngoài trời |
| 2 điện trở 100 kΩ | chia áp đo pin |
| Hộp chống nước IP65, ống luồn dây | |

## Sơ đồ nối chân (khớp với code mẫu)
| Chân ESP32 | Nối tới |
|---|---|
| GPIO5 | TRIG của cảm biến |
| GPIO18 | ECHO của cảm biến (**qua cầu chia áp**, xem lưu ý) |
| GPIO25 | còi buzzer |
| GPIO26 | LED báo động |
| GPIO34 | điểm giữa cầu chia áp đo pin |
| 3V3 / 5V / GND | nguồn cho cảm biến theo datasheet |

## Lưu ý
- Chân ECHO của nhiều cảm biến siêu âm ra 5 V, trong khi ESP32 chịu tối đa 3,3 V: dùng cầu chia áp (ví dụ 1 kΩ + 2 kΩ) hoặc mạch đổi mức.
- Cảm biến siêu âm có vùng mù gần (thường vài chục mm đến vài cm): lắp cao hơn mực nước tối đa một khoảng an toàn.
- Cầu chia áp đo pin: pin (+) → 100 kΩ → GPIO34 → 100 kΩ → GND. Điện áp đo được bằng một nửa điện áp pin.
- Còi, LED nên được điều khiển qua transistor nếu dòng lớn hơn 20 mA.
- Bảng chân trên chỉ là gợi ý, sửa trong code nếu mạch khác.
