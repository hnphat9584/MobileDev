# Theme: Quiet Canvas (Android, app chọn ghế rạp phim)

Đây là **một instance** của framework (README.md). Luật chung nằm trong 02_FOUNDATIONS.md; file này chỉ chứa phần riêng của app: audit repo, giá trị token, thành phần, trạng thái ghế. Spec chi tiết màn chọn ghế (bảng icon Lucide, kích thước ghế, prompt Codex 12 bước) nằm trong tài liệu "Tài nguyên UI miễn phí + prompt Codex cho màn chọn ghế".

## 0. Brief và núm vặn

- **Brief:** màn chọn ghế rạp phim (Đề tài 2, đề thi giữa kỳ), Kotlin + XML Views + Material 3, sơ đồ vẽ trên **một Canvas** (`CinemaMapView`).
- **Mood nên:** tĩnh, gọn, chính xác, kiểu Apple. **Tránh:** gradient, neon, nhiều màu, khung lồng khung.
- **Ràng buộc bắt buộc (thắng thẩm mỹ):** 150–250 ghế trên một Canvas, ≥ 3 trạng thái phân biệt không chỉ bằng màu, pan/zoom/hit-test đúng, legend, bộ lọc + thông báo không kết quả, bottom sheet đồng bộ hai chiều, giữ state khi xoay, không cấp phát trong `onDraw`.

| Núm vặn | Lựa chọn |
|---|---|
| Hero | Sơ đồ ghế (Canvas), tràn mép |
| Nền | Giấy ấm #FBF8F3, bề mặt nổi trắng; có bản tối nâu đen |
| Accent | Đỏ nhung rạp phim #9E2A2B (bản tối #E59A8E) |
| Mật độ | Thưa |
| Bo góc | 8–40dp theo cỡ |
| Texture / gradient | Không / không |
| In hoa giãn chữ | Không |
| Motion | Nhanh, gọn; camera dùng spring |
| Font | 1 họ: Geist (OFL 1.1) |

**Mâu thuẫn đã xử lý:** đề yêu cầu nhãn khu, nhãn hàng, legend, dòng "Đang lọc", thông báo không kết quả. Tất cả được giữ lại nhưng viết ngắn nhất có thể. Loại ghế phân biệt bằng hình + icon thay vì màu, nên chỉ cần một accent mà vẫn đạt yêu cầu "không chỉ dựa vào màu".

**Soát bẫy mặc định (02_FOUNDATIONS §8):**
- Cụm bẫy 4 ("bộ thẻ SaaS"): repo hiện đang dính. Mỗi dòng ghế trong sheet là một thẻ bo góc có viền, thông báo không kết quả là thẻ nổi, legend ngang là thẻ có cả viền lẫn bóng. Theme này sửa bằng dòng trơn và bo góc theo cỡ.
- Cụm bẫy 5: dòng suất chiếu "Phòng 2 · 19:30 · 2D" đang nối bằng dấu chấm giữa, và nhãn "M À N H Ì N H" in hoa giãn chữ. Nên đổi dòng suất chiếu thành hai cụm tách nhau bằng khoảng trắng 12dp (vd. "Phòng 2" và "19:30, 2D phụ đề"). Nhãn màn hình đổi thành chữ thường.
- Giữ lại có chủ đích: nền trắng + một accent. Phong cách "Apple tối giản" là lựa chọn được brief chỉ định, không phải mặc định.
- **Điểm táo bạo duy nhất:** chính sơ đồ ghế, với hình khối ghế chính xác và đường màn hình cong màu accent. Toolbar, bộ lọc và sheet đều phải lùi lại.

## 1. Repo đang có gì, cái gì còn ad hoc

Audit ngày 27/11/2026, đọc trực tiếp thư mục `res/` và `MainActivity.kt` trong working tree (có cả bước 4 chưa commit). Ba file trong `ui/` (`CinemaMapView.kt`, `SeatRenderer.kt`, `SeatLegendView.kt`) nằm quá sâu nên công cụ đọc file không lấy được. Số dòng của chúng dưới đây lấy từ REVIEW_2.md và được đánh dấu (R2).

