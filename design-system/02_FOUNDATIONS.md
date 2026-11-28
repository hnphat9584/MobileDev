# 02 · Nền móng: luật không đổi theo theme

File này chứa những gì **giữ nguyên** dù theme là "Apple tối giản" hay "sa mạc sử thi". Theme chỉ điền giá trị vào lược đồ token (§2) và vặn các "núm" được phép (§1).

## 1. Bất biến và núm vặn

| Bất biến (mọi theme) | Núm vặn (theme chọn) |
|---|---|
| Mỗi màn/section có đúng một hero | Hero là gì: ảnh, bản đồ, chữ lớn, danh sách |
| Một màu accent, ≤ 3 vùng accent mỗi màn | Accent là màu nào; nền sáng hay tối |
| Táo bạo ở **một** chỗ, còn lại yên | Chỗ táo bạo là gì |
| Cấu trúc là thông tin (§8) | – |
| Thứ bậc theo thứ tự công cụ ở §4 | Mật độ: thưa / vừa / dày |
| Không lồng khung (§5) | Bo góc: 0 (vuông) → lớn |
| Mọi giá trị đều lấy từ token | Có texture/grain hay không; gradient được phép hay không |
| Trạng thái khác nhau ở ≥ 2 kênh (§6) | Viết hoa giãn chữ cho nhãn nhỏ: mặc định **không** (là bẫy §8); chỉ bật khi brief cần và ghi lý do |
| Ảnh render thật là bằng chứng (§7) | Tính cách motion: nhanh/gọn hay chậm/nặng |
| Ràng buộc bắt buộc thắng thẩm mỹ | Số họ font (1 hoặc 2) |

Theme nào muốn phá một bất biến thì phải ghi lý do trong theme.md và được duyệt ở cổng P3.

---

## 2. Lược đồ token (tên theo vai trò)

Code/layout chỉ tham chiếu tên token. Giá trị chỉ nằm trong file token (web: CSS variables / Tailwind config; Android: `colors.xml`, `dimens.xml`, `themes.xml`; iOS: asset catalog + constants).

### Màu
| Token | Vai trò |
|---|---|
| `bg` | Nền màn hình/trang |
| `surface_sunken` | Vùng lõm để gom nhóm (track segmented, dải nền nhóm, input) |
| `surface_raised` | Nền bề mặt nổi (thường = `bg`, khác ở theme tối/nhiều lớp) |
| `border_subtle` | Viền bề mặt nổi; ruột vật thể "không khả dụng" |
| `border_default` | Viền vật thể tương tác ở trạng thái nghỉ |
| `text_primary`, `text_secondary` | Hai màu chữ duy nhất |
| `icon_muted` | Icon trạng thái phụ, placeholder |
| `accent`, `on_accent` | Lựa chọn hiện tại, hành động chính, một điểm neo định hướng |
| `danger`, `success` (tuỳ chọn) | Chỉ cho phản hồi hệ thống, không để trang trí |
| `scrim` | Lớp tối sau modal |
| `texture` (tuỳ chọn) | Grain/noise: độ mờ, kích thước hạt |

### Chữ
| Token | Vai trò |
|---|---|
| `display` (tuỳ chọn) | Chữ hero lớn nhất, ≤ 1 lần mỗi màn |
| `title` | Tiêu đề màn/section |
| `body`, `body_strong` | Nội dung, tên mục |
| `body_small` | Metadata, chữ phụ |
| `label` | Nút, chip, nhãn điều khiển |
| `overline` (tuỳ chọn) | Nhãn nhỏ in hoa giãn chữ, nếu theme cho phép |
| `canvas_label` (tuỳ chọn) | Nhãn vẽ trong canvas/bản đồ |

Mỗi token ghi: họ font, cỡ (sp/rem), weight, line-height, letter-spacing, viết hoa.

### Không gian, hình khối, độ nổi, motion
| Nhóm | Token |
|---|---|
| Khoảng cách | `space_1` … `space_12` trên lưới cơ sở (4 hoặc 8). Có thêm `section_gap` (web: khoảng giữa section), `row_min`, `touch_min` (48dp / 44pt / 44px) |
| Bố cục | `container_max` (web), `gutter`, `columns`, breakpoints `compact / medium / expanded` |
| Bo góc | `radius_xs` … `radius_2xl`, `radius_full`. Luật: bo ngoài = bo trong + padding |
| Độ nổi | `level_0` phẳng, `level_1` nổi, `level_2` modal (mỗi mức ghi rõ: viền? bóng? scrim?) |
| Motion | `motion_instant`, `motion_press`, `motion_fade`, `motion_pop`, `motion_camera` (hoặc `motion_scroll` cho web), `motion_highlight` |
| Icon | bộ icon, cỡ glyph, độ dày nét, khung, vùng chạm |

---

## 3. Mô hình lớp

Mọi màn/section được ghép từ 4 lớp. Agent phải gán mỗi phần tử vào đúng một lớp trước khi vẽ.

