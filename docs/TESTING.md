# Kiểm thử Android

Project Gradle và wrapper ở root. Cần JDK >=17, SDK 36, Build Tools 36.0.0; laptop đã có JDK 21/SDK. local.properties là file riêng của máy, được ignore. Không dùng Node/pnpm.

## Bộ kiểm chính

```powershell
.\gradlew.bat verifyArchitecture :core:domain:test :core:data:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

| Kiểm tra | Bằng chứng |
| --- | --- |
| verifyArchitecture | Ma trận dependency, domain JVM, import sai lớp |
| core:domain:test | VolumeCurve: biên, ánh xạ, round-trip, giá trị không hợp lệ |
| core:data:test | LRC; HTTP search/metadata/continuation/lỗi; cache audio/expiry và che URL |
| app:testDebugUnitTest | Debounce, cô lập kết quả đến muộn, retry phân trang và loại trùng qua MusicCatalog |
| app:lintDebug | Lint Android và manifest |
| app:assembleDebug | Compile/đóng gói APK debug |

CI ở .github/workflows/android.yml chạy bộ kiểm trên nhánh android; chưa coi là đã chạy GitHub CI chỉ vì có workflow.

## Chứng minh chốt kiến trúc

Thử import Android có chủ ý trong một file domain tạm, chạy verifyArchitecture và xác nhận thất bại đúng lý do; sau đó xóa probe. Không commit file thử. Đây là kiểm tra chốt có bắt vi phạm, không chỉ kiểm output thành công.

## Runtime

APK debug: app/build/outputs/apk/debug/app-debug.apk; appId com.hm4uc.pear.debug. Đã có search guest và luồng UI → contract → Media3 service với NewPipe resolver. Chưa tạo bộ instrumentation test. Có thể dùng AVD riêng cho ca kiểm triển khai; không cài/gỡ app hoặc đổi setting trên máy cá nhân ngoài phạm vi được yêu cầu.

Probe mạng thật, chạy chủ động và tách khỏi CI/unit tests:

```powershell
.\gradlew.bat :core:data:liveSourceProbe --console=plain
```

Probe kiểm metadata, continuation, giải audio rồi đọc range 1.024 byte; chỉ log số lượng, loại audio và HTTP status, không log URL ký hoặc headers. Kết quả phụ thuộc mạng/dịch vụ tại thời điểm chạy, không thay kiểm Media3 trên Android. Unit tests dùng MockWebServer/fake catalog và clock giả, không gọi YouTube.

Ngày 16/12/2026 đã kiểm thủ công trên AVD riêng `Pear_API35`, Android 15/API 35 x86_64, profile Pixel 7/WHPX. Search thật → Media3 PLAYING, tiến trình tăng, pause và seek khoảng phút 33, chuyển Home/khóa màn hình vẫn PLAYING và foreground service hoạt động. Media commands và nút notification điều khiển cùng session; bản cuối chạm metadata notification dùng lại cùng Activity/task và giữ query. Rotation giữ query/bài; đã xem dọc/ngang, resize cửa sổ 1280×800dp, Việt/Anh, light/dark và font 130%. Crash buffer trống trong ca kiểm. Emulator chạy không phát âm ra host; chưa đánh giá chất lượng âm thanh trên loa/tai nghe hoặc chính sách Xiaomi.

Ảnh thực tế được lưu cục bộ trong `qa-results/p1/` (gitignored). AVD đã tắt sau kiểm; có thể mở lại từ Android Studio. Đây là ca kiểm thủ công, chưa phải instrumentation suite; không đại diện mọi API từ minSdk 26 hoặc release/R8 runtime.

Khi triển khai từng tính năng cần kiểm: phone/tablet width, dọc/ngang/split-screen, insets, font/display scale, TalkBack, text dài; nguồn nhạc thật, màn khóa/notification, audio focus/Bluetooth; pin mặc định và OS kill/force-stop trên Xiaomi; offline/reconnect/hết phiên; process death/persistence; download hủy/retry/hết dung lượng; nâng cấp signature/schema.

```powershell
adb devices -l
adb -s DEVICE_SERIAL shell getprop ro.product.model
adb -s DEVICE_SERIAL shell getprop ro.build.version.release
```

Ghi thiết bị/Android/HyperOS thật; không commit serial/log/tài khoản thô. Chưa có Xiaomi thì chỉ báo emulator hoặc build, không báo đã kiểm máy thật. Build debug không chứng minh release/R8/signing chạy đúng.

## Ghi kết quả

Ghi lệnh, môi trường, kết quả và phần chưa kiểm trong [nhật ký](DEVELOPMENT_LOG.md). Test hành vi qua interface; async chờ điều kiện có hạn trần. Không viết test chỉ so câu chữ hoặc lặp implementation; chọn phạm vi kiểm theo thay đổi.
