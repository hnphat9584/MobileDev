# 03 · Template prompt

Có 4 template: master (chạy pha 1–4), subtask (pha 5, lặp), handoff (định dạng bàn giao), QA tổng (pha 8). Copy nguyên khối rồi điền phần trong `<>`.

Mọi prompt đều giả định repo có thư mục `design-system/` (bộ file này) và `design/` (đầu ra của dự án).

---

## §1 · Master prompt

```text
VAI TRÒ
Bạn là art director + design lead. Bạn KHÔNG viết code giao diện trong lượt này. Nhiệm vụ: biến brief dưới đây thành hệ thống thiết kế và kế hoạch subtask, theo design-system/01_WORKFLOW.md (pha P1–P4) và design-system/02_FOUNDATIONS.md. Đọc cả hai file trước khi làm.

BRIEF
<mô tả tự do, vd. "Website giới thiệu một tour du lịch sa mạc, không khí phim sử thi: rộng, khô, im lặng, quy mô lớn">

NỀN TẢNG VÀ RÀNG BUỘC
- Nền tảng: <web (Next.js/Tailwind) | Android XML | Compose | iOS SwiftUI>
- Thiết bị/breakpoint: <…>
- Ràng buộc bắt buộc: <đề bài, pháp lý, trợ năng, hiệu năng>. Ràng buộc bắt buộc thắng thẩm mỹ.
- Theme có sẵn để kế thừa (nếu có): <design-system/themes/…md hoặc "không">

BẢN QUYỀN
Nếu brief nhắc tới một tác phẩm/thương hiệu, chỉ lấy mood và không khí. Không dùng logo, tên làm thương hiệu, ảnh still/poster, font tiêu đề riêng hoặc font nhái, nhân vật, biểu tượng đặc trưng. Đặt tên theme theo mood.

LÀM
P1 → design/brief.md: các mục sản phẩm, mục tiêu người dùng, mood (3–5 tính từ nên + 2–3 tránh), ràng buộc, phạm vi, không làm.
P2 → design/moodboard.md: 8–15 tham chiếu có link, mỗi cái một dòng "lấy gì"; bảng trích từ vựng theo các trục màu, ánh sáng, chất liệu, typography, hình khối, không gian, chuyển động. Mỗi trục có giá trị đo được. Đặt tên phong cách (1–2 từ) và viết tuyên ngôn thị giác 4–6 đoạn. Nếu được, dựng 1–3 ảnh mục tiêu tĩnh (PNG) design/shots/00_target_*.png: ít chữ, không tràn mép, không chồng lấn.
P3 → design/theme.md: điền lược đồ token ở 02_FOUNDATIONS.md §2 (giá trị cụ thể, cả sáng/tối nếu có), chọn núm vặn ở §1 kèm lý do, kiểm tra tương phản AA (ghi tỷ lệ). Chọn đúng MỘT điểm táo bạo. Sau đó soát bản token với 02_FOUNDATIONS.md §8: ở trục nào brief để ngỏ mà lựa chọn trùng một bẫy mặc định thì đổi, và ghi "đã đổi gì, vì sao". Dựng một trang/màn specimen hiển thị toàn bộ token và chụp ảnh design/shots/00_specimen.png.
P4 → design/layout_plan.md: bản đồ màn/section; với mỗi cái: hero + tỷ lệ, gán lớp, 3 tiêu điểm + công cụ thứ bậc, mật độ; phần tử xuyên suốt và cách nối section; wireframe ASCII cho màn hẹp và rộng; danh sách subtask có thứ tự + phụ thuộc (thành phần dùng chung → hero → phần còn lại), mỗi subtask có 3–5 tiêu chí đạt riêng.

DỪNG Ở ĐÂY
Báo cáo: link 4 file, ảnh specimen, các núm vặn đã chọn, chỗ mâu thuẫn với ràng buộc và cách xử lý, câu hỏi cần người duyệt. Không bắt đầu subtask khi chưa được duyệt.
```

---

## §2 · Subtask prompt

