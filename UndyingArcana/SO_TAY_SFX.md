# Sổ tay làm SFX cho Undying Arcana

Viết ngày 2026-12-21, sau hai lần thử không đạt với Stable Audio 3:
- vòng 1: tiếng nhòe, thiếu lực, sai ý;
- nhạc: nghe không ổn, và tiếng bị lặp đơn điệu khi đánh liên tục.

Sổ tay tổng hợp các bài hướng dẫn làm âm thanh game ở mục 9. Con số nào có ghi "(điểm xuất phát)" là giá trị mình đặt để thử: các nguồn gần như không đưa thông số cụ thể, nên phải chỉnh lại bằng tai.

---

## 1. Rút ra từ lần thử vừa rồi

1. **Một file AI tạo ra không phải là một SFX hoàn chỉnh.** Âm thanh game chuyên nghiệp hầu như luôn ghép từ nhiều lớp (3–8 lớp cho một phép thuật). Mình đã lấy nguyên một bản AI rồi chỉ nén và tăng âm lượng, nên âm thanh thiếu phần mở đầu sắc, thiếu độ nặng, hoặc thiếu đuôi.
2. **Lực của tiếng đánh nằm ở vài mili giây đầu và ở dải trầm.** Bản AI vòng 1 mất 145–208 ms mới lên tới đỉnh. Một cú đánh tốt cần phần mở đầu nhanh và một lớp trầm ngắn, gọn.
3. **Đổi cao độ ngẫu nhiên không đủ để hết đơn điệu.** Cần nhiều biến thể thật sự khác nhau, khác cả phần mở đầu, thân và đuôi, rồi mới lệch nhẹ cao độ và âm lượng ở mỗi lần phát.
4. **Nhạc dài từ một model 433M chạy CPU thì không giữ được cấu trúc.** Chỗ nối vòng lặp chỉ khớp 0,31–0,64 vì bài đi lang thang, không có đoạn nào lặp lại. Với nhạc, cần một nguồn khác (mục 8).

---

## 2. Cấu trúc một tiếng SFX: 4 lớp

| Lớp | Vai trò | Dải tần (điểm xuất phát) | Độ dài |
|---|---|---|---|
| **Mở đầu** (transient) | Đánh dấu đúng khoảnh khắc chạm; cho cảm giác sắc | 2–8 kHz, cắt dưới 500 Hz | 5–30 ms |
| **Thân** (body) | Cho biết vật gì đang va vào vật gì; to nhất | 200 Hz–3 kHz | 50–300 ms |
| **Trầm** (sub/weight) | Độ nặng, cú đấm vào bụng | 40–120 Hz, cắt trên 200 Hz | 80–250 ms, tắt gọn |
| **Đuôi** (tail) | Cho tiếng tắt dần tự nhiên, không bị cụt | tùy (vang kim loại, rền, lửa cháy) | 0,2–1,5 s |

Theo các nguồn:
- Thiếu mở đầu thì tiếng bị bí. Có mở đầu mà thiếu thân thì tiếng mỏng, nghe như đồ chơi.
- Mỗi lớp giữ một làn tần số riêng. Nếu lớp trầm đã lo dải dưới, cắt dải trầm của mọi lớp khác để chúng không giẫm lên nhau.
- Các lớp mở đầu phải trùng đúng một thời điểm thì mới hòa thành một cú đánh. Nhưng đừng chồng quá nhiều lớp mở đầu, vì đỉnh sẽ quá gắt. Có thể lệch vài mili giây.
- Không để im lặng trước phần mở đầu. Chỉ vài mili giây cũng làm hành động có cảm giác trễ.
- Lớp thân thường to nhất. Lớp mở đầu có thể nhỏ hơn bạn nghĩ mà vẫn sắc, vì tai nghe tốc độ chứ không nghe độ lớn.
- Lớp trầm phải ngắn và tắt gọn. Trầm kéo dài sẽ làm các đòn đánh liên tục nhòe vào nhau.
- Bão hòa nhẹ (saturation) làm tiếng dày và nghe to hơn mà không tăng đỉnh.
- Không nén mạnh toàn bộ, vì đánh liên tục sẽ mất độ động và bị "bơm". Không cho vang (reverb) nặng vào bản khô.

---

## 3. Công thức cho từng loại âm thanh của mod

Mỗi công thức ghi nguồn cho từng lớp:
- `[synth]`: tự tổng hợp bằng `gen_sounds.py` hoặc numpy.
- `[AI]`: một bản Stable Audio đã cắt ngắn, chỉ dùng như một lớp.
- `[CC0]`: bản ghi âm thật có giấy phép CC0, chỉ khi bạn đồng ý dùng nguồn này.

