# Khảo sát desktop làm nguồn cho Android

Ngày khảo sát: 16/12/2026. Đọc mã bằng `git show`/`git grep`, không checkout source desktop vào nhánh Android. Baseline nguồn `5ef196ff050c`; đã kiểm `src/` và `vite-plugins/` không khác giữa baseline này với `master` đang có. Đây là khảo sát tĩnh, chưa chạy dịch vụ nguồn, đăng nhập hoặc stream trên Android.

Cập nhật sau khảo sát: đợt triển khai ngày 16/12 đã thêm guest search OkHttp và audio NewPipeExtractor v0.27.1 sau khi chủ dự án chấp thuận GPL. Các nhận xét về skeleton bên dưới là ảnh chụp trước triển khai; hiện trạng xem [kiến trúc](ARCHITECTURE.md), [kế hoạch](IMPLEMENTATION_PLAN.md) và [nhật ký](DEVELOPMENT_LOG.md). Không lấy các mô tả lịch sử làm mức hoàn thiện hiện hành.

## Kết luận chính

Pear Desktop là lớp mở rộng chạy trên website YouTube Music trong Electron. Nó không chứa một music catalog, tài khoản, queue và playback engine native độc lập để chuyển sang Kotlin bằng đổi framework. Muốn Android native cần thay các phần website đang đảm nhiệm bằng adapter nguồn và playback Android; đây là khối công việc lớn hơn port các plugin.

## Bằng chứng từ mã

| Phần | Cơ chế đang dùng | Hệ quả cho Android |
| --- | --- | --- |
| Điểm chạy | `src/index.ts` tạo BrowserWindow, đọc URL từ config rồi `webContents.loadURL`; default URL là music.youtube.com | App đang tải ứng dụng web, không tự dựng toàn bộ màn Home/Search/Library |
| Preload | `src/preload.ts` expose config/IPC qua contextBridge, đưa renderer script vào web frame | Không thể dùng nguyên bridge Electron trên Android |
| Plugin | Loader tạo context chứa BrowserWindow, IPC và config; renderer plugin có thể cài CSS, khởi tạo khi player API sẵn sàng | Tái sử dụng yêu cầu và thuật toán, thay lifecycle/transport/UI |
| Điều khiển | `src/renderer.ts` tìm `#movie_player`, `ytmusic-player-bar`, `#queue`, dùng DOM và private store để play/pause/seek/shuffle/like/repeat/queue | Các lệnh phải đi qua MediaController/session và repository native thay vì querySelector |
| Trạng thái bài | song-info-front quan sát DOM, video và player events; IPC gửi về song-info backend để chuẩn hóa metadata | Cần state native từ engine và source; không port MutationObserver |
| Tài khoản | Luồng BrowserWindow đi tới accounts.google.com; downloader đọc cookie từ Electron session | Native login/token/cookie session là bài toán riêng, không có adapter OAuth hoàn chỉnh sẵn để bê sang |
| Downloader | Innertube/youtubei.js + cookie, session/visitor data, BotGuard/PO token; tải format rồi ffmpeg.wasm/ghi metadata | Khả năng lấy stream phụ thuộc nguồn và runtime JS; Media3 không thay thế phần này |
| Lyrics | Provider riêng YTMusic, LRCLib, LyricsGenius; LRC chỉ là parser | Có parser Kotlin chưa đồng nghĩa lấy lyrics từ dịch vụ được |
| Crossfade | Fetch stream bằng Innertube, phát Howler song song HTML video, đồng bộ seek/pause/volume, fader theo requestAnimationFrame | Native cần thiết kế audio pipeline riêng; không phải gọi một cờ của player |

Nguồn cố định: [entrypoint](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/index.ts), [default config](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/config/defaults.ts), [preload](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/preload.ts), [main loader](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/loader/main.ts), [renderer loader](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/loader/renderer.ts), [renderer controls/queue](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/renderer.ts), [song-info-front](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/providers/song-info-front.ts), [song-info](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/providers/song-info.ts).

Downloader/source evidence: [getCookieFromWindow/onMainLoad/stream selection](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/downloader/main/index.ts). Lyrics evidence: [provider registry](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/synced-lyrics/providers/index.ts), [YTMusic provider](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/synced-lyrics/providers/YTMusic.ts), [LRCLib provider](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/synced-lyrics/providers/LRCLib.ts). Crossfade evidence: [plugin](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/crossfade/index.ts), [VolumeFader](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/crossfade/fader.ts).

## Hai điểm cần sửa trong cách hiểu hiện tại

