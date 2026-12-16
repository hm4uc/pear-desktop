# Bài học và lưu ý áp dụng

Phân biệt lưu ý tham khảo với lỗi đã gặp trong repo. Không chuyển nhật ký lỗi của sản phẩm khác thành lịch sử của Pear Android.

## Lưu ý đã điều chỉnh từ nguồn tham khảo

| Quy tắc áp dụng | Lý do và nơi dùng |
| --- | --- |
| Chờ sự kiện bằng điều kiện có hạn trần | Test bất đồng bộ phụ thuộc sleep dễ cho kết quả sai; dùng cho queue, trạng thái player và UI |
| Kiểm tra debug và release riêng | Permission/dependency chỉ có ở debug có thể che thiếu cấu hình release; dùng trước phân phối |
| Một nơi sở hữu state và chính sách | Tránh UI, notification và adapter giữ queue/phiên phát khác nhau |
| Lỗi nguồn ngoài ánh xạ thành thông điệp app | Giữ thông báo dễ hiểu và tránh lộ chi tiết/token; dùng cho auth/network/playback |
| Kiểm hành vi thật, ghi phần chưa kiểm | Compile/typecheck không chứng minh chạy trên Xiaomi hoặc nguồn nhạc thật |
| Thiết kế theo kích thước cửa sổ | Chỉ check orientation/model không bao phủ split-screen, tablet và font scale |

Các điểm này được lấy ý từ MyAgents/OpenWorkVAI, xem [nguồn](ADAPTATION_NOTES.md). Chúng chưa đại diện cho lỗi đã tái hiện trong fork này.

## Phát hiện trong lần chuẩn bị repo

- Máy có pnpm 11 nhưng manifest Pear yêu cầu >=12 với `engineStrict`; dùng package manager đúng yêu cầu, không hạ engine để né lỗi cài.
- Mã baseline dùng Electron/Node và plugin có backend/menu/renderer; không thể coi chúng là module Android import trực tiếp. Port hành vi qua contract riêng và test.

## Cách thêm bài học mới

Ghi ngày, triệu chứng, bằng chứng/nguyên nhân, giải pháp tổng quát, phạm vi áp dụng và cách kiểm chứng. Chỉ đưa nhận định chưa tái hiện vào mục giả thuyết trong nhật ký, không biến thành luật cứng.
