# Upstream cho nhánh Android thuần

## Mốc đối chiếu

- Repo nguồn: https://github.com/pear-devs/pear-desktop; remote upstream.
- Baseline kiểm kê: 5ef196ff050c. Fetch ngày 18/12/2026 trả về cùng commit. Đã đối chiếu album-actions/index.tsx, album-color-theme/index.ts, synced-lyrics/renderer/components/SyncedLine.tsx và custom-output-device/index.ts với Compose, Room và bộ chọn âm thanh hệ thống. Đợt sau cùng ngày đọc equalizer, audio-compressor.ts, sponsorblock và quality-changer; đã đọc nhưng chưa port crossfade, clock và skip-disliked-songs. Bảng parity ghi phần còn lệch của từng plugin.
- Mốc fork trước dọn: c205d61a; backup/android-before-native-c205d61a.
- Baseline không chứng nhận mọi tính năng đã port. Ghi commit/phạm vi đã review, đã chuyển và còn lệch sau mỗi đợt; chỉ đổi mốc chung khi đã xử lý hoặc ghi nhận hết phạm vi đợt đó.

## Thuật toán đã chuyển

| Android | Nguồn tại baseline | Khác biệt có chủ đích |
| --- | --- | --- |
| core/domain/.../VolumeCurve.kt | [exponential-volume](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/exponential-volume/index.ts) | Giữ lũy thừa ba/inverse, bỏ DOM patch; Media3 controller áp dụng một lần cho volume app, có slider 1% |
| core/data/.../LrcLyricsParser.kt | [LRC parser](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/synced-lyrics/parsers/lrc.ts) | Duration cuối null thay Infinity; giữ Unicode/dấu câu karaoke; offset cho cả words/duration; timestamp có thể không fraction |
| core/domain/.../SkipSegments.kt | [sponsorblock segments.ts](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/sponsorblock/segments.ts) và test | Mili giây thay giây; bỏ đoạn rỗng/ngược; không sửa mảng đầu vào. Adapter dùng endpoint hash-prefix thay videoID trong URL |
| core/playback/.../AudioEffects.kt | [equalizer presets.ts](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/equalizer/presets.ts), [audio-compressor.ts](https://github.com/pear-devs/pear-desktop/blob/5ef196ff050c/src/plugins/audio-compressor.ts) | Giữ tham số; biquad theo công thức lowshelf Web Audio (Q không dùng). Compressor là bản xấp xỉ knee bậc hai + makeup (1/curve(0))^0.6, không lookahead như Chromium. Hai hiệu ứng nối tiếp, có soft clip, thay vì nối song song với đường gốc như đồ thị desktop |

Chưa port toàn bộ plugin/provider/UI. Giữ [license MIT gốc](../LICENSES/Pear-Desktop-MIT.txt) và attribution trong source. App kết hợp hiện dùng GPL-3.0-or-later, xem [NOTICE.md](../NOTICE.md).

Nguồn audio hiện dùng [NewPipeExtractor v0.27.1](https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1), pin trong version catalog; catalog search là adapter OkHttp riêng. Chủ dự án đã cho phép hướng GPL. Khi nâng extractor cần đọc thay đổi upstream, kiểm desugaring/R8 và chạy probe audio cùng kiểm Media3; không nâng tự động chỉ vì có tag mới.

## Xem cập nhật

```powershell
git fetch upstream --prune
git log --oneline 5ef196ff050c..upstream/master -- src/plugins src/providers
git diff 5ef196ff050c upstream/master -- src/plugins/synced-lyrics
git show upstream/master:src/plugins/synced-lyrics/parsers/lrc.ts
```

Lệnh đọc lịch sử không tạo lại source desktop. Dùng mốc review mới hơn sau khi đã ghi nhận.

## Port

1. Đọc hành vi và phụ thuộc, phân biệt lỗi nguồn/provider với UI desktop.
2. Chuyển vào domain/data/playback theo trách nhiệm; không đưa DOM hoặc Android SDK vào domain.
3. Đối chiếu dữ liệu kỳ vọng và test phù hợp; không tự tuyên bố hai implementation tương đương.
4. Cập nhật [parity](FEATURE_PARITY.md) và [nhật ký](DEVELOPMENT_LOG.md), ghi phần chưa port.

Không merge/cherry-pick commit desktop vào Android; có thể kéo Electron/package.json/workflow trở lại hoặc gây modify/delete conflict. Merge thay đổi Android từ nhánh riêng của fork vẫn được khi đã review.