### 3.1 Chém kiếm, vũ khí cận chiến
1. **Whoosh** trước cú chạm, 80–200 ms: tiếng gió quét, cao độ tăng dần theo tốc độ vung `[AI]` hoặc `[synth]`: nhiễu qua bộ lọc band-pass quét 400 Hz → 3 kHz.
2. **Mở đầu**: tiếng "tách" kim loại rất ngắn, 5–15 ms `[synth]`.
3. **Thân**: tiếng lưỡi kiếm va vào giáp, khác nhau theo vật bị chém (giáp, thịt, đá) `[AI]`.
4. **Trầm**: một nhịp sine 55–80 Hz quét xuống, dài 120 ms `[synth]`. Thay đổi riêng lớp này đủ để biến cùng một đòn từ nhẹ thành tàn phá.
5. **Đuôi**: tiếng ngân kim loại ngắn, 200–400 ms.

Đòn kết liễu hoặc đòn nạp lực: hạ tiếng nền một chút, thêm tiếng riser ngắn, rồi bung full đòn đánh.

### 3.2 Nổ
1. **Mở đầu**: tiếng "rắc" hoặc nổ đanh, 10–30 ms.
2. **Thân**: khối nổ, nhiễu có lọc, 200–500 ms.
3. **Trầm**: boom 40–70 Hz, dài 300 ms, có quét cao độ xuống.
4. **Đuôi**: tiếng rền và mảnh vỡ rơi, 0,8–2 s. Đây là lớp dễ thay nhất để có biến thể.

Tiếng nổ ở xa: bớt phần mở đầu, cắt dải cao, kéo dài đuôi.

### 3.3 Phép thuật
Mỗi phép cần một **cử chỉ** người chơi nghe ra được: nạp, phóng, trúng.
- **Lửa**: tiếng "phụt" lúc phóng, lớp lửa cháy lách tách, rồi nổ nhỏ khi trúng. Gói RPG Magic 2 làm quả cầu lửa bằng synth, không dùng tiếng lửa thu thật.
- **Băng**: tiếng kính hoặc tinh thể vỡ, chuông cao, đuôi ngân dài có delay.
- **Sét**: nguồn là nhiễu trắng hoặc hồng, cắt thành từng đợt "rẹt", thêm tiếng "đùng" trầm.
- **Gió, phép bí ẩn**: chuông và synth có delay ở đuôi để phép không tắt cụt. Biến điệu (modulation) cao độ và bộ lọc.

### 3.4 Quái vật, zombie, boss
- Pitch xuống thì sinh vật nghe to và đáng sợ hơn, pitch lên thì nhỏ hơn.
- Ghép nhiều nguồn: một tiếng thú pitch xuống vẫn nghe ra con thú đó, nên phải trộn thêm.
- Có thể trộn cả nguồn không phải tiếng kêu: kim loại, tiếng cào. Guild Wars 2 từng dùng dây xích xe đạp.
- Boss: thêm lớp trầm và độ vang lớn.
- Tiếng gầm lặp y hệt sẽ phá cảm giác nhập vai, nên càng cần nhiều biến thể.

### 3.5 Cổng, riser, whoosh
- Riser tạo sự chờ đợi trước cú đánh, giống hồi trống.
- Cổng mở = riser 1–2 s (nhiễu lọc quét lên cộng âm sắc tăng dần), bung một tiếng "phụt" và trầm, rồi một tiếng ù năng lượng đều.

---

## 4. Chống lặp đơn điệu

1. **4–6 biến thể thật** cho mỗi tiếng hay phát (chém, nổ, phép cơ bản, bước chân quái). Mỗi biến thể khác cả phần mở đầu, thân và đuôi. Một ví dụ cho tiếng súng: 4 bản tiếng gần, 3 bản cơ khí, 4 bản đuôi, 2 bản chi tiết, trộn ngẫu nhiên.
2. **Lệch cao độ nhẹ ở mỗi lần phát**: khoảng 0,9–1,1 là chuẩn hay dùng. Với tiếng hay lặp, dùng hẹp hơn: ±3% cao độ, ±2 dB âm lượng. Lệch nhiều quá nghe như "chuột chũi".
3. **Cao độ để mang thông tin**: đòn combo tăng một nửa cung (pitch x1,06) mỗi đòn; va chạm mạnh phát cao hơn.
4. **Có tiếng phải giữ nguyên** để người chơi nhận ra ngay, như cảnh báo boss hay báo đầy mana. Đừng ngẫu nhiên hóa chỉ cho có.
5. **Trong Minecraft 1.12.2**:
   - `sounds.json` có `pitch`, `volume`, `weight` cho từng file.
   - Game có thể chọn trùng file hai lần liền, không chặn được bằng JSON.
   - Mod có thể lệch pitch ở mỗi lần gọi `Fx.sound`, và tự xoay vòng biến thể bằng các sự kiện con (ví dụ `slash_heavy_a`/`_b`) nếu cần chặn trùng liền.

---

## 5. Âm lượng và mix

- **Không chuẩn hóa mọi file lên 0 dBFS.** Chừa khoảng trống vì nhiều tiếng phát cùng lúc.
- **Giữ mức đều trong cùng một bộ.** Dùng chung một thước đo cho cả bộ, như đo RMS hoặc LUFS phần to nhất.
- **Mức tham khảo:** PlayStation hướng dẫn -24 LUFS cho cả game trên console và -18 LUFS cho máy cầm tay, đỉnh -1 dBTP. Với từng SFX trong mod, so với tiếng gốc của Minecraft và của mod hơn là theo con số tuyệt đối.
- **Nghe trong mix đầy đủ, không nghe riêng lẻ.**
- **Tiếng có vị trí trong thế giới phải mono** (đã đúng trong `audio_post`).
- **Tiếng của người chơi khác hoặc tiếng ở xa** chỉ cần ít lớp hơn và không cần lớp trầm.

