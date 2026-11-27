# Backlog cải thiện UI/UX

Tài liệu này gom các nhận xét thiết kế để triển khai theo một đợt, tránh sửa giao diện
manh mún. Các mục bên dưới mới là **ứng viên thiết kế**, chưa phải quyết định triển khai.

## Quy ước

- `P0`: ảnh hưởng trực tiếp đến việc tìm và chọn ghế.
- `P1`: cải thiện phân cấp thông tin và độ hoàn thiện.
- `P2`: tinh chỉnh thẩm mỹ sau khi bố cục đã ổn định.
- Chỉ chuyển một mục sang triển khai khi đã xác định hành vi ở portrait, landscape,
  light mode và dark mode.

## Nguồn tham khảo: phương án Claude

Ngày ghi nhận: 27/11/2026.

Ảnh tham khảo cho thấy bố cục ngang gồm một vùng sơ đồ lớn bên trái và bảng ghế đã
chọn cố định bên phải. Phần đáng học không nằm ở việc sao chép màu sắc hay kích thước,
mà ở cách phân cấp nội dung và giữ luồng ra quyết định luôn nhìn thấy.

### Những điểm đáng học

1. **Sơ đồ là nội dung chính**
   - Sơ đồ dùng gần như toàn bộ vùng trung tâm, không bị bọc trong nhiều lớp card.
   - Lối đi và ba cụm ghế được nhận biết ngay mà không cần đọc hướng dẫn.
   - Cách này phù hợp với mục tiêu xem tương quan ghế với màn hình.

2. **Màn hình có hình dạng mang tính không gian**
   - Đường cong nhẹ giúp người dùng hiểu đây là màn hình rạp, thay vì một thanh tiêu đề.
   - Nhãn `MÀN HÌNH` nhỏ, giãn chữ và nằm sát đường cong nên không cạnh tranh với tên
     phim.

3. **Hàng ghế dễ dò theo chiều ngang**
   - Ký hiệu hàng xuất hiện ở hai đầu sơ đồ, hữu ích khi sơ đồ rộng hoặc đang zoom.
   - Khoảng trống giữa các cụm ghế thể hiện lối đi rõ ràng hơn đường viền hay chú thích.

4. **Loại ghế và trạng thái là hai lớp thông tin khác nhau**
   - Màu nền thể hiện loại ghế: thường, VIP, ghế đôi.
   - Dấu kiểm, dấu nhân, đường viền hoặc lớp phủ thể hiện trạng thái: đang chọn, bị khóa,
     đã đặt.
   - Cách tách này tốt hơn việc dùng nhiều ký hiệu để biểu diễn cả loại ghế lẫn trạng thái.
     Nó cũng tránh phụ thuộc hoàn toàn vào màu sắc.

5. **Bảng ghế đã chọn hỗ trợ quyết định**
   - Mỗi ghế được trình bày thành một mục có mã ghế, giá và thao tác bỏ chọn.
   - Tổng tiền và CTA `Tiếp tục` nằm cố định ở cuối bảng, không bị đẩy khỏi màn hình khi
     danh sách dài.
   - Số lượng ghế ở tiêu đề giúp kiểm tra nhanh mà không cần đếm các mục.

6. **Header gọn và không trộn thông tin ghế**
   - Tên phim có độ ưu tiên cao nhất.
   - Phòng, giờ chiếu và định dạng phim nằm cùng một dòng phụ.
   - Thông tin ghế đã chọn được chuyển sang đúng khu vực của nó thay vì nhét vào header.

7. **Bảng màu có chủ đích**
   - Tím tạo nhận diện chính; hồng dành cho ghế đôi; cam dành cho trạng thái đang chọn.
   - Màu hành động và màu loại ghế không hoàn toàn trùng nhau nên trạng thái chọn dễ nổi
     bật.

### Những điểm không nên sao chép nguyên xi

- Toàn trang có thanh cuộn ngang và dọc. Trên ứng dụng điện thoại, chỉ vùng Canvas ghế
  được pan/zoom; khung ứng dụng không được cuộn ngang.
