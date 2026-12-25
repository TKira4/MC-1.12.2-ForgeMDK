# Plan: Âm thanh, nhạc và cutscene

Viết ngày 2026-12-21 trên code 0.31.0. Chưa làm gì trong code. Plan này làm trước Mùa tận thế (`PLAN_MUA_TAN_THE.md`); trận cuối của mùa sẽ dùng lại nhạc và hệ cutscene ở đây.

## 1. Hiện trạng

**Âm thanh**

- Mod có 56 âm thanh riêng, khai báo trong `ModSounds.ALL` và `sounds.json`. Tất cả do `tools/gen_sounds.py` tổng hợp bằng numpy, mono, mỗi file 5–20 KB, tổng 648 KB.
- **Thiếu 4 file:** `rift_pulse`, `meteor_whistle`, `eclipse_bell` và `turret_beam` được gọi trong `EntityAstralCalamity`, `LegendArts`, `MythicItems` và `GunLogic`, nhưng không có trong `sounds.json`. `Fx.sound` không tìm thấy thì im lặng bỏ qua, nên không ai thấy lỗi.
- Phần lớn hiệu ứng vẫn dùng âm thanh gốc của Minecraft. Ví dụ tiếng nổ 86 chỗ gọi, chém quét 38, dịch chuyển của enderman 35, tiếng bắn của blaze 35. `SpellSounds` còn phát chồng âm thanh riêng lên âm thanh gốc.
- Mọi loại zombie (Screamer, Necromancer, quái to…) dùng chung tiếng của zombie gốc.
- 13 boss dùng chung 3 âm thanh: `boss_awaken`, `boss_phase`, `boss_death`.
- **Sai thanh âm lượng:** `Fx.sound` luôn phát ở nhóm `PLAYERS`, nên tiếng boss, cổng và sự kiện đều theo thanh "Players" trong cài đặt âm thanh, không theo "Hostile" hay "Ambient".
- Không có nhạc. Trong cổng chỉ có một đoạn âm thanh nền ngắn phát lại mỗi 22–35 giây (`GateAtmosphereClient`).

**Cutscene**

- `FxCine` có viền đen, giật góc nhìn (FOV), chớp màn hình và vignette cho 6 khoảnh khắc: domain mở, tan, vỡ; biến hình; boss đổi pha; boss chết.
- `WeaponUltCine` có máy quay góc thứ ba theo kịch bản, chỉ áp dụng cho người tung chiêu cuối. Người xung quanh chỉ thấy một dòng chữ.
- Lệnh debug `cine` tắt mọi cutscene (`FxCine.off`). Màn cài đặt client (`GuiClientSettings`, file `client.json`) chưa có mục cho cutscene hay nhạc.

## 2. Mục tiêu

1. Không còn âm thanh bị thiếu, và có kiểm tra tự động để lỗi này không lặp lại.
2. Những âm thanh nghe nhiều nhất (phép, đòn đánh, zombie, boss) là âm thanh riêng của mod.
3. Có nhạc cho boss, Blood Moon, cổng và chiến thắng, theo thanh "Music" của game.
4. Có cutscene ngắn cho khoảnh khắc lớn, không bao giờ làm người chơi chết oan hoặc kẹt.

**Không làm trong đợt này:** lời thoại có giọng đọc, cutscene dài hơn 6 giây, camera tự do kiểu phim, thay âm thanh khối và bước chân.

## 3. Nguồn âm thanh và nhạc: Stable Audio 3

**Đã chốt (2026-12-21):** dùng Stable Audio 3 của Stability AI làm nguồn chính cho cả hiệu ứng và nhạc.

| Bản | Dùng cho | Cách chạy |
|---|---|---|
| Small-SFX (459M tham số, tối đa 2 phút, chỉ hiệu ứng) | Phép, đòn đánh, zombie, boss, sự kiện | Thử chạy trên máy này trước; không được thì dùng bản online |
| Small-Music (chỉ nhạc, tối đa 2 phút, chạy CPU) | Nhạc thử, nhạc nền phụ | Máy này |
| Medium (nhạc và hiệu ứng, tối đa 6 phút 20 giây) | Nhạc chính nếu Small-Music chưa đủ hay | App web, API của Stability hoặc fal.ai |

