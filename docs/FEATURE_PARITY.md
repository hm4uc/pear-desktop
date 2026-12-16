# Đối chiếu tính năng upstream → Android

## Quy ước

Baseline khảo sát thư mục ngày 16/12/2026: `5ef196ff050c`. Danh sách plugin dưới đây lấy từ các thư mục `src/plugins/`, không phải chứng nhận chúng đều đã được chạy/đọc chi tiết. `utils` là thư mục trợ giúp, không tính là một tính năng. Android chưa có implementation tại thời điểm lập bảng.

Trạng thái dùng khi cập nhật: **Chưa triển khai**, **Đang làm**, **Đã port/chưa kiểm**, **Đã kiểm**; nếu **Không áp dụng** phải ghi lý do và quyết định phạm vi. Với mục tiêu đầy đủ tính năng, không tự đổi các tính năng khó thành Không áp dụng chỉ để chốt xong.

Mỗi dòng khi bắt đầu thực hiện cần bổ sung: file/commit nguồn upstream, implementation Android, khác biệt có chủ đích, ca kiểm thử và bằng chứng. Baseline trên là mốc chung ban đầu; sau này ghi mốc riêng của từng phần đã port trong nhật ký hoặc một dòng mở rộng dưới bảng.

## Khả năng cốt lõi

| Tính năng | Tiêu chí Android cần kiểm chứng | Trạng thái |
| --- | --- | --- |
| Nguồn nhạc | Metadata, danh mục, phân trang, lỗi/đổi contract | Chưa triển khai |
| Tài khoản | Đăng nhập/đăng xuất, hết phiên, giữ secrets và dữ liệu đúng tài khoản | Chưa triển khai |
| Home, album, nghệ sĩ | Điều hướng từ nội dung thật, dữ liệu rỗng/lỗi, phân trang | Chưa triển khai |
| Tìm kiếm | Query mới hủy/cô lập query cũ, bộ lọc và dữ liệu thật | Chưa triển khai |
| Thư viện, thích, lịch sử | Quyền tài khoản và kết quả cập nhật được xác nhận | Chưa triển khai |
| Playlist | Xem/tạo/sửa theo quyền nguồn, retry không nhân đôi thao tác | Chưa triển khai |
| Player và queue | Play/pause/seek/next/previous/shuffle/repeat, persistence | Chưa triển khai |
| Playback nền | MediaSession, màn khóa, notification, audio focus | Chưa triển khai |
| Tai nghe/Bluetooth | Media commands và đổi route không lệch state | Chưa triển khai |
| Offline/cache | Metadata cũ có freshness; phát file cục bộ chỉ khi có nội dung hợp lệ | Chưa triển khai |
| Cài đặt | Lưu/khôi phục, tiếng Việt/English, light/dark, migration | Chưa triển khai |
| Adaptive/Xiaomi | Dọc/ngang, phone/tablet width, chữ lớn, lifecycle thực tế | Chưa triển khai |

## Plugin upstream

Cột phương án là hướng khảo sát, chưa khẳng định API/engine hỗ trợ hoặc đã quyết định cắt giảm. Những tích hợp desktop như OBS/RPC/cửa sổ đặc biệt cần đánh giá nhu cầu tương ứng trên Android.