### Đã có, dùng lại được

| Thứ | Ở đâu | Giá trị cho hệ thống |
|---|---|---|
| Theme Material 3 DayNight, có bản tối cho toàn bộ màu | `values/themes.xml:3-13`, `values-night/colors.xml` | Đã có khung sáng/tối: chỉ cần đổi giá trị và đổi tên theo vai trò |
| Màu tách ra `colors.xml`, layout **không có hex nào** | `values/colors.xml:3-31`; grep `#xxxxxx` trong `layout*/` ra 0 kết quả | Nền móng cho token màu |
| Một style thành phần riêng: `Widget.Cinema.FilterChip` + color selector | `values/styles.xml:3-14`, `color/filter_chip_background.xml` | Mẫu để thêm các style `Widget.Cinema.*` khác |
| Một TextAppearance riêng: `TextAppearance.Cinema.ToolbarTitle` | `values/themes.xml:15-19` | Mẫu cho thang chữ, nhưng hiện chỉ có đúng 1 style |
| `SeatRenderer` tách riêng việc vẽ ghế theo loại + trạng thái | `ui/SeatRenderer.kt` | "Một renderer, nhiều nơi dùng" (map, legend, sheet) |
| Mức chi tiết theo zoom, minimap, nhãn khu | `ui/CinemaMapView.kt` (R2) | Luật: nội dung phụ hiện theo không gian có sẵn |
| Layout riêng cho dọc/ngang; AGENTS.md có định nghĩa "xong" + cổng verify | `layout/`, `layout-land/`, `AGENTS.md:9-26` | Hạ tầng cho vòng QA bằng ảnh (02_FOUNDATIONS §7) |
| Chuỗi giao diện nằm trong `strings.xml` (trừ 3 chuỗi trong Canvas) | `values/strings.xml` | Sẵn để rút gọn chữ theo luật nội dung |

### Còn ad hoc / hardcode / mâu thuẫn với hệ thống

**Token chưa tồn tại**

| Vấn đề | Bằng chứng | Sửa bằng |
|---|---|---|
| **Không có `dimens.xml`**: mọi kích thước viết thẳng trong layout và Kotlin | `res/values/` chỉ có colors, strings, styles, themes; `MainActivity.kt:450-537` dùng `dp(68)`, `dp(14)`, `dp(5)`, `dp(44)`… | Tạo `dimens.xml` theo `space_*`, `radius_*` (§2.3, §2.4) |
| **10 cỡ chữ khác nhau** trong layout: 10, 12, 13, 14, 15, 17, 18, 19, 20, 22sp. Đặt `textSize` trực tiếp thay vì qua TextAppearance | `layout/activity_main.xml:56,69,207,274,287`; `layout-land/activity_main.xml:54,63,245,269,277` | 5 TextAppearance (§2.2): 18/16/16/14/14 + 12 cho Canvas |
| **4 bán kính bo** không theo cỡ thành phần: 14, 16, 18, 24dp (cùng là nút nhưng 14 và 18) | `layout/activity_main.xml:70,168,228,288`; `drawable/bg_bottom_sheet.xml:5-6`; `MainActivity.kt:455` | Bo theo cỡ (§2.4): nút 12, sheet 28… |
| **5 mức elevation**: 0, 4, 6, 16, 18dp | `layout/activity_main.xml:119,182`; `layout-land/activity_main.xml:119,167,230` | 3 mức (§2.5): phẳng, nổi 2dp + viền, modal |
| **32 giá trị dp không chia hết cho 4**: 14, 18, 10, 42, 6, 2, 450… | vd. `layout/activity_main.xml:91` (legend rộng 450dp), `:192-195` (tay nắm 42×4, cách 10dp), `layout-land/activity_main.xml:258,265` (padding 18dp) | Lưới 4dp (§2.3) |
| Tên màu theo **đối tượng**, không theo vai trò: 29 màu, trong đó 12 màu `seat_*` và 8 màu `map_*` | `values/colors.xml:11-31` | Đổi sang tên vai trò (§2.1); màu riêng của ghế suy ra từ vai trò |

