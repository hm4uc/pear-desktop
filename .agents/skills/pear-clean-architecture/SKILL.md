---
name: pear-clean-architecture
description: Thiết kế hoặc refactor logic, repository và playback adapter Android trong fork Pear; kiểm chiều phụ thuộc và quyền sở hữu state.
---

# Thiết kế module Android

Đọc [kiến trúc](../../../docs/ARCHITECTURE.md) và [phạm vi sản phẩm](../../../PRODUCT.md). Project Android ở root có năm module: app/domain/data/playback/storage. Kiểm dependency đang có; không mang source Electron vào nhánh này.

1. Theo dấu caller và nơi sở hữu state của hành vi đang đổi; dùng CodeGraph nếu repo có index. Xác định input, invariant, lỗi, cancellation và output người dùng quan sát được.
2. Đặt policy/model/port nghiệp vụ trong domain; để SDK/network/storage/player ở adapter. Tạo dependency ở composition root, truyền qua interface đủ nhỏ. Lớp thuần không cần interface chỉ để có thêm lớp.
3. Với playback, bảo đảm UI, notification và media keys dùng cùng owner. Contract không trả Media3/Android/HTTP types vào domain. Với port thuật toán, ghi file/commit nguồn và dữ liệu kỳ vọng đã lọc secrets.
4. Thực hiện lát cắt xuyên UI → domain → adapter có hành vi thật; port phần liên quan sang Kotlin theo contract đã kiểm. Tái sử dụng module có trách nhiệm phù hợp; chỉ tách thêm khi làm giảm tri thức rải rác ở caller.
5. Chạy verifyArchitecture, compile domain và test qua interface; thêm integration test cho I/O được đổi. Đối chiếu [bảng parity](../../../docs/FEATURE_PARITY.md).

Hoàn tất khi giải thích được ai sở hữu state, dependency hướng nào, lỗi đi đâu, và test nào chứng minh hành vi. Cập nhật mô tả kiến trúc nếu cấu trúc đổi; báo rõ phần mới là thiết kế hay đã chạy.
