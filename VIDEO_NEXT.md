# Video demo: trả lời 5 điểm người dùng nêu tối 28/11

File này có hai phần: Phần A trả lời người dùng, Phần B là việc cần làm sau khi chọn. Mục nào ghi "CHỜ CHỌN" thì chưa làm cho đến khi bạn chọn.

Hình mô phỏng nằm trong `tmp/video-mock/` (thư mục này không vào git). Mọi hình đều dựng từ khung hình thật do script quay trên máy ảo Pixel 7, không phải ảnh vẽ tay.

---

## PHẦN A: Trả lời từng điểm

### 1. Cảnh đổi sáng / tối cho thấy màn chiếu (thiết kế, CHỜ CHỌN)

**Hiện tại:** cảnh s11 chọn A3, F3 rồi zoom quanh F3. Màn chiếu nằm ngoài khung, nên không thấy vùng sáng hình thang dưới màn chiếu khi chuyển sang tối.

Mình đã quay thử các phương án sau bằng script. Cả bốn lần quay đều đạt kiểm tra `stateSameAsBefore` và `transformSame`: đổi theme không làm mất ghế đã chọn và không đổi góc nhìn.

Hình `tmp/video-mock/theme_portrait.png`, từ trái sang phải: A trước/sau, B trước/sau, D trước / sau khi đổi / sau khi chạm "Màn hình". Hình `tmp/video-mock/theme_land.png` là phương án E.

| Phương án | Diễn biến trong cảnh | Ưu | Nhược |
|---|---|---|---|
| A. Toàn cảnh | Góc nhìn mặc định, chọn 2 ghế, bấm đổi tối, giữ 2,5 giây | Thấy cả phòng và màn chiếu | Vùng sáng nhỏ, nhìn trên video 1080p khá mờ |
| **B. Zoom vào khu thường gần màn chiếu (khuyên dùng)** | Zoom 1,7× quanh B8, màn chiếu và hàng A–E chiếm nửa trên. Bấm đổi tối, giữ 2,5 giây | Vùng sáng hình thang to, rõ, phủ hết hàng A–E. Ghế đã chọn nằm ngay trong vùng sáng | Không thấy khu ghế đôi |
| C. Như B, rồi đổi lại sáng | Sáng → tối, giữ 2 giây → sáng | Người xem so sánh được hai giao diện | Dài thêm khoảng 3 giây, bấm hai lần |
| D. Đang zoom khu VIP, đổi tối rồi chạm "Màn hình" | Màn chiếu khuất, nhãn "↑ Màn hình" hiện ở mép trên. Đổi tối, rồi chạm nhãn: camera trượt lên tới màn chiếu | Khoe thêm tính năng nhãn hướng màn chiếu (cảnh s04 hiện chỉ chạm qua) | Vùng sáng chỉ hiện ở cuối cảnh; cảnh có hai ý |
| E. Màn ngang | Xoay ngang, bấm đổi tối | Rộng, màn chiếu nằm ngang trọn vẹn | Vùng sáng nhỏ như A; cảnh xoay s10 đã dùng màn ngang |
| F. Đổi tối rồi lia từ khu VIP lên màn chiếu | Đang zoom khu VIP, đổi tối, kéo chậm xuống để lộ màn chiếu | Có chuyển động nên cảnh không tĩnh | Lẫn với cảnh Pan s03 |

**Khuyên dùng B.** Đây là cách duy nhất mà vùng sáng chiếm đủ diện tích để nhìn rõ trên video. Nếu muốn khoe thêm việc đổi ngược lại, chọn C.

### 2. Nền video trùng màu nền app (thiết kế, CHỜ CHỌN)

**Hiện tại:** nền video là `#FBF8F3`, đúng bằng nền app. Clip dọc không có viền nên mép clip chìm vào nền video, nhìn như sơ đồ trôi giữa trang.

Hình `tmp/video-mock/backgrounds.png` ghép 6 phương án trên cùng một khung hình cảnh s05. Hình `tmp/video-mock/dark_scene_check.png` thử phương án 3 và 4 với cảnh giao diện tối.

| Phương án | Nền video / chữ | Khung clip | Ưu | Nhược |
|---|---|---|---|---|
| 1. Hiện tại | `#FBF8F3` / đỏ nhung, nâu | Không | Nhẹ nhàng | Clip chìm vào nền, đúng như bạn thấy |
| 2. Giấy đậm | `#ECE3D5` / như cũ | Bo góc 40px, không viền | Vẫn tông ấm, clip tách khỏi nền | Độ tách vừa phải, ở cảnh tối thì ổn |
| **3. Giấy đậm + khung máy tối (khuyên dùng)** | `#ECE3D5` / như cũ | Khung máy `#1F1A15` dày 16px, bo góc | Tách rõ nhất mà vẫn giữ bảng màu app. Ở cảnh tối, khung vẫn tách app khỏi nền giấy | Thêm một chi tiết trang trí |
| 4. Nền phòng tối | `#25201B` / `#E8A497`, kem | Khung máy | Giống ngồi trong rạp, app sáng nổi bật | Ở cảnh giao diện tối, app gần như hoà vào nền (xem `dark_scene_check.png`) |
| 5. Nền đỏ nhung | `#9E2A2B` / kem | Khung máy | Đậm chất thương hiệu | Rất nặng mắt trong 2–3 phút, tranh chỗ với màu nhấn đỏ trong app |
| 6. Chia đôi | Cột chữ đỏ nhung, vùng clip `#ECE3D5` | Bo góc | Chữ và clip tách bạch | Hai mảng màu lớn, cảnh ngang (s10b) khó bố cục |

