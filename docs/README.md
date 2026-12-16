# Tài liệu phát triển Pear Android

Bắt đầu từ [quy trình nhánh android và upstream](QUY_TRINH_PHAT_TRIEN.md). Đây là fork phát triển riêng; không mặc định gửi PR về repo gốc.

| Tài liệu | Dùng khi |
| --- | --- |
| [AGENTS.md](../AGENTS.md), [CLAUDE.md](../CLAUDE.md) | Agent bắt đầu công việc |
| [PRODUCT.md](../PRODUCT.md) | Phạm vi Android/Xiaomi và tiêu chí hoàn thành |
| [DESIGN.md](../DESIGN.md) | Giao diện, adaptive layout, accessibility |
| [QUY_TRINH_PHAT_TRIEN.md](QUY_TRINH_PHAT_TRIEN.md) | Code trên android, commit/push, merge upstream, xử lý conflict |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Clean Architecture, hướng phụ thuộc, tích hợp nguồn nhạc |
| [FEATURE_PARITY.md](FEATURE_PARITY.md) | Theo dõi tính năng cốt lõi và từng plugin upstream |
| [TESTING.md](TESTING.md) | Kiểm chứng domain, adapter, UI, Xiaomi, debug/release |
| [DEVELOPMENT_LOG.md](DEVELOPMENT_LOG.md) | Thay đổi, bằng chứng, việc còn mở |
| [LESSONS_LEARNED.md](LESSONS_LEARNED.md) | Bẫy có bằng chứng, kinh nghiệm áp dụng |
| [ADAPTATION_NOTES.md](ADAPTATION_NOTES.md) | Nguồn hướng dẫn đã tham khảo và cách điều chỉnh |

Skills chuẩn nằm trong [`.agents/skills/`](../.agents/skills/); entrypoint tương thích Claude ở [`.claude/skills/`](../.claude/skills/). Không cần sao chép thêm các cấu hình cá nhân hoặc skill dành cho sản phẩm khác.

Một chủ đề có một nguồn mô tả chuẩn. Khi thêm tài liệu, thêm vào bảng này; khi đổi hành vi, sửa mô tả hiện hành và ghi một mục nhật ký ngắn.
