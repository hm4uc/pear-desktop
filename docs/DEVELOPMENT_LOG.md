# Nhật ký phát triển

Mục mới nhất ở trên. Mỗi mục ngắn, đủ truy lại quyết định và kiểm chứng; mô tả hiện hành vẫn nằm trong tài liệu chuyên đề.

## 18/12/2026 — Hiệu ứng âm thanh, bỏ đoạn không phải nhạc, chất lượng và chỉnh giao diện

- Chủ dự án yêu cầu tiếp tục phần đang dở, port tính năng desktop tương ứng sang Android và chỉnh giao diện gần YouTube Music; chỉ làm Android. Điểm xuất phát: build/test đạt, phần dở là opt-in UnstableApi để `lintDebug` toàn module đạt — nay đã đạt.
- Port từ desktop (baseline 5ef196ff050c): equalizer preset bass-booster và audio-compressor thành AudioEffectsProcessor trong audio sink Media3; sponsorblock thành SkipSegments (domain) + SponsorBlockSegments (data, hash-prefix) + kiểm vị trí trong service; quality-changer thành tùy chọn Tự động/Cao/Tiết kiệm dữ liệu ở resolver. Tùy chọn lưu DataStore, service đọc trực tiếp. Khác biệt có chủ đích ghi ở UPSTREAM.md và bảng parity.
- Giao diện: Cài đặt chia nhóm kiểu YouTube Music; bảng Âm thanh thêm hai hiệu ứng; Khám phá có icon và vạch màu theo dữ liệu nguồn; thanh âm lượng bỏ 99 nấc vẽ thành dải chấm (vẫn làm tròn 1%). Lỗi đã tái hiện và sửa: kệ Nghe lại chèn lên đầu Trang chủ ngay khi phát làm danh sách nhảy dưới ngón tay.
- Kiểm: verifyArchitecture, 66 JVM tests (14 domain, 38 data, 6 playback, 8 app), `lintDebug` mọi module, assembleDebug đạt. Trên Pear_API36 đạt 13 instrumentation (storage 4, playback 3, app 6). liveSourceProbe: Cao 160 kbps webm, Tiết kiệm 48 kbps mp4.
- Runtime Pear_API36: nạp MV Despacito (đoạn music_offtopic 0–21,8 s) vào hàng đợi debug; bật tùy chọn thì vị trí nhảy tới 21 821 ms sau khoảng 12 s, tắt thì phát liên tục khoảng 16 s. Bật cả bass booster và compressor khi đang phát: PLAYING, vị trí tăng đều, không lỗi/crash. Tiết kiệm dữ liệu: bài mới PLAYING bằng decoder AAC. Đã xem Cài đặt dọc/ngang, tiếng Việt, font 200%, Khám phá và bảng Âm thanh; ảnh ở `qa-results/desktop-port/`. Sau kiểm đã trả cài đặt QA về mặc định và xóa bài QA khỏi hàng đợi; connectedAndroidTest gỡ app debug nên dữ liệu thử cũ trên AVD không còn.
- Chưa kiểm: nghe thực tế hiệu ứng trên loa/tai nghe (emulator không phát ra host), Redmi Note 11S, mạng di động thật cho chế độ Tự động, TalkBack. Chưa có: chọn nhóm SponsorBlock, EQ nhiều dải, đổi chất lượng giữa bài, crossfade, skip-disliked-songs (cần dislike), clock. Chưa commit/push.

## 18/12/2026 — Album, lời đồng bộ và đầu ra âm thanh

- Fetch upstream/master xác nhận mốc `5ef196ff050c`. Đối chiếu album-actions, album-color-theme, synced-lyrics và custom-output-device. Bảng parity ghi riêng phần Android đã có và phần còn lệch.
- Album/playlist có nút thích hoặc bỏ thích toàn bộ bài trên thiết bị khi đã tải đủ danh sách. Room ghi một giao dịch qua MusicLibrary. Trang tiếp giữ thứ tự và bài trùng, cho thử lại khi lỗi. Bố cục rộng đặt ảnh bìa cạnh nút điều khiển, nền lấy màu từ bìa.
- Lời đồng bộ có công tắc mốc thời gian, đoạn nhạc dạo và tô từ theo enhanced LRC. Bộ chọn đầu ra ở bảng Âm thanh dùng Android System UI từ API 34.
- Đạt verifyArchitecture, 48 test JVM, :app:lintDebug và :app:assembleDebug. Trên Pear_API36 (Android 16), đạt 6 test app và 4 test storage. Có ca lỗi/tải tiếp/thích/bỏ thích/phát đúng thứ tự, seek về đoạn nhạc dạo, kiểm span của từ và mốc thời gian.
- LiveBrowseProbe đọc album 10 bài, nhận thêm 100 bài từ một playlist dài và lấy radio 50 bài. Bản debug mở album Parachutes từ tìm kiếm, giữ trang qua xoay màn hình. Đã xem ảnh thật ở `qa-results/desktop-port/album-portrait.png` và `album-landscape.png`. Từ Now Playing mở mục Audio và xác nhận bộ chọn của System UI hiện đúng bài cùng đầu ra This phone.
- Kiểm đợt này ở emulator, chưa lặp trên Redmi Note 11S, tai nghe/Bluetooth thật hoặc bản R8. Chưa có đánh giá/dislike tài khoản, bộ chỉnh màu như desktop hay bằng chứng LRCLIB trả timestamp từng từ cho một bài thật.

