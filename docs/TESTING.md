# Kiểm thử Android

Project Gradle và wrapper ở root. Cần JDK >=17, SDK 36, Build Tools 36.0.0; laptop đã có JDK 21/SDK. local.properties là file riêng của máy, được ignore. Không dùng Node/pnpm.

## Bộ kiểm chính

```powershell
.\gradlew.bat verifyArchitecture :core:domain:test :core:data:test :core:playback:testDebugUnitTest :app:testDebugUnitTest lintDebug :app:assembleDebug
```

| Kiểm tra | Bằng chứng |
| --- | --- |
| verifyArchitecture | Ma trận dependency, domain JVM, import sai lớp |
| core:domain:test | VolumeCurve, validation snapshot (định danh mục trùng, current/position/audio bounds), gộp/tìm đoạn bỏ qua theo ca test sponsorblock của desktop |
| core:data:test | LRC; HTTP search/continuation/lỗi; parse trang duyệt/radio/gợi ý, màu/icon nút danh mục; cache audio/expiry, chọn bitrate theo chất lượng; LRCLIB matching, Retry-After, cancellation; SponsorBlock hash-prefix, 404/lỗi/dữ liệu hỏng |
| core:playback:testDebugUnitTest | Bass booster +12 dB dưới 80 Hz, đường cong/makeup/release của compressor, soft clip, processor tắt thì giữ nguyên PCM |
| app:testDebugUnitTest | Debounce, cô lập kết quả đến muộn, retry phân trang; preferences write errors; chính sách tự phát tiếp |
| lintDebug | Lint Android và manifest cho mọi module |
| app:assembleDebug | Compile/đóng gói APK debug |

CI ở .github/workflows/android.yml chạy bộ kiểm trên nhánh android; chưa coi là đã chạy GitHub CI chỉ vì có workflow.

Hiện có 66 JVM tests (14 domain, 38 data, 6 playback, 8 app). Kết quả từng đợt ở nhật ký; không gộp instrumentation vào số JVM.

`lintDebug` chạy cho mọi module và đạt từ 18/12/2026 sau khi khai báo opt-in UnstableApi của Media3 trong core:playback.

## Instrumentation và ma trận API

Trên emulator/máy đã chọn cho kiểm thử, chạy:

```powershell
.\gradlew.bat :core:storage:connectedDebugAndroidTest :core:playback:connectedDebugAndroidTest :app:connectedDebugAndroidTest
```

Có 13 tests: storage (4) kiểm Room reopen, playlist/history, DataStore reopen (gồm chất lượng âm thanh, hiệu ứng, bỏ đoạn) và migration raw schema 1→3; playback (3) kiểm bytes/cache không lưu signed redirect URI và refresh 403/410 bị chặn ở một lần; app (6) kiểm MediaSession thật (gồm phát tiếp theo và nối nhiều bài), trang bộ sưu tập và Compose lyrics active-line/seek/manual-follow, kể cả cửa sổ 160dp font 200%. Fixtures tổng hợp không chứa lời bài hát hay tài khoản thật. Ca queue sử dụng timeline Media3, không cần phát nội dung fixture.

Workflow thủ công [.github/workflows/android-device.yml](../.github/workflows/android-device.yml) chuẩn bị ma trận API 26–36, tối đa ba job cùng lúc. Workflow chưa được push/chạy trên GitHub trong đợt này. Kết quả local không thay cho mọi hàng của ma trận hoặc mọi OEM.

## Chứng minh chốt kiến trúc

Thử import Android có chủ ý trong một file domain tạm, chạy verifyArchitecture và xác nhận thất bại đúng lý do; sau đó xóa probe. Không commit file thử. Đây là kiểm tra chốt có bắt vi phạm, không chỉ kiểm output thành công.

## Runtime

APK debug: app/build/outputs/apk/debug/app-debug.apk; appId com.hm4uc.pear.debug. Đã có search guest, queue/persistence, local library, settings, LRCLIB và download/offline qua cùng service. Có thể dùng AVD riêng cho ca kiểm triển khai; không cài/gỡ app hoặc đổi setting trên máy cá nhân ngoài phạm vi được yêu cầu.

Probe mạng thật, chạy chủ động và tách khỏi CI/unit tests:

```powershell
.\gradlew.bat :core:data:liveSourceProbe --console=plain
.\gradlew.bat :core:data:liveLyricsProbe --console=plain
.\gradlew.bat :core:data:liveRangeResumeProbe --console=plain
.\gradlew.bat :core:data:liveBrowseProbe --console=plain
.\gradlew.bat :core:data:liveBrowseProbe --args=vi --console=plain
```