| Plugin và thư mục nguồn | Phương án Android / việc cần xác minh | Trạng thái |
| --- | --- | --- |
| [`album-actions`](../src/plugins/album-actions/) | Thao tác album, chuyển thành action trên màn album | Chưa triển khai |
| [`album-color-theme`](../src/plugins/album-color-theme/) | Màu theo artwork qua semantic tokens và kiểm tra tương phản | Chưa triển khai |
| [`ambient-mode`](../src/plugins/ambient-mode/) | Nền artwork/ambient có kiểm soát pin và GPU | Chưa triển khai |
| [`amuse`](../src/plugins/amuse/) | Khảo sát contract tích hợp, xác định phần chạy được trên Android | Chưa triển khai |
| [`api-server`](../src/plugins/api-server/) | Đánh giá nhu cầu API cục bộ, vòng đời và phạm vi truy cập | Chưa triển khai |
| [`auth-proxy-adapter`](../src/plugins/auth-proxy-adapter/) | Khảo sát proxy/auth thực tế; giữ secrets ngoài UI/domain | Chưa triển khai |
| [`blur-nav-bar`](../src/plugins/blur-nav-bar/) | Hiệu ứng navigation phù hợp Compose, hỗ trợ giảm hiệu ứng | Chưa triển khai |
| [`captions-selector`](../src/plugins/captions-selector/) | Chọn captions/ngôn ngữ khi nguồn cung cấp | Chưa triển khai |
| [`clock`](../src/plugins/clock/) | Cân nhắc vị trí đồng hồ trong UI và khả năng trùng system bar | Chưa triển khai |
| [`crossfade`](../src/plugins/crossfade/) | Chính sách chuyển bài và engine hỗ trợ, kiểm thử timing/audio | Chưa triển khai |
| [`custom-output-device`](../src/plugins/custom-output-device/) | Audio route hệ thống, giới hạn API Android và thiết bị thật | Chưa triển khai |
| [`disable-autoplay`](../src/plugins/disable-autoplay/) | Chính sách không tự nối bài, áp dụng tại playback owner | Chưa triển khai |
| [`discord`](../src/plugins/discord/) | Khảo sát khả năng presence trên mobile; không giả định desktop RPC dùng được | Chưa triển khai |
| [`do-not-track`](../src/plugins/do-not-track/) | Giảm truy cập/telemetry theo contract nguồn và cơ chế mạng Android | Chưa triển khai |
| [`downloader`](../src/plugins/downloader/) | Download adapter, hủy/retry, lưu trữ và nội dung offline có kiểm chứng | Chưa triển khai |
| [`equalizer`](../src/plugins/equalizer/) | Audio effects theo session/engine thực tế | Chưa triển khai |
| [`exponential-volume`](../src/plugins/exponential-volume/) | Đường cong volume và hành vi volume hệ thống | Chưa triển khai |
| [`in-app-menu`](../src/plugins/in-app-menu/) | Menu/sheet Android có accessibility | Chưa triển khai |
| [`lumiastream`](../src/plugins/lumiastream/) | Khảo sát nhu cầu/contract tích hợp thiết bị ngoài | Chưa triển khai |
| [`music-together`](../src/plugins/music-together/) | Đồng bộ phòng/queue, mạng và vòng đời mobile | Chưa triển khai |
| [`navigation`](../src/plugins/navigation/) | Navigation host, Back và adaptive layout | Chưa triển khai |
| [`notifications`](../src/plugins/notifications/) | Media notification và thông báo liên quan đúng permission | Chưa triển khai |
| [`performance-improvement`](../src/plugins/performance-improvement/) | Đo startup, frame, CPU/RAM/pin trên Android; không port mẹo Electron máy móc | Chưa triển khai |
| [`picture-in-picture`](../src/plugins/picture-in-picture/) | PiP nếu chế độ video có nhu cầu và nền tảng hỗ trợ | Chưa triển khai |
| [`playback-speed`](../src/plugins/playback-speed/) | Tốc độ phát và khả năng engine/nguồn | Chưa triển khai |
| [`precise-volume`](../src/plugins/precise-volume/) | Điều chỉnh volume, tích hợp phím volume/route | Chưa triển khai |
| [`quality-changer`](../src/plugins/quality-changer/) | Chọn chất lượng có thật từ nguồn phát, xử lý thay đổi giữa phiên | Chưa triển khai |
| [`scrobbler`](../src/plugins/scrobbler/) | Adapter scrobble, credentials, retry không ghi trùng | Chưa triển khai |
| [`shortcuts`](../src/plugins/shortcuts/) | Media keys, Bluetooth và bàn phím ngoài; thay global shortcuts desktop | Chưa triển khai |
| [`skip-disliked-songs`](../src/plugins/skip-disliked-songs/) | Chính sách bỏ qua bài không thích khi có dữ liệu phù hợp | Chưa triển khai |
| [`skip-silences`](../src/plugins/skip-silences/) | Phát hiện/bỏ đoạn lặng theo engine, kiểm tra không cắt nhầm | Chưa triển khai |
| [`sponsorblock`](../src/plugins/sponsorblock/) | Source adapter và chính sách skip, lỗi mạng và timing | Chưa triển khai |
| [`synced-lyrics`](../src/plugins/synced-lyrics/) | Đồng bộ lyrics, seek, provider và hiển thị text dài | Chưa triển khai |
| [`taskbar-mediacontrol`](../src/plugins/taskbar-mediacontrol/) | Thay taskbar bằng MediaSession và điều khiển màn khóa | Chưa triển khai |
| [`touchbar`](../src/plugins/touchbar/) | Đặc thù macOS: xác nhận không áp dụng hoặc phương án điều khiển tương ứng | Chưa triển khai |
| [`transparent-player`](../src/plugins/transparent-player/) | Đánh giá UI thay thế; không giả định cửa sổ trong suốt desktop có trên Android | Chưa triển khai |
| [`tuna-obs`](../src/plugins/tuna-obs/) | Khảo sát nhu cầu/contract OBS hoặc xuất metadata trên mobile | Chưa triển khai |
| [`unobtrusive-player`](../src/plugins/unobtrusive-player/) | Chế độ player gọn, không che thao tác hoặc lấn insets | Chưa triển khai |
| [`video-toggle`](../src/plugins/video-toggle/) | Audio/video switch và một playback owner duy nhất | Chưa triển khai |
| [`visualizer`](../src/plugins/visualizer/) | Hiệu ứng theo audio với giới hạn pin/FPS, quyền và engine thực tế | Chưa triển khai |

## Sau mỗi lần merge upstream

1. So danh sách thư mục với bảng; thêm plugin mới và đánh dấu plugin bị thay/xóa.
2. Đọc diff của tính năng đã port, ghi commit nguồn mới và hành vi bị ảnh hưởng.
3. Port hoặc ghi rõ còn lệch. Merge TypeScript không tự cập nhật Kotlin.
4. Chỉ chuyển trạng thái sang Đã kiểm khi có bằng chứng trong [DEVELOPMENT_LOG.md](DEVELOPMENT_LOG.md) và đáp ứng [TESTING.md](TESTING.md).

## Kiểm kê nhanh

PowerShell dưới đây chỉ liệt kê thư mục, không chứng minh tính năng hoạt động:

```powershell
Get-ChildItem -LiteralPath src\plugins -Directory |
  Where-Object Name -ne 'utils' |
  Select-Object -ExpandProperty Name
```