- **Giấy phép:** ba bản Small-SFX, Small và Medium có trọng số mở theo Stability AI Community License, dùng thương mại miễn phí khi doanh thu dưới 1 triệu USD/năm. Dùng qua app hoặc API thì theo Điều khoản dịch vụ của Stability và gói đăng ký. **Trước khi phát hành bản đầu có âm thanh AI**, đọc bản gốc của giấy phép và điều khoản (thông tin hiện có chủ yếu từ bài review), và kiểm tra quy định của CurseForge về nội dung do AI tạo.
- **Máy này (đã thử 2026-12-21):** Small-SFX và Small-Music chạy bằng CPU, môi trường ở `C:\Users\IMBA\Documents\GitHub\stable-audio-3` (1,4 GB, mô hình khoảng 3,5 GB mỗi bản trong cache Hugging Face). 1 hiệu ứng mất 6–7 giây, 40 giây nhạc mất khoảng 20 giây. Medium cần GPU và Flash Attention (chỉ có trên Linux), nên nhạc chất lượng cao hơn vẫn phải dùng bản online.
- **Lỗi đã gặp:** Small-SFX trả về nhiễu trắng bị cắt đỉnh khi được yêu cầu clip quá ngắn (1,2–2,2 giây). `sa3_generate.py` luôn tạo tối thiểu 3 giây, tự loại bản bị cắt đỉnh, rồi `audio_post.py --max` cắt lại cho đúng độ dài.
- **Giữ cách tổng hợp bằng code** (`gen_sounds.py`) cho tiếng giao diện, tiếng "glint", và lớp đầu tiếng (transient) để trộn với âm thanh AI khi tiếng đánh nghe bị nhòe.
- **Bù chỗ thiếu:** gói CC0 chỉ dùng khi Stable Audio không làm được một âm thanh cụ thể.
- Âm thanh của mod hiện có không bị thay ngay; chỉ thay khi bản mới nghe tốt hơn rõ rệt.

## 4. Kỹ thuật

### Âm thanh

- **Kiểm tra thiếu file:** `tools/check_sounds.py` quét mọi `ModSounds.id("...")` và `"undyingarcana:..."` dạng âm thanh trong code, so với `sounds.json` và thư mục `sounds/`. Chạy trong `gradlew build` để lỗi chặn build. Thêm một dòng vào `/uaselftest` kiểm tra từng tên trong `ModSounds.ALL` đã được đăng ký.
- **Đúng thanh âm lượng:** thêm `Fx.sound(..., SoundCategory)` và một bảng mặc định theo tên: `boss_*`, `eclipse_*` → HOSTILE; `ambient_*` → AMBIENT; `gate_door_*` → BLOCKS; còn lại giữ PLAYERS. Chỉ đổi nhóm, không đổi âm lượng.
- **Biến thể:** mỗi âm thanh đánh và phép có 2–3 bản trong `sounds.json` để không bị lặp đơn điệu. Minecraft tự chọn ngẫu nhiên, không cần code thêm.
- **Chống ồn:** giới hạn số lần phát cùng một âm thanh gần một chỗ, kiểu bộ đếm `hitTick` / `hitCount` đã có trong `SpellSounds`, áp cho mọi tiếng nổ và trúng đòn. Âm thanh riêng thay âm thanh gốc chứ không phát chồng lên.
- **Zombie và boss:** `EntityUAZombie.getAmbientSound/getHurtSound/getDeathSound` chọn theo `ZType`. Mỗi boss có tiếng xuất hiện, đổi pha và chết riêng; boss nào chưa có thì dùng tiếng chung như bây giờ.

### Quy trình tạo âm thanh

- **Mẫu mô tả cố định** cho từng nhóm (phép theo hệ, đòn đánh, zombie, boss, cổng, nhạc), lưu trong `tools/audio_prompts.json`. Hiệu ứng có tiền tố `TrackType: SFX,`. Cùng nhóm dùng cùng mẫu, chỉ đổi phần chi tiết, để phong cách đồng bộ.
- **Mỗi âm thanh tạo 4–8 bản**, nghe và chọn 2–3 bản làm biến thể. File gốc chưa xử lý để ngoài repo (`audio_raw/`, thêm vào `.gitignore`), không đưa vào jar.
- **`tools/audio_post.py`** dùng ffmpeg đã có sẵn qua `imageio_ffmpeg`:
  - Cắt khoảng lặng đầu và cuối, làm mờ ngắn ở hai đầu.
  - Cân âm lượng theo nhóm để tiếng phép không to hơn tiếng boss.
  - Hiệu ứng: mono 44,1 kHz, để Minecraft phát theo vị trí. Nhạc: stereo.
  - Nhạc lặp: Stable Audio 3 không có chế độ lặp, nên script tìm điểm cắt trùng nhịp và nối mép (crossfade) để vòng lặp không bị giật.
  - Xuất Ogg vào `sounds/` và cập nhật `sounds.json`.