## 18/12/2026 — Cài lên Redmi Note 11S

- Cài bản QA (R8, ký debug) qua ADB không dây lên Redmi Note 11S, Android 13, HyperOS 1.0. App mở, giao diện tiếng Việt hiển thị đúng ở 1080×2400, font 1,17; MediaSession ở trạng thái phát; không thấy crash của app.
- Chưa kiểm trên máy này: nghe khi khóa màn hình lâu, chính sách pin HyperOS, Bluetooth/tai nghe, đổi mạng, tải và phát offline.

## 17/12/2026 — Giao diện kiểu YouTube Music và duyệt danh mục khách

- Chủ dự án yêu cầu hoàn thiện app, giao diện chuẩn YouTube Music và tương thích mobile. Làm theo bố cục của YouTube Music, giữ tên/nhận diện Pear, không dùng logo YouTube.
- Kiến trúc: giữ nguyên năm module và chiều phụ thuộc; verifyArchitecture đạt, feature UI chỉ import domain.
- Thêm MusicBrowse/BrowseParser (Home, Khám phá, album, nghệ sĩ, playlist, tìm theo loại, gợi ý, radio, liên quan); playNext/appendToQueue; autoplay; theme tối mặc định; viết lại shell, tìm kiếm, thư viện, player, hàng đợi.
- Lỗi đã tái hiện và sửa: Enter ở ô tìm kiếm quay về Trang chủ do focus nhảy sang nút Back; nhãn tab player bị cắt ở 320dp/font 200%; thư viện không còn chỗ cho danh sách trong cửa sổ thấp; player thấp che nút phát; tiêu đề nội dung vẫn tiếng Anh khi app tiếng Việt.
- Kiểm: verifyArchitecture, 46 JVM tests, app:lintDebug, assembleDebug, assembleQa đạt. 11 instrumentation đạt trên API 36. liveBrowseProbe đạt với en và vi.
- Xem tay trên emulator API 36: Trang chủ, Khám phá, album, nghệ sĩ, tìm kiếm, thư viện, cài đặt, menu bài, Now Playing, tiếp theo, liên quan, lời LRCLIB; dọc, ngang, 320dp font 200%, cửa sổ thấp; đổi sang tiếng Việt khi đang chạy. Bản QA/R8 phát nhạc thật (hàng đợi 50 bài). API 26 (tiếng Việt, font 200%) mở Trang chủ, phát và mở Now Playing; crash buffer trống.
- Bản QA sau thiết kế mới: Phát tất cả playlist hai bài (MediaSession nhận hai mục, PLAYING); tải một bài 3,4 MB xong và hiện ở Tải xuống; thư viện cuộn được trong cửa sổ thấp font 200%. Chưa lặp lại ca phát offline sau thiết kế mới.
- Chưa kiểm: Redmi Note 11S, TalkBack, split-screen, tablet, giao diện sáng sau thiết kế lại, Bluetooth/focus/đổi route, trang New releases/Charts/Moods từng cái bằng tay, mở nghệ sĩ từ menu bài.
- Giới hạn: chưa có tài khoản/đồng bộ; playlist và trang duyệt chưa tải tiếp; mở nghệ sĩ từ bài hát dựa trên tên. `lintDebug` toàn module còn thất bại ở core:playback. Chưa commit/push.

## 17/12/2026 — Tiếp tục P2/P3/P4 và mở rộng kiểm tương thích (đang triển khai)

