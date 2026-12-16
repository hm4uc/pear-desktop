---
name: pear-android-verify
description: Chẩn đoán lỗi hoặc kiểm chứng playback, lifecycle, data adapter và bản Android trên Xiaomi; phân biệt test JVM, emulator, máy thật và release.
---

# Chẩn đoán và kiểm chứng Android

Đọc [TESTING.md](../../../docs/TESTING.md), rồi phần liên quan trong [kiến trúc](../../../docs/ARCHITECTURE.md). Kiểm project/wrapper/task thật trước khi chạy lệnh mẫu; hiện trạng có thể chỉ là repo Electron.

1. Chốt hành vi kỳ vọng và ca tái hiện, lấy log/state đã lọc token. Phân biệt lỗi nguồn, policy domain, adapter, UI và giới hạn hệ thống; không sửa theo phỏng đoán từ một ảnh.
2. Chọn mức kiểm phù hợp: JVM cho policy, contract/integration cho adapter, thao tác runtime cho media/lifecycle/UI. Test async chờ điều kiện với hạn trần; tách clock/scheduler khi cần.
3. Kiểm case lỗi liên quan và regression của caller dùng chung. Với nền/màn khóa, ghi model, Android và HyperOS/MIUI; kiểm điều kiện pin mặc định trước khi đề xuất đổi setting.
4. Với release, kiểm merged manifest, dependency debug-only, R8, signature/applicationId và đường nâng cấp. Chỉ build/phân phối bản phát hành khi thuộc yêu cầu; giữ secrets ngoài repo.
5. Ghi kết quả thật trong [nhật ký](../../../docs/DEVELOPMENT_LOG.md), cập nhật [parity](../../../docs/FEATURE_PARITY.md); nếu có bài học có bằng chứng thì thêm vào [bài học](../../../docs/LESSONS_LEARNED.md).

Kết quả phải phân biệt rõ: static/compile, test tự động, emulator, Xiaomi thật, nguồn nhạc thật và variant release. Có blocker thì nêu bước cụ thể, dữ kiện đã thu và phần chưa thể kết luận.
