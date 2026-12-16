# Pear Music — Android

App nhạc Android của fork `hm4uc/pear-desktop`, phát triển trên nhánh `android`, ưu tiên Xiaomi, dọc/ngang và phone/tablet. Nhánh này chỉ chứa Android; mã desktop vẫn truy lại được ở `master` và lịch sử Git.

## Bắt đầu

Mở root repo bằng Android Studio. Cần JDK >=17 (đã kiểm bằng JDK 21), Android SDK 36, Build Tools 36.0.0. Dùng wrapper đi kèm, không cần Node/pnpm/Electron.

```powershell
.\gradlew.bat verifyArchitecture :core:domain:test :core:data:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

APK debug: `app/build/outputs/apk/debug/app-debug.apk`; applicationId `com.hm4uc.pear.debug`, tách khỏi bản release.

## Cấu trúc

```text
app/                Compose UI, theme và composition root
core/domain/        Kotlin/JVM: model, policy và contract
core/data/          Kotlin/JVM: parser và data adapters
core/playback/      Android: Media3 và MediaSessionService
gradle/             Wrapper, version catalog
docs/               Phạm vi, kiến trúc, kiểm thử và lịch sử
.agents/ .claude/    Quy tắc và skills
```

Chiều phụ thuộc: `app → adapters/domain`, `adapters → domain`. Task `verifyArchitecture` kiểm dependency và import sai lớp, chạy cùng build/check.

## Mức hoàn thiện

Đã nối tìm kiếm bài hát YouTube Music ở chế độ khách, phân trang, artwork, chọn bài và điều khiển Media3 từ mini player/Now Playing. Nguồn audio được giải bằng NewPipeExtractor; URL tạm chỉ nằm trong adapter. Có trạng thái tải/lỗi/thử lại, debounce và cô lập truy vấn cũ; bố cục một hoặc hai pane theo cửa sổ.

Probe JVM đã nhận metadata thật, trang tiếp theo và đọc được dữ liệu audio qua HTTP 206. Build, lint và 26 unit test đã đạt. Android 15 emulator đã chạy search → audio, pause/seek, chạy nền/khóa màn hình, xoay máy và mở app từ notification giữ truy vấn; chi tiết ở [nhật ký](docs/DEVELOPMENT_LOG.md). Chưa kiểm Xiaomi, tài khoản, playlist, queue/phục hồi, download hoặc toàn bộ plugin. LRC parser và VolumeCurve đã có nhưng chưa có lyrics provider/volume UI.

Danh mục 41 plugin nguồn và tính năng cốt lõi được giữ ở [FEATURE_PARITY.md](docs/FEATURE_PARITY.md), có trạng thái riêng. Kiểm kê bao gồm cả plugin file độc lập và plugin thư mục. Source tham khảo dùng liên kết commit cố định, không nằm lẫn trong Android.

## Tài liệu

- [Mục lục](docs/README.md), [quy trình](docs/QUY_TRINH_PHAT_TRIEN.md).
- [Kế hoạch bắt đầu code](docs/IMPLEMENTATION_PLAN.md): ticket, thứ tự và điều kiện nghiệm thu.
- [Sản phẩm](PRODUCT.md), [thiết kế](DESIGN.md), [kiến trúc](docs/ARCHITECTURE.md).
- [Kiểm thử](docs/TESTING.md), [nhận cập nhật upstream](docs/UPSTREAM.md), [nhật ký](docs/DEVELOPMENT_LOG.md).

App kết hợp dùng [GPL-3.0-or-later](license) theo lựa chọn của chủ dự án khi tích hợp NewPipeExtractor. Giữ [MIT và attribution Pear Desktop](LICENSES/Pear-Desktop-MIT.txt) cho phần kế thừa; xem [NOTICE.md](NOTICE.md) trước khi phân phối. Dự án độc lập, không phải app chính thức của Google/YouTube.