**Khuyên dùng 3.** Nền chỉ đậm hơn một bậc nên vẫn đúng tông giấy ấm của app. Khung máy tạo ranh giới rõ ở cả cảnh sáng lẫn cảnh tối. Checklist ô chưa tick đổi sang `#B8AD9C` để còn đủ tương phản trên nền mới.

### 3. Lỗi Bottom Sheet khi xoay (hành vi, ĐÃ SỬA)

**Trước:** đang mở rộng sheet ở màn dọc, xoay ngang rồi xoay dọc lại thì sheet bị thu gọn. Ở màn ngang không có `BottomSheetBehavior`, nên `onSaveInstanceState` bỏ qua trạng thái sheet.

**Sau:** khi không có sheet, app lưu lại trạng thái đã khôi phục trước đó. Dọc (mở) → ngang → dọc thì sheet vẫn mở. Dọc (thu gọn) → ngang → dọc thì vẫn thu gọn.

Các hành vi liên quan đã kiểm tra:

- Xoay một lần dọc → ngang, ngang → dọc: không đổi (các test sẵn có vẫn PASS).
- Panel bên phải ở màn ngang vẫn giữ trạng thái mở/đóng như trước.
- Chạm một dòng ở màn ngang chỉ định vị ghế. Sheet của màn dọc giữ nguyên trạng thái đã có trước khi xoay. Ở màn dọc, chạm dòng vẫn thu sheet như cũ.
- Thêm 2 test Robolectric: sheet mở và sheet thu gọn, mỗi test xoay một vòng dọc → ngang → dọc.
- Cảnh s10 đã quay lại và kiểm tra `sheetExpanded` sau khi xoay về dọc: đạt 8/8.

Commit `225616c`, chưa push.

### 4. Tên phim "Phi vụ bến cảng"

- Mình không xác nhận được đây có phải tên tiếng Việt chính thức của GTA hay không. Theo những gì mình biết, GTA thường được gọi bằng tên gốc "Grand Theft Auto" hoặc "GTA". Mình không biết có bản dịch chính thức nào mang tên này, nhưng cũng không dám chắc là không có.
- Mình đã tìm trong app và video: không có chữ "GTA", "Grand Theft Auto", logo hay hình ảnh nào của trò chơi đó. Tên phim chỉ là một chuỗi trong `strings.xml` và hiện trên tiêu đề.
- Vì đây là dữ liệu mẫu, một tên tự đặt là an toàn nhất. Nếu bạn cố ý lấy theo tên một trò chơi có thật, mình khuyên đổi sang tên tự nghĩ, để video nộp bài không bị hiểu là đang dùng tên thương mại của người khác. Nếu "Phi vụ bến cảng" là tên bạn tự nghĩ thì cứ giữ.
- Ảnh mẫu screenshot vẫn mang tên cũ "bên cảng". Mình đã so cả 9 ảnh: chỉ khác dòng tiêu đề. Chế độ tự động chặn mình ghi lại ảnh mẫu. Bạn chạy `.\gradlew.bat recordRoborazziDebug`, rồi chạy `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1`.

### 5. Chấm chạm (ĐÃ QUYẾT: không làm)

Giữ như hiện tại, không vẽ chấm chạm.

---

## PHẦN B: Việc cần làm sau khi chọn

### B1. Cảnh s11 (CHỜ CHỌN, khuyên B)

- Phương án B: `video/scenes/s11.json` đổi `prep` thành chọn A3, C8, rồi `pinch` quanh B8 factor 1,7. Trong `steps`, bấm `themeToggleButton` với `expect: ["stateSameAsBefore","transformSame"]` và `after: 2500`. Bản quay thử là `video/scenes/zB.json`.
- Phương án C: thêm một lần bấm `themeToggleButton` nữa sau 2000 ms.
- Đổi chú thích s11 trong `captions.json`: tiêu đề "Giao diện sáng / tối", dòng phụ "Vùng sáng màn chiếu ở giao diện tối" và "Góc nhìn và ghế chọn giữ nguyên".
- Quay lại: `02-record.ps1 -Scene s11`, rồi `03-build-scenes.ps1 -Only s11`, `04-assemble.ps1`, `05-verify.ps1`.

### B2. Nền video (CHỜ CHỌN, khuyên 3)

- Đưa màu nền, màu chữ và kiểu khung vào `captions.json` (khoá `style`), để đổi phương án không cần sửa script.
- `03-build-scenes.ps1`: nền `#ECE3D5`. Clip dọc thu còn cao 920px và bo góc 40px (mặt nạ `geq`), đặt trong khung `#1F1A15` dày 16px, cũng bo góc. Clip ngang làm tương tự với khung ngang. Ô checklist chưa tick dùng `#B8AD9C`. Màn kết s12 dùng cùng nền.
- Chạy lại 03, 04, 05. Không cần quay lại, vì chỉ đổi phần dựng.

### B3. Dọn file thử

- Xoá `video/scenes/zA.json`, `zB.json`, `zD.json`, `zF.json` cùng các clip `video/raw/z*` sau khi đã chọn xong. Các file này không được commit.
