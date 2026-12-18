# Đối chiếu tính năng upstream → Android

## Quy ước

Baseline nguồn upstream: `5ef196ff050c`. Link plugin trỏ tới commit nguồn trên GitHub vì nhánh Android đã bỏ src/plugins. Đã kiểm theo hai glob của plugin importer: có 41 entry, gồm 40 thư mục và file độc lập `audio-compressor.ts`. Lần kiểm kê chỉ theo thư mục trước đó bỏ sót compressor. Không khẳng định tất cả tích hợp desktop phù hợp Android.

Cập nhật 17/12/2026: guest search/phân trang, queue/persistence, local library/playlist, settings, LRCLIB, audio controls và download/offline đã có code. Kết quả JVM/API 26/35/36 xem [kiểm thử](TESTING.md) và [nhật ký](DEVELOPMENT_LOG.md). Không coi các tính năng ghép nhiều tiêu chí là hoàn thành chỉ vì một phần đã có.

Trạng thái dùng khi cập nhật: **Chưa triển khai**, **Đang làm**, **Đã port/chưa kiểm**, **Đã kiểm**; nếu **Không áp dụng** phải ghi lý do và quyết định phạm vi. Với mục tiêu đầy đủ tính năng, không tự đổi các tính năng khó thành Không áp dụng chỉ để chốt xong.

Mỗi dòng khi bắt đầu thực hiện cần bổ sung: file/commit nguồn upstream, implementation Android, khác biệt có chủ đích, ca kiểm thử và bằng chứng. Baseline trên là mốc chung ban đầu; sau này ghi mốc riêng của từng phần đã port trong nhật ký hoặc một dòng mở rộng dưới bảng.

## Khả năng cốt lõi

| Tính năng | Tiêu chí Android cần kiểm chứng | Trạng thái |
| --- | --- | --- |
| Nguồn nhạc | Metadata, danh mục, phân trang, lỗi/đổi contract | Đang làm: guest metadata/search/duyệt trang/radio/gợi ý và audio có probe thật (en, vi); playlist nhiều trang có nút tải tiếp, probe nhận thêm 100 bài |
| Tài khoản | Đăng nhập/đăng xuất, hết phiên, giữ secrets và dữ liệu đúng tài khoản | Chưa triển khai |
| Home, album, nghệ sĩ | Điều hướng từ nội dung thật, dữ liệu rỗng/lỗi, phân trang | Đang làm: Trang chủ/Khám phá/album/nghệ sĩ/playlist khách đã xem trên emulator; chưa có feed cá nhân hoặc phân trang các kệ gợi ý; mở nghệ sĩ từ bài hát bằng tìm theo tên |
| Tìm kiếm | Query mới hủy/cô lập query cũ, bộ lọc và dữ liệu thật | Đang làm: gợi ý, lọc Bài hát/Album/Nghệ sĩ/Playlist với dữ liệu thật; chỉ tab Bài hát có phân trang |
| Thư viện, thích, lịch sử | Quyền tài khoản và kết quả cập nhật được xác nhận | Đang làm: Room local favorites/history có UI và instrumentation; chưa có remote/account |
| Playlist | Xem/tạo/sửa theo quyền nguồn, retry không nhân đôi thao tác | Đang làm: local create/rename/delete/add/remove/reorder và play-all/shuffle; remote chưa có |
| Player và queue | Play/pause/seek/next/previous/shuffle/repeat, persistence | Đang làm: queue giữ bài trùng bằng entry ID, ordering/navigation/modes/audio/timer có instrumentation; mở lại paused và resume offline đã kiểm; route/OEM còn mở |
| Playback nền | MediaSession, màn khóa, notification, audio focus | Đang làm: emulator phát khi Home/khóa màn hình, điều khiển media và mở app từ notification đạt; audio focus/Bluetooth/Xiaomi chưa kiểm |
| Tai nghe/Bluetooth | Media commands và đổi route không lệch state | Chưa triển khai |
| Offline/cache | Metadata cũ có freshness; phát file cục bộ chỉ khi có nội dung hợp lệ | Đang làm: DownloadService pause/resume/remove, progress, Wi-Fi setting; cache bytes không lưu signed redirect; offline sau force-stop đạt API 35; hết chỗ/storage failure thực tế chưa kiểm |
| Cài đặt | Lưu/khôi phục, tiếng Việt/English, light/dark, migration | Đã kiểm phần hiện có: DataStore reopen, AppCompat locales (cả popup/dialog), system/light/dark; Room migration 1→3 có instrumentation |
| Adaptive/Xiaomi | Dọc/ngang, phone/tablet width, chữ lớn, lifecycle thực tế | Đang làm: ba tab, rail ≥600dp, bố cục riêng cho cửa sổ ngang/thấp; đã xem emulator API 36 (dọc, ngang, 320dp và thấp với font 200%) và API 26; Redmi Note 11S/TalkBack/split-screen/tablet chưa kiểm |