1. **`auth-proxy-adapter` không phải đăng nhập tài khoản YouTube.** Backend tạo SOCKS server, chuyển kết nối qua upstream proxy có authentication. Không dùng tên plugin này làm bằng chứng Google login đã được xử lý. [Source](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/auth-proxy-adapter/backend/index.ts)
2. **Kiểm kê theo 40 thư mục chưa đủ mọi plugin.** Vite importer có hai glob: `src/plugins/*/index.{js,ts,jsx,tsx}` và `src/plugins/*.{js,ts,jsx,tsx}`, loại utils. Kiểm cây baseline theo đúng glob cho kết quả **41 entry: 40 folder-index + file `src/plugins/audio-compressor.ts`**. File này tạo DynamicsCompressorNode/Web Audio và hook audio context. [Importer](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/vite-plugins/plugin-importer.mts), [compressor](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/audio-compressor.ts). Sau khi xác minh đã bổ sung compressor và sửa số hiện hành trong bảng parity/README.

## Tái sử dụng theo mức độ

| Mức | Ví dụ | Cách dùng |
| --- | --- | --- |
| Thuật toán có thể port | LRC, volume curve, fade curve, lọc segment SponsorBlock, chọn/matching lyrics | Port Kotlin, ghi nguồn/license, dùng fixture và contract test; không giả định tương đương trước kiểm |
| Hành vi cần adapter native | Download, lyrics providers, search/library, queue, auth, stream resolution, scrobbling | Giữ semantics, viết adapter Android/network, xử lý lỗi/cancel/persistence |
| UI/OS cần thay | CSS/theme, Electron notifications, tray/taskbar, global shortcut, web DOM controls | Compose, media session, notification, audio focus, system route |
| Chỉ có desktop hoặc cần định nghĩa lại | Touch Bar, cửa sổ trong suốt, OBS/Tuna, desktop RPC | Ghi phạm vi/đề xuất riêng, không mang implementation vào Android |

Đây là phân loại thiết kế suy ra từ mã, không phải chứng nhận những tính năng mạng/OS đã hoạt động trên Android.

## Đánh giá nền Android hiện tại

Source ở thời điểm khảo sát: [PlaybackSessionService](../core/playback/src/main/kotlin/com/hm4uc/pear/playback/PlaybackSessionService.kt), [Track/PlayableTrack](../core/domain/src/main/kotlin/com/hm4uc/pear/domain/music/Track.kt), [PearApplication](../app/src/main/kotlin/com/hm4uc/pear/app/PearApplication.kt) và `app/.../feature/library/LibraryScreen.kt` (màn rỗng đã được thay bằng search trong đợt triển khai). Các link còn tồn tại trỏ đến file hiện hành, nội dung có thể đã khác snapshot mô tả bên dưới.

- Service tạo và giải phóng Media3 player/session, audio focus, noisy audio và controller access. Chưa có source request, MediaController của UI, playlist persistence hay playback resumption.
- Track chỉ có id/title/artist; PlayableTrack chỉ thêm URI. Chưa biểu diễn nguồn, headers, hạn dùng, chất lượng, lỗi/quyền truy cập. Đề xuất dùng yêu cầu phát bằng track ID và resolver adapter để không lưu URL hết hạn như danh tính bền.
- PearApplication chỉ cung cấp LyricsParser; LibraryScreen chỉ hiện hai chuỗi. Chưa có repository catalog/search/account/download hoặc luồng UI → nguồn → player.
- Các module hiện tại là nền hợp lý để tiếp tục; chưa phải kiến trúc nguồn YouTube hoàn chỉnh. Kiểm dependency/import không chứng minh nguồn, auth, cache và runtime đúng.

## Thứ tự kỹ thuật đề xuất từ bằng chứng

1. Chứng minh source contract trước: metadata/search/phân trang, một bài phát được, session nếu cần, URL hết hạn và lỗi truy cập. Đánh giá riêng native adapter so với embedded-browser approach; không mặc định đăng nhập trình duyệt ngoài tạo ra cookie cho embedded engine.
2. Sau khi nguồn khả thi, bổ sung contract domain vừa đủ cho catalog, stream resolution và playback commands/state. Chia Kotlin/JVM thuần với Android storage/session ở đúng adapter; hiện core:data là JVM nên không thể thêm Room/DataStore Android vào đó mà không thay cấu trúc module có chủ đích.
3. Xây lát cắt UI native search → chọn bài → resolver → service → MediaController → mini player/Now Playing; kiểm stream hết hạn, đổi mạng, media controls và khóa màn hình.
4. Thêm account/library/playlist persistence và tính nhất quán; tách queue identity bền khỏi stream URI tạm. Engine/session là nguồn trạng thái phát; UI không giữ queue thực tế thứ hai.
5. Port lần lượt lyrics providers, download/cache, effects và advanced plugins. Crossfade có thể cần nhiều decoder/subplayer nhưng vẫn một playback owner/session; không đánh đồng một owner với bắt buộc chỉ một decoder.

