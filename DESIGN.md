# Thiết kế giao diện Android

Phạm vi: giao diện Android trong `app/`; nhánh này không còn mã Electron. Bối cảnh và thiết bị: [PRODUCT.md](PRODUCT.md). Bố cục theo cách YouTube Music tổ chức nội dung, giữ tên và nhận diện Pear, không dùng logo hay tài sản của YouTube. Có Trang chủ, Khám phá, Thư viện; Tìm kiếm và Cài đặt mở từ thanh trên; trang album, nghệ sĩ, playlist; mini player, Now Playing toàn màn, tiếp theo/lời/liên quan và menu bài hát. Tất cả dùng cùng phiên phát.

## Ưu tiên trải nghiệm

- Mỗi màn có một hành động chính dễ nhận ra. Phát/tạm dừng, trạng thái hiện tại và bài đang nghe luôn nhất quán.
- Dùng primitive và design token chung, không dựng lại hành vi focus, semantics, sheet hoặc navigation đã có trong thư viện phù hợp.
- Hiện dữ liệu và trạng thái thực; phần kỹ thuật nằm sau mục chẩn đoán. Tên nút mô tả kết quả, lỗi có bước khôi phục.
- Giữ nội dung và vị trí cuộn trong lúc tải lại; phản hồi thao tác ngay bằng trạng thái pending khi cần, không báo thành công trước kết quả.
- Thao tác sửa thư viện/hàng đợi có hoàn tác khi khả thi. Xác nhận cho thao tác xóa dữ liệu không thể phục hồi.

## Shell và điều hướng

| Không gian cửa sổ | Bố cục |
| --- | --- |
| Hẹp | Bottom navigation ba tab; mini player nằm trên navigation; Now Playing toàn màn, bìa ở trên và điều khiển ở dưới |
| Rộng (từ 600dp) | Navigation rail; Now Playing đặt bìa và điều khiển cạnh nhau khi cửa sổ ngang |
| Chiều cao dưới 280dp | Mini player một dòng; Now Playing đưa hàng phát/tạm dừng lên đầu; thanh trên và hàng chip cuộn cùng nội dung |
| Split-screen, thay đổi kích thước | Chuyển layout theo cửa sổ khả dụng, giữ bài phát, hàng đợi và trạng thái màn |

Quyết định theo window size class và chiều cao thực tế, không theo tên hãng/model hay pixel vật lý. Dọc không đồng nghĩa luôn hẹp; ngang không đồng nghĩa luôn tablet. Xử lý system bars, cutout, bàn phím, gesture insets và display scaling.

Redmi Note 11S là máy tham chiếu; không khóa kích thước hoặc orientation theo model. Trình tự Back: đóng lớp phủ (menu, sheet, Now Playing) → đóng trang đang chồng (tìm kiếm, cài đặt, album/nghệ sĩ) → về Trang chủ → Back hệ thống; không tạo player thứ hai khi mở Now Playing. Khi font scale vượt 130%, navigation dùng icon có tên trợ năng; nhãn tab của player xuống dòng thay vì bị cắt; khi bàn phím mở, mini player và bottom bar ẩn.

Cài đặt chia nhóm như YouTube Music: Phát lại, Hiệu ứng âm thanh, Tải xuống, Giao diện, Giới thiệu; mỗi hàng có tên và mô tả ngắn, công tắc ở cuối. Hiệu ứng âm thanh cũng có trong bảng Âm thanh của Now Playing và dùng chung một trạng thái đã lưu. Nút danh mục ở Khám phá hiện icon và vạch màu do nguồn cung cấp. Kệ Nghe lại ở Trang chủ chỉ cập nhật khi trang được tải/làm mới, không chèn vào đầu danh sách lúc người dùng vừa chọn bài.

Trang album/playlist dùng màu ảnh bìa và chuyển sang bố cục bìa bên trái khi vùng nội dung rộng từ 520dp. Nút trái tim tác động đến các bài trong thư viện trên thiết bị. Với danh sách còn trang tiếp theo, tải hết các trang để hiện nút. Bảng lời cho bật mốc thời gian, hiển thị đoạn nhạc dạo và nhấn mạnh từ đang hát nếu nguồn có thời điểm từng từ.

## Design system

- Token ngữ nghĩa tập trung ở `designsystem/PearTheme.kt`: nền gần đen, chữ trắng, nút chính trắng, đỏ chỉ cho tiến trình phát; có light/dark, mặc định tối. Không dùng dynamic color. Now Playing nhuốm màu chủ đạo của bìa. Component không tự chọn màu rải rác.
- Spacing theo thang dp thống nhất (4, 8, 12, 16, 24, 32 là điểm khởi đầu), chữ dùng sp và hỗ trợ font scale hệ thống.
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
