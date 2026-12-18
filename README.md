# Pear Music — Android

App nhạc Android của fork `hm4uc/pear-desktop`, phát triển trên nhánh `android`, ưu tiên Xiaomi, dọc/ngang và phone/tablet. Nhánh này chỉ chứa Android; mã desktop vẫn truy lại được ở `master` và lịch sử Git.

## Bắt đầu

Mở root repo bằng Android Studio. Cần JDK >=17 (đã kiểm bằng JDK 21), Android SDK 36, Build Tools 36.0.0. Dùng wrapper đi kèm, không cần Node/pnpm/Electron.

```powershell
.\gradlew.bat verifyArchitecture :core:domain:test :core:data:test :core:playback:testDebugUnitTest :app:testDebugUnitTest lintDebug :app:assembleDebug
```

APK debug: `app/build/outputs/apk/debug/app-debug.apk`; applicationId `com.hm4uc.pear.debug`, tách khỏi bản release.

## Cấu trúc

```text
app/                Compose UI, theme và composition root
core/domain/        Kotlin/JVM: model, policy và contract
core/data/          Kotlin/JVM: parser và data adapters
core/playback/      Android: Media3 và MediaSessionService
core/storage/       Android: Room, migrations và DataStore
gradle/             Wrapper, version catalog
docs/               Phạm vi, kiến trúc, kiểm thử và lịch sử
.agents/ .claude/    Quy tắc và skills
```

Chiều phụ thuộc: `app → adapters/domain`, `adapters → domain`. Task `verifyArchitecture` kiểm dependency và import sai lớp, chạy cùng build/check.

## Mức hoàn thiện

Giao diện theo bố cục YouTube Music (giữ nhận diện Pear): Trang chủ, Khám phá, Thư viện, trang album/nghệ sĩ/playlist, tìm kiếm có gợi ý và bộ lọc, mini player, Now Playing với Tiếp theo/Lời/Liên quan. Nguồn khách không cần tài khoản; audio được giải bằng NewPipeExtractor, URL tạm chỉ nằm trong adapter.

Đã thêm queue/shuffle/repeat, lưu phiên và phục hồi tạm dừng, yêu thích/lịch sử/playlist cục bộ, cài đặt Việt/Anh và sáng/tối, lời LRCLIB, tốc độ/âm lượng/bỏ lặng/hẹn giờ, tăng âm trầm/nén âm thanh, bỏ đoạn không phải nhạc, chọn chất lượng âm thanh, tải nhạc và phát offline. Room và DataStore nằm trong adapter riêng; UI và notification dùng cùng MediaSession.

Phạm vi hỗ trợ đặt ở Android 8/API 26 trở lên; máy tham chiếu là Redmi Note 11S. Đã có bằng chứng chạy trên emulator API 26 và 36, gồm APK bật R8. Kết quả JVM, instrumentation và ma trận thiết bị được cập nhật tại [kiểm thử](docs/TESTING.md) và [nhật ký](docs/DEVELOPMENT_LOG.md). Chưa kiểm máy Redmi thật, tài khoản Google, đồng bộ thư viện hoặc toàn bộ plugin; không coi hỗ trợ API là bảo đảm mọi máy đã được kiểm.

Danh mục 41 plugin nguồn và tính năng cốt lõi được giữ ở [FEATURE_PARITY.md](docs/FEATURE_PARITY.md), có trạng thái riêng. Kiểm kê bao gồm cả plugin file độc lập và plugin thư mục. Source tham khảo dùng liên kết commit cố định, không nằm lẫn trong Android.

## Tài liệu

- [Mục lục](docs/README.md), [quy trình](docs/QUY_TRINH_PHAT_TRIEN.md).
- [Kế hoạch bắt đầu code](docs/IMPLEMENTATION_PLAN.md): ticket, thứ tự và điều kiện nghiệm thu.
- [Sản phẩm](PRODUCT.md), [thiết kế](DESIGN.md), [kiến trúc](docs/ARCHITECTURE.md).
- [Kiểm thử](docs/TESTING.md), [nhận cập nhật upstream](docs/UPSTREAM.md), [nhật ký](docs/DEVELOPMENT_LOG.md).

App kết hợp dùng [GPL-3.0-or-later](license) theo lựa chọn của chủ dự án khi tích hợp NewPipeExtractor. Giữ [MIT và attribution Pear Desktop](LICENSES/Pear-Desktop-MIT.txt) cho phần kế thừa; xem [NOTICE.md](NOTICE.md) trước khi phân phối. Dự án độc lập, không phải app chính thức của Google/YouTube.
