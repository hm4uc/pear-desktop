# Clean Architecture cho Android

## Hiện trạng và quyết định dự kiến

Ngày 16/12/2026: mã hoạt động hiện có là Electron/TypeScript trong `src/`, plugin trong `src/plugins/`, build desktop ở root. Chưa có implementation Android. Sơ đồ và đường dẫn Android bên dưới là thiết kế đích, không phải cấu trúc đã tạo.

Giữ mã upstream ở vị trí hiện tại để giảm conflict. Đặt project Android độc lập trong `android/`; không di chuyển cả `src/` hoặc đổi toàn bộ hệ thống build chỉ để áp dụng một sơ đồ thư mục mới.

Phương án ban đầu: Kotlin + Compose, Media3 làm playback adapter, lưu trữ Android phía ngoài domain. Chưa chốt phiên bản Gradle/AGP/Kotlin, SDK, HTTP/database/DI library. Chọn phiên bản tương thích khi scaffold, dùng Gradle wrapper và dependency versions tập trung; không đoán phiên bản từ tài liệu cũ.

## Gate trước khi xây rộng

Phải chứng minh một luồng nguồn nhạc thật: lấy metadata, phân trang, đăng nhập nếu tính năng cần, lấy nội dung có thể phát, xử lý hết phiên và URL hết hạn. Media3 là engine phát, không phải implementation truy cập YouTube Music.

Ghi thử nghiệm và tradeoff native so với fork mobile tham khảo trong nhật ký trước khi đóng quyết định công nghệ. Nếu cần embedded browser hoặc Rust/Tauri, thay adapter hoặc đề xuất điều chỉnh kiến trúc có lý do; domain và quy tắc UI không phụ thuộc engine. Không mặc định lấy code của fork Android không chính thức mà chưa kiểm license, hoạt động và dependency.

## Hướng phụ thuộc

```mermaid
flowchart TD
  App[App: composition root] --> UI[Presentation: Compose + ViewModel]
  App --> Data[Data adapters: remote + local]
  App --> Playback[Playback adapter: Android + Media3]
  UI --> Domain[Domain: models + policies + ports + use cases]
  Data --> Domain
  Playback --> Domain
```

Mũi tên là phụ thuộc mã nguồn. `domain` không import presentation, Android SDK, Compose, Media3, Room, HTTP DTO, Electron, DOM hoặc Node. Interface cho nhu cầu nghiệp vụ đặt ở domain; adapter bên ngoài thực hiện interface đó. Điểm lắp ghép ở app tạo implementation và cung cấp dependency.

## Cấu trúc ban đầu dự kiến

```text
android/
  app/                 # composition root, navigation, presentation theo feature
  core/domain/         # Kotlin/JVM: model, policy, ports, use cases
  core/data/           # repo implementations, source adapters, database/settings
  core/playback/       # Media3, session/service, audio focus, system controls
```

Đây là mức tách đủ cho các trách nhiệm có thật, chưa phải yêu cầu tạo hàng chục module rỗng. Design system có thể bắt đầu ở package trong app; chỉ tách module khi có nhu cầu độc lập và được build kiểm chứng. Chia `feature/player`, `feature/search`, `feature/library` ở presentation; không để feature gọi trực tiếp implementation của feature khác.

## Trách nhiệm và contract

| Lớp | Sở hữu | Không đưa vào interface ra ngoài |
| --- | --- | --- |
| Domain | TrackId, queue, playback policy, domain error, repository/player ports | Context, Uri/Bundle, Player của Media3, JSON/HTTP response |
| Presentation | UiState, user intent, chuyển domain state thành dữ liệu hiển thị | Token, SQL, gọi nguồn nhạc hoặc tạo engine phát |
| Data | HTTP/browser source, cache, mapping DTO, persistence, session storage | Chi tiết DTO/schema vào UI hoặc domain |
| Playback | Một playback owner, MediaSession/engine, audio focus, route, timing | Media3 types rò vào business rule |
| App | Tạo và nối implementation, cấu hình runtime, navigation host | Chính sách hàng đợi bị nhân đôi ở navigation |

Port chỉ bao phủ nhu cầu có thật, chẳng hạn quan sát phiên phát, phát/tạm dừng/seek, đọc metadata và chỉnh hàng đợi. Interface nhỏ nhưng chứa hành vi có ý nghĩa; tránh một use case/class rỗng cho mỗi getter hoặc dựng lớp repository chỉ để đổi tên HTTP client.

