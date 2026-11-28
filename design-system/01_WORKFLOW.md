# 01 · Quy trình: từ một brief lớn đến giao diện liền mạch

Áp dụng cho web và mobile. Mỗi pha có **đầu vào**, **đầu ra** (một file cụ thể) và **cổng kiểm tra**. Pha sau chỉ đọc đầu ra của pha trước, không đọc lại toàn bộ hội thoại. Nhờ vậy, mỗi subtask có thể do một agent khác làm mà vẫn giữ được sự đồng bộ.

```
Brief
 └─ P1 Phân tích brief ............ brief.md
 └─ P2 Nghiên cứu art direction ... moodboard.md
 └─ P3 Chuyển thành token ......... theme.md          ← CỔNG DUYỆT (người)
 └─ P4 Kế hoạch bố cục + subtask .. layout_plan.md    ← CỔNG DUYỆT (người)
 └─ P5 Subtask 1..N (lặp) ......... sections/<n>.md + ảnh + handoff
 └─ P6 Asset + license ............ ASSETS.md
 └─ P7 Motion ..................... motion.md
 └─ P8 QA tổng .................... qa_report.md
```

Thư mục gợi ý trong repo: `design/` chứa các file trên, `design/shots/` chứa ảnh chụp.

---

## P1 · Phân tích brief → `brief.md`

Chuyển brief tự do thành các mục cố định:

| Mục | Câu hỏi |
|---|---|
| Sản phẩm | Là gì, ai dùng, dùng trên thiết bị nào (web desktop/mobile, Android, iOS) |
| Chủ đề và thế giới của nó | Ngành, chất liệu, vật dụng, từ ngữ riêng của lĩnh vực. Đây là nguồn của lựa chọn thị giác **riêng**: app cho trẻ 8 tuổi và dashboard cho nhà phân tích tài chính phải trông khác nhau từ gốc. Nếu brief không nói rõ, agent tự đề xuất một chủ đề cụ thể và xin xác nhận |
| Mục tiêu người dùng | 1–3 việc người dùng đến để làm |
| Mood | 3–5 tính từ (vd. "rộng, khô, nặng, im lặng, cổ xưa") và 2–3 tính từ **đối lập** để tránh (vd. "không neon, không vui nhộn, không sci-fi bóng bẩy") |
| Ràng buộc bắt buộc | Đề bài, pháp lý, trợ năng, hiệu năng, tech stack. **Ràng buộc bắt buộc luôn thắng thẩm mỹ** |
| Phạm vi | Danh sách màn/trang/section cần làm |
| Không làm | Những gì nằm ngoài phạm vi |

Cổng: mọi mục có câu trả lời; mood có cả tính từ "nên" và "tránh".

---

## P2 · Nghiên cứu art direction → `moodboard.md`

Mục tiêu là trích ra **từ vựng hình ảnh** có thể chuyển thành token, không chỉ gom ảnh đẹp.

1. **Tìm 8–15 tham chiếu**, mỗi cái kèm link và một dòng "lấy gì từ đây". Nên lấy từ nhiều nguồn khác nhau:
   - Thế giới thực liên quan đến mood (kiến trúc, vật liệu, phong cảnh, nhiếp ảnh, typography in ấn).
   - Sản phẩm số cùng loại có chất lượng cao (Awwwards, Mobbin, Godly, Land-book, site thật).
   - Nguyên tắc nền tảng (Apple HIG, Material 3, WCAG).
2. **Trích từ vựng** thành bảng:

| Trục | Câu hỏi trích | Ví dụ trích |
|---|---|---|
| Màu | Bảng 5–8 màu, màu nào là nền, màu nào là nhấn, tỷ lệ | "cát 70%, đá sẫm 20%, cam nung 1 điểm nhấn" |
| Ánh sáng | Nguồn sáng, độ tương phản, bóng | "nắng gắt từ trên, bóng cứng, không glow" |
| Chất liệu | Bề mặt phẳng/hạt/giấy/kim loại | "grain mịn 3–4%, không bóng" |
| Typography | Họ chữ (serif/sans/mono), độ rộng, cách viết hoa, giãn chữ | "sans rộng, in hoa giãn chữ cho nhãn nhỏ, serif cho đoạn dài" |
| Hình khối | Bo góc, đường nét, tỷ lệ, lưới | "góc vuông, đường ngang dài, tỷ lệ siêu rộng 2.39:1" |
| Không gian | Mật độ, khoảng trắng, tỷ lệ chữ/ảnh | "rất thưa, một tiêu điểm mỗi màn hình" |
| Chuyển động | Tốc độ, kiểu easing, hướng | "chậm, nặng, trượt ngang, không bounce" |
| Âm thanh/nhịp (tuỳ chọn) | Nhịp cuộn, cách lộ nội dung | "lộ dần theo cuộn như đi qua cồn cát" |