- **`CREDITS_AUDIO.md`:** mỗi file ghi mô hình, bản (local hay online), mô tả, seed và ngày tạo, để làm lại được và chứng minh nguồn gốc.
- **Duyệt bằng tai:** mỗi lô được nghe trong game, ở đúng tình huống (giữa trận, nhiều tiếng cùng lúc), trước khi commit.

### Nhạc

- Một lớp client `MusicDirector`, tick mỗi 10 tick, chọn bản nhạc theo thứ tự ưu tiên: trận cuối > boss gần (dựa vào danh sách boss mà `BossHud` đã nhận) > Blood Moon (cờ từ gói `MsgMoon` đã có) > trong cổng (chủ đề của `GateAtmosphereClient`) > không phát.
- Phát bằng một lớp `MovingSound` lặp lại, nhóm MUSIC, khai báo `"stream": true` trong `sounds.json`. Chuyển bài thì giảm dần âm lượng bài cũ trong khoảng 2 giây rồi mới bật bài mới. Khi nhạc của mod đang chạy thì chặn nhạc gốc bằng `PlaySoundEvent` (cách lệnh debug `sound` đang làm).
- Không cần gói tin mới: client đã có đủ thông tin để chọn bài.
- Danh sách đề xuất, mỗi bài khoảng 1,5–2 phút, lặp liền mạch:

| Bài | Khi nào |
|---|---|
| Boss | Boss thường trong 48 khối |
| Boss lớn | Undying King, Astral Calamity, Pantheon IV |
| Blood Moon | Suốt đêm Blood Moon ngoài Overworld |
| Cổng: hầm mộ | Mọi cổng trong 8 chủ đề, cho đến khi có bài riêng |
| Cổng: lửa / băng / hư không | Có thể để sau; đầu tiên dùng chung bài hầm mộ |
| Chiến thắng | Đoạn ngắn 5–8 giây khi hạ boss, phá cổng, qua Blood Moon |

- **Dung lượng:** jar hiện 21 MB. Giới hạn nhạc ở 8 MB (Ogg stereo khoảng 96 kbps), để jar không quá 30 MB.

### Cutscene

Một lớp `Cutscene` phía client dùng chung các khối có sẵn: viền đen, FOV và chớp của `FxCine`, góc nhìn thứ ba của `WeaponUltCine`, và chữ tiêu đề lớn. Server gửi một gói mới (mã 38) gồm loại cảnh, entity và thời lượng. Plan Mùa tận thế đổi sang mã 39 và 40.

| Cảnh | Thời lượng | Nội dung |
|---|---|---|
| Boss xuất hiện, lần đầu gặp loại boss đó | 3,5 giây | Viền đen, quay mặt về boss, phóng to, tên và danh hiệu boss, tiếng xuất hiện riêng |
| Boss xuất hiện, các lần sau | 1,5 giây | Chỉ tên boss và tiếng, không động vào camera |
| Blood Moon lên | 3 giây | Ngửa camera lên trăng, tiếng tù và, dòng chữ. Client tự bật khi nhận `MsgMoon`, không cần gói tin mới |
| Chiến thắng | 2 giây | Mở rộng cảnh boss chết của `FxCine`, thêm đoạn nhạc thắng |

**Luật an toàn (bắt buộc):**

- Trong lúc chiếu cảnh boss xuất hiện, boss đứng yên và không bị đánh. Người đang xem không nhận sát thương.
- Không đụng camera của người bị đánh trong 3 giây trước đó, đang trong domain, đang ở góc nhìn chiêu cuối, hoặc đang mở giao diện. Những người này chỉ thấy chữ.
- Bấm phím di chuyển hoặc nhảy là bỏ qua cảnh. Trả lại góc nhìn ban đầu ngay cả khi thoát game hoặc chết giữa cảnh.
- Server nhớ "đã xem boss này" cho từng người trong `Stats.data` (ví dụ `ua_seen_boss`), không nhớ ở client, để đổi máy vẫn đúng.