| Lớp | App | Web |
|---|---|---|
| **Hero** (level_0, đúng một) | Bản đồ, danh sách, ảnh, editor; tràn mép | Ảnh/video full-bleed, chữ display, sản phẩm; tràn mép hoặc chiếm cả viewport |
| **Chrome** (phẳng, cùng nền) | Toolbar | Navigation, footer |
| **Điều khiển ngữ cảnh** (tối đa một hàng) | Lọc, tab, segmented | Tab, bộ lọc, anchor nav |
| **Bề mặt nổi** (level_1, neo vào mép/góc) | Sheet, inspector, FAB nhóm, popover | Sticky CTA, panel chi tiết, popover, drawer |

Luật:
- Hero chiếm ≥ 60% chiều cao ở màn hẹp, ≥ 70% diện tích ở màn rộng (web hero section: ≥ 80vh khi theme cần cảm giác quy mô).
- Bề mặt nổi không đẩy hero đi, cách mép `space_4`, lề trong `space_6`, có trạng thái thu gọn mang thông tin.
- Web: section liền kề được nối bằng chuyển nền theo token, phần tử chồng lên ranh giới, hoặc motif chạy xuyên suốt. Không dùng đường kẻ hay khung để ngăn section.

## 4. Thứ bậc: thứ tự công cụ

Dùng công cụ từ trên xuống, chỉ xuống bậc dưới khi bậc trên chưa đủ:

1. **Vị trí** (trên/trái trước; hành động chính ở đáy hoặc cuối luồng đọc).
2. **Khoảng cách** theo tỷ lệ gần–xa ≥ 1:3 (trong nhóm `space_2`, giữa nhóm `space_6`, giữa vùng `space_8`+).
3. **Cỡ, weight, màu chữ** (`text_primary` / `text_secondary`).
4. **Accent**.
5. **Nền lõm** để gom nhóm.
6. **Bề mặt nổi**.

Nếu cần khung ở bậc 1–3 thì bố cục đang sai.

## 5. Không lồng khung

- Một vùng chỉ có **một** trong ba thứ: viền, nền khác màu, bóng.
- Không card trong card, không card trong sheet/panel.
- Không dùng divider để chia nội dung; chia bằng khoảng trắng.
- Danh sách lặp (thẻ sản phẩm, bài viết) được phép là card **chỉ khi** card đó là một vật thể tương tác (bấm cả thẻ). Card không được chứa card.
- Bo góc theo thứ bậc (nhỏ cho vật nhỏ, lớn cho bề mặt lớn), không dùng một bán kính cho mọi thứ.

## 6. Ngôn ngữ trạng thái

Mỗi trạng thái khác nhau ở ≥ 2 kênh trong: lấp đầy, viền (liền/đứt/dày), icon, độ mờ, hình dạng, chữ. Màu không bao giờ là kênh duy nhất.

| Trạng thái | Mẫu chung |
|---|---|
| Nghỉ | Nền `bg`, viền `border_default` |
| Hover (web) | Đổi nền sang `surface_sunken` hoặc viền đậm hơn; không đổi kích thước |
| Nhấn | scale 0.94–0.98 hoặc nền tối hơn |
| Focus (bàn phím) | Vòng focus 2px `accent`, cách 2px, luôn nhìn thấy |
| Đang chọn | Lấp đầy `accent` + icon check / chữ đậm |
| Không khả dụng | Lấp `border_subtle` hoặc viền đứt + icon (x, lock) |
| Bị lọc ra | Độ mờ 30% |
| Loading | Skeleton cùng hình khối với nội dung, không spinner giữa màn |
| Rỗng | Icon 24 + một câu + một nút chữ, không card |
| Lỗi | Màu `danger` + icon + câu nói cách sửa |

**Loại** (category) dùng kênh hình dạng + icon, **trạng thái** dùng lấp đầy + viền + icon, để hai trục độc lập.

## 7. Checklist QA bằng ảnh (dùng ở mọi subtask)

Chụp màn hẹp + rộng (+ tối nếu có). Ghi đạt/không cho từng dòng.

**Bố cục**
- [ ] Đúng một hero; tỷ lệ hero đạt §3
- [ ] Mỗi phần tử thuộc đúng một lớp
- [ ] Không vùng nào có từ hai thứ trong (viền, nền, bóng) trở lên; không card lồng card; không divider
- [ ] Khoảng cách đều là token; khe trong nhóm ≤ ⅓ khe giữa nhóm
- [ ] Đường nối với phần trước/sau liền mạch (cùng lưới, cùng lề, chuyển nền đúng token)

**Thứ bậc và nội dung**
- [ ] Nhìn lướt 3 giây, đọc ra đúng 3 tiêu điểm theo thứ tự trong layout_plan
- [ ] ≤ 3 vùng accent; một hành động chính
- [ ] Không câu hướng dẫn thừa; nội dung thật, không lorem ipsum
- [ ] Mỗi chức năng một lối vào