Các mốc này là đề xuất nghiên cứu, không phải thay đổi được áp dụng vào app. Chưa kiểm nguồn nhạc thật hoặc Xiaomi trong lượt khảo sát này.

## YouTube Music mobile làm tham chiếu trải nghiệm

Tài liệu chính thức mô tả khám phá nhạc/video/podcast, queue/repeat/skip và các khả năng phụ thuộc tài khoản/region/Premium. Playlist là đối tượng có thao tác tạo/sửa/sắp xếp, không chỉ danh sách kết quả tìm kiếm. Samples là luồng khám phá video ngắn; không nhất thiết nằm trong bản Android cá nhân đầu tiên. Vị trí tab có thể thay theo phiên bản, vì vậy đề xuất dưới đây là thiết kế của fork, không khẳng định ảnh chụp một bản UI Google cụ thể. Nguồn: [YouTube Music](https://support.google.com/youtubemusic/answer/6313529?hl=en), [playlist](https://support.google.com/youtubemusic/answer/7205933?co=GENIE.Platform%3DAndroid), [Samples](https://support.google.com/youtubemusic/answer/13468882?hl=en).

Đề xuất UI: Home, Search, Library là ba điểm vào chính; Downloads nằm trong Library; mini player luôn nối cùng phiên phát. Now Playing có nút rõ để mở Queue và Lyrics. Trên cửa sổ rộng, chuyển sang navigation rail và hai pane; không chỉ kéo giãn giao diện phone. Tôn trọng font scale, insets và cử chỉ hệ thống. Đây là lựa chọn thiết kế cho Xiaomi/dọc/ngang, dựa trên [adaptive apps](https://developer.android.com/develop/ui/compose/layouts/adaptive/get-started-with-adaptive-apps).

## Chọn nguồn nhạc trước khi chốt toàn bộ phạm vi

YouTube Data API công khai là API dữ liệu cho các resource; không coi nó là API trả stream để thay toàn bộ YouTube Music trong Media3. Chính sách API cũng giới hạn download, tách audio/video và background player; không hứa đạt đầy đủ bộ yêu cầu chỉ bằng API key. Đối chiếu: [Data API overview](https://developers.google.com/youtube/data/getting-started), [Developer Policies](https://developers.google.com/youtube/terms/developer-policies/).

Nhánh desktop có sử dụng client cho API nội bộ. [YouTube.js](https://github.com/LuanRT/YouTube.js) tự mô tả là client InnerTube, không phải API Music công khai. Nếu nghiên cứu hướng client không chính thức, phải kiểm khả năng chạy/auth/stream hiện tại, độ ổn định và điều kiện sử dụng; cô lập implementation để thay đổi không lan ra toàn app. Khảo sát mã không chứng minh một provider đang phát ổn định trên Xiaomi.

Đăng nhập và cấp quyền API là hai việc khác nhau. Nếu dùng Google API chính thức trên Android, đối chiếu [AuthorizationClient/Credential Manager](https://developer.android.com/identity/authorization). Không giả định đăng nhập browser ngoài cấp cookie cho web engine hoặc mọi API Music nội bộ; Google có quy định riêng về [embedded user-agent trong OAuth](https://developers.google.com/identity/protocols/oauth2/policies).

## So phương án triển khai

| Phương án | Lợi ích | Chi phí/ràng buộc | Đề xuất |
| --- | --- | --- | --- |
| Kotlin/Compose + Media3 + source adapter riêng | UI/lifecycle/OS Android kiểm soát được, hợp nền hiện tại | Phải xây catalog/account/stream integration, không chỉ port plugin | Hướng chính; source spike là điều kiện tiếp tục xây rộng |
| Web engine/Tauri/GeckoView | Tái sử dụng nhiều renderer/plugin web | Browser runtime, memory và bridge/native UI cần đánh giá | Chỉ xem như nhánh thử nghiệm so sánh nếu source native không đáp ứng |
| Dựa trên client Android đã có | Có implementation nguồn và mobile cần khảo sát, giảm phần tự khám phá | Cần kiểm kiến trúc, license và trạng thái thực tế | Tham khảo trước, không tự thay nền dự án hoặc chép mã |

Fork Tauri/GeckoView được tác giả báo đã thử Android, nhưng tại discussion còn thiếu pipeline, APK debug và tác giả báo khoảng 900 MB RAM khi phát. Đây là báo cáo của tác giả, không phải benchmark của lượt nghiên cứu này: [discussion #4782](https://github.com/pear-devs/pear-desktop/discussions/4782).

Các client tham khảo: [Metrolist](https://github.com/MetrolistGroup/Metrolist) và [OuterTune](https://github.com/OuterTune/OuterTune). Cả hai repo công bố GPL-3.0; việc lấy implementation cần quyết định license phù hợp, không coi là cùng điều kiện MIT của Pear. Hiện chưa chọn/thêm dependency hoặc chép code từ các repo này.

## Công nghệ đề xuất

| Phần | Đề xuất | Thời điểm |
| --- | --- | --- |
| UI/navigation | Compose, Material 3 Adaptive, Navigation 3, ViewModel/UDF | Khi bắt đầu lát cắt có state và điều hướng |
| Bất đồng bộ | Coroutines/Flow, thu state theo lifecycle | Khi nối source/playback |
| Playback | Media3/ExoPlayer + session/service, một owner runtime | Tiếp tục nền hiện tại |
| HTTP/DTO | OkHttp + kotlinx.serialization; DTO nằm trong adapter | Khi chọn và thử provider |
| Database | Room cho metadata, playlist, lịch sử, snapshot queue | Khi thêm persistence có schema/migration |
| Preferences | DataStore cho theme, ngôn ngữ, tùy chọn nhỏ | Khi có setting thật |
| Artwork | Coil Compose, request theo kích thước thực | Khi có danh sách/cover thật |
| Media offline | Media3 DownloadManager/DownloadService khi nguồn hỗ trợ | Sau luồng phát ổn định |
| Công việc định kỳ | WorkManager cho đồng bộ/dọn cache | Khi có tác vụ bền theo lịch |
| Dependency injection | Constructor injection và composition root thủ công | Hiện tại; chỉ thêm framework khi scope graph cần |

Nguồn: [Android architecture recommendations](https://developer.android.com/topic/architecture/recommendations), [Room](https://developer.android.com/training/data-storage/room), [DataStore](https://developer.android.com/topic/libraries/architecture/datastore), [Media3 download](https://developer.android.com/media/media3/exoplayer/downloading-media), [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent), [Coil Compose](https://coil-kt.github.io/coil/compose/), [serialization](https://kotlinlang.org/docs/serialization.html), [OkHttp](https://github.com/square/okhttp).

Không dùng WorkManager làm vòng lặp player. Không đưa cookies/token vào Room metadata hoặc domain/UI. Giữ version catalog và nâng cả bộ toolchain/library có kiểm tương thích; nền đang build được chưa phải bộ phiên bản mới nhất.

## Hướng kiến trúc cụ thể

Giữ bốn module hiện có đến khi có lý do tách thêm. Domain định nghĩa nhu cầu thực qua model và port như MusicRepository, PlaybackController, LyricsRepository; không bắt buộc một use case cho mỗi lời gọi. UI gửi intent/hiển thị UiState, không tự gọi nguồn hoặc tạo player.

Source adapter cần contract cho metadata/pagination/account/capabilities, còn resolver xử lý tài nguyên phát tạm, expiry và tham số truy cập trong adapter. Lưu TrackId/QueueEntryId bền; không dùng signed URL làm định danh bài. Source DTO và thông tin xác thực không rò sang presentation. Tách cache metadata, media cache có thể evict và download người dùng yêu cầu giữ lâu.

Session/service là nguồn trạng thái phát runtime; UI chỉ đọc/ra lệnh qua gateway/controller. Room lưu snapshot phục hồi, không làm hàng đợi runtime thứ hai. Một owner không đồng nghĩa cấm nhiều decoder nội bộ nếu crossfade thật sự cần.

Nếu đưa Room/DataStore Android vào core:data, phải chủ động đổi nó thành Android library hoặc tách platform adapter; giữ core:domain JVM. Đây là thay đổi kiến trúc cần build/tests, chưa thực hiện trong lượt nghiên cứu.

## Mốc phát triển và điều kiện đạt

1. **Khả thi nguồn:** search/metadata có phân trang, nguồn phát thật, khả năng account cần dùng; kiểm URL hết hạn/lỗi/đổi mạng, ghi capabilities. Chưa đạt thì chưa nhân rộng UI hoặc hứa full parity.
2. **Lát cắt nghe thật:** search → chọn bài → resolver → session → controller → mini player/Now Playing; phát nền/màn khóa/route trên Xiaomi, không chỉ stream mẫu.
3. **Dùng hằng ngày:** queue/shuffle/repeat, playlist/thư viện/lịch sử, persistence và process-death recovery, offline/error states.
4. **Mở rộng:** lyrics provider/sync, download khi có điều kiện, EQ/speed/volume, SponsorBlock/scrobble nếu phù hợp; crossfade/compressor/visualizer có spike audio/performance riêng.

Các mốc là thứ tự chứng minh, không loại bỏ các yêu cầu còn lại. Samples, video và tính năng xã hội được đánh giá sau core audio; không tạo backend riêng ngay khi chưa có nhu cầu được chứng minh. Máy Xiaomi/model/HyperOS vẫn cần xác nhận thực tế để đặt ma trận hiệu năng và lifecycle.
