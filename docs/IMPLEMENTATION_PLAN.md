# Kế hoạch triển khai Pear Android

Ngày lập: 16/12/2026; cập nhật: 17/12/2026. Nhánh làm việc: `android`. Trạng thái bao gồm các phần P2/P3/P4 đã triển khai, bằng chứng chi tiết ở [nhật ký](DEVELOPMENT_LOG.md) và [kiểm thử](TESTING.md). Các tiêu chí máy thật và account vẫn còn mở.

## 1. Mục tiêu và điểm xuất phát

Mục tiêu: app nhạc Android dùng hằng ngày trên Xiaomi, cả dọc/ngang và cửa sổ phone/tablet, theo Clean Architecture. Giữ đầy đủ phạm vi trong [FEATURE_PARITY.md](FEATURE_PARITY.md), hiện có 41 plugin nguồn cùng các tính năng cốt lõi. Chia đợt để chứng minh từng phần, không cắt các tính năng còn lại chỉ vì chưa làm trong bản đầu.

Nền đã có:

- [x] Android project ở root, năm module app/domain/data/playback/storage.
- [x] Gradle wrapper, version catalog, CI Android và task verifyArchitecture.
- [x] Search guest, mini player/Now Playing thích ứng, theme hệ thống, resources Việt/Anh, debug appId riêng.
- [x] Parser LRC và VolumeCurve Kotlin, cùng 11 test JVM đã đạt ở lần dựng nền.
- [x] MediaSessionService có ExoPlayer/audio focus/noisy handling và controller access.
- [x] Guest metadata/search/phân trang qua OkHttp và audio qua NewPipeExtractor; probe mạng thật đã đạt.
- [x] Contract domain và MediaController của UI nối cùng service, mini player/Now Playing.
- [x] Queue/shuffle/repeat, Room snapshot/migration và phục hồi tạm dừng; đã có instrumentation qua MediaSession thật.
- [x] Database, settings, library/playlist cục bộ, lyrics provider và download/offline có implementation và kiểm từng phần.
- [x] Home/Khám phá/album/nghệ sĩ/playlist, gợi ý tìm kiếm và radio ở chế độ khách.
- [ ] Account, thư viện/playlist remote và đồng bộ.
- [ ] Kiểm Media3 đầy đủ: lỗi/đổi mạng, audio focus, tai nghe/Bluetooth và Xiaomi thật.
- [ ] Kiểm runtime trên Redmi Note 11S; Android/MIUI/HyperOS của máy chưa xác nhận.

Build/test trước đây là bằng chứng của nền lúc đó; mỗi đợt sửa phải chạy lại phần bị ảnh hưởng. Bảo toàn các thay đổi đang dở; không reset/stash thay đổi của chủ dự án.

## 2. Quyết định dùng làm nền

| Phần | Hướng triển khai |
| --- | --- |
| UI | Kotlin, Compose, Material 3; thêm Adaptive/Navigation 3 khi có navigation thật |
| State | ViewModel + UDF, Coroutines/Flow; lifecycle-aware collection |
| Player | Media3, một playback owner/session cho UI, notification và Bluetooth |
| Source | Guest catalog: OkHttp + kotlinx.serialization; audio: NewPipeExtractor v0.27.1, adapter riêng |
| Persistence | Room cho dữ liệu có schema; DataStore cho setting nhỏ |
| Artwork | Coil, tải ảnh theo kích thước hiển thị |
| Offline | Media3 DownloadManager/DownloadService khi nguồn hỗ trợ; WorkManager cho đồng bộ/dọn cache |
| DI | Constructor injection, nối implementation ở composition root; chưa thêm framework DI |
| Backend | Chưa tạo; chỉ thêm khi một tính năng cụ thể chứng minh cần |

Danh sách này không yêu cầu cài mọi dependency ngay. Thêm đúng lúc có mã sử dụng; pin phiên bản tương thích và kiểm build. Không nâng toàn bộ toolchain chỉ để hết cảnh báo hoặc tự đưa runtime JS/browser vào app trước khi có kết quả so sánh.

Giữ chiều phụ thuộc và quy tắc trong [ARCHITECTURE.md](ARCHITECTURE.md). `core:domain` và `core:data` vẫn JVM thuần; Room/DataStore nằm ở Android library `core:storage`, được nối vào các port tại app.

## 3. Nguyên tắc xuyên suốt

