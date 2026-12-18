# Clean Architecture — cấu trúc đang có

## Các module

Project Gradle ở root nhánh `android`; không còn Electron/Node/Vite/website. Không có lớp project `android/` lồng thêm.

| Module | Phần đã có | Phụ thuộc nội bộ |
| --- | --- | --- |
| app | Composition root, AppCompatActivity/Compose, ViewModel và UI shell/browse/search/library/downloads/settings/player | domain, data, storage, playback |
| core:domain | Kotlin/JVM: catalog, browse, playback/session, đoạn bỏ qua, library, settings, downloads, lyrics và VolumeCurve | Không module khác |
| core:data | Kotlin/JVM: YouTubeMusicSource, BrowseParser, NewPipeStreamResolver, LrcLyricsParser, LrcLibLyricsProvider và SponsorBlockSegments | domain |
| core:storage | Android library: Room, schema/migrations và DataStore | domain |
| core:playback | Android library: MediaSessionService/controller, AudioEffectsProcessor, DownloadService/manager, cache và resolver bridge | domain |

Data dùng OkHttp, kotlinx.serialization và NewPipeExtractor, vẫn là JVM. Storage là platform adapter riêng vì Room/DataStore cần Android; dùng một instance database ở composition root. Domain dùng Coroutines/Flow thuần JVM. Chưa có token store hay account adapter. Không thêm module chỉ để chuyển tiếp getter.

```mermaid
flowchart TD
  App[App: composition root] --> UI[Presentation: Compose]
  App --> Data[Data: parser và source adapters]
  App --> Playback[Playback: Android + Media3]
  App --> Storage[Storage: Room + DataStore]
  UI --> Domain[Domain: models, policies, ports]
  Data --> Domain
  Playback --> Domain
  Storage --> Domain
```

Domain không biết Android, Compose, Media3, HTTP DTO, database hay app. Contract nghiệp vụ đặt ở domain; implementation ở ngoài. Track chỉ chứa định danh/metadata, không chứa URL audio tạm, headers hoặc secrets. SearchCursor gắn query/source, che token khi chuyển thành chuỗi. LyricsParser trả model domain.

UI ở `app/.../feature/` dùng domain/UI state, không import data/storage/playback/Media3. PearApplication là điểm tạo implementation. SearchViewModel debounce 350ms, hủy task cũ và dùng generation để kết quả muộn không ghi đè query mới; phân trang giữ dữ liệu khi lỗi, chống trùng ID và không trộn query.

`MusicBrowse` là port cho duyệt danh mục khách: trang (Home, Explore, album, nghệ sĩ, playlist), tìm theo loại, gợi ý và radio. YouTubeMusicSource implement cả MusicCatalog và MusicBrowse; BrowseParser ánh xạ cây renderer sang BrowsePage và bỏ qua renderer lạ. Ngôn ngữ nội dung lấy từ app ở mỗi request (hl), BrowseViewModel bỏ cache khi ngôn ngữ đổi.

PlayViewModel sở hữu chính sách tự phát tiếp: phát một bài, chờ session xác nhận hàng đợi chỉ có bài đó rồi mới nối radio bằng appendToQueue. Tắt autoplay trong cài đặt hoặc ở hàng đợi thì không nối. Hàng đợi vẫn chỉ có một nơi sở hữu là session.

## Chốt tự động

Task `verifyArchitecture` kiểm ma trận project dependency, domain không áp dụng Android plugin, import framework/adapter trong domain và import adapter trong presentation. `:core` chỉ là nhóm Gradle.

Task chạy trước preBuild/check và trong CI. Compile JVM cùng tests chứng minh domain không cần Android SDK. Code review vẫn phải xét quyền sở hữu state, I/O ẩn và contract; tên thư mục không đủ chứng minh kiến trúc.

## Logic đã chuyển

- VolumeCurve: lũy thừa ba và inverse, bỏ DOM/prototype patch.
- LrcLyricsParser: metadata, timestamp lặp, chorus, karaoke, offset, test timing và Unicode.

Nguồn và khác biệt ở [UPSTREAM.md](UPSTREAM.md). Có thuật toán chưa đồng nghĩa toàn bộ plugin/provider/UI đã port xong.

## Playback và dữ liệu

PlaybackSessionService sở hữu và giải phóng duy nhất ExoPlayer/MediaSession và timeline. Mỗi lần xuất hiện của một bài có QueueEntryId riêng. Controller quan sát session, không giữ queue runtime khác; chờ onConnectAsync hoàn tất restore rồi mới gửi lệnh. Callback dùng AcceptedResultBuilder với commands rõ ràng, không bọc giá trị đánh dấu từ super.onConnect đã deprecated. Chỉ poll tiến trình khi có subscriber UI; notification/Bluetooth điều khiển cùng session.

Session activity dùng launch intent của app, PendingIntent immutable và CLEAR_TOP/SINGLE_TOP để quay về Activity đang có. UI không tạo player mới khi mở từ notification. Hành vi đã kiểm trên emulator; không coi đó là kiểm persistence sau process death.

MediaItem mang `pear://youtube-music/<trackId>`. ResolvingDataSource gọi PlaybackSourceResolver trên loader thread; PearApplication nối NewPipeStreamResolver của data vào bridge của playback. Hai adapter không phụ thuộc project lẫn nhau. URL/headers được giải ngay trước khi mở nguồn, cache ngắn tối đa 5 phút với khoảng đệm hết hạn 60 giây; không lưu vào metadata/database/log. NewPipe được khởi tạo và serialize extraction tại adapter vì có global state. App bật NIO core-library desugaring và có quy tắc R8 Rhino theo dependency.