**Cài đặt client mới:** Cutscene: Đầy đủ / Rút gọn (chỉ chữ) / Tắt. Nhạc của mod: Bật / Tắt (âm lượng theo thanh Music của game). Lưu vào `client.json`, hiển thị trong `GuiClientSettings`, có đủ tiếng Anh và tiếng Việt.

**Rủi ro:** quay camera quanh boss (camera rời khỏi người chơi) cần một entity camera chỉ ở client. Việc này dễ lỗi với render và chunk, nên plan không dùng. Nếu sau này muốn có, làm thử riêng một bản trước.

## 5. Thứ tự làm

| Đợt | Bản | Nội dung | Xong khi |
|---|---|---|---|
| A | 0.31.1 | 4 âm thanh thiếu (tổng hợp cùng kiểu `gen_sounds.py`), `check_sounds.py`, sửa nhóm âm lượng | Build báo lỗi nếu xóa thử một file; 4 âm thanh phát được trong game; boss theo thanh Hostile |
| Thử | Không phát hành | Thử Stable Audio 3: thử chạy Small-SFX trên máy này, viết `audio_post.py`, tạo 6 hiệu ứng (1 phép, 1 đòn đánh, 1 zombie, 1 tiếng boss, 1 tiếng nổ, 1 tiếng cổng) và 1 vòng nhạc Blood Moon | Bạn nghe trong game và quyết định dùng tiếp, trộn với tổng hợp, hay quay về gói CC0 |
| B | 0.32.0 | Âm thanh phép, đòn đánh, zombie theo loại, chống ồn | Không còn tiếng nổ gốc trong phép; 20 zombie và 4 người tung phép cùng lúc không bị rè hay mất tiếng |
| C | 0.32.0 | `MusicDirector` và 4 bài đầu: Boss, Boss lớn, Blood Moon, Cổng | Chuyển bài mượt; nhạc gốc không chen vào; tắt trong cài đặt là im ngay |
| D | 0.33.0 | Cutscene và cài đặt; mockup từng cảnh trước khi code | Cả 4 cảnh chạy với 1 và 3 người; mọi luật an toàn ở trên được thử từng trường hợp |
| E | 0.33.0 | Tiếng riêng cho 13 boss, đoạn nhạc chiến thắng | Mỗi boss có ít nhất tiếng xuất hiện và tiếng chết riêng |

Đợt A nhỏ và sửa lỗi thật, có thể phát hành ngay sau khi chơi thử 0.31.0. Đợt Thử làm song song với A được, vì chỉ tạo file và script, không đổi code của mod. Mùa tận thế chuyển thành 0.37.0 trở đi. Số bản trong bảng trên là dự tính ban đầu; số thật nằm trong `ROADMAP.md`.

## 6. Kiểm tra

- Mỗi đợt chạy toàn bộ `/uaselftest` cũ, cộng kiểm tra âm thanh đã đăng ký.
- Âm thanh, nhạc và camera chỉ chạy ở client, server tự kiểm tra không được. Mỗi đợt có danh sách thử tay và chơi thật với ít nhất 2 người.
- Đo jar sau mỗi đợt có thêm file âm thanh.

## 7. Cần bạn chốt

1. **Chạy Stable Audio 3 ở đâu:** đề xuất thử Small-SFX trên máy này trước (cần cài PyTorch và tải mô hình, mình sẽ hỏi trước khi cài); nhạc thì dùng app web hoặc API, có thể mất phí theo gói.
2. **Cutscene mặc định:** đề xuất "Đầy đủ" cho lần đầu gặp boss, "Rút gọn" cho các lần sau.
3. **Dung lượng nhạc:** đề xuất tối đa 8 MB, khoảng 4–6 bài.

## 8. Nguồn tham khảo về Stable Audio 3

- https://stability.ai/news-updates/meet-stable-audio-3-the-model-family-built-for-artistic-experimentation-with-open-weight-models
- https://stability.ai/explainers/can-ai-generated-music-be-used-commercially
- https://arxiv.org/abs/2605.17991
- https://the-decoder.com/stability-ai-launches-stable-audio-3-0-with-up-to-six-minute-tracks-and-open-weights/