1. Tổ chức code theo hành vi có người dùng, mỗi đợt đi xuyên UI → contract → adapter khi đã đủ điều kiện; không làm hàng loạt màn fake rồi mới nối nguồn.
2. TrackId/QueueEntryId là danh tính bền. URL phát là tài nguyên tạm; resolver xử lý expiry và thông tin truy cập trong adapter.
3. Domain không chứa Media3/Android/HTTP DTO, cookie hoặc token. Presentation không import data/playback implementation. Composition root là nơi nối các adapter.
4. Session là nơi sở hữu queue/state runtime. Database lưu snapshot để phục hồi; UI không giữ thêm queue đang chạy riêng.
5. Định nghĩa lỗi theo hành vi cần phục hồi, phân biệt hết phiên, không hỗ trợ, mạng và nội dung không còn khả dụng. Không biến mọi lỗi thành danh sách rỗng hoặc báo thành công giả.
6. Provider có capabilities được xác minh; quyền account và khả năng download không mặc định luôn có. Thông tin kỹ thuật ở lớp chẩn đoán, UI chỉ hiện lý do/hành động có ích.
7. Chủ dự án đã cho phép dùng extractor GPL và phát hành app kết hợp theo GPL phù hợp: đã chọn NewPipeExtractor v0.27.1, GPL-3.0-or-later. Giữ MIT notices của Pear Desktop tại LICENSES/Pear-Desktop-MIT.txt; xem NOTICE.md. Các client khác vẫn là tham khảo, không mặc định chép mã.
8. Quy tắc kiến trúc phải được kiểm bằng build và code review; chốt import/dependency không thay thế kiểm chứng runtime.

## 4. Lộ trình và quan hệ phụ thuộc

| Đợt | Điều kiện bắt đầu | Đầu ra phải có |
| --- | --- | --- |
| P0 — chứng minh nguồn | Nền hiện tại | Phương án nguồn đã thử, contract tối thiểu và bằng chứng metadata/stream; ghi khả năng account |
| P1 — nghe nhạc xuyên suốt | Nguồn cho search và stream của P0 đạt | Search → chọn bài → service → controller → mini player/Now Playing |
| P2 — phiên phát đáng tin cậy | P1 đạt | Queue/shuffle/repeat, phục hồi, lỗi/đổi mạng, media controls và persistence |
| P3 — thư viện và cá nhân hóa | Contract account được chứng minh, nền state/persistence ổn định | Home/library/playlist/history, account isolation, settings, lyrics provider |
| P4 — offline và tính năng nâng cao | Các capabilities tương ứng của nguồn đạt | Download/cache, âm thanh, plugin theo từng dòng parity |
| P5 — dùng hằng ngày trên Xiaomi | Những luồng cốt lõi đã hoạt động | Adaptive/accessibility/performance, kiểm release/nâng cấp và checklist thiết bị |

P0 chưa đạt thì chưa coi P1 có nguồn thật. Có thể tiếp tục test domain và thiết kế state độc lập, nhưng phải giữ trạng thái chưa tích hợp. Mỗi dependency nguồn có kết quả và blocker riêng; không có đăng nhập không tự chặn thử nghiệm guest nếu nguồn hỗ trợ guest.

## 5. P0 — nguồn và contract, đợt code đầu tiên

### BASE-01 — giữ mốc nền và xác minh môi trường

- Xem git status/diff, branch `android`, remotes và các thay đổi đang dở. Không reset/stash hoặc làm mất source/tài liệu đã chuẩn bị.
- Xác nhận JDK/SDK/wrapper và chạy bộ kiểm nền khi bắt đầu sửa code.
- Ghi emulator/máy có thể dùng; Xiaomi/model/Android chưa biết thì để chưa xác nhận, không đoán.
- Đạt khi biết điểm xuất phát, test nào đã đạt và vấn đề môi trường nào tồn tại độc lập với việc sắp sửa.

### SRC-01 — thử và chọn đường tích hợp nguồn