3. **Viết "tuyên ngôn thị giác"** (lấy ý từ skill `canvas-design`): đặt tên cho phong cách bằng 1–2 từ (vd. "Quiet Canvas", "Epic Desert"), rồi viết 4–6 đoạn ngắn về không gian và hình khối, màu và chất liệu, tỷ lệ và nhịp, bố cục và cân bằng, thứ bậc. Mỗi ý chỉ nói một lần. Tuyên ngôn mô tả **cảm giác** cần đạt, chưa phải layout. Các subtask sau dùng nó làm chuẩn để hỏi "phần này có thuộc về phong cách này không".
4. **Ảnh mục tiêu (tuỳ chọn, rất nên có)**: dựng 1–3 ảnh tĩnh (PNG/PDF) thể hiện tuyên ngôn, vd. một poster/key art hoặc một màn hình mẫu vẽ phẳng. Mục đích là có một "sao Bắc Đẩu" bằng hình để mọi subtask và vòng QA so vào, thay vì so với chữ. Có thể dùng skill `canvas-design` cho bước này (xem README). Quy tắc khi dựng: ít chữ, không phần tử nào tràn mép hay chồng lên nhau, lượt sửa thứ hai chỉ **gọt** cái đã có chứ không thêm hình mới.
5. **Ghi các điều cấm về bản quyền**: xem mục "Brief theo theme có bản quyền" ở cuối file.

Cổng: mỗi trục có ít nhất một giá trị cụ thể, có thể đo được (không chỉ "sang trọng").

---

## P3 · Chuyển thành token → `theme.md` (CỔNG DUYỆT)

Điền các giá trị từ moodboard vào **lược đồ token chung** ở 02_FOUNDATIONS.md §2. Lược đồ (tên vai trò) giữ nguyên giữa các dự án; theme chỉ điền giá trị.

- Màu: nền, nền lõm, viền, chữ chính/phụ, **một** accent, màu trạng thái. Kiểm tra độ tương phản WCAG AA (chữ thường ≥ 4.5:1, chữ lớn ≥ 3:1).
- Chữ: 1–2 họ font có license phù hợp (OFL/Apache), thang 5–7 cỡ, quy tắc viết hoa và giãn chữ.
- Khoảng cách: lưới cơ sở (4 hoặc 8), thang `space_*`.
- Bo góc, độ nổi, chất liệu (grain/texture nếu theme có), motion, icon set.
- **Tự soát bẫy mặc định** (lấy ý từ skill `frontend-design`): so bản token với danh sách "bẫy mặc định của AI" ở 02_FOUNDATIONS.md §8. Với mỗi trục mà brief để ngỏ, nếu lựa chọn trùng một bẫy thì phải đổi, hoặc ghi rõ vì sao brief này thật sự cần nó. Cách thử nhanh: hình dung một brief tương tự nhưng khác chủ đề; nếu bạn sẽ ra đúng bảng token này thì nó chưa phải lựa chọn riêng.
- **Một điểm táo bạo**: chọn đúng **một** yếu tố sẽ là thứ người ta nhớ (một cách xử lý chữ, một hình ảnh hero, một chuyển động). Mọi thứ khác giữ yên và kỷ luật.
- **Bản nháp trực quan**: một trang "specimen" (web: một HTML; mobile: một màn demo) hiển thị toàn bộ token. Chụp ảnh lại.

Cổng (người duyệt): ảnh specimen có đúng mood không và có giống ảnh mục tiêu không; tương phản đạt; đã soát bẫy mặc định; không có asset vi phạm bản quyền.

---

## P4 · Kế hoạch bố cục + chia subtask → `layout_plan.md` (CỔNG DUYỆT)

Thiết kế **toàn bộ trang/luồng** ở mức khung trước khi làm chi tiết bất kỳ phần nào.

1. **Bản đồ trang/màn**: liệt kê các màn (app) hoặc section (web, theo thứ tự cuộn).
2. Với mỗi màn/section, xác định:
   - **Hero** (nội dung chính, đúng một) và tỷ lệ chiếm màn.
   - **Lớp** theo 02_FOUNDATIONS.md §3: chrome, điều khiển ngữ cảnh, bề mặt nổi.
   - **Tiêu điểm**: 3 thứ người dùng thấy theo thứ tự, và công cụ tạo thứ bậc cho mỗi thứ.
   - **Nhịp**: mật độ (thưa/vừa/dày), để các section liền kề xen kẽ nhau thay vì đều đều.
3. **Đường nối giữa các phần** (đây là chỗ hay rời rạc nhất):
   - Phần tử xuyên suốt (lưới, đường kẻ chủ đạo, màu nền chuyển tiếp, một motif lặp lại).
   - Cách chuyển section (chồng lớp, chuyển màu nền theo token, không chia bằng khung).
4. **Wireframe chữ** (ASCII hoặc ảnh khối xám) cho từng màn/section, ở cả màn hẹp và rộng.
5. **Danh sách subtask**: mỗi subtask là một màn/section hoặc một hệ thống dùng chung (vd. "navigation + footer", "hệ thống thẻ sản phẩm"). Ghi rõ thứ tự và phụ thuộc. **Luôn làm theo thứ tự: thành phần dùng chung → hero/màn chính → phần còn lại.**

Cổng (người duyệt): wireframe toàn trang đọc thành một câu chuyện liền mạch; mỗi section có đúng một hero; có ít nhất một phần tử xuyên suốt.