YouTubeMusicSource bootstrap context khách từ website, gọi search/filter bài hát và continuation; không nhúng cookie tài khoản. Timeout/cancellation và HTTP/parse errors ánh xạ sang lỗi domain. Nguồn này không phải API có cam kết ổn định; giữ fixture test và probe mạng riêng để phát hiện thay đổi. Guest metadata/phân trang/audio đã có bằng chứng; account và Xiaomi thật chưa được xác minh.

Session lưu metadata, thứ tự, vị trí, repeat/shuffle, tốc độ và âm lượng vào Room; không lưu play intent. Lưu theo sự kiện có debounce 400ms và checkpoint mỗi 5 giây khi đang phát. Storage chỉ thay các dòng queue nếu queue thay đổi. Restore không prepare/play cho đến thao tác của người dùng. Có migration 1→2 cho library và 2→3 cho audio settings, không destructive migration. Sleep timer dùng elapsed time trong service, không phục hồi timer hoặc tự phát sau khi process chết.

Library cục bộ có favorite/history và playlist nhiều mục độc lập, dùng transaction cho thay đổi thứ tự/counter; chỉ record history khi player thật sự phát. Không giả lập Google sync. DataStore giữ theme/ngôn ngữ và tùy chọn Wi-Fi. AppCompatActivity/setApplicationLocales áp dụng ngôn ngữ cho cả Compose, popup và dialog; không chỉ thay LocalContext của màn chính.

Media3Downloads cùng module playback sở hữu DownloadManager/DownloadService, index và SimpleCache không evict cho file tải. Streaming đọc cache tải theo sourceId:trackId nhưng không ghi streaming vào cache giữ lâu. Index lưu URI pear và metadata. StableUriDataSource ngăn CacheDataSource ghi URL HTTP đã ký vào redirect metadata. RefreshingDataSource chỉ thử một lần giải lại nguồn khi HTTP 403/410, sau đó báo lỗi về Media3/UI. Chỉ báo available offline khi index hoàn thành và bytes cache còn đủ. Pause dùng stop reason có lưu bền; remove khác với xóa favorite/playlist.

LrcLibLyricsProvider là client đọc riêng, có User-Agent nhận diện, request tuần tự/throttle và tôn trọng Retry-After. So duration để tránh gắn nhầm bản thu, phân biệt synchronized/plain/instrumental/not found. Không xuất bản lyrics và không đóng gói lyrics lấy từ dịch vụ vào APK/source. ViewModel cô lập bài cũ; UI lấy thời gian từ cùng playback session. Probe chỉ log counts/availability.

VolumeCurve được áp dụng đúng một lần khi chuyển mức volume UI sang amplitude; speed và skip silence đi qua cùng owner. Sleep/skip silence dùng custom SessionCommand, không gọi ExoPlayer từ feature UI. Network/storage có cancellation, timeout và retry giới hạn; secrets không đi vào UI/domain/log. Debug và release cùng logic; debug tách appId.

Hiệu ứng âm thanh (bass booster, compressor) là AudioEffectsProcessor trong DefaultAudioSink của chính ExoPlayer ở PlaybackSessionService, nên áp dụng cho stream và bài đã tải; DSP thuần Kotlin ở AudioEffects.kt có unit test JVM. Cờ hiệu ứng là tùy chọn toàn app trong UserPreferences: UI chỉ ghi DataStore, service đọc flow qua PlaybackDependencies.userPreferences và đặt cờ volatile; không có custom SessionCommand riêng. Processor luôn active với PCM 16-bit/float và chuyển nguyên dữ liệu khi cả hai tắt.

Bỏ đoạn không phải nhạc: domain có SkipSegment/SkipSegmentProvider và SkipSegments.merge/skipTarget; SponsorBlockSegments ở data gọi endpoint hash-prefix (không gửi videoId), 404 là không có đoạn, lỗi khác ném IOException. Service lấy đoạn khi đổi bài hoặc bật tùy chọn, rồi kiểm vị trí mỗi 250 ms khi đang phát; lỗi/offline nghĩa là không bỏ gì. Chất lượng âm thanh: NewPipeStreamResolver nhận cờ lowBitrate, cache theo videoId + chất lượng; composition root đọc AudioQuality trên loader thread và dùng ConnectivityManager.isActiveNetworkMetered cho AUTO. Tùy chọn áp dụng từ lần resolve tiếp theo.

BrowseParser đọc continuation của chính danh sách bài. Nút danh mục mang màu vạch (ARGB) và CategoryIcon trung lập từ adapter, UI không đọc browseId để chọn icon. BrowseViewModel giữ trang đã tải khi lỗi và nối kết quả theo thứ tự, kể cả bài trùng. UI nhận loại bộ sưu tập từ adapter qua BrowsePage. MusicLibrary.setFavorites cập nhật nhiều bài trong một transaction Room theo cặp sourceId/trackId. Bộ chọn đầu ra chỉ mở giao diện hệ thống và MediaSession tiếp tục sở hữu playback.

## Toolchain và nguồn cập nhật

AGP 9.0.0, Gradle 9.1.0, Kotlin/Compose compiler 2.2.10; compile/target SDK 36, minSdk 26. Version catalog pin dependency; không khẳng định chúng là bản mới nhất. Android modules dùng Kotlin tích hợp AGP, không thêm kotlin-android plugin.

Nguồn chính thức: [AGP compatibility](https://developer.android.com/build/releases/agp-9-0-0-release-notes), [built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin), [MediaSessionService](https://developer.android.com/media/media3/session/background-playback).

Nhận upstream bằng fetch/review/port theo [UPSTREAM.md](UPSTREAM.md); không merge mã desktop trở lại nhánh Android thuần.