- Đọc [nghiên cứu](RESEARCH_DESKTOP_ANDROID.md) và source upstream qua Git theo [UPSTREAM.md](UPSTREAM.md).
- So khả năng metadata/search/pagination, guest/account, stream/expiry, library và download của các phương án. Kiểm giấy phép, runtime cần thiết và điều kiện truy cập trước khi nhập mã/dependency.
- Viết probe nhỏ trong vùng test/debug phù hợp; request đọc, log đã lọc secrets và fixture không chứa phiên/tài khoản thật. Không nhúng mật khẩu, cookie hoặc URL ký còn hiệu lực vào repo.
- Kiểm metadata thật, phân trang khi có, một nguồn phát thật, lỗi truy cập và cách lấy lại tài nguyên hết hạn. Ghi riêng phần account chưa thử.
- Đầu ra: quyết định implementation trong nhật ký, capabilities đã chứng minh, bằng chứng và blocker. Nếu chưa có phương án native hoạt động, ghi kết quả và so phương án thay thế; không âm thầm đổi app thành WebView hoặc dựng backend.

### DOM-01 — contract tối thiểu theo kết quả nguồn

- Mở rộng `core/domain/.../music/Track.kt` khi có trường thực sự cần: định danh nguồn/bài, metadata và khả năng hiển thị.
- Thêm contract catalog/search có phân trang và lỗi phục hồi được. Chỉ khai báo các operation đang triển khai; Home/library/account mở rộng khi có caller thật.
- Định nghĩa PlaybackController/PlaybackState vừa đủ cho P1: chọn bài, phát/tạm dừng, seek và quan sát state; media/HTTP implementation nằm ngoài domain.
- Hợp đồng giải quyết stream, headers và expiry nằm ở adapter; composition root nối data với playback mà không tạo phụ thuộc project ngược giữa chúng.
- Đạt khi contract dùng được với fake trong JVM test, không cần Android/Media3/network DTO hoặc thông tin xác thực.

### DATA-01 — adapter nguồn dùng được

- Tạo package dự kiến `core/data/.../source/` và `.../catalog/`; đây là đường dẫn mới sẽ được thêm khi thực hiện.
- Thêm đúng HTTP/serialization dependency cần cho provider đã chọn. Ánh xạ DTO sang domain, quản lý timeout/cancellation và lỗi truy cập.
- Query mới hủy/cô lập query cũ; phân trang không trộn kết quả khác truy vấn. Có fixture/contract test và integration request đọc khi có mạng.
- Mã resolve stream xử lý tài nguyên tạm; không dùng URL làm khóa bài hoặc lưu lâu trong metadata database.
- Đạt khi kết quả thật đi qua contract và lỗi được phân loại đúng. Fixture đạt không thay thế kiểm request/stream thật.

### Đầu ra cuối P0

- [x] Source implementation và điều kiện sử dụng đã được ghi nhận: guest catalog tự viết, extractor GPL đã được cho phép.
- [x] Metadata/search/pagination và đọc range audio thật có bằng chứng qua probe JVM.
- [x] Mức hỗ trợ hiện tại là guest; account/session chưa triển khai, không được quảng bá là đã hỗ trợ.
- [x] Domain/adapter contract và test phù hợp đã có, gồm refresh cache trước expiry bằng clock giả.
- [x] Chốt kiến trúc và compile/tests phần sửa đạt; chưa coi probe JVM là kiểm Android/Xiaomi.

BASE-01, DOM-01 và DATA-01 phần guest đã thực hiện. SRC-01 còn cần kiểm lỗi HTTP stream/hết hạn ngoài thực tế, account và điều kiện truy cập theo vùng/nội dung; kiểm cache bằng clock giả không thay thế các ca đó.

## 6. P1 — tìm bài và nghe thật

| ID | Phần code dự kiến | Điều kiện hoàn thành |
| --- | --- | --- |
| PLAY-01 | `core/playback/.../` resolver bridge + MediaSession callback | Chọn TrackId dẫn tới nội dung thật; expiry/error xử lý đúng, không tạo player thứ hai ở UI |
| PLAY-02 | PlaybackController adapter, kết nối MediaController, composition root trong app | State chuyển chuẩn connecting/buffering/playing/paused/error, đóng/kết nối lại đúng lifecycle |
| UI-01 | `app/.../feature/search/`, ViewModel và navigation | Search có loading/empty/error/results, debounce/cancel và phân trang đúng |
| UI-02 | `app/.../feature/player/`, mini player/Now Playing | Hiện đúng bài, artwork/timeline, play/pause/seek; state lấy từ cùng session |
| QA-01 | Test domain/adapter/UI và runtime | Search → chọn → phát → chuyển app/khóa màn hình; điều khiển media, không mất phiên khi xoay |

