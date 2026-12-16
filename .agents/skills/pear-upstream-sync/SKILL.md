---
name: pear-upstream-sync
description: Nhận cập nhật upstream/master của pear-devs vào nhánh android của fork hm4uc, xử lý conflict và theo dõi phần cần port mà không viết lại lịch sử.
---

# Đồng bộ fork phát triển riêng

Nguồn thao tác chuẩn: [QUY_TRINH_PHAT_TRIEN.md](../../../docs/QUY_TRINH_PHAT_TRIEN.md), đặc biệt phần 3–7. Fork này phát triển Android trên nhánh `android`, tạo từ `master`; merge `upstream/master` trực tiếp vào `android` khi cần. Không tự tạo PR sang repo gốc.

1. Xác minh repo, nhánh, working tree, origin và upstream. Có thay đổi chưa lưu thì giữ nguyên và hoàn tất phần được phép trước; không stash/reset tự động.
2. Fetch upstream, xem commit/diff và các dependency liên quan. Đánh giá ảnh hưởng desktop, Android, cấu hình build/release và tài liệu hướng dẫn.
3. Khi việc merge được yêu cầu, giữ mốc backup rồi merge có điểm review trước commit như tài liệu. Giải quyết conflict theo hành vi hai phía, bảo toàn tùy biến Android và lựa chọn của chủ dự án.
4. Chạy kiểm tra phù hợp. Merge chưa commit có thể abort nếu cần; merge đã push thì sửa/revert bằng commit sau khi xác định lịch sử, không force push.
5. Với Android native, so thay đổi nguồn TypeScript với [bảng parity](../../../docs/FEATURE_PARITY.md), port và kiểm chứng riêng; ghi commit nguồn và phần còn lệch trong nhật ký.

Phạm vi quyền lấy từ yêu cầu hiện hành: không hiểu “xem có cập nhật” thành quyền merge/push/phát hành. Skill mô tả quy trình, không tự mở rộng phạm vi. Hoàn tất khi báo được đã fetch/merge/port/kiểm/push đến bước nào và còn lệch gì.
