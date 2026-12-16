# Quy trình code trên nhánh android và lấy cập nhật upstream

## Mô hình của dự án

Bạn sở hữu fork và phát triển trực tiếp trên nhánh dài hạn `android`, được tạo từ `master` của fork cùng bộ tài liệu đã chuẩn bị. Không cần tạo thêm nhánh tính năng hoặc Pull Request để đưa code của mình lên fork. Repo gốc là nguồn tham khảo và cập nhật, không phải nơi bắt buộc gửi thay đổi.

| Vị trí | Ý nghĩa |
| --- | --- |
| `D:\Development\pear-desktop` | Bản làm việc trên laptop |
| `origin` | `https://github.com/hm4uc/pear-desktop.git` — nơi push code của bạn |
| `upstream` | `https://github.com/pear-devs/pear-desktop.git` — nơi fetch code gốc |
| `master` | Nhánh nền của fork, nơi tạo nhánh Android ban đầu |
| `android` | Nhánh phát triển app Android và tài liệu tương ứng |

`upstream/master` là bản tham chiếu cục bộ, chỉ thay đổi khi fetch. Fetch chỉ tải lịch sử, chưa sửa file đang làm. Merge mới kết hợp code của họ vào `android` của bạn. Push `origin android` đưa kết quả lên nhánh Android trong fork của bạn. Không cần cập nhật `master` trước khi merge trực tiếp `upstream/master` vào `android`.

## 1. Bắt đầu một phiên làm việc

Chạy từng bước; nếu một lệnh lỗi thì xử lý trước khi chạy bước phụ thuộc. Lần đầu khi `origin/android` chưa tồn tại, bỏ qua dòng `pull`; lần push đầu ở phần 2 sẽ tạo nhánh remote và thiết lập tracking.

```powershell
cd D:\Development\pear-desktop
git status
git switch android
git pull --ff-only origin android
```

Nếu đang có thay đổi chưa commit, hoàn tất/commit phần cần giữ trước khi đổi nhánh hoặc đồng bộ. Nếu `pull --ff-only` báo phân kỳ, xem `git log --oneline --graph --all -20`, rồi kết hợp các commit của chính bạn bằng merge; không force push để bỏ qua vấn đề.

Đọc [phạm vi](../PRODUCT.md), [kiến trúc](ARCHITECTURE.md), [thiết kế](../DESIGN.md) theo phần định sửa. Code và kiểm thử ngay trên `android`, chia công việc thành các commit nhỏ có thể hiểu và phục hồi.

## 2. Lưu thay đổi lên fork

Trước tiên chạy kiểm tra phù hợp với phần đã sửa, xem [TESTING.md](TESTING.md).

```powershell
git status
git diff
git add -p
```

`git add -p` dùng cho file đã được Git theo dõi. Với file mới, thêm đúng đường dẫn bằng `git add path/to/file`; xem kỹ trước khi dùng `git add .` vì có thể đưa cả file riêng tư hoặc thay đổi không liên quan vào commit.

```powershell
git diff --cached
git commit -m "feat(android): describe the completed change"
git push -u origin android
```

Thay nội dung commit bằng mô tả thật. Lần đầu dùng `-u` để tạo `origin/android` và thiết lập tracking; các lần sau dùng `git push origin android`. Không cần PR, cũng không cần push sang `upstream`. Trong phiên trợ lý, lệnh commit/push chỉ chạy khi thuộc yêu cầu hiện hành; tài liệu hướng dẫn không tự tạo quyền phát hành hoặc gửi code.

## 3. Xem upstream có gì mới

Định kỳ hoặc trước một thay đổi lớn:

```powershell
git fetch upstream --prune
git log --oneline android..upstream/master
git diff --stat android...upstream/master
```

- Log cho biết các commit của upstream chưa nằm trong lịch sử `android`.
- Diff ba dấu chấm cho biết upstream thay đổi gì từ tổ tiên chung, để tránh nhầm với phần Android riêng của bạn.
- Đọc phần liên quan trước khi nhận: thuật toán, nguồn nhạc, lỗi playback, thư viện, cấu hình build và license.

## 4. Nhận cập nhật và giữ phần code của bạn

Điều kiện: đang ở `android`, `git status --porcelain` không có output. Nếu còn file chưa commit, lưu phần cần giữ vào commit trước. Không tự stash hoặc reset công việc đang dở.

Tạo một nhánh backup chỉ để giữ mốc trước merge; bạn vẫn tiếp tục code trên `android`:

```powershell
$backupBranch = "backup/pre-upstream-$(Get-Date -Format yyyyMMdd-HHmmss)"
git branch $backupBranch
git merge --no-ff --no-commit upstream/master
```

Nếu Git báo đã cập nhật hết thì không cần tạo merge commit. Nếu có cập nhật, dừng để review trước khi commit. `--no-commit` cho phép xem kết quả; `--no-ff` giữ mốc merge rõ khi thật sự có thay đổi.

```powershell
git status
git diff --cached --stat
git diff --cached
```