- Ghế, dấu `x` và thao tác bỏ chọn quá nhỏ cho cảm ứng. Điều khiển Android cần vùng chạm
  tối thiểu 48dp; ở chế độ toàn cảnh có thể dùng cơ chế chạm để focus rồi mới chọn.
- Nhiều nhãn và ký hiệu nhỏ hơn mức đọc thoải mái trên điện thoại, đặc biệt khi người dùng
  tăng cỡ chữ hệ thống.
- Bảng bên phải luôn mở chiếm nhiều chiều rộng và để lại khoảng trống lớn. Nó chỉ hợp lý
  trên tablet hoặc màn hình đủ rộng; trên điện thoại ngang cần có thể thu gọn.
- Số ghế không xuất hiện trên các ghế bình thường ở mức nhìn hiện tại. Khi zoom đủ gần,
  mã ghế phải hiện rõ để người dùng xác nhận đúng vị trí.
- Chú giải ở sát đáy và đang bị viewport cắt. Chú giải phải luôn mở được, không nằm dưới
  CTA hay system bar và không che vùng ghế khi người dùng zoom.
- Mockup mới thể hiện light mode; chưa chứng minh được tương phản và phân cấp trong dark
  mode.
- CTA chưa thể hiện các trạng thái vô hiệu, đang xử lý và lỗi.

## Backlog đề xuất

| ID | Ưu tiên | Đề xuất | Tiêu chí chấp nhận chính |
|---|---|---|---|
| UI-01 | P0 | Làm vùng sơ đồ trở thành bề mặt chính, giảm cảm giác card lồng card | Sơ đồ nhận phần lớn không gian khả dụng; toolbar, chú giải và panel không che ghế khi pan/zoom |
| UI-02 | P0 | Hoàn thiện panel ghế đã chọn theo dạng danh sách quyết định | Mỗi mục có mã ghế, loại/giá và nút bỏ chọn 48dp; tổng tiền và CTA cố định; dùng cùng state source ở portrait/landscape |
| UI-03 | P0 | Tách rõ loại ghế khỏi trạng thái | Loại ghế dùng màu; trạng thái có thêm cue không phụ thuộc màu như nếp gấp, hatch, viền hoặc dấu; chú giải phản ánh đúng Canvas |
| UI-04 | P0 | Đặt quy tắc responsive cho panel | Portrait dùng bottom sheet; điện thoại ngang dùng side panel thu gọn; tablet đủ rộng có thể giữ panel mở; không tạo scroll ngang toàn trang |
| UI-05 | P0 | Giữ khả năng định hướng khi zoom | Có minimap/toàn cảnh; pan và focal-point zoom vẫn bị giới hạn hợp lý; mã hàng hoặc mốc định hướng vẫn dễ tìm |
| UI-06 | P1 | Thay thanh màn hình phẳng bằng một dấu hiệu không gian tinh tế | Đường cong không chiếm quá nhiều chiều cao, co giãn theo zoom và đạt tương phản ở cả hai theme |
| UI-07 | P1 | Hiện nhãn hàng ở hai đầu khi không gây chật | Màn hình rộng hiện hai đầu; màn hình hẹp ưu tiên một đầu hoặc hiển thị theo mức zoom; nhãn không bị ghế che |
| UI-08 | P1 | Tinh giản header | Tên phim là title; phòng, giờ và định dạng là metadata; không đưa số ghế hay trạng thái chọn vào header |
| UI-09 | P1 | Xây lại hệ thống typography | Dùng type roles nhất quán; body dễ đọc khi tăng font scale; giá dùng tabular figures; không dùng chữ nhỏ để ép vừa bố cục |
| UI-10 | P1 | Chuẩn hóa CTA tiếp tục | Một CTA chính; disabled khi chưa đủ điều kiện; có pressed/loading state; không che nội dung hoặc gesture bar |
| UI-11 | P1 | Làm chú giải thích ứng với thao tác | Có thể thu gọn ở cả hai hướng; tự thu khi bắt đầu pan/zoom; nút mở lại luôn thấy và có accessibility state |
| UI-12 | P2 | Tinh chỉnh bảng màu dựa trên token | Kiểm tra tương phản light/dark; không dùng raw color theo từng view; màu ghế đôi, VIP và đang chọn không gây nhầm lẫn |
| UI-13 | P2 | Thêm micro-interaction có mục đích | Chọn/bỏ ghế phản hồi trong khoảng 100ms; panel cập nhật không giật layout; tôn trọng reduced motion |