Các probe kiểm metadata/continuation/audio range và bitrate Cao so với Tiết kiệm dữ liệu; LRCLIB synced/plain; và hai byte ranges cách nhau để kiểm khả năng resume nguồn. Chỉ log số lượng, loại audio và HTTP status, không log URL ký, headers hoặc lời bài hát. Kết quả phụ thuộc mạng/dịch vụ tại thời điểm chạy, không thay kiểm Media3 trên Android. Unit tests dùng MockWebServer/fake catalog và clock giả, không gọi YouTube.

Ngày 16/12/2026 đã kiểm thủ công trên AVD riêng `Pear_API35`, Android 15/API 35 x86_64, profile Pixel 7/WHPX. Search thật → Media3 PLAYING, tiến trình tăng, pause và seek khoảng phút 33, chuyển Home/khóa màn hình vẫn PLAYING và foreground service hoạt động. Media commands và nút notification điều khiển cùng session; bản cuối chạm metadata notification dùng lại cùng Activity/task và giữ query. Rotation giữ query/bài; đã xem dọc/ngang, resize cửa sổ 1280×800dp, Việt/Anh, light/dark và font 130%. Crash buffer trống trong ca kiểm. Emulator chạy không phát âm ra host; chưa đánh giá chất lượng âm thanh trên loa/tai nghe hoặc chính sách Xiaomi.

Ngày 17/12/2026, API 35 đã kiểm download 3,4 MB, pause giữ bytes sau force-stop, resume hoàn tất; bật airplane và xác nhận không có default network vẫn phát local. Sau seek/paused/force-stop/mở lại, phiên giữ bài/vị trí và không tự phát; resume offline vào PLAYING ở khoảng 111,6 giây. Đã quan sát HTTP 403 thật ở lần resume đầu; refresh tự động thêm sau đó mới có contract test, chưa coi là kiểm real 403 tự động.

API 26 (Android 8, x86_64, profile Pixel) đã đạt 10 instrumentation tests, chạy tiếng Việt/tối và dọc/ngang ở font 200%. Bản QA bật R8 đã tìm kiếm và phát audio thật vào PLAYING. Ảnh thực tế ở `qa-results/p1/`, `qa-results/p2/` (gitignored); ảnh `offline-player.png` là shell/mini player offline, không phải toàn màn Now Playing. API 35 đạt tám tests trước khi thêm hai Compose lyrics tests; API 36 đang được kiểm, xem nhật ký cho kết quả mới nhất. Emulator tắt tiếng host nên không dùng làm bằng chứng chất lượng loa/tai nghe.

## APK bật R8 để kiểm cục bộ

```powershell
.\gradlew.bat :app:assembleQa
```

Artifact: `app/build/outputs/apk/qa/app-qa.apk`, appId `com.hm4uc.pear.qa`. Variant này kế thừa cấu hình release có minify/R8 và ký bằng debug key để cài lên emulator; không phải bản phân phối production. Không có secrets/keystore phát hành trong repo. Giữ hành vi nguồn giống debug, kiểm đường NewPipe/Rhino interpreted trên Android thay vì coi build R8 thành công là đủ. Chỉ thêm keep/dontwarn có phạm vi đã đối chiếu source pinned; không dùng ignorewarnings toàn cục.

Khi triển khai từng tính năng cần kiểm: phone/tablet width, dọc/ngang/split-screen, insets, font/display scale, TalkBack, text dài; nguồn nhạc thật, màn khóa/notification, audio focus/Bluetooth; pin mặc định và OS kill/force-stop trên Xiaomi; offline/reconnect/hết phiên; process death/persistence; download hủy/retry/hết dung lượng; nâng cấp signature/schema.

```powershell
adb devices -l
adb -s DEVICE_SERIAL shell getprop ro.product.model
adb -s DEVICE_SERIAL shell getprop ro.build.version.release
```

Ghi thiết bị/Android/HyperOS thật; không commit serial/log/tài khoản thô. Chưa có Xiaomi thì chỉ báo emulator hoặc build, không báo đã kiểm máy thật. Build debug không chứng minh release/R8/signing chạy đúng.

## Ghi kết quả

Ghi lệnh, môi trường, kết quả và phần chưa kiểm trong [nhật ký](DEVELOPMENT_LOG.md). Test hành vi qua interface; async chờ điều kiện có hạn trần. Không viết test chỉ so câu chữ hoặc lặp implementation; chọn phạm vi kiểm theo thay đổi.