UI dùng resources Việt/Anh và theme đang có. Trước mắt triển khai một luồng hoàn chỉnh; không thêm tab không có chức năng. Home/Library đầy đủ bổ sung ở P3, nhưng navigation được thiết kế để mở rộng.

Trạng thái triển khai: PLAY-01/02 và UI-01/02 có code tích hợp. QA-01 cơ bản đạt trên Android 15 emulator: search → phát audio, pause/seek, Home/khóa màn hình, media controls, notification mở đúng Activity và rotation giữ bài/query. API 26 đã phát nguồn thật với APK bật R8. Queue/persistence hiện ở P2; đã kiểm mở lại paused và phát offline tiếp từ vị trí lưu trên API 35. Chưa đóng các tiêu chí audio focus/route/Bluetooth/Xiaomi và mọi lỗi nguồn thực tế.

Nghiệm thu P1: thao tác từ UI trên emulator hoặc máy phù hợp phát được nhạc thật. Bằng chứng ghi rõ nguồn, tài khoản nếu cần, thiết bị và giới hạn. Chưa thử Xiaomi thì chưa đánh dấu đã tương thích Xiaomi.

## 7. P2 — queue, state và phục hồi

- **QUEUE-01:** định nghĩa thêm/xóa/di chuyển bài, bài trùng bằng QueueEntryId, đổi bài hiện tại, next/previous, repeat/shuffle và autoplay. Test invariant và các thao tác liên tiếp.
- **STATE-01:** session giữ runtime state; request/bài cũ đến muộn không ghi đè bài mới. Làm rõ play intent, buffering, paused và lỗi.
- **STORE-01:** đưa Room/DataStore Android vào kiến trúc có chủ đích, cập nhật architecture check và module tests. Lưu snapshot queue/position và settings; không lưu credentials cùng metadata.
- **RESUME-01:** phân biệt rotation/activity recreation/process death; phục hồi có policy, không tự phát ngoài ý muốn. Session resumption chỉ bật khi đã có dữ liệu/contract đầy đủ.
- **QA-02:** đổi mạng, stream hết hạn, hết phiên, audio focus, tháo tai nghe, Bluetooth và app trở lại foreground.

Đạt khi queue không lệch giữa UI/notification/Bluetooth; snapshot phục hồi đúng sau mở lại và có test cho schema/policy liên quan.

Đã triển khai QUEUE-01/STATE-01/STORE-01/RESUME-01 phần queue, một owner, lưu/khôi phục và các mode. Instrumentation kiểm bài trùng, ordering/navigation, settings âm thanh, timer và ghi bền; migration 1→3 giữ dữ liệu. QA-02 còn mở cho audio route/focus/OEM và các tình huống đổi mạng dài hạn. HTTP 403/410 có retry làm mới một lần với contract test; quan sát 403 thật khi resume download đã được ghi riêng, không coi fixture là toàn bộ kiểm nguồn.

## 8. P3 — thư viện, tài khoản và lời bài hát

- **ACCOUNT-01:** triển khai phương án account đã xác minh; sign-out/account change xóa hoặc cô lập đúng secrets/cache/subscription đang chạy.
- **LIB-01:** Home, album/artist, thư viện, playlist và lịch sử theo capabilities. Tách playlist local với playlist remote nếu cần; mỗi thao tác ghi chỉ báo thành công khi kết quả được xác nhận, retry không nhân đôi.
- **SYNC-01:** xác định nguồn dữ liệu chuẩn, freshness và xung đột local/remote; không tự bịa personalized feed nếu provider không cấp.
- **PREF-01:** settings có tác dụng thật: ngôn ngữ/theme và các tùy chọn đã được tích hợp.
- **LYR-01:** thêm lyrics repository/provider, matching và cache phù hợp; dùng parser hiện có, đồng bộ với session và seek. Giữ thao tác người dùng khi họ đang đọc/cuộn lời bài hát.

Đạt khi thay đổi account không lộ dữ liệu chéo, library/playlist có hành vi nhất quán và lyrics hoạt động với nhiều bài thực tế. Parser LRC đạt không đồng nghĩa provider đã đạt.

Đã có LIB-01 phần local (yêu thích/lịch sử/playlist CRUD/reorder/phát cả danh sách) và phần duyệt khách (Home, album, nghệ sĩ, playlist), PREF-01 và LYR-01. Provider LRCLIB có probe thật; HTTP matching/rate limit/cancellation và UI active-line/seek/manual-follow có tests. ACCOUNT-01/SYNC-01 và thư viện remote chưa triển khai; không gọi dữ liệu local là dữ liệu tài khoản Google.

