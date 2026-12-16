# Nguồn tham khảo và cách điều chỉnh

Ngày 16/12/2026. Chủ dự án yêu cầu lấy các hướng dẫn phù hợp từ OpenWorkVAI/MyAgents. Bộ này được biên soạn lại cho Pear Android, không chép nguyên cấu hình hoặc quy tắc sản phẩm khác.

## Nguồn đã đọc trên laptop

| Nguồn | Phần được kế thừa/điều chỉnh |
| --- | --- |
| `D:/Development/OpenWorkVAI/AGENTS.md` | Tái sử dụng code, sửa nguyên nhân gốc, bằng chứng thực tế, UI mượt, quy tắc dữ liệu và bảo toàn thay đổi |
| `D:/Development/OpenWorkVAI/CLAUDE.md` | Thay đổi vừa đủ, mục tiêu kiểm chứng được; giảm yêu cầu hỏi lại khi không cần |
| `D:/Development/OpenWorkVAI/PRODUCT.md` | Cấu trúc tài liệu bối cảnh: nền tảng, người dùng, mục đích, ràng buộc và nguyên tắc |
| `D:/Development/OpenWorkVAI/DESIGN.md` | Trạng thái thật, progressive disclosure, một trọng tâm, token, phục hồi lỗi và bằng chứng UI |
| `D:/Development/OpenWorkVAI/.agents/skills/web-design-guidelines/SKILL.md` | Quy trình review theo phạm vi và findings có vị trí; chuyển sang Android adaptive UI |
| `D:/Development/OpenWorkVAI/.agents/skills/electron-development/SKILL.md` | Xác định rõ giới hạn desktop/mobile; không dùng skill Electron để hướng dẫn Android |
| `D:/Development/MyAgents/MyAgentAndroid/CLAUDE.md` | Nhật ký và bài học nằm trong repo; một nguồn tài liệu cho mỗi chủ đề |
| `D:/Development/MyAgents/MyAgentAndroid/docs/README.md` | Mục lục có điều kiện đọc, liên kết giữa tài liệu |
| `D:/Development/MyAgents/MyAgentAndroid/docs/02-DESIGN-SYSTEM.md` | Token, shell điều hướng và component nhất quán; đổi sang app nhạc, hỗ trợ light/dark |
| `D:/Development/MyAgents/MyAgentAndroid/docs/14-BAI-HOC-KINH-NGHIEM.md` | Async test chờ điều kiện, debug/release khác nhau, kiểm chứng trung thực và state tập trung |
| Skills hệ thống `writing-for-agents`, `codebase-design`, `skill-creator` | Tài liệu ngắn có pointer đúng tình huống; module có interface rõ; skill có scope và frontmatter |

Các đường dẫn trên chỉ là provenance, không phải dependency runtime. Repo mới hoạt động độc lập, không cần các thư mục tham khảo tồn tại trên máy khác. Không dùng cấu hình máy/emulator của nguồn như bằng chứng cho fork này.

## Những phần không mang sang

- Viettel branding, SSO/OTP, model AI nội bộ, endpoint/host, dữ liệu và danh tính công ty.
- Luật iOS/Xcode, quản lý 10 phiên bản sản phẩm, thao tác chat/Office/OnlyOffice.
- Turborepo, React/shadcn, hook/plugin của OpenWork và công cụ QA cổng riêng: chưa phù hợp stack Android dự kiến.
- Mật khẩu, cookie, token, `.env`, MCP server config, Claude settings hoặc hook của máy cá nhân.
- Yêu cầu tự commit/push mọi lần, gửi PR, hoặc duy trì `main`: thay bằng lựa chọn nhánh của chủ dự án và phạm vi yêu cầu hiện hành. Quyết định mới nhất: phát triển trên `android` được tạo từ `master` của fork.
- Ràng buộc chỉ light mode, màu Viettel, cỡ chữ desktop 13px và đường dẫn component không có ở Pear.

## Cách tổ chức tương thích nhiều agent

`AGENTS.md` là nguồn quy tắc chung; `CLAUDE.md` import và dẫn tới nó. Tài liệu sản phẩm/thiết kế/kiến trúc có nguồn riêng; `.claude/rules/` chỉ định điều kiện đọc. Skills chuẩn ở `.agents/skills/`; entrypoint `.claude/skills/` dẫn tới cùng nội dung bằng link tương đối, không yêu cầu symlink Windows hoặc quyền quản trị.

Các quy tắc kiến trúc mới chỉ là tài liệu cho đến khi Android project có dependency graph, compile và tests kiểm chứng chúng. Không báo "đã áp dụng Clean Architecture vào mã Android" khi chưa tạo project.

## Sau khi tách Android thuần

Gradle ở root, Electron và công cụ desktop đã bỏ. Nhận upstream bằng fetch/review/port chọn lọc để không đưa desktop trở lại. Rule paths Claude áp dụng app/core/Gradle. License giữ nguyên; danh mục tính năng trỏ URL commit cố định thay vì thư mục đã xóa.
