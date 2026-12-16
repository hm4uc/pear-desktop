# Kiểm thử và bằng chứng

## Trạng thái công cụ

Ngày dựng tài liệu 16/12/2026: có Node 22, pnpm 11 và adb trên laptop; manifest desktop yêu cầu pnpm >=12. Chưa tạo Android project, chưa xác minh Android SDK/JDK/Gradle tương thích; chưa có thiết bị trong `adb devices -l` lúc kiểm tra. Không coi môi trường của MyAgents là đã được cấu hình cho repo này.

## Chọn kiểm tra theo thay đổi

| Phần thay đổi | Kiểm chứng tối thiểu phù hợp |
| --- | --- |
| Tài liệu/rules/skills | Link tương đối, frontmatter skill, đường dẫn, diff và tính nhất quán; không cần build app |
| Domain Android | Test JVM qua interface: quy tắc queue/phiên phát, hủy/race/lỗi liên quan |
| Data/source adapter | Contract test metadata/stream/auth/error với fixture đã lọc secrets; integration với nguồn thật khi khả thi |
| Playback adapter | Test integration và chạy thật: nền, focus, media buttons, route, lifecycle |
| UI | Test state có ý nghĩa và thao tác ở kích thước bị ảnh hưởng; ảnh/quay làm bằng chứng |
| Dependency, manifest, merge upstream | Build/check phần bị tác động; đọc merged manifest, thay đổi schema và đích update/release |
| Release Android | Build variant phát hành thực tế, ký đúng, cài/khởi chạy/nâng cấp và kiểm tra R8/runtime |

Test tập trung hành vi và lỗi có khả năng xảy ra. Không viết test chỉ so câu chữ tài liệu hoặc lặp nguyên implementation. Async test chờ điều kiện với hạn trần, dùng fake clock/scheduler khi thích hợp; không dựa vào sleep cố định để khẳng định sự kiện đã xảy ra.

## Desktop đang có

Sau khi cài dependencies bằng package manager đúng yêu cầu:

```powershell
npx --yes pnpm@12 check
npx --yes pnpm@12 build
```

Chạy Playwright theo phạm vi khi thay hành vi desktop; xem script `test` và cấu hình hiện hành trong repo. Không thay `pnpm test` bằng kiểm tra chữ trong source rồi báo đã chạy UI.

## Android sau khi có scaffold

Các lệnh dưới đây là ví dụ cho cấu trúc dự kiến ở [ARCHITECTURE.md](ARCHITECTURE.md), chưa chạy được lúc tài liệu được tạo. Xác minh tên task thực bằng wrapper; cập nhật tài liệu khi project tồn tại.

```powershell
cd D:\Development\pear-desktop\android
.\gradlew.bat :core:domain:test :app:lintDebug :app:assembleDebug
```

Instrumentation cần thiết bị/emulator thực sự kết nối:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Build debug không chứng minh release chạy; trước phân phối, dùng task đúng variant release và cài thử artifact đó. Không tự tạo release key hoặc ghi password vào source chỉ để lệnh build chạy.

## Xác định thiết bị mục tiêu

```powershell
adb devices -l
adb -s DEVICE_SERIAL shell getprop ro.product.model
adb -s DEVICE_SERIAL shell getprop ro.build.version.release
adb -s DEVICE_SERIAL shell wm size
adb -s DEVICE_SERIAL shell wm density
```

Thay `DEVICE_SERIAL` bằng serial thật. Ghi model, Android, HyperOS/MIUI, ABI/RAM nếu cần và kích thước cửa sổ; không commit serial/tài khoản/log thô có dữ liệu cá nhân. Không tự thay cài đặt hệ thống hoặc gỡ app bản đang dùng để kiểm thử.

## Ma trận Xiaomi

Mục tiêu là các ca dưới đây, không phải kết quả đã đạt. Nếu chưa có máy Xiaomi, test emulator vẫn hữu ích nhưng báo rõ giới hạn.

| Nhóm | Ca cần chứng minh |
| --- | --- |
| Bố cục | Hẹp/rộng, dọc/ngang, split-screen nếu máy hỗ trợ, insets/cutout, bàn phím |
| Accessibility | Font scale lớn, display scaling, TalkBack, content description, hit target |
| Playback nền | Chuyển app, khóa màn hình, tiếp tục nghe theo policy, media notification và màn khóa |
| Audio | Tai nghe có dây nếu có, Bluetooth, tháo kết nối, audio focus, cuộc gọi/gián đoạn |
| Xiaomi lifecycle | Điều kiện pin mặc định, battery saver, tiến trình bị OS dừng, người dùng force-stop; phân biệt nguyên nhân và giới hạn |
| Network/auth | Wi-Fi/mobile chuyển nhau, offline/reconnect, timeout, session hết hạn, stream URL hết hạn |
| State | Xoay máy, recreate activity, process death và mở lại, queue/position/preferences được khôi phục |
| Dữ liệu | Thư viện lớn, kết quả rỗng, bài không còn khả dụng, thiếu metadata/artwork/lyrics |
| Download | Mất mạng, hủy/retry, hết chỗ, khởi động lại, mở nội dung cục bộ |
| Nâng cấp | Cài bản mới đè đúng appId/signature, migration, cache và tài khoản được giữ đúng |

Không tự yêu cầu tắt toàn bộ tối ưu pin ngay khi thấy ngắt nhạc. Thu log và xác định lỗi app hay giới hạn hệ thống trước; nếu cần hướng dẫn quyền/cài đặt, nói rõ lý do và không hứa bypass force-stop.

## Mẫu ghi bằng chứng

Trong [DEVELOPMENT_LOG.md](DEVELOPMENT_LOG.md), ghi: commit/phạm vi, môi trường, lệnh/ca đã chạy, kết quả thật, artifact liên quan và phần chưa kiểm. Log đã lọc token/cookie/tên tài khoản; screenshot không lộ dữ liệu riêng. Artifact tạm nằm ngoài Git hoặc trong thư mục đã ignore.
