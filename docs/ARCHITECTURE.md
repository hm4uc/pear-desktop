# Clean Architecture — cấu trúc đang có

## Các module

Project Gradle ở root nhánh `android`; không còn Electron/Node/Vite/website. Không có lớp project `android/` lồng thêm.

| Module | Phần đã có | Phụ thuộc nội bộ |
| --- | --- | --- |
| app | Composition root PearApplication, Activity, SearchViewModel, Compose search/player, theme | domain, data, playback |
| core:domain | Kotlin/JVM: Track, MusicCatalog/SearchPage, lỗi nguồn, PlaybackController/Snapshot, lyrics, VolumeCurve | Không module khác |
| core:data | Kotlin/JVM: YouTubeMusicSource, NewPipeStreamResolver, LrcLyricsParser | domain |
| core:playback | Android library: PlaybackSessionService, Media3PlaybackController, resolver bridge và MediaItem mapper | domain |

Data dùng OkHttp, kotlinx.serialization và NewPipeExtractor, vẫn là JVM; chưa có database hoặc token store. Domain dùng Coroutines/Flow thuần JVM. Chỉ tách thêm module/interface/use case khi có trách nhiệm thật, không dựng lớp chuyển tiếp getter. Khi thêm Room/DataStore Android phải chủ động đổi cấu hình data hoặc tách platform adapter nếu có nhu cầu độc lập.

```mermaid
flowchart TD
  App[App: composition root] --> UI[Presentation: Compose]
  App --> Data[Data: parser và source adapters]
  App --> Playback[Playback: Android + Media3]
  UI --> Domain[Domain: models, policies, ports]
  Data --> Domain
  Playback --> Domain
```

Domain không biết Android, Compose, Media3, HTTP DTO, database hay app. Contract nghiệp vụ đặt ở domain; implementation ở ngoài. Track chỉ chứa định danh/metadata, không chứa URL audio tạm, headers hoặc secrets. SearchCursor gắn query/source, che token khi chuyển thành chuỗi. LyricsParser trả model domain.

UI ở `app/.../feature/` dùng domain/UI state, không import data/playback/Media3. PearApplication là điểm tạo implementation. SearchViewModel debounce 350ms, hủy task cũ và dùng generation để kết quả muộn không ghi đè query mới; phân trang giữ dữ liệu khi lỗi, chống trùng ID và không trộn query.

## Chốt tự động

Task `verifyArchitecture` kiểm ma trận project dependency, domain không áp dụng Android plugin, import framework/adapter trong domain và import adapter trong presentation. `:core` chỉ là nhóm Gradle.

Task chạy trước preBuild/check và trong CI. Compile JVM cùng tests chứng minh domain không cần Android SDK. Code review vẫn phải xét quyền sở hữu state, I/O ẩn và contract; tên thư mục không đủ chứng minh kiến trúc.

## Logic đã chuyển

- VolumeCurve: lũy thừa ba và inverse, bỏ DOM/prototype patch.
- LrcLyricsParser: metadata, timestamp lặp, chorus, karaoke, offset, test timing và Unicode.

Nguồn và khác biệt ở [UPSTREAM.md](UPSTREAM.md). Có thuật toán chưa đồng nghĩa toàn bộ plugin/provider/UI đã port xong.

## Playback và dữ liệu

PlaybackSessionService sở hữu và giải phóng duy nhất ExoPlayer/MediaSession. Có audio focus, xử lý tháo tai nghe, kiểm controller nội bộ/trusted và khai foreground service media playback. Media3PlaybackController thực hiện contract domain, kết nối lười khi chọn bài và lấy state từ session. Chỉ poll tiến trình khi có subscriber UI; notification/Bluetooth điều khiển cùng session.

Session activity dùng launch intent của app, PendingIntent immutable và CLEAR_TOP/SINGLE_TOP để quay về Activity đang có. UI không tạo player mới khi mở từ notification. Hành vi đã kiểm trên emulator; không coi đó là kiểm persistence sau process death.

MediaItem mang `pear://youtube-music/<trackId>`. ResolvingDataSource gọi PlaybackSourceResolver trên loader thread; PearApplication nối NewPipeStreamResolver của data vào bridge của playback. Hai adapter không phụ thuộc project lẫn nhau. URL/headers được giải ngay trước khi mở nguồn, cache ngắn tối đa 5 phút với khoảng đệm hết hạn 60 giây; không lưu vào metadata/database/log. NewPipe được khởi tạo và serialize extraction tại adapter vì có global state. App bật NIO core-library desugaring và có quy tắc R8 Rhino theo dependency.

YouTubeMusicSource bootstrap context khách từ website, gọi search/filter bài hát và continuation; không nhúng cookie tài khoản. Timeout/cancellation và HTTP/parse errors ánh xạ sang lỗi domain. Nguồn này không phải API có cam kết ổn định; giữ fixture test và probe mạng riêng để phát hiện thay đổi. Guest metadata/phân trang/audio đã có bằng chứng; account, phục hồi sau lỗi stream, process death và Xiaomi chưa được xác minh. VolumeCurve chưa nối engine/UI.

Định nghĩa queue/shuffle/repeat/persistence bằng contract và test khi triển khai. Network/storage có cancellation, timeout và retry giới hạn; secrets không đi vào UI/domain/log. Debug và release cùng logic; debug tách appId.

## Toolchain và nguồn cập nhật

AGP 9.0.0, Gradle 9.1.0, Kotlin/Compose compiler 2.2.10; compile/target SDK 36, minSdk 26. Version catalog pin dependency; không khẳng định chúng là bản mới nhất. Android modules dùng Kotlin tích hợp AGP, không thêm kotlin-android plugin.

Nguồn chính thức: [AGP compatibility](https://developer.android.com/build/releases/agp-9-0-0-release-notes), [built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin), [MediaSessionService](https://developer.android.com/media/media3/session/background-playback).

Nhận upstream bằng fetch/review/port theo [UPSTREAM.md](UPSTREAM.md); không merge mã desktop trở lại nhánh Android thuần.
