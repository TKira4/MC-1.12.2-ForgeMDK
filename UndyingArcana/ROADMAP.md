# Undying Arcana – Lộ trình (cập nhật 2026-12-07, bản 0.6.0)

Gộp từ plan cũ (chat "Xử lí lỗi", project Tool) và yêu cầu mới: căn cứ, thành viên, liên minh, thuê NPC đều nằm trong Soul Shrine.
Trạng thái đã đối chiếu với code ngày 2026-12-07.

## Thứ tự làm

| Giai đoạn | Nội dung | Phụ thuộc |
|---|---|---|
| 0 | Vận hành + nền tảng: pregen, loot.json, file config | – |
| 1 | Soul Shrine = lõi căn cứ: clan, liên minh, bảo vệ, độ bền khối, NPC chức năng | Mockup GUI |
| 2 | Phe Bandit (trại, raid căn cứ, lính đánh thuê) + zombie theo biome | GĐ 1 (raid cần căn cứ) |
| 3 | Võ thuật M1, M2, M3, M5, M6 | Độc lập, làm song song được |
| 4 | Cult of the Undying, Bone Legion, thú đột biến + boss phe, hang ổ, Boss Compass + manual theo phe (M4) | GĐ 0 (loot.json) |
| 5 | Rogue Mage thành phe, Wraith, quái dưới lòng đất | GĐ 4 |
| Xuyên suốt | Gỡ mod quái ngoài theo từng phe thay thế; concept art trước mỗi đợt quái | – |

## Giai đoạn 0 – Vận hành và nền tảng
- [ ] Pregen world bằng Chunk-Pregenerator (Overworld ~3000 block, Nether ~1000), xem SERVER_CHANGES mục 45.
- [x] `config/undyingarcana/loot.json` (0.6.0): bảng drop zombie theo loại + bảng cho Bandit, phe, boss phe, trại; tự thêm bảng mới khi cập nhật; `/uareload`.
- [x] `config/undyingarcana/balance.json` (0.6.0): giới hạn zombie, mục tiêu spawn ngày/đêm/Blood Moon, tăng theo tuần, elite, máu boss, Bandit, zombie biome, phe, hang ổ.

## Giai đoạn 1 – Soul Shrine thành lõi căn cứ
Kế thừa plan cũ (Base Core 5 cấp, độ bền khối theo cấp, danh sách tin cậy, 5 NPC chức năng, GUI lõi cần mockup), nhưng gắn vào Soul Shrine
và đổi "danh sách tin cậy" thành clan + liên minh. Chơi một mình = clan 1 người.

**Tiến độ**
- [x] 0.5.0: clan, lập/dời căn cứ ở Shrine, 5 cấp lõi + nâng cấp, bảo vệ vùng (khóa hết với người ngoài, nổ không phá khối), chặn spawn, độ bền khối,
  vai trò + bảng quyền, liên minh + quyền khách, không đánh nhau, kho clan + log, `/clan`, `/c`, `/ac`, GUI 5 tab, chương Guide.
- [x] Công thành Blood Moon: 1/3 zombie gần căn cứ nhắm Shrine, thanh máu kiểu boss, vỡ thì mất chặn spawn và độ bền khối tới sáng.
- [x] NPC: Lính gác, Cung thủ, Pháp sư hồi máu, Thợ rèn, Thương nhân, Nông dân, Thợ mỏ; tab NPC, phí thuê + lương ngày từ kho, chết thì sáng hôm sau quay lại.
- [x] HUD đồng minh (tên, máu, khoảng cách, hướng).
- [x] `/uaselftest`: 43 bước kiểm tra tự động, đạt 43/43 trên server dev.
- [ ] Thử thật với nhiều người chơi trên server (HUD đồng minh chỉ test được khi có 2 người thật).

**Lõi (Soul Shrine)**
- Mỗi clan 1 lõi. Đặt Shrine rồi bấm "Lập căn cứ" (đặt tên, tốn Soul Coin). Shrine chưa ai nhận vẫn chỉ là trạm phước lành như hiện tại.
- 5 cấp, nâng bằng Soul Coin + vật liệu: bán kính 16 / 24 / 32 / 40 / 48; số NPC 1 – 5; độ bền khối x1.5 / 2 / 3 / 4 / 5.
- Chặn zombie spawn trong vùng: đêm thường từ cấp 1; Blood Moon giảm 50% từ cấp 3, chặn hẳn ở cấp 5.
- Công thành Blood Moon (đã chốt): Shrine có máu, zombie trong vùng nhắm vào Shrine; Shrine vỡ = mất chặn spawn tới sáng, không mất căn cứ.

**Độ bền khối**
- Khối trong vùng căn cứ chịu đòn lâu hơn theo cấp (nhân thời gian phá của AIBreakThrough và của Bandit sau này).
- Lưu ý: server có Zombie Proof Doors; AI phá khối của mod hiện vẫn phá được cửa gỗ, cần thống nhất.

**Thành viên và liên minh**
- Vai trò: Chủ, Phó, Thành viên. Quyền: phá/đặt khối, mở rương, nâng cấp lõi, thuê/sa thải NPC, rút kho.
- Kho clan (Soul Coin) dùng trả lương NPC và nâng cấp.
- Liên minh clan – clan: đồng minh vào căn cứ theo quyền khách, không gây sát thương nhau, thấy nhau trên HUD, kênh chat chung.
- Chat clan `/c`, chat liên minh `/ac`.