- Chủ dự án yêu cầu tiếp tục đầy đủ tính năng, responsive và tương thích rộng; đã xác nhận Redmi Note 11S, chưa biết bản Android/MIUI/HyperOS đang dùng. Giữ minSdk 26, không hardcode model. Không tuyên bố mọi máy/mọi OS đã đạt.
- Giữ contract queue đang sửa ở working tree khi bắt đầu. Media3 làm chủ timeline; thêm định danh từng lần xuất hiện, enqueue/select/remove/move/next/previous/shuffle/repeat, play queue và retry không làm mất queue. Room/DataStore vào adapter core:storage riêng, domain/data vẫn JVM; cập nhật architecture gate.
- Có queue/session lưu bền, restore paused, library yêu thích/lịch sử/playlist cục bộ, settings, LRCLIB, audio speed/volume/skip silence/sleep và DownloadService/cache. Migration 1→2→3 giữ queue; không giả Google library/sync.
- Lỗi đã tái hiện và sửa: command đến khi restore chưa hoàn tất; sau khi mở rộng callback Media3 deprecated, sentinel super.onConnect bị bọc lại làm mất player commands. Đổi sang onConnectAsync chờ restore và AcceptedResultBuilder đúng API; bỏ giao thức readiness thủ công thừa. Ca instrumentation queue/ordering/navigation/modes/audio/timer đạt trên API 35 sau sửa.
- Lỗi ngôn ngữ: chỉ override LocalContext làm menu/dialog vẫn giữ tiếng cũ; chuyển AppCompatActivity/setApplicationLocales. Màn, menu và dialog English đã được xem sau đổi; DataStore reopen và migration có test thiết bị.
- Kiểm nguồn lyrics thật: LRCLIB trả synchronized 60 dòng và plain lyrics cho recording probe; chỉ log số lượng. Unit tests phân biệt plain/instrumental/not found, sai duration, dữ liệu hỏng, cache và Retry-After.
- API 35: cache contract test đạt, chứng minh cache chứa bytes nhưng không ghi signed redirect URI. Download bài thật 3.4 MB: pause ở 2.4 MB, force-stop/reopen vẫn paused, retry hoàn tất sau một lần nguồn trả HTTP 403. Đã thêm bounded source refresh cho 403/410, ca giả lập đang được chạy lại trước khi chốt.
- Offline đã có bằng chứng: airplane mode + Wi-Fi/data tắt, connectivity không có default network; audio cached phát được, seek/restore tại 106.790 ms và tiếp tục PLAYING ở 111.600 ms sau cold restart. Restore ban đầu là paused, không tự phát. Ảnh cục bộ qa-results/p2/offline-player.png. Sau ca kiểm đã bật lại mạng emulator.
- Đã tạo AVD API 26 và 36 từ image Google, đối chiếu SHA-1 metadata SDK; đang kiểm tiếp hai đầu dải. Workflow matrix API 26–36 chỉ workflow_dispatch đã chuẩn bị, chưa chạy GitHub workflow.
- Còn mở: runtime dải API/large font/split screen, release/R8; account/remote browse/sync và các plugin nâng cao. Chưa kiểm Xiaomi thật, Bluetooth/route/focus hoặc chất lượng loa (emulator no-audio). Chưa commit/push/phát hành.

## 16/12/2026 — Triển khai P0 guest và luồng search/player P1

