# Quy trình nhánh android

## Repo và nhánh

| Vị trí | Mục đích |
| --- | --- |
| D:\Development\pear-desktop | Android project ở root |
| origin | https://github.com/hm4uc/pear-desktop.git — fork của bạn |
| upstream | https://github.com/pear-devs/pear-desktop.git — nguồn tham khảo |
| android | Nhánh phát triển Android hằng ngày |
| master | Giữ mã desktop/nền fork |

Android đã bỏ desktop nên nhận cải tiến bằng fetch + port chọn lọc. Merge toàn bộ upstream có thể gây modify/delete conflict hoặc kéo desktop trở lại. Quyết định này thay quy trình merge trực tiếp trước khi dọn repo.

## Bắt đầu

```powershell
cd D:\Development\pear-desktop
git status
git switch android
git pull --ff-only origin android
```

Giữ thay đổi chưa commit trước khi đổi nhánh. Nếu pull báo phân kỳ, xem lịch sử và kết hợp các commit Android của chính bạn; không reset/force push để bỏ qua.

Đọc [sản phẩm](../PRODUCT.md), [kiến trúc](ARCHITECTURE.md), [thiết kế](../DESIGN.md) theo phần định sửa.

## Code và kiểm thử

Mở root bằng Android Studio. Dùng wrapper, không cần pnpm/Node hoặc Gradle cài toàn cục.

```powershell
.\gradlew.bat verifyArchitecture :core:domain:test :core:data:test :app:lintDebug :app:assembleDebug
```

Chọn ca phù hợp ở [TESTING.md](TESTING.md). Compile/build khác với chạy nguồn nhạc thật hoặc kiểm Xiaomi.

## Lưu thay đổi

```powershell
git status
git diff
git add -p
```

File mới thêm bằng đường dẫn cụ thể. Đợt dọn repo có deletion được stage bởi Git, nên phải xem cả staged/unstaged trước commit, không bỏ quên sửa tài liệu.

```powershell
git diff --cached
git commit -m "feat(android): describe the completed change"
git push origin android
```

Không cần PR vào upstream. Trợ lý chỉ commit/push khi thuộc yêu cầu hiện hành; build để kiểm tra không tự tạo quyền phát hành/cài đè bản đang dùng.

## Nhận cải tiến nguồn

```powershell
git fetch upstream --prune
git log --oneline 5ef196ff050c..upstream/master -- src/plugins src/providers
git diff 5ef196ff050c upstream/master -- src/plugins/synced-lyrics
```

Thay baseline ví dụ bằng mốc đã review trong [UPSTREAM.md](UPSTREAM.md) khi mốc đó được cập nhật. Đọc diff ở remote ref, port thuật toán/contract sang Kotlin, thêm test và cập nhật [bảng tính năng](FEATURE_PARITY.md). Không merge/cherry-pick source Electron hoặc restore src/assets/package.json vào nhánh này.

## Khôi phục và phát hành

Mốc trước dọn: c205d61a, nhánh backup/android-before-native-c205d61a. Xem code cũ bằng git show; không reset nhánh đang làm để tra cứu.

Với commit đã push, dùng commit sửa/revert có chủ đích sau khi đọc lịch sử. Signing key, token, local SDK path nằm ngoài Git. Debug có appId riêng; release cần kiểm signing, R8, migration và runtime trước phân phối.
