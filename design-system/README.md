# Design system framework

Bản 0.3 · 27/11/2026 · đã gộp ý từ skill `frontend-design` và `canvas-design` của Anthropic

Đây là một framework để biến **một brief lớn** (ví dụ "thiết kế website mang không khí sa mạc sử thi", "app chọn ghế rạp phim tối giản kiểu Apple") thành một giao diện **liền mạch**. Brief được chia thành các subtask nhỏ cho agent design (Codex, Claude…) làm, và mọi subtask đều bám chung một hệ thống, nên không ra các hộp rời nhau.

Framework áp dụng được cho cả web và mobile.

## Cấu trúc

| File | Lớp | Nội dung |
|---|---|---|
| [01_WORKFLOW.md](01_WORKFLOW.md) | A (chung) | Quy trình 8 pha: brief → nghiên cứu art direction → token → bố cục → subtask theo từng phần → asset → motion → QA tổng |
| [02_FOUNDATIONS.md](02_FOUNDATIONS.md) | A (chung) | Luật không đổi theo theme: lược đồ token, mô hình lớp, thứ bậc, không lồng khung, ngôn ngữ trạng thái, checklist QA |
| [03_PROMPTS.md](03_PROMPTS.md) | A (chung) | Template master prompt, subtask prompt, định dạng handoff, prompt QA |
| [themes/quiet-canvas-android.md](themes/quiet-canvas-android.md) | B (cụ thể) | Theme "Quiet Canvas" cho app chọn ghế (Android): audit repo, giá trị token, thành phần, trạng thái ghế |
| [examples/epic-desert-web.md](examples/epic-desert-web.md) | Ví dụ | Brief kiểu "website mang không khí phim sa mạc sử thi" được chia thành subtask hoàn chỉnh |

## Cách dùng nhanh

1. Viết brief, dán vào **Master prompt** (03_PROMPTS.md §1). Agent sẽ chạy pha 1–4 và trả về: moodboard, file theme (token), kế hoạch bố cục và danh sách subtask.
2. Bạn duyệt theme + kế hoạch. Đây là cổng duy nhất bắt buộc phải có người duyệt.
3. Với từng subtask, dán **Subtask prompt** (§2) + file theme + handoff của subtask trước.
4. Mỗi subtask kết thúc bằng ảnh chụp và **handoff** (§3). Subtask sau đọc handoff trước khi làm.
5. Cuối cùng, chạy **QA tổng** (§4) trên toàn bộ sản phẩm.

## Ba ý chính

- **Theme là thứ duy nhất thay đổi giữa các dự án.** Luật bố cục, thứ bậc, trạng thái, QA trong 02_FOUNDATIONS.md giữ nguyên. Theme "Dune-like" và theme "Apple tối giản" chỉ khác nhau ở giá trị token và bộ từ vựng hình ảnh.
- **Bố cục trước, thành phần sau.** Agent phải viết kế hoạch lớp/vùng/tiêu điểm cho cả trang trước khi thiết kế bất kỳ phần nào.
- **Ảnh render thật là bằng chứng.** Mỗi subtask đều phải chụp ảnh, so với mục tiêu rồi mới bàn giao.

Bản 0.1 (một file DESIGN_SYSTEM.md) đã được tách vào 02_FOUNDATIONS.md và themes/quiet-canvas-android.md.

## Dùng kèm skill của Anthropic

Repo công khai [anthropics/skills](https://github.com/anthropics/skills) có hai skill hợp với framework này. Cả hai đều theo **license Apache 2.0** (mã nguồn mở, được dùng và sửa, cần giữ thông báo license). Framework chỉ diễn đạt lại ý, không chép nguyên văn.

| Skill | Làm gì | Dùng ở đâu trong framework | Ý đã gộp vào |
|---|---|---|---|
| `frontend-design` | Hướng dẫn thẩm mỹ khi dựng UI web (HTML/React/CSS) | Nguyên tắc dùng cho mọi nền tảng. Code mẫu của nó là web, **không dùng trực tiếp cho app Android** | 02_FOUNDATIONS §8 (bẫy mặc định, cấu trúc là thông tin, táo bạo một chỗ, chữ trong giao diện), P1 (bắt rễ từ chủ đề), P3 (lập kế hoạch hai lượt, tự soát), P7 (một khoảnh khắc chuyển động) |
| `canvas-design` | Viết "tuyên ngôn thị giác" rồi vẽ thành ảnh tĩnh PNG/PDF | P2: tạo ảnh mục tiêu/moodboard để các subtask và QA so vào. **Không** liên quan tới Canvas vẽ ghế trong app | P2 (tuyên ngôn, ảnh mục tiêu, lượt sửa chỉ gọt không thêm) |

**Có dùng được trên gói Pro không?** README của repo ghi rằng các skill mẫu này **đã có sẵn cho các gói trả phí trên Claude.ai**. Người dùng cần bật chúng trong phần cài đặt Skills theo hướng dẫn "Using skills in Claude" ở support.claude.com. Muốn tự tải skill riêng lên thì cũng làm ở chỗ đó.

Với Claude Code, cài qua plugin marketplace:
```
/plugin marketplace add anthropics/skills
/plugin install example-skills@anthropic-agent-skills
```
Sau đó chỉ cần nhắc tên skill trong prompt, vd. "dùng skill canvas-design để làm ảnh mục tiêu cho tuyên ngôn trong design/moodboard.md".

Lưu ý: README của repo cũng nói các skill này chủ yếu để minh hoạ, và hành vi thực tế trong Claude có thể khác. Codex không đọc được skill của Claude. Khi giao việc cho Codex, hãy dán các prompt trong 03_PROMPTS.md; những prompt này đã chứa sẵn các ý chính.
