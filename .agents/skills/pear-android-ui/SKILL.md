---
name: pear-android-ui
description: Xây dựng hoặc review giao diện Android của Pear theo cửa sổ, hướng màn hình, accessibility và trải nghiệm nghe nhạc trên Xiaomi.
---

# UI Android thích ứng

Đọc [DESIGN.md](../../../DESIGN.md) và hồ sơ thiết bị trong [PRODUCT.md](../../../PRODUCT.md). Dùng quy tắc Android cho phần Android; không đưa class CSS, React hook hoặc token Viettel vào Compose.

1. Xác định màn, hành động chính và state thật mà người dùng cần thấy. Theo dấu UiState tới domain; xử lý trạng thái thiếu/lỗi ở đúng lớp.
2. Thiết kế layout theo chiều rộng/chiều cao cửa sổ và insets; giữ state khi dọc/ngang hoặc split-screen thay đổi. Dùng primitive/token chung, text resources và semantics.
3. Kiểm mini player/Now Playing/queue cùng nguồn playback; animation, scroll và progress không dựng lại toàn màn hoặc tạo engine thứ hai.
4. Review loading/empty/offline/auth/error/success theo phạm vi; chữ lớn, TalkBack, hit target, text dài và artwork thiếu. Giữ khả năng phục hồi và không báo thành công giả.
5. Thao tác thật trên kích thước bị ảnh hưởng, lưu ảnh/quay đã lọc dữ liệu riêng. Nếu chưa có máy Xiaomi, ghi rõ chỉ test emulator/preview.

Khi review, nêu vấn đề có vị trí file, tác động người dùng, điều kiện tái hiện và cách kiểm. Khi triển khai, ghi bằng chứng cùng phần chưa kiểm theo [TESTING.md](../../../docs/TESTING.md); không dùng screenshot mock làm bằng chứng tích hợp nguồn nhạc.