**NPC**
- NPC chức năng thuê tại Shrine, trả lương Soul Coin mỗi ngày từ kho clan, hết tiền thì bỏ đi. Đã chốt 6 loại:
  Lính gác, Cung thủ, Pháp sư hồi máu, Thợ rèn (sửa đồ), Thương nhân (bán vật tư), Nông dân/Thợ mỏ (bỏ đồ vào rương căn cứ).
  Số NPC theo cấp lõi vẫn 1 – 5 (chọn loại nào tùy clan). Nông dân/Thợ mỏ làm sau cùng vì AI phức tạp nhất.
- Lính đánh thuê từ trại Bandit: thêm ở Giai đoạn 2 (mục Kinh tế của plan cũ).

**GUI**
- Mockup trước khi code. Tab: Căn cứ | Thành viên | Liên minh | NPC | Kho | Phước lành (tab hiện tại giữ nguyên, vẫn toàn server).

## Giai đoạn 2 – Bandit và zombie theo biome
- [x] Phe Bandit (0.6.0): trại nhỏ trong 1 chunk, cấp 1-3 theo khoảng cách spawn; raid căn cứ lúc chập tối (đánh Base Core, phá cửa gỗ/rào/kính theo độ bền khối); trại hồi lại sau 7 ngày; `/uabandits`.
- [x] Lính đánh thuê: hạ thủ lĩnh trại thì có 1 Mercenary, chuột phải thuê 120 coin / 3 ngày (gia hạn được), đi theo và đánh giúp.
- [x] Zombie theo biome: Frost (làm chậm), Husk (đói, không cháy nắng), Bog (độc), Cinder (Nether, đốt, kháng lửa); là dạng phủ lên 9 loại, có drop riêng.
- Đã test bằng `/uaselftest` trên server ẩn (105/105, gồm trại, raid, lính đánh thuê, zombie biome, võ thuật, thực phẩm, phe, hang ổ, Boss Compass). Chưa thử trên client thật và nhiều người chơi: hình model/texture, anim, kim Boss Compass, màn Martial.
- [ ] Gỡ mod khi đã có thay thế: Mad Villagers, IllagersPlus, Pillage & Plunder (Bandit); Fish's Undead Rising, Zombie Players, More Zombie Villagers, zombiehorsespawn (zombie biome).

## Giai đoạn 3 – Võ thuật
Đã có: Hand Wraps 4 tier; anim Brawler và Iron Leg; parry dùng chung, tính cả tay không.
- [x] M1: finisher theo tư thế (Rushing Strike / Sky Drop / Low Sweep); phím N đổi style + Flow (+20% 4 s); manual trùng: Sneak + chuột phải = Insight (+250).
- [x] M2: II cửa sổ combo dài hơn, III finisher ở đòn 3, IV passive mạnh hơn theo style, V finisher +25% và bật Flow.
- [x] M3: Iron Greaves (giày): đòn Iron Leg +2 rồi x1.2, finisher tư thế x1.25; công thức trong Guide.
- [x] M5: màn hình Martial (nút trên bảng Character K): 6 style, mastery, thưởng mốc, finisher tư thế, Greaves. Chưa xem trên client thật.
- [x] M6: anim đòn thường + finisher riêng cho Tiger Claw, Stone Fist, Flowing Palm, Arcane Fist. Chưa xem trên client thật.
- [x] M4: manual theo phe: thủ lĩnh Bandit Iron Leg, Cult Arcane Fist, Bone Legion Stone Fist, thú đột biến Tiger Claw, Rogue Mage Flowing Palm; boss phe rơi chắc chắn.

## Giai đoạn 4 – Phe mới và boss
- [x] Cult of the Undying (Cultist, Priest), Bone Legion (Legionary, Bone Archer, Standard-Bearer), thú đột biến (Mutant Boar, Mutant Spider); spawn theo nhóm, theo biome và ngày/đêm.
- [x] Boss phe + hang ổ: Undying Sanctum (High Priest), Legion Fort (Bone Legate), Mutant Den (Alpha Ravager), Renegade Tower (Archmage Renegade); boss dậy khi người chơi tới gần, chết thì hang nghỉ 7 ngày; Boss Compass; `/ualairs`.
- [ ] Gỡ mod: MutantBeasts, Better Animals Plus (phần quái), Multimob, Primitive Mobs khi có thay thế.

## Giai đoạn 5 – Rogue Mage, Wraith, dưới lòng đất
- [x] Rogue Mage thành phe (nguyên tố theo biome, dịch chuyển né), hang Renegade Tower + boss Archmage. Wandering Mage cũ giữ nguyên.
- [x] Wraith (bay xuyên tường, hút máu, cháy nắng) và Deep Burrower (dưới Y 45, độn thổ trồi lên cạnh mục tiêu).
- [ ] Gỡ mod: Spiders 2.0, End Spectre, Harvester's Night, Swamp, Deadly World (xem lại).

## Gỡ mod quái ngoài
Server còn 24 mod quái/liên quan. Có thể gỡ sớm vì trùng chức năng elite affix của mod: Champions, Rough Mobs 2
(Rough Mobs 2 còn gây lag worldgen ở Nether). Progressive Bosses xem lại khi có boss phe. Mỗi lần gỡ: thử trên world test trước.

## Đã chốt (2026-12-07)
1. Bảo vệ khối: khóa hết với người ngoài clan và liên minh (không phá/đặt khối, không mở rương, cửa, máy móc). Đồng minh dùng theo quyền khách.
2. Quan hệ clan: chỉ hợp tác PvE. Không có chiến tranh clan; thành viên và đồng minh không gây sát thương nhau.
3. Công thành Blood Moon: có. Shrine có máu, zombie trong vùng nhắm vào Shrine; vỡ = mất chặn spawn tới sáng.
4. NPC: 6 loại như mục NPC ở trên.