- Chủ dự án cho phép dùng extractor GPL và phát hành app theo GPL phù hợp. Chọn NewPipeExtractor v0.27.1; app kết hợp GPL-3.0-or-later, giữ nguyên MIT gốc ở LICENSES/Pear-Desktop-MIT.txt và ghi NOTICE.md. Không chép implementation từ các client tham khảo.
- BASE-01/DOM-01/DATA-01 phần guest: thêm MusicCatalog, SearchCursor/Page, lỗi nguồn và PlaybackController/Snapshot vào domain; data có guest bootstrap/search/continuation OkHttp và NewPipe resolver. Không đưa cookie, signed URL hay DTO Media3 vào domain/UI. Account chưa triển khai.
- PLAY-01/02, UI-01/02: nối nguồn qua resolver bridge ở composition root, giữ một ExoPlayer/MediaSessionService; thêm MediaController adapter, search ViewModel, loading/empty/error/retry, mini player/Now Playing, artwork và seek. Debounce 350ms, hủy/cô lập query cũ, phân trang chống trùng và retry giữ kết quả. Bố cục hai pane từ 840dp, giảm artwork khi chiều cao thấp. Chưa có queue/persistence.
- Stream cache tối đa 5 phút, refresh trước expiry 60 giây, giới hạn 32 bài; URL/headers được che khi chuyển thành chuỗi. Bật NIO desugaring và cấu hình R8 Rhino theo extractor.
- Probe JVM sau thay đổi resolver: 23 bài trang đầu, 20 bài continuation; NewPipe giải được audio WebM 160 kbps, đọc range HTTP 206 với 1.024 byte audio. Chỉ request đọc ở chế độ guest, không dùng tài khoản/cookie. Probe là task opt-in, không chạy trong CI.
- Kiểm tự động: 26 test đạt (5 VolumeCurve, 6 LRC, 7 source HTTP, 5 stream cache/expiry, 3 SearchViewModel); verifyArchitecture, lintDebug và assembleDebug đạt. Lint có 0 lỗi, 18 cảnh báo về phiên bản tool/dependency/SDK và qualifier icon; không tắt cảnh báo. CI đã thêm app:testDebugUnitTest nhưng chưa chạy GitHub workflow.
- QA-01 cơ bản đạt trên AVD riêng Pear_API35, Android 15/API 35 x86_64, profile Pixel 7/WHPX: tìm bài thật, giải audio và Media3 PLAYING với tiến trình tăng; pause/seek khoảng phút 33, tiếp tục khi Home/khóa màn hình, foreground media service và notification. Đã kiểm nút media ở notification, media commands, mở app từ notification và rotation giữ bài/query. Phiên mở bằng ADB trước đó sinh Activity mới khi chạm notification; bổ sung CLEAR_TOP/SINGLE_TOP. Bản cuối khởi chạy qua MAIN/LAUNCHER và chạm notification giữ cùng Activity/task, query vẫn `lofi hip hop`.
- Đã xem một/hai pane, dọc/ngang, cửa sổ 1280×800dp, Việt/Anh, light/dark và font 130%; ảnh cục bộ ở qa-results/p1 (gitignored). Crash buffer trống trong ca kiểm. Build/lint đã chạy lại sau sửa notification và đạt. Emulator dùng no-audio nên không khẳng định đã nghe/đánh giá chất lượng loa; AVD đã được tắt sau kiểm.
- Chưa kiểm Xiaomi thật, account, lỗi/expiry stream ngoài thực tế, queue/process death, audio focus/route/Bluetooth, TalkBack/split-screen, API 26 hoặc release/R8 runtime. Đây là bản đầu P0/P1, chưa hoàn thành app đầy đủ hoặc đóng mọi tiêu chí độ tin cậy.
- Giữ các thay đổi dọn desktop đã stage trước đó; chưa commit/push/phát hành.

## 16/12/2026 — Lập kế hoạch thực thi Android

- Tạo IMPLEMENTATION_PLAN.md từ hiện trạng code và nghiên cứu: P0 nguồn/contract, P1 luồng nghe thật, P2 queue/persistence, P3 account/library/lyrics, P4 plugin/offline, P5 Xiaomi/release.
- Mỗi đợt có ticket, module/path dự kiến, dependency và điều kiện nghiệm thu. Đợt code đầu: BASE-01, SRC-01, DOM-01, DATA-01.
- Giữ bốn module, domain thuần JVM và một playback owner; ghi rõ việc core:data cần thay cấu hình khi thêm Room/DataStore Android.
- Đây là kế hoạch, chưa chọn provider cụ thể hoặc triển khai source/auth/UI mới. Chỉ sửa tài liệu, không chạy lại build app; kiểm link và diff cho phần tài liệu.

## 16/12/2026 — Nghiên cứu hướng phát triển từ desktop và mobile

- Khảo sát source desktop bằng Git tại baseline 5ef196ff050c, đối chiếu tài liệu YouTube Music, Android/Media3 và các client tham khảo; báo cáo tại RESEARCH_DESKTOP_ANDROID.md.
- Kết luận: desktop phụ thuộc website/DOM/IPC; native cần adapter nguồn, session và stream riêng. Giữ 4 module, ưu tiên chứng minh nguồn rồi xây lát cắt search → playback trước khi mở rộng tính năng.
- Sửa kiểm kê: importer hỗ trợ cả folder-index và file plugin độc lập; tổng 41 entry, không phải chỉ 40 thư mục. Bổ sung audio-compressor vào bảng parity và sửa số hiện hành trong README; các mục lịch sử bên dưới giữ kết quả lúc đó.
- Phạm vi: nghiên cứu tĩnh và web, không đổi mã app, không khẳng định stream/login đã chạy trên Android hoặc Xiaomi. Đề xuất chưa phải quyết định tích hợp một provider cụ thể.

## 16/12/2026 — Dọn Android thuần và dựng nền native