## Plugin upstream

Cột phương án là hướng khảo sát, chưa khẳng định API/engine hỗ trợ hoặc đã quyết định cắt giảm. Những tích hợp desktop như OBS/RPC/cửa sổ đặc biệt cần đánh giá nhu cầu tương ứng trên Android.

| Plugin và thư mục nguồn | Phương án Android / việc cần xác minh | Trạng thái |
| --- | --- | --- |
| [`album-actions`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/album-actions) | Thích/bỏ thích các bài trong album hoặc playlist | Có thao tác cục bộ sau khi tải đủ các trang, một giao dịch Room. Chưa có dislike và đánh giá trên tài khoản |
| [`audio-compressor`](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/audio-compressor.ts) | Khảo sát audio compressor native tương ứng DynamicsCompressorNode, không port Web Audio hook | Đã port/chưa kiểm tai nghe: AudioProcessor trong audio sink Media3 với tham số desktop (threshold −50 dB, knee 40, ratio 12, attack 0, release 0,25 s, makeup như Web Audio); công tắc ở Cài đặt và bảng Âm thanh, lưu DataStore. Có unit test đường cong/makeup/release; emulator phát liên tục khi bật. Chưa nghe kiểm trên loa/tai nghe |
| [`album-color-theme`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/album-color-theme) | Màu theo artwork qua semantic tokens và kiểm tra tương phản | Đang làm: Now Playing và trang bộ sưu tập lấy màu bìa, điều chỉnh theo độ sáng của màu chữ phụ. Chưa có tùy chọn tỉ lệ phối màu |
| [`ambient-mode`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/ambient-mode) | Nền artwork/ambient có kiểm soát pin và GPU | Chưa triển khai |
| [`amuse`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/amuse) | Khảo sát contract tích hợp, xác định phần chạy được trên Android | Chưa triển khai |
| [`api-server`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/api-server) | Đánh giá nhu cầu API cục bộ, vòng đời và phạm vi truy cập | Chưa triển khai |
| [`auth-proxy-adapter`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/auth-proxy-adapter) | Khảo sát proxy/auth thực tế; giữ secrets ngoài UI/domain | Chưa triển khai |
| [`blur-nav-bar`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/blur-nav-bar) | Hiệu ứng navigation phù hợp Compose, hỗ trợ giảm hiệu ứng | Chưa triển khai |
| [`captions-selector`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/captions-selector) | Chọn captions/ngôn ngữ khi nguồn cung cấp | Chưa triển khai |
| [`clock`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/clock) | Cân nhắc vị trí đồng hồ trong UI và khả năng trùng system bar | Chưa triển khai |
| [`crossfade`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/crossfade) | Chính sách chuyển bài và engine hỗ trợ, kiểm thử timing/audio | Chưa triển khai |
| [`custom-output-device`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/custom-output-device) | Chọn đầu ra từ cài đặt âm thanh | API 34+ mở bộ chọn hệ thống. Chưa kiểm chuyển tai nghe thật |
| [`disable-autoplay`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/disable-autoplay) | Chính sách không tự nối bài, áp dụng tại playback owner | Đang làm: công tắc Tự động phát ở Cài đặt và hàng đợi, chặn nối radio; có unit test chính sách |
| [`discord`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/discord) | Khảo sát khả năng presence trên mobile; không giả định desktop RPC dùng được | Chưa triển khai |
| [`do-not-track`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/do-not-track) | Giảm truy cập/telemetry theo contract nguồn và cơ chế mạng Android | Chưa triển khai |
| [`downloader`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/downloader) | Download adapter, hủy/retry, lưu trữ và nội dung offline có kiểm chứng | Đang làm: native Media3Downloads/PearDownloadService, index/cache bền; pause/force-stop/resume/offline có bằng chứng API 35; refresh có contract tests |
| [`equalizer`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/equalizer) | Audio effects theo session/engine thực tế | Đã port preset desktop duy nhất (bass-booster: lowshelf 80 Hz +12 dB, công thức Web Audio) trong cùng AudioProcessor, áp dụng cho cả nhạc stream và đã tải; nối tiếp với compressor thay vì song song như đồ thị Web Audio desktop. Desktop không có UI cho filters tùy ý nên Android chưa thêm EQ nhiều dải. Chưa nghe kiểm trên loa/tai nghe |
| [`exponential-volume`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/exponential-volume) | Đường cong volume và hành vi volume hệ thống | Đã kiểm qua controller: VolumeCurve áp dụng một lần, UI slider và MediaSession test; nghe trên route thật chưa kiểm |
| [`in-app-menu`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/in-app-menu) | Menu/sheet Android có accessibility | Đang làm: native menu/sheets cho song/queue/playlist/audio/download; popup/dialog theo app locale; TalkBack chưa kiểm |
| [`lumiastream`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/lumiastream) | Khảo sát nhu cầu/contract tích hợp thiết bị ngoài | Chưa triển khai |
| [`music-together`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/music-together) | Đồng bộ phòng/queue, mạng và vòng đời mobile | Chưa triển khai |
| [`navigation`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/navigation) | Navigation host, Back và adaptive layout | Đang làm: ba tab và trang chồng lưu được qua xoay máy, Back, rail; split-screen còn mở |
| [`notifications`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/notifications) | Media notification và thông báo liên quan đúng permission | Đang làm: MediaSession notification đã kiểm điều khiển/mở lại; download foreground notification và quyền lúc tải đã nối; OEM/deny-permission thực tế còn mở |
| [`performance-improvement`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/performance-improvement) | Đo startup, frame, CPU/RAM/pin trên Android; không port mẹo Electron máy móc | Chưa triển khai |
| [`picture-in-picture`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/picture-in-picture) | PiP nếu chế độ video có nhu cầu và nền tảng hỗ trợ | Chưa triển khai |
| [`playback-speed`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/playback-speed) | Tốc độ phát và khả năng engine/nguồn | Đã kiểm state qua MediaSession: slider 0,25–3×, lưu/restore; chất lượng âm thanh trên máy thật chưa kiểm |
| [`precise-volume`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/precise-volume) | Điều chỉnh volume, tích hợp phím volume/route | Đang làm: volume app 1% qua VolumeCurve và session, lưu/restore; phím volume hệ thống/route thật chưa kiểm |
| [`quality-changer`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/quality-changer) | Chọn chất lượng có thật từ nguồn phát, xử lý thay đổi giữa phiên | Đang làm: Tự động (Cao khi Wi-Fi, tiết kiệm khi mạng tính phí)/Cao/Tiết kiệm dữ liệu chọn bitrate tại resolver NewPipe. Probe thật: Cao 160 kbps webm, Tiết kiệm 48 kbps mp4; emulator dùng decoder AAC khi Tiết kiệm. Khác desktop: áp dụng từ bài tiếp theo, chưa đổi giữa bài; bài tải xuống theo cùng tùy chọn |
| [`scrobbler`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/scrobbler) | Adapter scrobble, credentials, retry không ghi trùng | Chưa triển khai |
| [`shortcuts`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/shortcuts) | Media keys, Bluetooth và bàn phím ngoài; thay global shortcuts desktop | Chưa triển khai |
| [`skip-disliked-songs`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/skip-disliked-songs) | Chính sách bỏ qua bài không thích khi có dữ liệu phù hợp | Chưa triển khai |
| [`skip-silences`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/skip-silences) | Phát hiện/bỏ đoạn lặng theo engine, kiểm tra không cắt nhầm | Đang làm: nối ExoPlayer skipSilenceEnabled, UI/lưu/restore và state test; chưa nghe kiểm tránh cắt nhầm trên nội dung thật |
| [`sponsorblock`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/sponsorblock) | Source adapter và chính sách skip, lỗi mạng và timing | Đã port/kiểm emulator: port sortSegments vào domain với ca test desktop, adapter SponsorBlock gửi tiền tố SHA-256 4 ký tự thay vì videoId, cùng 6 nhóm mặc định của desktop; service kiểm vị trí mỗi 250 ms. MV Despacito nhảy từ 0 tới 21,8 s khi bật, phát liên tục khi tắt. Bản "song" của YouTube Music thường không có dữ liệu đoạn; chưa có chọn nhóm |
| [`synced-lyrics`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/synced-lyrics) | Đồng bộ lyrics, seek, provider và hiển thị text dài | Đang làm: LRCLIB matching/cache/rate limit, native synced/plain/instrumental; probe thật 60 dòng, HTTP tests và Compose active-line/seek/manual-follow đạt; đã thêm mốc thời gian, đoạn nhạc dạo và tô từ khi LRC có timestamp từng từ. Chưa kiểm nguồn thật trả về timestamp từng từ |
| [`taskbar-mediacontrol`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/taskbar-mediacontrol) | Thay taskbar bằng MediaSession và điều khiển màn khóa | Đang làm: thay bằng MediaSession/notification/màn khóa đã kiểm emulator; kiểm OEM/media route còn mở |
| [`touchbar`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/touchbar) | Đặc thù macOS: xác nhận không áp dụng hoặc phương án điều khiển tương ứng | Chưa triển khai |
| [`transparent-player`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/transparent-player) | Đánh giá UI thay thế; không giả định cửa sổ trong suốt desktop có trên Android | Chưa triển khai |
| [`tuna-obs`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/tuna-obs) | Khảo sát nhu cầu/contract OBS hoặc xuất metadata trên mobile | Chưa triển khai |
| [`unobtrusive-player`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/unobtrusive-player) | Chế độ player gọn, không che thao tác hoặc lấn insets | Đang làm: mini player trên navigation, một dòng khi cửa sổ thấp; chưa đóng mọi accessibility case |
| [`video-toggle`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/video-toggle) | Audio/video switch và một playback owner duy nhất | Chưa triển khai |
| [`visualizer`](https://github.com/pear-devs/pear-desktop/tree/5ef196ff050c/src/plugins/visualizer) | Hiệu ứng theo audio với giới hạn pin/FPS, quyền và engine thực tế | Chưa triển khai |

## Khi review upstream

Fetch và xem diff theo [UPSTREAM.md](UPSTREAM.md); không merge Electron trở lại Android. Ghi mốc đã đọc và phần còn lệch, port hành vi và test từng tính năng. Có thuật toán không đồng nghĩa cả plugin đã hoàn thành.

Tích hợp chỉ có trên desktop vẫn được ghi để truy dấu phạm vi; không giữ implementation desktop trong Android. Phương án thay thế hoặc loại khỏi sản phẩm cần lý do cụ thể.