**Kỹ thuật**
- [ ] Không chữ bị cắt, không chồng lấn, không bị che bởi thanh hệ thống/cutout/nav
- [ ] Tương phản AA; vùng chạm ≥ `touch_min`; focus nhìn thấy (web)
- [ ] Ảnh xám: mọi trạng thái vẫn phân biệt được
- [ ] Xoay/resize không vỡ, không mất state

**Bẫy mặc định (§8)**
- [ ] Không dính bẫy nào trong §8 ở những trục brief để ngỏ (hoặc có ghi lý do)
- [ ] Chỉ một chỗ táo bạo; thử "bỏ bớt một món": có phần trang trí nào bỏ đi mà không mất gì không?

**Mood**
- [ ] Đặt cạnh moodboard: cùng tính từ "nên", không dính tính từ "tránh"
- [ ] Không có asset vi phạm bản quyền (01_WORKFLOW.md, mục cuối)

## 8. Bẫy mặc định của AI và luật chống

Phần này diễn đạt lại từ skill `frontend-design` của Anthropic (Apache 2.0), áp dụng cho mọi nền tảng.

### 8.1 Năm cụm "mặc định" hay gặp
Các lựa chọn dưới đây không sai, nhưng agent hay chọn chúng **bất kể chủ đề**, nên trông như được sinh tự động. Khi brief chỉ định rõ thì làm theo brief. Khi brief để ngỏ thì đừng tiêu sự tự do đó vào các lựa chọn này:

1. Nền kem ấm (gần #F4F1EA) + serif tương phản cao cho tiêu đề + màu nhấn đất nung (gần #D97757).
2. Nền gần đen + một màu nhấn chói duy nhất (xanh axit, đỏ son).
3. Bố cục kiểu báo giấy: kẻ chỉ mảnh, bo góc 0, cột dày đặc.
4. **Bộ thẻ SaaS**: nội dung bị cắt thành các thẻ bo góc giống hệt nhau, một bán kính bo cho mọi thứ, cùng một bóng xám mờ dưới mỗi thẻ, gradient làm trang trí. *(Repo app chọn ghế hiện đang dính cụm này: xem theme, mục 1.)*
5. Đồ trang trí template: nhãn in hoa giãn chữ trên mọi tiêu đề; chuỗi meta nối bằng dấu chấm giữa ("A · B · C"); nhãn dạng "TỪ — mẩu"; gần-đen pha màu (#0B0B0B, #111) thay cho đen; font mono cho nhãn số liệu nhỏ; mũi tên "→" gắn sau chữ nút.

Thêm vài bẫy về chữ: tô riêng một từ trong tiêu đề (nghiêng/đậm/khác màu); in hoa cho nhãn; thêm nhãn nhỏ thừa phía trên nội dung; hero mặc định "con số to + nhãn nhỏ + vài chỉ số + vệt gradient".

### 8.2 Luật chống
- **Bắt rễ từ chủ đề.** Lựa chọn riêng đến từ thế giới của chủ đề (chất liệu, vật dụng, ngôn ngữ của ngành), không đến từ thói quen.
- **Cấu trúc là thông tin.** Viền, đánh số, nhãn trên, đường kẻ phải mang thông tin về nội dung. Chỉ đánh số (01/02/03) khi nội dung thật sự là một chuỗi (quy trình, lịch trình).
- **Chữ mang cá tính.** Chọn font có chủ đích, 1 hoặc 2 họ (nếu 2 thì khác biệt rõ). Thang chữ rõ ràng. Dòng văn bản ≤ ~80 ký tự; serif cần line-height lớn hơn sans một chút.
- **Táo bạo một chỗ.** Một yếu tố đáng nhớ, còn lại yên. Trước khi chốt, "soi gương và bỏ bớt một món".
- **Lập kế hoạch hai lượt.** Lượt 1: kế hoạch token + bố cục. Lượt 2: soát kế hoạch so với brief; phần nào là "cái mình sẽ làm cho mọi brief tương tự" thì sửa, ghi lại đã đổi gì và vì sao. Chỉ sau đó mới viết code.
- **Sàn chất lượng, không cần khoe:** responsive, focus bàn phím nhìn thấy, tôn trọng reduced motion, tương phản đạt, bảng màu hài hoà.

### 8.3 Chữ trong giao diện
- Chữ có mặt chỉ để giúp hiểu và dùng. Viết từ góc nhìn người dùng, gọi tên theo cách họ hiểu (vd. "Thông báo", không gọi "cấu hình webhook").
- Nút nói đúng việc sẽ xảy ra ("Lưu thay đổi", không ghi "Gửi"). Một hành động giữ cùng một tên suốt luồng: nút "Đặt chỗ" thì thông báo sau đó là "Đã đặt chỗ".
- Lỗi nói rõ chuyện gì đã xảy ra và cách sửa, không xin lỗi, không mơ hồ. Màn rỗng là lời mời hành động.
- Viết thường kiểu câu, động từ đơn giản, không chữ đệm. Mỗi đoạn chữ làm đúng một việc.