## 9. P4 — offline và 41 plugin

Chọn từng dòng trong bảng parity và hoàn thành riêng, có implementation/source commit/test/khác biệt:

| Nhóm | Thứ tự và bằng chứng |
| --- | --- |
| Download/cache | Chỉ khi nguồn hỗ trợ; tách streaming cache có thể evict với download giữ lâu, kiểm pause/cancel/retry/hết chỗ và phát local |
| Điều khiển âm thanh | Tích hợp speed/volume/EQ phù hợp engine; kiểm trên route tai nghe/Bluetooth |
| Lyrics/skip/scrobble | Provider có lỗi/mất mạng, segment timing, retry không nhân đôi scrobble |
| Crossfade/compressor/visualizer | Spike audio/performance riêng; một owner/session có thể quản lý nhiều decoder nội bộ khi cần |
| Video/PiP/Samples/social | Thực hiện khi source và lifecycle tương ứng đã được chứng minh; ghi yêu cầu còn mở, không âm thầm loại khỏi phạm vi |
| Tính năng desktop đặc thù | Đề xuất hành vi Android tương ứng hoặc lý do không áp dụng; giữ truy dấu quyết định trong parity |

Không cần dựng cơ chế plugin động hoặc runtime JS để tái tạo cách Electron load plugin. Trước mắt là các tính năng native có cấu hình và contract rõ.

## 10. P5 — kiểm chứng Xiaomi và chuẩn bị bản dùng hằng ngày

- Layout theo cửa sổ, cả dọc/ngang/split-screen, font/display scale, insets, TalkBack và danh sách dài.
- Playback trong điều kiện pin mặc định, khóa màn hình, đổi route/mạng và OS kill; phân biệt force-stop với lỗi app.
- Đo startup, frame jank, RAM, CPU và pin trên thiết bị thật, so trước/sau cùng ca; chưa có số đo thì không đặt trạng thái đạt.
- Kiểm build release/R8, manifest, signature/appId, migration và nâng cấp từ bản cũ. Key nằm ngoài repo; debug tách định danh.
- Chỉ phát hành/phân phối khi có yêu cầu; các đợt code trước dùng artifact kiểm tra, không tự publish.

Đạt khi luồng dùng hằng ngày có bằng chứng trên model Xiaomi đã ghi nhận, không chỉ APK build thành công.

## 11. Kiểm chứng cho từng đợt code

Chạy phần liên quan, rồi bộ kiểm nền khi thay dependency/manifest/module hoặc tích hợp xuyên lớp:

```powershell
.\gradlew.bat verifyArchitecture :core:domain:test :core:data:test :core:playback:testDebugUnitTest :app:testDebugUnitTest lintDebug :app:assembleDebug
```

Sau khi có Android-library unit tests/instrumentation, bổ sung đúng task thực tế vào CI và [TESTING.md](TESTING.md), không giữ lệnh JVM cũ nếu task đã đổi.

Mỗi việc được coi hoàn thành khi: hành vi quan sát được đạt, lỗi/cancel liên quan được xử lý, dependency đúng chiều, test phù hợp đạt, runtime phụ thuộc nguồn/thiết bị có bằng chứng hoặc ghi chưa kiểm, tài liệu/parity/nhật ký được cập nhật. Không tạo test chỉ so tên file hoặc lặp implementation.

## 12. Cách tiếp tục từ kế hoạch này

P0/P1 guest đã chạy; P2 cùng thư viện local, duyệt khách, settings, lyrics, audio controls, autoplay và offline của P3/P4 đã triển khai. Còn lại: **ACCOUNT-01/SYNC-01** (cần tài khoản của chủ dự án và phương án đăng nhập đã chứng minh), các ca **QA-02** (audio focus, Bluetooth, đổi route/mạng), **P5** trên Redmi Note 11S thật và các plugin trong parity. Không dựng màn đăng nhập giả hoặc gắn nhãn hoàn thành cho phần chưa có bằng chứng.

Kế hoạch không ước lượng ngày hoàn thành khi source/auth và máy Xiaomi chưa được xác minh. Quy trình commit/push và nhận upstream ở [QUY_TRINH_PHAT_TRIEN.md](QUY_TRINH_PHAT_TRIEN.md), không merge desktop trở lại Android.