Ví dụ luồng: nhấn một bài → ViewModel chuyển ý định → use case kiểm chính sách và tạo queue → player port → playback adapter → state được quan sát qua domain → UI cập nhật. Notification và Bluetooth đi vào cùng owner, không duy trì queue riêng.

## Các quy tắc nghiệp vụ phải định nghĩa trước

- Queue dùng ID ổn định; quy định rõ shuffle/repeat, bài trùng, xóa bài hiện tại, chuyển bài khi lỗi và khôi phục vị trí.
- Phân biệt ý định người dùng (muốn phát) với engine đang buffering/paused/error; tránh tự resume sau mất audio focus hoặc đổi thiết bị nếu chưa có policy.
- Progress cập nhật theo clock có thể thay trong test; sự kiện đến muộn của bài trước không được ghi đè bài mới.
- Query/search có cancellation và thứ tự kết quả; download có ID, trạng thái, dung lượng và tính idempotent cho retry.
- Domain error có ý nghĩa ổn định; adapter ánh xạ lỗi mạng/auth/format/permission. UI ánh xạ sang resources được dịch.

## State, concurrency và persistence

- Dùng luồng state một chiều; Kotlin coroutines/Flow có thể là dependency thuần JVM của domain khi có lý do. Không dùng global scope; cancellation/timeout/retry có chủ sở hữu.
- Repository quyết định nguồn dữ liệu và freshness; UI không tự kết hợp ba cache. Retry có giới hạn, chỉ tự retry tác vụ phù hợp và không tạo thao tác ghi trùng.
- Tách metadata bền, queue/position có thể phục hồi, dữ liệu tạm và secrets. Schema migration có test trước khi thay bản dùng hằng ngày.
- Tiến trình bị kill khác với activity bị recreate. Xoay máy không reset playback; khôi phục process không mặc định tự bật nhạc.
- Background playback theo lifecycle của media session/service; tuân thủ permission/foreground service hiện hành khi triển khai. UI lifecycle không là lifecycle của engine.
- Không phát cùng một bài bằng cả WebView và Media3. Nếu thử browser playback, bridge chỉ phát hành contract có kiểm tra origin, input và trạng thái; không đưa browser vào domain.

## Quan hệ với code upstream

TypeScript/Electron không được coi là module Kotlin dùng chung. Khi port thuật toán, ghi file và commit nguồn, chuyển dữ liệu mẫu thành contract test, rồi đối chiếu kết quả. Những thao tác Electron như tray, global shortcuts, Touch Bar hoặc desktop RPC cần adapter Android phù hợp hoặc trạng thái chưa hỗ trợ.

Giữ thay đổi riêng trong `android/`, docs và cấu hình thực sự cần; nếu phải sửa thuật toán upstream ở `src/`, giới hạn diff và ghi lý do. Merge upstream không tự chuyển cải tiến sang implementation Android; dùng [bảng parity](FEATURE_PARITY.md) để theo dõi.

## Kiểm chứng kiến trúc

Khi có project Android, dùng Gradle dependency graph và compile của module domain để kiểm chiều import; thêm kiểm tra dependency khi hệ thống build hỗ trợ. Test hành vi qua interface mà UI/caller sử dụng, với fake hợp lý cho network/clock/storage. Integration test kiểm mapping, persistence và Media3 adapter; UI test không thay thế test queue.

Mỗi thay đổi module phải trả lời: ai sở hữu state; caller cần biết gì; có phụ thuộc ngược không; lỗi/cancel được xử lý ở đâu; test nào chứng minh hành vi. Một interface có một implementation vẫn có ích khi cô lập Android/I/O khỏi domain; không tạo interface cho mọi class thuần chỉ để đạt số lớp.

## Nguồn tham khảo

- [Android app architecture](https://developer.android.com/topic/architecture): phân tách trách nhiệm, state và lifecycle.
- [Media3](https://developer.android.com/media/media3): player/session và tích hợp playback.
- [Adaptive UI](https://developer.android.com/develop/ui/compose/layouts/adaptive/get-started-with-adaptive-apps): layout theo cửa sổ.

Đây là tài liệu Clean Architecture của fork; không khẳng định mọi lựa chọn module ở trên là bắt buộc theo hướng dẫn Android chính thức.
