---
name: pear-upstream-sync
description: Review cập nhật pear-devs và port chọn lọc hành vi sang Kotlin trên nhánh android thuần, giữ mốc nguồn và kiểm chứng từng tính năng.
---

# Nhận cải tiến upstream

Đọc [UPSTREAM.md](../../../docs/UPSTREAM.md) và [quy trình](../../../docs/QUY_TRINH_PHAT_TRIEN.md). Nhánh Android đã bỏ Electron, cần port hành vi thay vì đồng bộ nguyên cây desktop.

1. Xác minh repo/nhánh/remote/working tree và mốc đã review. Fetch để đọc thay đổi; giữ nguyên công việc chưa lưu.
2. So commit/diff giữa mốc nguồn và upstream/master; xác định tính năng, thuật toán, format/provider và contract bị đổi.
3. Khi được yêu cầu port, sửa module Kotlin phù hợp, giữ attribution và ghi khác biệt. Không merge/cherry-pick source Electron hoặc restore src/assets/package.json vào Android.
4. Chạy architecture check và test hành vi; cập nhật [parity](../../../docs/FEATURE_PARITY.md), mốc review và phần còn lệch trong nhật ký.
5. Chỉ commit/push/phát hành theo yêu cầu hiện hành; không tạo PR về upstream mặc định.

Hoàn tất khi báo được đã review/port/kiểm phần nào, commit nguồn nào và còn lệch gì. Mốc review không phải chứng nhận mọi feature đã port.
