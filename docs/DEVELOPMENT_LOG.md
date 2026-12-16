# Nhật ký phát triển

Mục mới nhất ở trên. Mỗi mục ngắn, đủ truy lại quyết định và kiểm chứng; mô tả hiện hành vẫn nằm trong tài liệu chuyên đề.

## 16/12/2026 — Tách nhánh android và bổ sung chuẩn CLAUDE.md

- Yêu cầu: tạo nhánh `android` từ `master` của fork, giữ bộ tài liệu hiện có và thêm nguyên văn bốn nhóm hướng dẫn hành vi do chủ dự án cung cấp.
- Thực hiện: tạo và chuyển sang `android` tại commit `dfd27cf1`; giữ các chỉ dẫn riêng của Pear dưới nội dung chuẩn trong `CLAUDE.md`.
- Đồng bộ tài liệu: chuyển nhánh làm việc sang `android`; nguồn nhận cập nhật vẫn là `upstream/master`. `master` tiếp tục là nhánh nền của fork. Mục khởi tạo bên dưới giữ quyết định lịch sử lúc đó.
- Kiểm chứng: kiểm tra điểm tách nhánh, diff, liên kết tài liệu và frontmatter của các skill đồng bộ đã sửa; không cần build app cho thay đổi tài liệu.
- Giới hạn: chưa scaffold Android, commit hoặc push các thay đổi của đợt này.

## 16/12/2026 — Khởi tạo bộ hướng dẫn Android

- Yêu cầu: phát triển riêng trên `master` của `hm4uc/pear-desktop`, nhận cập nhật upstream, mục tiêu app Android đầy đủ tính năng theo Clean Architecture.
- Thiết bị: ưu tiên Xiaomi, cả dọc/ngang; chưa xác định model hoặc Android/HyperOS/MIUI cụ thể.
- Baseline: `5ef196ff050c`; mã upstream hiện là Electron/TypeScript. Đã có remote `origin` và `upstream`.
- Thay đổi: thêm hướng dẫn agent, sản phẩm, UI, kiến trúc dự kiến, quy trình Git, kiểm thử, bảng parity và skills cục bộ; bổ sung lối vào tài liệu fork ở đầu README upstream. Tham khảo và điều chỉnh OpenWorkVAI/MyAgents theo [ghi chú](ADAPTATION_NOTES.md).
- Giới hạn: chưa scaffold Android, cài dependencies, build APK hoặc kiểm chứng playback trên Xiaomi. adb chưa thấy thiết bị khi khảo sát.
- Kiểm chứng bộ tài liệu: 22 file Markdown mới đạt kiểm tra liên kết tương đối (115 link), UTF-8, newline và whitespace; bảng đối chiếu đủ 40 plugin tính năng (không tính `utils`). Cả 4 skill chuẩn và 4 entrypoint Claude đạt `quick_validate.py` của skill-creator. Các link mới ở đầu README được kiểm riêng; `git diff --check` đạt.
- Tiếp theo: chốt hồ sơ thiết bị, chạy spike nguồn nhạc/đăng nhập/playback thật, rồi tạo Android project theo kết quả.

## Mẫu cho lần sau

Sao chép cấu trúc này thành một mục ngày + tiêu đề cụ thể, không giữ dòng mẫu như một kết quả đã làm:

```text
Yêu cầu/triệu chứng:
Nguyên nhân hoặc quyết định và bằng chứng:
Phạm vi/file/commit liên quan:
Thay đổi:
Kiểm chứng đã chạy + kết quả + môi trường:
Chưa kiểm/giới hạn:
Việc còn mở và upstream port nếu có:
```