---

## P5 · Subtask 1..N → `sections/<n>_<tên>.md` + ảnh + handoff

Mỗi subtask lặp lại 6 bước nhỏ. Template prompt ở 03_PROMPTS.md §2.

| Bước | Làm gì | Đầu ra |
|---|---|---|
| 5.1 Đọc | theme.md, layout_plan.md (phần của mình), handoff của các subtask trước | – |
| 5.2 Tham chiếu riêng | 3–5 tham chiếu **cho đúng phần này** (vd. "hero full-bleed với chữ lớn", "bảng giá tối giản"), mỗi cái một dòng "lấy gì" | Mục "Tham chiếu" trong file section |
| 5.3 Spec | Kích thước, token dùng, trạng thái, hành vi responsive, nội dung thật (không lorem ipsum) | Mục "Spec" |
| 5.4 Dựng | Code chỉ dùng token và thành phần đã có; thiếu token thì đề xuất thêm vào theme.md, không viết giá trị lẻ | Code |
| 5.5 QA ảnh | Chụp màn hẹp + rộng (sáng/tối nếu có), chạy checklist 02_FOUNDATIONS.md §7 + tiêu chí riêng của phần, sửa đến khi đạt | `design/shots/<n>_*.png` + bảng đạt/không |
| 5.6 Handoff | Viết handoff theo định dạng 03_PROMPTS.md §3 | Cuối file section |

Luật nhất quán giữa các subtask:
- Subtask **không được** đổi token có sẵn. Muốn đổi thì ghi vào handoff mục "Đề xuất đổi theme", để người hoặc master duyệt.
- Thành phần mới phải được ghi vào handoff để subtask sau dùng lại, không tạo phiên bản thứ hai.
- Mỗi subtask chụp kèm **phần trước và sau nó** (cuộn qua đường nối) để kiểm tra chỗ chuyển tiếp.

---

## P6 · Asset + license → `ASSETS.md`

Bảng: asset, nguồn (link), license, cách ghi công, đã kiểm tra chưa.

- Ưu tiên: font OFL (Google Fonts, Fontsource), icon ISC/MIT (Lucide, Phosphor), ảnh CC0 hoặc tự tạo (Unsplash/Pexels license riêng, đọc kỹ), texture tự tạo bằng code (noise, gradient nếu theme cho phép).
- Kiểm tra điều khoản "không dùng với AI" (vd. unDraw cấm).
- Không tải asset mà license không rõ.

## P7 · Motion → `motion.md`

Gom mọi chuyển động thành một bảng token (thời lượng, easing/spring, mục đích), kiểm tra:
- Chuyển động **không do người dùng kích hoạt** chỉ dùng tiết chế: một khoảnh khắc được dàn dựng (một chuỗi lúc tải trang hoặc một lần lộ nội dung) tốt hơn nhiều hiệu ứng rải rác. Section nào cũng fade-trượt-lên và thẻ nào cũng có hover là dấu hiệu "AI làm".
- Chuyển động **đáp lại hành động** của người dùng (mở, mở rộng, xác nhận) thì nên có, khi nó cho thấy cái gì vừa thay đổi.
- Mỗi chuyển động có mục đích (phản hồi, định hướng, liên tục); không có animation chỉ để trang trí.
- Có thể bị người dùng ngắt; tôn trọng `prefers-reduced-motion` / `areAnimatorsEnabled()`.
- Web: chỉ animate `transform` và `opacity`; mobile: không cấp phát trong frame.

## P8 · QA tổng → `qa_report.md`

Chạy prompt QA (03_PROMPTS.md §4) trên toàn bộ sản phẩm: cuộn/đi hết luồng ở màn hẹp và rộng, chụp từng màn, chạy checklist, kiểm tra **tính liền mạch giữa các phần** (cùng lưới, cùng nhịp, đường nối mượt), hiệu năng (Lighthouse cho web; GPU rendering/jank cho mobile), trợ năng (tương phản, vùng chạm, screen reader).

---

## Brief theo theme có bản quyền (phim, game, thương hiệu)

Khi brief là "theo phong cách phim X" (vd. Dune):

- **Chỉ lấy mood và không khí**: bảng màu chung chung (cát, đá, nắng gắt), tỷ lệ khung rộng, sự thưa thớt, nhịp chậm, cảm giác quy mô lớn. Đây là những thứ không thuộc sở hữu riêng của ai.
- **Không dùng**: logo, tên phim làm thương hiệu, ảnh still/poster/trailer, font tiêu đề riêng của phim (hoặc font nhái nó), nhân vật, biểu tượng/vật thể đặc trưng, nhạc, trích dẫn thoại, bố cục poster cụ thể.
- Tham chiếu trong moodboard ưu tiên **nguồn gốc của mood** (phong cảnh sa mạc thật, kiến trúc brutalist, typography in ấn) thay vì ảnh từ phim.
- Đặt tên theme theo mood ("Epic Desert", "Quiet Canvas"), không theo tên phim.
- Ghi rõ trong ASSETS.md rằng không có asset nào lấy từ tác phẩm gốc.
