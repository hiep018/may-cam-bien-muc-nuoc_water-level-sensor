# Kiểm thử và nghiệm thu

| # | Tình huống | Cách làm | Kết quả mong đợi | Đạt |
|---|---|---|---|---|
| 1 | Đo đúng | Đổ nước các mức 100/200/300 mm | Sai lệch trong ngưỡng cho phép | ☐ |
| 2 | Ghép nối | Nhập mã ghép vào app | Trạm xuất hiện sau gói đầu tiên | ☐ |
| 3 | Báo động cao | Nâng nước quá ngưỡng cao | Sau 3 lần đọc: còi + đèn bật, app báo | ☐ |
| 4 | Chống báo giả | Vượt ngưỡng 1–2 lần rồi hạ | Không báo động | ☐ |
| 5 | Báo động thấp | Hạ nước dưới ngưỡng thấp | Báo động thấp | ☐ |
| 6 | Tự tắt | Đưa nước về bình thường | Còi, đèn tắt; nhật ký ghi lại | ☐ |
| 7 | Tắt còi từ xa | Bấm "Xác nhận và tắt còi" | Còi tắt, mạch trả `ack` | ☐ |
| 8 | Đổi ngưỡng | Gửi ngưỡng mới từ app | Mạch dùng ngưỡng mới, trả `ack` | ☐ |
| 9 | Mất WiFi | Tắt WiFi 1 giờ rồi bật lại | Mạch tự nối lại; app báo mất kết nối rồi hồi phục | ☐ |
| 10 | Mất nguồn | Rút pin | App báo mất kết nối sau 45 phút | ☐ |
| 11 | Lỗi cảm biến | Rút dây cảm biến | Mạch bỏ qua lần đọc lỗi, không báo giả | ☐ |
| 12 | Chạy dài | Chạy ngoài thực địa 1–2 tuần | Không treo, pin đủ dùng | ☐ |

## Bàn giao
- [ ] Mật khẩu broker đã đổi, không còn mật khẩu thử trong code
- [ ] Tài liệu hướng dẫn thay pin và ghép thiết bị mới
- [ ] Bảng kết quả hiệu chuẩn và kiểm thử đã điền