- Yêu cầu: bỏ phần không liên quan Android, giữ phạm vi tính năng và Clean Architecture.
- Mốc trước dọn: c205d61a; backup/android-before-native-c205d61a. Working tree sạch trước thao tác.
- Bỏ 412 file desktop: Electron/TypeScript, Node/pnpm/Vite, assets hệ điều hành, website, tests/tools và workflow desktop. Giữ license và danh mục 40 tính năng/plugin.
- Tạo app/domain/data/playback ở root, Gradle wrapper chính thức, architecture check và CI Android. Chuyển LRC parser và VolumeCurve sang Kotlin với test hành vi.
- Đổi nhận upstream thành fetch/review/port; source tham khảo qua commit cố định và Git.
- Kiểm chứng: architecture check, 11 test JVM, lintDebug và assembleDebug đạt. Probe import Android vào domain bị chặn đúng lý do, sau khi xóa probe chốt đạt lại. Đã kiểm 89 link nội bộ, đủ 40 link plugin nguồn và 8 entrypoint skill. Lượt build cuối: lint 0 lỗi, 9 cảnh báo về nâng phiên bản công cụ/thư viện/SDK và resource qualifier v26 của adaptive icon; không tắt cảnh báo để che kết quả. APK debug đã tạo, chưa cài lên máy.
- Giới hạn: chưa có YouTube Music source, đăng nhập hoặc luồng phát từ UI; chưa kiểm Xiaomi. Không coi skeleton/service là app đầy đủ.
- Chưa commit/push/phát hành.

## 16/12/2026 — Tách nhánh android và bổ sung chuẩn CLAUDE.md

- Yêu cầu: tạo nhánh `android` từ `master` của fork, giữ bộ tài liệu hiện có và thêm nguyên văn bốn nhóm hướng dẫn hành vi do chủ dự án cung cấp.
- Thực hiện: tạo và chuyển sang `android` tại commit `dfd27cf1`; giữ các chỉ dẫn riêng của Pear dưới nội dung chuẩn trong `CLAUDE.md`.
- Đồng bộ tài liệu: chuyển nhánh làm việc sang `android`; nguồn nhận cập nhật vẫn là `upstream/master`. `master` tiếp tục là nhánh nền của fork. Mục khởi tạo bên dưới giữ quyết định lịch sử lúc đó.
- Kiểm chứng: kiểm tra điểm tách nhánh, diff, liên kết tài liệu và frontmatter của các skill đồng bộ đã sửa; không cần build app cho thay đổi tài liệu.
- Giới hạn: chưa scaffold Android, commit hoặc push các thay đổi của đợt này.

## 16/12/2026 — Khởi tạo bộ hướng dẫn Android

- Yêu cầu: phát triển riêng trên `master` của `hm4uc/pear-desktop`, nhận cập nhật upstream, mục tiêu app Android đầy đủ tính năng theo Clean Architecture.
- Thiết bị: ưu tiên Xiaomi, cả dọc/ngang; chưa xác định model hoặc Android/HyperOS/MIUI cụ thể.
- Baseline: `5ef196ff050c`; mã upstream hiện là Electron/TypeScript. Đã có remote `origin` và `upstream`.
- Thay đổi: thêm hướng dẫn agent, sản phẩm, UI, kiến trúc dự kiến, quy trình Git, kiểm thử, bảng parity và skills cục bộ; bổ sung lối vào tài liệu fork ở đầu README upstream. Tham khảo và điều chỉnh OpenWorkVAI/MyAgents theo [ghi chú](ADAPTATION_NOTES.md).
- Giới hạn: chưa scaffold Android, cài dependencies, build APK hoặc kiểm chứng playback trên Xiaomi. adb chưa thấy thiết bị khi khảo sát.
- Kiểm chứng bộ tài liệu: 22 file Markdown mới đạt kiểm tra liên kết tương đối (115 link), UTF-8, newline và whitespace; bảng đối chiếu đủ 40 plugin tính năng (không tính `utils`). Cả 4 skill chuẩn và 4 entrypoint Claude đạt `quick_validate.py` của skill-creator. Các link mới ở đầu README được kiểm riêng; `git diff --check` đạt.
- Tiếp theo: chốt hồ sơ thiết bị, chạy spike nguồn nhạc/đăng nhập/playback thật, rồi tạo Android project theo kết quả.

## Mẫu cho lần sau

Sao chép cấu trúc này thành một mục ngày + tiêu đề cụ thể, không giữ dòng mẫu như một kết quả đã làm:

```text
Yêu cầu/triệu chứng:
Nguyên nhân hoặc quyết định và bằng chứng:
Phạm vi/file/commit liên quan:
Thay đổi:
Kiểm chứng đã chạy + kết quả + môi trường:
Chưa kiểm/giới hạn:
Việc còn mở và upstream port nếu có:
```
