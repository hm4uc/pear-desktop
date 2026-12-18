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

## Bài học đã kiểm chứng

### 17/12/2026 — Media3 connection và restore

Ở Media3 1.11.1, super.onConnect deprecated có thể trả sentinel NOT_IMPLEMENTED với commands rỗng. Không lấy result đó rồi bọc trong AcceptedResultBuilder: controller có thể kết nối nhưng không đọc/điều khiển được timeline. Dùng onConnectAsync, builder defaults đúng controller và chờ load snapshot trước khi chấp nhận kết nối. Ca regression cần khởi động khi đã có queue cũ, không chỉ database rỗng.

### 17/12/2026 — Ngôn ngữ popup và URI cache

Override LocalContext trong Compose không đủ cho popup/dialog có owner context riêng; kiểm menu và dialog sau đổi ngôn ngữ, dùng app locales qua AppCompat. Khi tải từ URI ổn định được resolve sang signed HTTP, CacheDataSource có thể lưu reported redirect URI; wrapper cần báo URI ổn định, và test phải đọc metadata cache sau ghi bytes.

### 17/12/2026 — Font lớn và điều kiện tải mặc định

Ở font 200%, nhãn bottom navigation bốn tab có thể bị tách giữa từ. Kiểm ảnh thực tế, chuyển navigation sang icon có content description khi font lớn và giữ nội dung cuộn được. DownloadManager phải khởi tạo yêu cầu mạng không tính phí trước khi đọc DataStore; chỉ áp dụng tùy chọn cho phép mạng khác sau khi đọc thành công.

### 18/12/2026 — Khóa file build và đọc vị trí phát qua dumpsys

Trên Windows, build báo `classes.jar ... being used by another process` ở `bundleLibCompileToJarDebug` dù chờ và chạy lại. Restart Manager (RmGetList) chỉ ra người giữ file là một Gradle daemon cũ có tiến trình cha đã thoát; dừng đúng PID đó (sau khi chủ dự án đồng ý) thì build đạt. Xác định tiến trình giữ file trước, không dừng hàng loạt java/daemon của IDE.

`dumpsys media_session` in `position` tại mốc `updated`, không phải vị trí hiện tại. Khi đo bằng ADB, tính position + (uptime − updated) × speed; đọc thẳng `position` có thể tưởng nhầm player đứng yên.

## Cách thêm bài học mới

Ghi ngày, triệu chứng, bằng chứng/nguyên nhân, giải pháp tổng quát, phạm vi áp dụng và cách kiểm chứng. Chỉ đưa nhận định chưa tái hiện vào mục giả thuyết trong nhật ký, không biến thành luật cứng.