**Vi phạm luật thẩm mỹ**

| Vấn đề | Bằng chứng | Sửa bằng |
|---|---|---|
| **Ba màu nhấn**: primary tím #5B2678, secondary cam #F47B4B, ghế đang chọn cam #FF7A45; cộng thêm VIP #B26A00 và ghế đôi #F09AAE | `values/colors.xml:3,5,21,22,25`; `themes.xml:6-7` | Một accent (§2.1); ghế đang chọn = `accent`; loại ghế phân biệt bằng hình + icon |
| Màn chiếu dùng màu thứ tư (#934B9F) khác cả primary | `values/colors.xml:13` | Đường màn hình = `accent` |
| **Card trong sheet**: mỗi dòng ghế đã chọn là một khung bo 14dp có viền, cách nhau 8dp; swatch là thanh 5×44dp | `MainActivity.kt:445-493` | Dòng trơn 56dp, swatch vẽ bằng `SeatRenderer` 24dp, ngăn bằng khoảng trắng |
| **Divider**: dưới toolbar và trên dòng tổng tiền ở cả hai hướng | `layout/activity_main.xml:33-35, 246-248`; `layout-land/activity_main.xml:88-90, 307-309` | Bỏ; tách bằng khoảng trắng |
| Thông báo không kết quả đặt trong card nổi 4dp | `layout/activity_main.xml:108-119`; `layout-land:108-119` | Icon + câu + nút chữ, không card |
| Legend ngang là card 6dp + viền + nút toggle: vừa viền vừa bóng | `layout-land/activity_main.xml:151-196` | Popover `level_1` từ nút info |
| Hai lối vào cho bộ lọc: nút "Loại ghế" (popup) + hàng chip | `layout/activity_main.xml:58-78` + `:78`; `layout-land:66-93` | Một segmented + switch |
| Chữ hướng dẫn thừa: "Sơ đồ ghế", "Chạm ghế trống để thêm vào danh sách", "Chạm một mục để định vị…", "Chạm ghế để phóng • Chạm lại để chọn" | `strings.xml:10,30,47,53`; `layout/activity_main.xml:48-56,209-216` | Bỏ (02_FOUNDATIONS §7, mục nội dung) |
| Nút "Gợi ý 2 ghế" dạng outlined nằm ngang hàng nút chính trong sheet | `layout/activity_main.xml:218-229`; `layout-land:279-290` | Thành nút chữ hoặc đưa vào menu: một nút nổi bật mỗi màn |
| Panel ngang dính mép phải, bo hai góc trái, tay nắm hiện số "0" cỡ 10sp | `drawable/bg_side_panel.xml:4-6`; `layout-land/activity_main.xml:224-249` | Inspector nổi cách mép 16dp, bo 28dp, thu gọn thành viên thuốc "N ghế · tổng" |
| Font: `sans` / `sans-serif-medium` (Roboto) | `themes.xml:12,16` | Geist trong `res/font/` |
| Gradient vệt sáng, alpha bị reset khi đổi màu Paint, chuỗi in hoa giãn chữ "M À N H Ì N H" | `ui/CinemaMapView.kt:342-347, 622-624` (R2) | Bỏ gradient; token đã gồm alpha; nhãn 12sp viết thường từ `strings.xml` |

**Lỗi kỹ thuật ảnh hưởng tới giao diện**

| Vấn đề | Bằng chứng | Sửa bằng |
|---|---|---|
| Id `legendContainer` / `legendCard` trùng giữa hai hướng nhưng khác loại view (HorizontalScrollView ↔ FrameLayout) gây crash khi xoay | `layout/activity_main.xml:80-92`; `layout-land/activity_main.xml:151-162` | Luật 3: id khác nhau khi loại view khác nhau |
| Style chip đặt `android:layout_height` 32dp, làm chữ bị cắt | `values/styles.xml:4` | Style không đặt layout_height |
| `marginBottom="120dp"` cứng cho nút Reset để né sheet | `layout/activity_main.xml:158` | Neo theo sheet (CoordinatorLayout anchor) |

**Tóm lại:** repo đã có phần xương (theme sáng/tối, màu tách khỏi layout, một renderer ghế dùng chung, layout hai hướng, cổng verify). Nhưng hiện chỉ có token màu; khoảng cách, chữ, bo góc và độ nổi đều chưa có token. Vì vậy mỗi bước Codex lại tự chọn số mới, và kết quả là 10 cỡ chữ, 4 bán kính bo, 5 mức elevation.

---

## 2. Giá trị token

Tên token theo **vai trò**, không theo giá trị. Code và layout chỉ được tham chiếu token; hex và số dp chỉ xuất hiện trong file định nghĩa token (`colors.xml`, `dimens.xml`, `themes.xml`, `type.xml`).

### 2.1 Màu (90% trung tính + 1 màu nhấn)

Cập nhật 28/11/2026 theo yêu cầu của người dùng: bỏ tím, chuyển sang họ màu ấm "giấy và nhung".

| Token | Sáng | Tối | Vai trò |
|---|---|---|---|
| `bg` | #FBF8F3 | #1C1814 | Nền màn hình (giấy ấm), nền Canvas |
| `surface_raised` | #FFFFFF | #28221D | Bề mặt nổi: sheet, inspector, popover, nút zoom, ô segmented đang chọn, ruột ghế trống, hộp "không có kết quả" |
| `surface_sunken` | #F2EDE5 | #231E1A | Vùng lõm: dải nền khu, track segmented |
| `border_subtle` | #E6DFD4 | #3A332C | Viền 1px của bề mặt nổi; ruột ghế đã đặt |
| `border_default` | #CBC1B2 | #5A5147 | Viền ghế trống, viền đứt nét ghế bị khoá, tay nắm sheet, viền hộp cần nổi bật |
| `icon_muted` | #8A8075 | #8F857A | Icon X, icon khoá |
| `text_primary` | #1F1A15 | #F3EDE4 | Chữ chính; viền VIP |
| `text_secondary` | #685E54 | #ADA397 | Chữ phụ, nhãn |
| `accent` (`colorPrimary`) | #9E2A2B | #E59A8E | **Chỉ** cho: ghế đang chọn, nút chính, đường màn hình |
| `on_accent` | #FFFFFF | #3A0E0D | Chữ/icon trên nền accent |
| `danger` | (tuỳ app) | | Chỉ cho lỗi và hành động phá huỷ |

Lý do chọn đỏ nhung thay vì cam cháy:
- Mục "bẫy mặc định" coi "kem + cam cháy" là kiểu AI hay dùng.
- Đỏ nhung gắn với chính đề tài (ghế nhung, rèm rạp phim).
- Đỏ nhung đậm đủ để đạt AA: chữ trắng trên #9E2A2B là 7.45:1.
- Nền giấy ấm nhạt hơn kem, nên bề mặt nổi trắng vẫn tách lớp được mà không cần bóng đậm.

Độ tương phản (tính theo công thức WCAG):
- `text_secondary` trên `bg` 5.97:1; accent trên `bg` 7.03:1; `icon_muted` trên `surface_raised` 3.87:1 (icon, ngưỡng 3:1).
- `text_primary` trên `bg` trên 15:1.

Luật:
- Trên một màn hình, đếm được **tối đa 3 vùng** có màu accent. Nếu nhiều hơn, accent mất nghĩa.
- Không thêm màu để phân loại (loại ghế, loại sản phẩm, tag). Phân loại bằng hình dạng, icon, chữ.
- Cấm gradient, blur, nền bán trong suốt, màu bão hoà/neon. Dim (độ mờ) chỉ dùng như một trạng thái (vd. bị lọc ra = alpha 30%), không dùng làm màu nền.
- Ngoại lệ duy nhất: dark mode của bản đồ rạp được dùng một radial light cone đỏ nhung 7%→0%, tâm tại màn hình và bán kính khoảng 330 world units. Hiệu ứng nằm dưới đường màn hình, không xuất hiện ở light mode và shader phải được khởi tạo ngoài `onDraw`.

### 2.2 Chữ (Geist, OFL 1.1, có tiếng Việt)

| Token | Cỡ | Weight | Dùng cho |
|---|---|---|---|
| `title` | 18sp | 600 | Tiêu đề màn, con số quan trọng nhất (tổng tiền) |
| `body` | 16sp | 400 | Nội dung chính, dòng danh sách |
| `body_strong` | 16sp | 500 | Tên mục trong dòng, số lượng đang chọn |
| `body_small` | 14sp | 400 | Metadata, mô tả phụ (màu `text_secondary`) |
| `label` | 14sp | 500 | Chữ trên nút, ô segmented, chip |
| `canvas_label` | 12sp | 400 | Chỉ cho nhãn vẽ trong Canvas/bản đồ (phóng to cùng nội dung) |

Luật:
- Chỉ 2 màu chữ: `text_primary`, `text_secondary` (+ `accent` cho link/hành động chữ).
- Thứ bậc tạo bằng **weight và màu**, không bằng cỡ chữ lớn. Không có cỡ nào trên 18sp trừ màn hiển thị một con số duy nhất.
- Không in hoa toàn bộ, không giãn chữ (letter-spacing). Viết câu ngắn, kiểu câu thường.

### 2.3 Khoảng cách (lưới 4dp)

| Token | dp | Dùng cho |
|---|---|---|
| `space_1` | 4 | Khe icon–chữ dính nhau, khe trong cụm rất chặt |
| `space_2` | 8 | Khe giữa phần tử cùng nhóm (icon và nhãn, hai chip) |
| `space_3` | 12 | Khe giữa dòng chữ chính và dòng phụ; lề mép cho nút nổi nhỏ |
| `space_4` | 16 | Lề màn hình; khoảng cách bề mặt nổi tới mép |
| `space_6` | 24 | Lề trong bề mặt nổi; khoảng cách giữa **nhóm** |
| `space_8` | 32 | Khoảng cách giữa **vùng** (section) lớn |
| `space_12` | 48 | Vùng chạm tối thiểu; chiều cao nút chính |
| `row_min` | 56 | Chiều cao tối thiểu một dòng danh sách |

Luật **tỷ lệ gần–xa**: khe trong nhóm luôn ≤ một nửa khe giữa nhóm (8 trong nhóm ↔ 24 giữa nhóm). Mắt nhóm phần tử theo khoảng cách, nên không cần khung hay đường kẻ.

Mọi margin, padding, kích thước là bội số của 4. Ngoại lệ duy nhất: độ dày nét vẽ (1px, 1.5dp).

### 2.4 Bo góc (theo cỡ thành phần)

| Token | dp | Dùng cho |
|---|---|---|
| `radius_xs` | 8 | Vật thể nhỏ ≤ 32dp (ghế, swatch, checkbox) |
| `radius_sm` | 12 | Nút, ô segmented, input |
| `radius_md` | 16 | Nhóm chứa nút (track segmented), dải nền nhóm |
| `radius_lg` | 20 | Popover, menu |
| `radius_xl` | 28 | Sheet, inspector, panel lớn |
| `radius_2xl` | 40 | Hộp thoại toàn màn |
| `radius_full` | cao/2 | Viên thuốc (pill): FAB nhóm zoom, trạng thái thu gọn |

Luật **bo lồng nhau**: bo ngoài = bo trong + padding (vd. track 16 = ô 12 + padding 4). Nếu không khớp, góc trông "lệch".

### 2.5 Độ nổi (elevation)

Chỉ 3 mức. Không có bóng nhiều lớp.

| Mức | Cách vẽ | Dùng cho |
|---|---|---|
| `level_0` phẳng | Không viền, không bóng | Nội dung chính, dòng danh sách, nút chữ |
| `level_1` nổi | Nền `bg` + viền 1px `border_subtle` + elevation 2dp | Bề mặt nổi trên nội dung: sheet, inspector, nhóm nút zoom, popover |
| `level_2` modal | `level_1` + scrim `#000` 32% phía sau | Hộp thoại, sheet modal |

Vùng lõm (`surface_sunken`) là "âm 1": nhóm phần tử bằng màu nền, không viền.

### 2.6 Chuyển động

| Token | Giá trị | Dùng cho |
|---|---|---|
| `motion_instant` | crossfade 120ms | Đổi trạng thái vật thể nhỏ (chọn/bỏ chọn) |
| `motion_press` | scale 0.94 khi ngón tay đang đặt | Phản hồi chạm |
| `motion_fade` | alpha 180ms | Lọc, hiện/ẩn nội dung phụ |
| `motion_pop` | fade + scale 0.96→1, 160ms | Popover, menu |
| `motion_camera` | Spring dampingRatio 1.0, stiffness 400 | Mọi chuyển động camera/vị trí: reset, zoom, định vị, kéo sheet |
| `motion_highlight` | vòng 2dp accent, mờ dần 450ms | Chỉ ra "nó ở đây" sau khi định vị |

Luật: animation có thể bị người dùng ngắt (chạm là huỷ spring); không dùng bounce; tôn trọng `areAnimatorsEnabled()`/reduce motion; không có animation chỉ để trang trí.

### 2.7 Icon (Lucide, ISC)

- Glyph 18dp, nét 1.5, khung 24dp, vùng chạm 48dp. Icon trong vật thể nhỏ (ghế): 12–14dp, cùng nét 1.5.
- Màu bằng tint, chỉ dùng `text_primary`, `text_secondary`, `icon_muted`, `accent`, `on_accent`.
- Một icon một nghĩa trong toàn app (bảng icon nằm trong spec của từng app).

---

## 3. Bố cục riêng của app

Áp dụng mô hình lớp ở 02_FOUNDATIONS.md §3:

- **Dọc:** toolbar (chrome) → một hàng segmented lọc + switch "Còn trống" (điều khiển ngữ cảnh) → sơ đồ (hero, ≥ 60% chiều cao) → sheet dưới (bề mặt nổi, peek 120dp, mở tối đa 60%). Nhóm nút zoom nổi góc dưới phải, luôn trên sheet.
- **Ngang:** toolbar và bộ lọc gộp một hàng; sơ đồ lấp đầy; inspector nổi bên phải 320dp, cách mép 16dp, bo 28dp, thu gọn thành viên thuốc "N ghế · tổng tiền".
- Trong hero: các khu cách nhau 24dp; khu VIP và khu ghế đôi có dải nền `surface_sunken` bo 16dp, không viền; lối đi là khoảng trắng, không kẻ; không có khung "sàn" bọc ngoài.
- Số ghế chỉ hiện khi ghế ≥ 24dp trên màn; minimap ẩn ở zoom mặc định.
- Xoay: id view khác nhau khi loại view khác nhau giữa `layout/` và `layout-land/` (nguyên nhân crash trong REVIEW_2).

## 4. Thành phần

Mỗi thành phần ghi: kích thước, token, khi nào dùng. Subtask mới chỉ được dùng các thành phần này; cần thành phần mới thì thêm vào đây trước.

| Thành phần | Spec | Khi nào |
|---|---|---|
| **Toolbar** | Cao 64dp, nền `bg`, không kẻ. Icon back 24dp; `title`; một dòng `body_small` secondary; ≤ 2 icon phải | Mọi màn |
| **Segmented (chọn nhiều/một)** | Track `surface_sunken` `radius_md` padding 4; ô cao 36dp `radius_sm`, ô chọn nền `bg` + viền 1px `border_subtle`, chữ `label` | Lọc/đổi chế độ 2–4 lựa chọn |
| **Switch** | MaterialSwitch, nhãn `label` | Bật/tắt một điều kiện |
| **Dòng "đang lọc"** | `body_small`: "VIP, Còn trống · Xoá" ("Xoá" accent) | Khi có lọc khác mặc định |
| **Nút chính** | Cao 48dp, `radius_sm`, nền accent, chữ `label` on_accent, dính đáy bề mặt chứa | 1 nút / màn |
| **Nút chữ** | Chữ `label` accent, vùng chạm 48dp, không nền | Hành động phụ, "Xoá bộ lọc" |
| **Nhóm nút icon nổi** | Viên thuốc dọc rộng 48dp, `level_1`, các nút cách bằng khoảng trắng, mỗi nút có contentDescription | Zoom, reset, công cụ trên hero |
| **Dòng danh sách** | Cao ≥ 56dp; swatch/icon 24dp; `body_strong` + `body_small` secondary; hành động phải là icon 24dp; dòng cách bằng khoảng trắng | Mục trong sheet/inspector |
| **Sheet (dọc)** | `level_1`, bo trên `radius_xl`, tay nắm 36×4 `border_default`; peek 120dp chứa tóm tắt + nút chính | Danh sách đang chọn, chi tiết |
| **Inspector (ngang)** | `level_1`, rộng 320dp, cách mép 16dp, `radius_xl`; thu gọn thành viên thuốc có thông tin | Như sheet, cho màn rộng |
| **Popover** | `level_1`, `radius_lg`, lề trong 24dp, nhóm cách 24dp, `motion_pop` | Chú thích, thông tin phụ |
| **Trạng thái rỗng** | Icon 24dp muted + câu 16sp + nút chữ, căn giữa hero, không card | Không có kết quả |
| **Vật thể trong Canvas** | Một renderer dùng chung cho hero, legend, swatch trong danh sách | Ghế, bàn, chỗ đỗ xe… |

---

## 5. Ngôn ngữ trạng thái

Nguyên tắc: **mỗi trạng thái khác nhau ở ít nhất hai kênh**, và màu không bao giờ là kênh duy nhất. Kênh gồm: lấp đầy, viền (liền/đứt/dày), icon, độ mờ, hình dạng.

| Trạng thái | Lấp đầy | Viền | Icon | Độ mờ |
|---|---|---|---|---|
| Sẵn sàng | `bg` | 1px `border_default` | – | 100% |
| Sẵn sàng, cao cấp | `bg` | 1.5dp `text_primary` | icon loại (crown) | 100% |
| Đang chọn | `accent` | – | check `on_accent` | 100% |
| Đã dùng / đã đặt | `border_subtle` | – | x `icon_muted` | 100% |
| Bị khoá / không khả dụng | `bg` | 1px **đứt nét** `border_default` | lock `icon_muted` | 100% |
| Bị lọc ra | giữ nguyên | giữ nguyên | giữ nguyên | **30%** |
| Đang nhấn | giữ nguyên | giữ nguyên | giữ nguyên | scale 0.94 |
| Được định vị | giữ nguyên | + vòng 2dp accent mờ dần | – | – |

**Loại** (thường/VIP/đôi) là kênh **hình dạng + icon**; **trạng thái** là kênh **lấp đầy + viền + icon**. Hai trục độc lập, nên mọi tổ hợp loại × trạng thái đều đọc được. Bảng này áp dụng cho mọi app có "vật thể chọn được" (ghế, chỗ ngồi, khung giờ, ô lịch, sản phẩm).

Kiểm tra: chụp màn ở chế độ grayscale; mọi trạng thái vẫn phân biệt được.

---

## 6. Dùng theme này với framework

- Màn mới trong app (chọn suất chiếu, thanh toán, vé của tôi): chạy **Subtask prompt** (03_PROMPTS.md §2), coi file này là `theme.md`. Không cần chạy lại P2–P3; chỉ cần viết phần layout_plan cho màn mới.
- QA: dùng checklist 02_FOUNDATIONS.md §7, chụp emulator Pixel 7 ở dọc + ngang, sáng + tối, lưu `tmp/qa/`. Chỉ `recordRoborazziDebug` khi checklist đạt.
- Ràng buộc kỹ thuật luôn kèm vào prompt: một Canvas, không cấp phát trong `onDraw` (Lint DrawAllocation), icon trong ghế là `Path` dựng sẵn từ `PathParser`, không gọi `VectorDrawable.draw` cho từng ghế, `scripts/verify.ps1` phải PASS.