Đọc cả thay đổi chưa stage nếu bạn vừa sửa kết quả merge. Kiểm tra các đường cập nhật, repo phát hành, lockfile, permission và các hướng dẫn agent mới từ upstream. Hướng dẫn của fork phải tiếp tục phản ánh mục tiêu Android và workflow nhánh `android` của chủ dự án.

Sau khi giải quyết conflict và kiểm thử thành công:

```powershell
git commit -m "chore(android): merge upstream master"
git push origin android
```

Không chạy `git merge --ff-only upstream/master` cho quy trình này: khi nhánh Android đã có commit riêng, hai phía thường phân kỳ và cần một merge thực sự. Không rebase `android` đã push, không force push và không reset fork về upstream.

## 5. Nếu có conflict

`git status` chỉ ra file cần xử lý. Trong marker thông thường:

```text
<<<<<<< HEAD
Phần ở android của bạn
=======
Phần đến từ upstream
>>>>>>> upstream/master
```

Đọc ý nghĩa của cả hai phía, kết hợp hành vi cần giữ, xóa marker rồi `git add path/to/resolved-file`. Không chọn toàn bộ "ours"/"theirs" cho cả repo: có thể làm mất cải tiến upstream hoặc phần Android.

Lockfile phải khớp manifest và phiên bản package manager của dự án. Nếu thay dependency, giải quyết manifest trước, tạo lại lockfile bằng đúng công cụ và kiểm tra diff; không xóa lockfile để né conflict.

Sau khi không còn file unmerged, chạy các kiểm tra trong [TESTING.md](TESTING.md), đặc biệt adapter liên quan tới thay đổi nguồn nhạc và phần Electron nếu đã nhận code của nó.

Nếu merge còn đang diễn ra và muốn quay về mốc trước merge:

```powershell
git merge --abort
```

Lệnh này dùng trước khi tạo merge commit. Vì bắt đầu từ working tree sạch, bạn không phải trộn công việc chưa commit vào việc hủy merge. Giữ nhánh backup cho đến khi đã kiểm chứng.

Nếu merge đã commit/push, xem lịch sử và dùng commit sửa hoặc revert merge phù hợp thay vì viết lại lịch sử `android`. Xác định đúng commit và parent trước khi revert; không dùng một hash ví dụ rồi chạy máy móc.

## 6. Nếu chỉ cần một bản sửa upstream

Luồng mặc định vẫn là merge toàn bộ upstream theo đợt. Có thể cherry-pick một commit độc lập khi có lý do trì hoãn phần còn lại, nhưng phải đọc các phụ thuộc của commit và kiểm chứng. Ghi commit nguồn và phần đã port trong nhật ký; lần merge sau có thể phải xử lý lại thay đổi tương tự.

## 7. Vì sao merge chưa cập nhật Android tự động?

Mã upstream hiện là TypeScript/Electron. Hướng Android dự kiến là Kotlin/native, nên merge thường cập nhật phần desktop gốc. Ví dụ họ sửa thuật toán lời bài hát: bạn nhận bản sửa vào TypeScript, rồi chuyển hành vi tương ứng sang adapter/use case Kotlin và kiểm bằng cùng dữ liệu kỳ vọng.

Vì vậy sau mỗi đợt lấy upstream:

1. Xem thay đổi có tác động tới dòng nào trong [FEATURE_PARITY.md](FEATURE_PARITY.md).
2. Cập nhật phiên bản/commit nguồn của phần Android bị ảnh hưởng.
3. Port phần liên quan; nếu chưa port, ghi đang lệch thay vì báo đã đồng bộ.
4. Chạy kiểm thử và ghi bằng chứng trong [nhật ký](DEVELOPMENT_LOG.md).

## 8. Bắt đầu chạy code hiện tại

Hiện tại đây vẫn là project Electron. Xem `package.json` để lấy yêu cầu và script hiện hành. Tại lúc viết tài liệu: Node >=22, pnpm >=12; CI upstream dùng Node 24.

Nếu máy đang dùng pnpm 11, có thể chạy pnpm 12 riêng cho từng lệnh:

```powershell
npx --yes pnpm@12 install --frozen-lockfile
npx --yes pnpm@12 dev
```

Các lệnh này chạy bản desktop, không tạo APK Android. Project Android sẽ nằm ở `android/` theo kiến trúc dự kiến; chỉ chạy lệnh Gradle sau khi project và wrapper đã thực sự được tạo.

## 9. Phát hành bản cá nhân

Commit/push khác với phát hành. Trước APK đầu tiên, chốt applicationId, versionCode, signing, nơi lưu keystore và đích update thuộc fork. Keystore/token nằm ngoài Git. Giữ license và notices của mã tái sử dụng.

Workflow upstream hiện có bước release được giới hạn theo repo gốc; không coi việc push fork là đã có pipeline Android. Khi dựng pipeline riêng phải kiểm đích publish và artifact, không bỏ chốt repo một cách máy móc. Bản cài của fork không được tự nhận bản update của upstream rồi ghi đè phần tùy biến.

Tham khảo GitHub: [đồng bộ fork](https://docs.github.com/en/pull-requests/how-tos/work-with-forks/syncing-a-fork). Quy trình merge ở trên được chọn để giữ lịch sử phát triển riêng của fork.
