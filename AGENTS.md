# Hướng dẫn phát triển Pear Android

Fork cá nhân `hm4uc/pear-desktop`, phát triển trực tiếp trên nhánh `android` được tạo từ `master` của fork, không mặc định gửi PR về upstream. Mục tiêu: app nhạc Android đầy đủ tính năng phù hợp Xiaomi, cả dọc và ngang. Quyết định của chủ dự án trong hội thoại được ưu tiên so với mặc định của tài liệu.

## Đọc theo công việc

| Khi làm | Tài liệu bắt buộc |
| --- | --- |
| Bắt đầu, commit, push | [Quy trình phát triển](docs/QUY_TRINH_PHAT_TRIEN.md) |
| Bắt đầu triển khai hoặc chọn việc tiếp theo | [Kế hoạch thực thi](docs/IMPLEMENTATION_PLAN.md) |
| Nhận cải tiến nguồn | [UPSTREAM.md](docs/UPSTREAM.md) |
| Xác định phạm vi, mức hoàn thiện | [PRODUCT.md](PRODUCT.md), [bảng tính năng](docs/FEATURE_PARITY.md) |
| Thêm module, đổi logic hoặc tích hợp nền tảng | [Kiến trúc](docs/ARCHITECTURE.md) |
| Thay giao diện, điều hướng, animation | [DESIGN.md](DESIGN.md) |
| Kiểm chứng, build, chạy máy | [Kiểm thử](docs/TESTING.md) |
| Tìm kinh nghiệm, kết thúc công việc | [Bài học](docs/LESSONS_LEARNED.md), [nhật ký](docs/DEVELOPMENT_LOG.md) |

Mục lục: [docs/README.md](docs/README.md). Hiện trạng và kiến trúc dự kiến phải được ghi riêng; tài liệu không phải bằng chứng tính năng đã chạy.

## Nguyên tắc thực thi

- Tái sử dụng code hoặc thuật toán phù hợp; khảo sát cách sản phẩm khác giải quyết khi thiết kế lớn. Kiểm tra license trước khi chuyển mã, giữ attribution và notices.
- Giải quyết nguyên nhân gốc, thay đổi vừa đủ. Dùng cấu trúc sẵn có; thêm module hoặc abstraction khi có trách nhiệm rõ, không tạo lớp chỉ chuyển tiếp lời gọi.
- Project Gradle ở root có `app`, `core:domain`, `core:data`, `core:playback`, `core:storage`; chạy `verifyArchitecture` khi đổi dependency/source. Clean Architecture là hướng phụ thuộc thực tế: domain độc lập framework; UI và adapter hướng vào domain; điểm lắp ghép nằm ở app. Không chỉ đổi tên thư mục thành `domain/data/presentation`.
- Logic hàng đợi, phiên phát và quy tắc nghiệp vụ có một nơi sở hữu. UI, notification và Bluetooth sử dụng cùng nguồn trạng thái.
- Kotlin dùng định danh tiếng Anh. Tài liệu và trao đổi bằng tiếng Việt; UI dùng resource dịch, có tiếng Việt/English. Theo style hiện có trong mỗi ngôn ngữ.
- Điều tra lỗi bằng ca tái hiện, log và trạng thái thật. Kiểm chứng đường lỗi liên quan: mất mạng, hết phiên, bấm nhanh, hủy tác vụ, xoay máy, dữ liệu rỗng.
- Chỉ dùng bằng chứng đã có để báo hoàn thành. Build đạt khác với đã chạy trên Xiaomi; fake adapter khác với phát nhạc từ nguồn thật.
- Giữ hành vi sản phẩm giữa debug và release; tách dữ liệu thử và định danh bản debug để bảo vệ bản đang dùng.
- Nhánh này chỉ chứa Android. Fetch/review rồi port chọn lọc theo `docs/UPSTREAM.md`; không merge mã Electron trở lại.
- Chỉ stage phần thuộc công việc; không xóa, stash hoặc ghi đè thay đổi của người khác. Commit/push khi nằm trong yêu cầu hiện hành; không tự phát hành APK hay tạo PR.
- Bảo vệ cookie, token, tài khoản, keystore và dữ liệu nghe nhạc; log đã lọc bí mật. Không mang cấu hình nội bộ từ repo tham khảo sang đây.
- Cập nhật mô tả hiện hành khi đổi hành vi/kiến trúc; ghi kết quả và phần chưa kiểm trong nhật ký. Chỉ ghi bài học đã có bằng chứng, không bịa lịch sử lỗi.

## Skills cục bộ

| Tình huống | Skill |
| --- | --- |
| Thiết kế/refactor logic và adapter | [pear-clean-architecture](.agents/skills/pear-clean-architecture/SKILL.md) |
| UI Android, cửa sổ, accessibility | [pear-android-ui](.agents/skills/pear-android-ui/SKILL.md) |
| Lỗi runtime, playback, kiểm thử Xiaomi | [pear-android-verify](.agents/skills/pear-android-verify/SKILL.md) |
| Đồng bộ upstream vào fork | [pear-upstream-sync](.agents/skills/pear-upstream-sync/SKILL.md) |

Nguồn chuẩn của skill ở `.agents/skills/`; `.claude/skills/` chỉ dẫn tới nguồn chuẩn. Rules của Claude dẫn về các tài liệu chung, không duy trì hai bộ luật khác nhau.

<!-- CODEGRAPH_START -->
## CodeGraph

Nếu repo có `.codegraph/`, dùng `codegraph_explore` với `projectPath` của repo hoặc `codegraph explore "<câu hỏi hoặc symbol>"` trước grep/find/đọc mã để định vị và hiểu code. Nếu không có `.codegraph/`, dùng `rg` và đọc file bình thường. Không tự tạo index; việc index do chủ dự án quyết định.
<!-- CODEGRAPH_END -->