## Hướng bố cục mục tiêu

### Portrait

- Header gọn: back, tên phim và metadata suất chiếu.
- Minimap và chú giải là overlay có thể thu gọn, không chiếm một hàng cố định lớn.
- Canvas chiếm vùng chính; mặc định hiển thị toàn phòng, sau đó hỗ trợ focus, pan, zoom và
  reset.
- Bottom sheet hiển thị tóm tắt khi đóng; khi mở mới hiện danh sách ghế, tổng tiền và CTA.

### Điện thoại landscape

- Rail bên trái chỉ giữ các thao tác cấp màn hình: quay lại, toàn cảnh, lọc.
- Canvas ở giữa là vùng ưu tiên.
- Chú giải là overlay thu gọn ở mép, không phải một cột thường trực.
- Panel ghế đã chọn nằm bên phải nhưng có thể đóng; khi đóng chỉ để lại một affordance có
  số lượng ghế và tổng tiền ngắn gọn.

### Tablet hoặc cửa sổ rộng

- Có thể giữ danh sách ghế đã chọn mở cố định như phương án Claude.
- Chiều rộng panel dùng giới hạn min/max, không lấy một tỷ lệ cứng làm Canvas bị bóp nhỏ.
- Khoảng trống trong panel được dùng cho nội dung hữu ích, không thêm trang trí chỉ để lấp
  chỗ.

## Các cổng kiểm tra khi triển khai theo đợt

- [ ] Không thay ghế Canvas bằng các `View` hoặc `Button` riêng lẻ.
- [ ] Không có horizontal scroll ở cấp màn hình; chỉ Canvas được pan/zoom.
- [ ] Pan, focal-point zoom và screen-to-world hit testing vẫn đúng.
- [ ] Reset View không xóa bộ lọc hoặc ghế đã chọn.
- [ ] Bottom sheet và side panel đọc cùng một state source.
- [ ] Xoay màn hình không crash và không làm mất lựa chọn, bộ lọc hoặc trạng thái panel.
- [ ] Điều khiển chạm đạt ít nhất 48dp và có pressed feedback.
- [ ] Không dùng màu là tín hiệu duy nhất cho trạng thái ghế.
- [ ] Nội dung vẫn dùng được với font scale lớn và reduced motion.
- [ ] Light/dark mode đều đạt tương phản và không làm mất viền, hatch hoặc trạng thái.
- [ ] Screenshot goldens được xem xét có chủ đích ở portrait và landscape.
- [ ] Chạy `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1` trước bàn giao.

## Quyết định cần chốt trước khi sửa hàng loạt

1. CTA cuối cùng là `Tiếp tục`, `Đặt vé` hay chỉ là mô phỏng xác nhận cho phạm vi giữa kỳ?
2. Panel ghế đã chọn ở điện thoại ngang mặc định mở hay đóng?
3. Có hiển thị giá trực tiếp theo từng ghế hay chỉ hiển thị loại ghế và tổng tiền?
4. Nhãn hàng có cần xuất hiện ở cả hai đầu trên điện thoại, hay chỉ kích hoạt khi zoom?
5. Bộ màu tím–hồng hiện tại được giữ làm nhận diện hay sẽ tạo lại palette trước khi chỉnh
   component?

## Ghi chú phương pháp

Nhận xét này áp dụng các nguyên tắc mobile của UI UX Pro Max về phân cấp nội dung,
48dp touch target, responsive layout, semantic colors, typography, reduced motion và
không truyền đạt trạng thái chỉ bằng màu. Công cụ tìm kiếm dữ liệu cục bộ của skill không
chạy được vì Python trên máy hiện chỉ là Windows App Execution Alias; các đề xuất trên dựa
trên checklist tích hợp của skill và phân tích trực tiếp ảnh tham khảo.
