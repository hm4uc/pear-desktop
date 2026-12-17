# Thiết kế giao diện Android

Phạm vi: giao diện Android trong `app/`; nhánh này không còn mã Electron. Bối cảnh và thiết bị: [PRODUCT.md](PRODUCT.md). Hiện có Tìm kiếm, Thư viện cục bộ, Tải xuống và Cài đặt; mini player, Now Playing, queue, lyrics và audio controls dùng cùng phiên phát. Navigation rail từ 600dp; từ 840dp bố trí nội dung và player cạnh nhau. Cửa sổ hẹp mở player bằng sheet, chiều cao thấp giảm artwork. Home/album/nghệ sĩ chưa triển khai.

## Ưu tiên trải nghiệm

- Mỗi màn có một hành động chính dễ nhận ra. Phát/tạm dừng, trạng thái hiện tại và bài đang nghe luôn nhất quán.
- Dùng primitive và design token chung, không dựng lại hành vi focus, semantics, sheet hoặc navigation đã có trong thư viện phù hợp.
- Hiện dữ liệu và trạng thái thực; phần kỹ thuật nằm sau mục chẩn đoán. Tên nút mô tả kết quả, lỗi có bước khôi phục.
- Giữ nội dung và vị trí cuộn trong lúc tải lại; phản hồi thao tác ngay bằng trạng thái pending khi cần, không báo thành công trước kết quả.
- Thao tác sửa thư viện/hàng đợi có hoàn tác khi khả thi. Xác nhận cho thao tác xóa dữ liệu không thể phục hồi.

## Shell và điều hướng

| Không gian cửa sổ | Bố cục |
| --- | --- |
| Hẹp | Bottom navigation, danh sách một pane, mini player nằm trên navigation; mở Now Playing toàn màn |
| Rộng | Navigation rail; có thể bố trí danh sách và chi tiết/Now Playing cạnh nhau |
| Ngang, chiều cao thấp | Ưu tiên nút phát và timeline; giảm artwork trước khi làm mất điều khiển |
| Split-screen, thay đổi kích thước | Chuyển layout theo cửa sổ khả dụng, giữ bài phát, hàng đợi và trạng thái màn |

Quyết định theo window size class và chiều cao thực tế, không theo tên hãng/model hay pixel vật lý. Dọc không đồng nghĩa luôn hẹp; ngang không đồng nghĩa luôn tablet. Xử lý system bars, cutout, bàn phím, gesture insets và display scaling.

Redmi Note 11S là máy tham chiếu; không khóa kích thước hoặc orientation theo model. Trình tự Back: đóng lớp phủ → về Tìm kiếm từ tab khác → hành vi Back hệ thống; không tạo player thứ hai khi mở Now Playing. Khi font scale vượt 130%, navigation dùng icon có tên trợ năng để tránh nhãn bị tách giữa từ; chữ nội dung tiếp tục theo font hệ thống và cuộn được.

## Design system

- Định nghĩa tập trung token ngữ nghĩa: background, surface, elevatedSurface, textPrimary, textSecondary, accent, border, error, success, focus; có light/dark. Component không tự chọn màu rải rác.
- Spacing theo thang dp thống nhất (4, 8, 12, 16, 24, 32 là điểm khởi đầu), chữ dùng sp và hỗ trợ font scale hệ thống. Chưa chốt màu thương hiệu mới.
- Vùng chạm tối thiểu 48dp theo quy ước dự án; icon có thể nhỏ hơn nhưng hit target và khoảng cách phải đủ. Seek bar không xung đột gesture quay lại của hệ thống.
- Text bài hát/nghệ sĩ dài được xử lý rõ bằng wrap hoặc ellipsis phù hợp; không marquee mặc định mọi hàng.
- Artwork có tỷ lệ và placeholder ổn định, resize/cache theo kích thước hiển thị; không decode ảnh full size cho từng hàng danh sách.
- Giữ tương phản đọc được ở cả hai theme và trên artwork đa màu; dùng scrim/token thích hợp thay vì đoán màu chữ.
- Dùng một bộ icon nhất quán; điều khiển chỉ có icon vẫn có content description và trạng thái cho TalkBack.
- Danh sách dùng stable key; tránh dựng lại cả màn theo mỗi tick playback. Chỉ vùng timeline/lời bài hát cần nhận cập nhật thường xuyên.

## Trạng thái bắt buộc khi có liên quan

| Trạng thái | Hành vi |
| --- | --- |
| Tải lần đầu | Placeholder đúng bố cục, không nhảy vị trí khi có dữ liệu |
| Tải lại | Giữ dữ liệu cũ với chỉ dấu phù hợp |
| Rỗng | Nêu điều kiện hiện tại và hành động tiếp theo |
| Offline | Giữ dữ liệu/cache hợp lệ; phân biệt bài có thể phát cục bộ |
| Hết phiên | Hướng dẫn đăng nhập lại; bảo toàn hàng đợi khi có thể |
| Không có quyền/không được hỗ trợ | Nêu lý do và cách xử lý nếu có; không giả lỗi kết nối |
| Lỗi | Thông báo dễ hiểu, thử lại/hủy; chẩn đoán đã lọc bí mật |
| Thành công | Trạng thái đúng với kết quả đã xác nhận |

## Chuyển động và nhập liệu

- Animation có vào/ra, hủy được, không cản điều khiển phát; tôn trọng thiết lập giảm/tắt animation.
- Dùng state transition nhất quán khi mở mini player, Now Playing, lyrics và queue; nội dung không nháy hoặc tự cuộn khi người dùng đang đọc.
- Search debounce và hủy request cũ; kết quả đến muộn không ghi đè truy vấn mới. Bàn phím không che điều khiển cần dùng.
- Hỗ trợ bàn phím/chuột trên tablet khi có; focus order và TalkBack đi theo thứ tự nhìn.
- UI strings nằm trong resources; thông báo dịch vụ được ánh xạ sang thông điệp ứng dụng, không hiện stack trace/cookie/token.

## Bằng chứng trước khi báo xong UI

Chụp màn hình hoặc quay ngắn trên các kích thước bị ảnh hưởng, gồm dọc/ngang và chữ lớn. Kiểm tra Back, insets, danh sách dài, offline/lỗi và thao tác thật. Đo startup, độ mượt, bộ nhớ khi vấn đề nằm ở hiệu năng; ghi thiết bị và số đo, không tự đặt kết quả.

Hướng dẫn chính thức tham khảo: [adaptive layouts](https://developer.android.com/develop/ui/compose/layouts/adaptive/get-started-with-adaptive-apps). Xem [kiểm thử](docs/TESTING.md) để chọn ma trận thực chạy.