---

## 6. Lỗi hay gặp

- Thiếu lớp cơ khí hoặc vật liệu, nên chỉ còn một tiếng "bùm" chung chung.
- Chỉ có một file duy nhất, nên lặp như máy sau vài giây.
- Đuôi dài trên đòn đánh nhanh, khiến các đòn nhòe vào nhau.
- Mọi lớp chung một dải tần, nên khi nhiều tiếng phát cùng lúc thì thành một mớ.
- Âm lượng không đều trong bộ.
- Không lưu lại thông số synth, nên không làm lại được. Ở mod này, giải pháp là công thức JSON ở mục 7.

---

## 7. Quy trình mới đề xuất

1. **Công thức thay vì một file.** Mỗi âm thanh là một công thức trong `tools/sfx_recipes.json` gồm danh sách lớp. Mỗi lớp có:
   - nguồn (hàm synth, file AI đã cắt, hoặc file CC0);
   - độ lệch thời gian (ms), độ lớn (dB);
   - lọc thông cao và thông thấp (Hz), pitch;
   - bao âm (envelope) gồm attack, hold, decay.
2. **`tools/sfx_build.py`** dựng từ công thức:
   - tự sinh N biến thể bằng cách đổi lớp nguồn, pitch ±3–8% từng lớp và độ lệch thời gian;
   - kết thúc bằng bão hòa nhẹ và chuẩn hóa về mức của bộ;
   - lưu kèm thông số để dựng lại được.
3. **AI chỉ làm nguyên liệu**: dùng Stable Audio để tạo lớp thân hoặc đuôi (tiếng lửa, tiếng rền, tiếng thú), không làm cả tiếng.
4. **Đo trước khi gửi**: `audio_score.py` kiểm tra attack dưới 15 ms, tỉ lệ trầm và độ đều giữa các biến thể. Chỉ gửi bạn nghe khi đã qua các ngưỡng này.
5. **Bạn nghe theo cặp A/B** với âm thanh cũ, trong game, bằng resource pack.

---

## 8. Nhạc: cần nguồn khác

Stable Audio 3 Small-Music chạy CPU không đạt. Các hướng còn lại:

| Hướng | Ưu | Nhược |
|---|---|---|
| Nhạc có sẵn giấy phép CC0 hoặc CC-BY (ví dụ OpenGameArt; phải kiểm từng bài) | Do người soạn, có cấu trúc, lặp được | Phải lọc kỹ giấy phép; CC-BY cần ghi tên tác giả |
| Stable Audio 3 Medium trên dịch vụ online của Stability | Chất lượng cao hơn bản Small | Có thể tốn phí; cần bạn tạo tài khoản và tự đồng ý điều khoản |
| Tự soạn bằng code (MIDI và nhạc cụ tổng hợp), vòng lặp ngắn 16–32 nhịp | Lặp hoàn hảo; tự kiểm soát | Mất công; chất lượng phụ thuộc bộ tiếng nhạc cụ |
| Đặt người soạn nhạc | Tốt nhất | Có chi phí |

---

## 9. Nguồn

- [How to design a weapon sound for video games — Splice](https://splice.com/blog/design-weapon-sound-video-games/)
- [What Makes Combat Hits Feel Heavy in Action Games? — eXputer](https://exputer.com/features/what-makes-combat-hits-feel-heavy-action-games/)
- [How to Design Weapon Sounds for Games — Violet Recording](https://violetrecording.com/how-to-design-weapon-sounds/)
- [How to Design Sound Effects for Games — Violet Recording](https://violetrecording.com/how-to-design-sound-effects-for-games/)
- [How to Design a Creature or Monster Sound — Violet Recording](https://violetrecording.com/how-to-design-a-creature-sound/)
- [Making of RPG Magic 2 Sound Pack — Game Developer](https://www.gamedeveloper.com/audio/making-of-rpg-magic-2-sound-pack)
- [The Power of Pitch Shifting — Game Developer](https://gamedeveloper.com/audio/the-power-of-pitch-shifting)
- [Designing Creature Vocals — Sound Ideas](https://sound-ideas.com/blogs/sound-ideas/designing-creature-vocals-part-1)
- [How animal sounds are made in games — PC Gamer](https://www.pcgamer.com/how-animal-sounds-are-made-in-games)
- [Loudness processing best practices — Audiokinetic](https://audiokinetic.com/loudness-processing-best-practices-series-chapter1-loudness-measurement-part1)
- [Maximizing your audio budget using pitch variation — Uppsala University](https://babel.speldesign.uu.se/2018/03/01/2018-03-01-maximizing-your-audio-budget-using-pitch-variation/)