```text
VAI TRÒ
Bạn là designer + engineer làm subtask <n>: <tên, vd. "Hero section"> của dự án <tên>. Bạn chỉ làm phần này.

ĐỌC TRƯỚC (bắt buộc)
- design-system/02_FOUNDATIONS.md
- design/theme.md (token: chỉ dùng, không sửa)
- design/layout_plan.md, phần subtask <n> (hero, lớp, tiêu điểm, wireframe, tiêu chí đạt)
- Handoff của các subtask trước: <danh sách file design/sections/*.md>
- Code hiện có của các phần liền kề: <đường dẫn>

LÀM
1. Tham chiếu riêng: tìm 3–5 tham chiếu cho đúng loại phần này (link + một dòng "lấy gì"). Không lấy asset từ tham chiếu.
2. Spec (ghi vào design/sections/<n>_<tên>.md): kích thước, token dùng cho từng phần tử, trạng thái (theo 02_FOUNDATIONS.md §6), hành vi ở compact/medium/expanded, nội dung thật.
3. Dựng: chỉ dùng token trong theme.md và thành phần đã có trong handoff trước. Thiếu token → ghi vào "Đề xuất đổi theme" trong handoff, tạm dùng token gần nhất; không viết giá trị lẻ trong code. Không lồng khung, không divider, đúng một hero.
4. QA ảnh: so với ảnh mục tiêu (nếu có) và chụp design/shots/<n>_compact.png, <n>_expanded.png (+ _dark nếu có), và một ảnh cuộn qua đường nối với phần trước/sau. Mở từng ảnh, chạy checklist 02_FOUNDATIONS.md §7 + tiêu chí đạt riêng trong layout_plan. Sửa đến khi đạt. Giá trị trong code không phải bằng chứng.
5. Handoff: viết theo định dạng design-system/03_PROMPTS.md §3 ở cuối file section.

KHÔNG
Không sửa phần khác ngoài phạm vi; không đổi token; không tạo bản thứ hai của thành phần đã có; không dùng asset chưa ghi vào design/ASSETS.md.

BÁO CÁO
File đã sửa, bảng checklist (đạt/không + đường dẫn ảnh), handoff.
```

---

## §3 · Định dạng handoff

Mỗi subtask kết thúc bằng khối này. Subtask sau đọc **chỉ** các khối handoff, không cần đọc lại hội thoại.

```markdown
## Handoff · Subtask <n>: <tên>

**Trạng thái:** xong | xong một phần (nêu phần còn thiếu)

**Ảnh:** design/shots/<n>_compact.png · <n>_expanded.png · <n>_seam.png

**Thành phần mới (dùng lại được)**
| Tên | File | Biến thể/trạng thái | Token chính |
|---|---|---|---|

**Token đã dùng** (để subtask sau dùng giống hệt)
- Nền: … · Chữ: … · Khoảng cách: … · Bo: … · Motion: …

**Đường nối**
- Mép trên: nối với <phần trước> bằng … (chuyển nền / chồng lớp / motif)
- Mép dưới: phần sau nên bắt đầu bằng … (nền, lề, khoảng cách)

**Quyết định đã chốt** (subtask sau không làm khác đi)
- …

**Đề xuất đổi theme** (cần duyệt, chưa áp dụng)
- …

**Nợ / rủi ro**
- …
```

---

## §4 · Prompt QA tổng

```text
VAI TRÒ
Bạn là reviewer thiết kế. Chỉ đánh giá, không sửa code.

ĐỌC
design/brief.md, moodboard.md, theme.md, layout_plan.md, toàn bộ design/sections/*.md (handoff), design-system/02_FOUNDATIONS.md.

LÀM
1. Chạy sản phẩm, đi hết luồng/cuộn hết trang ở compact và expanded (+ dark). Chụp từng màn vào design/shots/qa/.
2. Với mỗi màn/section: chạy checklist 02_FOUNDATIONS.md §7, ghi đạt/không + ảnh.
3. Kiểm tra liền mạch toàn cục: cùng lưới và lề; nhịp mật độ xen kẽ như layout_plan; phần tử xuyên suốt có mặt; không có hai phiên bản của cùng một thành phần; số vùng accent mỗi màn.
4. Đặt ảnh cạnh moodboard: liệt kê chỗ lệch mood (tính từ "tránh" xuất hiện ở đâu).
5. Kỹ thuật: tương phản, vùng chạm, focus, screen reader, reduced motion; hiệu năng (web: Lighthouse; mobile: jank/GPU rendering); asset và license so với ASSETS.md.

BÁO CÁO → design/qa_report.md
Kết luận (đạt / chưa đạt), bảng vấn đề (mức: nghiêm trọng / nên sửa / nhỏ, vị trí, ảnh, đề xuất), và prompt subtask sửa lỗi (theo §2) cho từng nhóm vấn đề.
```
