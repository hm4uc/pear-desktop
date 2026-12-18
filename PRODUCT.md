# Sản phẩm — Pear Android cá nhân

## Mục tiêu đã xác nhận

Chủ dự án phát triển fork `hm4uc/pear-desktop` thành app nhạc Android dùng hằng ngày trên Xiaomi, giao diện thích ứng cả dọc và ngang. Phát triển trực tiếp trên nhánh `android` được tạo từ `master` của fork; lấy cải tiến upstream khi phù hợp, không có mục tiêu đóng góp PR vào repo gốc.

"Đầy đủ tính năng" là mục tiêu phát triển: mọi khả năng có ý nghĩa trên Android phải có trong [bảng đối chiếu](docs/FEATURE_PARITY.md), có trạng thái và kiểm chứng. Các chức năng dành riêng cho desktop cần phương án Android tương ứng hoặc ghi rõ giới hạn; không âm thầm coi chúng là hoàn thành.

## Hiện trạng ngày 17/12/2026

- Nhánh android là project native Kotlin/Compose ở root; code/build Electron đã bỏ.
- Có app, core:domain, core:data, core:playback và task kiểm chiều phụ thuộc.
- Có LRC parser và VolumeCurve Kotlin cùng test; service Media3 đã nối UI qua contract PlaybackController.
- Có tìm kiếm/phân trang YouTube Music guest, artwork, chọn bài, mini player/Now Playing, play/pause/seek và adapter audio NewPipe. Metadata và audio thật đã được kiểm bằng probe JVM; kiểm Android ghi riêng trong nhật ký.
- Đã triển khai queue có định danh từng mục, shuffle/repeat, lưu/phục hồi tạm dừng, thư viện yêu thích/lịch sử/playlist cục bộ, settings DataStore, lời LRCLIB, tốc độ/âm lượng/bỏ lặng/hẹn giờ, tăng âm trầm/nén âm thanh, bỏ đoạn không phải nhạc (SponsorBlock), chọn chất lượng âm thanh và tải offline Media3. Mức kiểm từng phần xem nhật ký; đây chưa phải toàn bộ phạm vi.
- Đã có ở chế độ khách: Trang chủ theo tâm trạng, Khám phá, trang album/nghệ sĩ/playlist, tìm theo loại kèm gợi ý, tự phát tiếp (radio), bài liên quan, giao diện theo bố cục YouTube Music. Nội dung nguồn theo ngôn ngữ Việt/Anh của app.
- Chưa có account/sync Google hoặc toàn bộ plugin nâng cao. Không coi thư viện cục bộ là cập nhật tài khoản Google.
- Chủ dự án cho phép dùng extractor GPL và phát hành app kết hợp theo GPL-3.0-or-later; giữ notices MIT của phần kế thừa, xem [NOTICE.md](NOTICE.md).
- Thiết bị đã xác nhận: Redmi Note 11S (2201117SG), Android 13, HyperOS 1.0, arm64; đã cài bản QA qua ADB không dây ngày 18/12/2026. Dải hỗ trợ vẫn là Android 8.0/API 26 trở lên, không khóa layout theo riêng model này.

## Hướng triển khai

Nền tảng hiện dùng Kotlin + Jetpack Compose, Clean Architecture và Media3. Guest search dùng adapter HTTP riêng, stream dùng NewPipeExtractor. Account/session là đợt sau, chưa được chứng minh. Cấu trúc thực tế ở [kiến trúc](docs/ARCHITECTURE.md).

Không giả định SDK/API công khai cung cấp đủ dữ liệu, quyền truy cập hay stream của YouTube Music. Spike phải kiểm chứng khả năng truy cập thực tế; giao diện mock không chứng minh tích hợp nguồn nhạc. Giữ lớp truy cập nguồn riêng để thay implementation khi upstream hoặc dịch vụ thay đổi.

## Trải nghiệm cần đạt

1. Mở app, tìm/chọn bài, phát nhạc và quản lý hàng đợi nhanh, trạng thái rõ.
2. Home, tìm kiếm, thư viện, album, nghệ sĩ và playlist có hành vi nhất quán với quyền thực tế của tài khoản.
3. Tiếp tục nghe khi chuyển app hoặc khóa màn hình; điều khiển từ notification, màn khóa, tai nghe và Bluetooth.
4. Lời bài hát, chất lượng phát, điều khiển âm thanh và các tiện ích phù hợp được triển khai theo bảng đối chiếu.
5. Cache/tải xuống có trạng thái, giới hạn dung lượng, xử lý mất mạng và hủy tác vụ; chỉ coi dùng offline là có thật khi phát được dữ liệu cục bộ đã kiểm.
6. Giữ trải nghiệm mượt trên Xiaomi và màn hình hẹp/rộng; hỗ trợ chữ lớn, accessibility, light/dark và hai ngôn ngữ Việt/Anh.
7. Không mất hàng đợi hoặc tiến trình tải vì xoay máy; phục hồi sau process death theo trạng thái đã lưu, không tự phát ngoài ý muốn.

## Phạm vi thiết bị

| Thuộc tính | Đã biết / cần xác minh |
| --- | --- |
| Hãng ưu tiên | Xiaomi |
| Hướng màn hình | Dọc và ngang |
| Kích thước | Thiết kế cho cửa sổ phone/tablet; kiểm thử theo kích thước khả dụng |
| Model | Redmi Note 11S (chủ dự án xác nhận ngày 17/12/2026) |
| RAM, ABI trên máy dùng thực tế | arm64-v8a; RAM chưa đọc |
| Android, HyperOS/MIUI | Android 13, HyperOS 1.0 |
| minSdk, targetSdk | Mặc định phát triển: minSdk 26, compile/targetSdk 36; xác minh model Xiaomi trước phân phối |
| Phân phối | Trước mắt phục vụ bản dùng cá nhân; chưa quyết định Play Store hay cơ chế update |

## Thứ tự triển khai

| Mốc | Kết quả quan sát được |
| --- | --- |
| M0 — khả thi | Ghi thiết bị/môi trường; thử truy cập nguồn, đăng nhập khi cần, phát một bài thật; so lựa chọn native và fork mobile tham khảo |
| M1 — nền tảng | Android build được; domain độc lập; UI thích ứng; một bài chạy qua playback owner duy nhất, có điều khiển nền |
| M2 — nghe nhạc chính | Tìm kiếm, thư viện, playlist, hàng đợi, tài khoản và phục hồi trạng thái |
| M3 — parity | Port lần lượt các tính năng/plugin; có contract và test tương ứng |
| M4 — dùng hằng ngày | Kiểm chứng Xiaomi, mạng thay đổi, màn khóa, pin, bộ nhớ, release và nâng cấp dữ liệu |

Không dùng danh sách mốc này để tự bỏ các tính năng ngoài M1/M2. Theo dõi toàn bộ phạm vi trong bảng đối chiếu.

## Điều kiện hoàn thành một tính năng

Có luồng thật xuyên UI → domain → adapter; xử lý trạng thái liên quan; kiểm thử đúng phần thay đổi; cập nhật bảng đối chiếu và nhật ký. Tính năng phụ thuộc thiết bị hoặc nguồn nhạc phải có bằng chứng trên thiết bị/nguồn đó, hoặc ghi rõ chưa kiểm.
