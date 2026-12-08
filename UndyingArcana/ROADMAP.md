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
- Đã test bằng `/uaselftest` trên server ẩn (145/145 đạt, gồm trại, raid, lính đánh thuê, zombie biome, võ thuật, thực phẩm, stamina, phe, hang ổ, Boss Compass). Chưa thử trên client thật và nhiều người chơi: hình model/texture, anim, kim Boss Compass, màn Martial.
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

## Thể lực và thức ăn (0.6.0)
- [x] Chạy (5/s), nhảy (5), vung đòn trúng mục tiêu (4-10 theo vũ khí) tốn stamina; đánh trúng không còn hồi +6. Hết stamina thì "thở dốc" tới khi hồi lại 30%: không chạy nhanh, nhảy thấp, đòn đánh yếu 50% và chậm hơn.
- [x] Đói làm giảm stamina tối đa và tốc độ hồi; ăn đủ 5 nhóm thì +20 stamina tối đa và hồi nhanh hơn.
- [x] Buff Well Fed (6 loại, mỗi lúc 1 buff) từ đồ nấu chín, món nấu nồi, và 7 công thức nồi có tên. Nồi nhận thêm đường, trứng, lúa mì, nấm, cacao.
- [x] Đồ ăn cùng loại tự gộp stack trong túi đồ và Icebox (hạn dùng lấy trung bình).
- [ ] Cân lại số liệu sau khi chơi thật (mức tốn stamina, thời gian buff).

## Kinh tế, quest clan và relic (0.6.0)
- [x] Cân lại Soul Coin: zombie thường 1-2, elite +5-8, bandit 2-5 (chief 15-25), lính phe 2-4, boss phe 35-50 (chia mọi người gần), wraith 3-5, boss 40-60, King 120-160; +5%/tuần (tối đa +50%), x1.5 trong Blood Moon. Núm chỉnh trong `balance.json` (`coinMult`, `coinPerWeek`, `coinWeekMax`, `bloodMoonCoinMult`, `eventCoins`).
- [x] Căn cứ rẻ hơn: lập 300, nâng cấp 600/1200/2000/3200; lương NPC 8-18/ngày.
- [x] Quest dùng chung trong clan: mọi tiến độ cộng cho cả clan (kể cả người offline), mỗi người tự nhận đủ thưởng.
- [x] 105 relic mới (tổng 158): 45 relic hiệu ứng, 12 relic clan, 15 relic bị nguyền, 18 relic huyền thoại rơi từ boss, 15 relic active. Engine hiệu ứng theo dữ liệu (RelicFx).
- [x] 17 set relic (14 set mới), thưởng 2/3/4 món; 3 set cũ có thêm mốc 4 món.
- [ ] Cân lại số liệu relic và coin sau khi chơi thật.

## Vũ khí (0.7.0)
- [x] 14 nhóm vũ khí (Blade, Iai, Fencer, Dual, Heavy, Crusher, Reach, Lance, Chain, Fist, Thrown, Caster, Bow, Gun), mỗi nhóm có số đòn combo, hệ số từng đòn, đòn kết và nội tại riêng. Stance Agile +1 đòn, Breaker -1 đòn nhưng stagger và +8% vào mục tiêu có giáp.
- [x] Giáo, glaive, halberd, scythe, trident, pike, gậy, roi và lance đánh xa hơn 3 ô (tối đa +2,5 ô với roi).
- [x] Vũ khí ném (dao, chakram, boomerang, javelin, rìu ném): chuột phải để ném, món đồ vẫn nằm trong tay và có thời gian hồi. Chỉ ném được khi tay phụ trống hoặc cầm catalyst.
- [x] Vũ khí phép: chuột trái bắn phép tốn mana (wand bắn nhanh, staff nổ AoE, orb tự đuổi, scepter nảy xích, rune đặt bẫy); phát thứ 4 mạnh hơn.
- [x] Shortbow kéo nhanh và vừa chạy vừa bắn; longbow kéo chậm, mạnh hơn, xuyên mục tiêu và zoom; crossbow phải nạp rồi mới bắn (bolt xuyên 2); repeater nạp 1 lần bắn 3 phát.
- [x] Cấp vũ khí 1-10 lưu trong item (giết quái, elite, boss, đòn kết), +2% sát thương mỗi cấp, chọn talent ở cấp 3/6/9 bằng phím J (mỗi nhóm vũ khí 9 lựa chọn).
- [x] Tier chỉ quyết định sát thương gốc và độ bền; chất lượng roll ngẫu nhiên. Vũ khí có affix theo chất lượng; reforge ở Relic Forge (coin + 1 relic shard, 10% lên 1 bậc chất lượng). Tab Combine nhận cả vũ khí: 3 vũ khí cùng chất lượng thành món đầu +1 bậc (tới Legendary), giữ affix cũ và thêm dòng mới.
- [x] Súng có tier Iron -> Soulforged (lưu trong NBT, ghép thêm nguyên liệu); băng đạn +1 mỗi tier.
- [x] 83 animation riêng cho từng nhóm vũ khí (góc nhìn thứ ba và thứ nhất) cùng tư thế cầm; dữ liệu ở `assets/undyingarcana/anim/weapons.json`, sinh và xem trước bằng `tools/weapon_anim.py --preview <thư mục>`.
- [x] Hit-stop: đòn kết trúng đích khựng lại 2–4 tick tại điểm chạm (nặng thì lâu hơn).
- [x] Cầm vũ khí ở tay phụ khi có Better Combat Rebirth: animation vũ khí nhường cho Better Combat.
- [x] Sửa đồ bằng bàn chế tạo (ghép 2 món cùng loại) không còn xoá dữ liệu: món tốt hơn giữ chất lượng, affix, cấp, talent, enchant; ngọc của món kia được trả lại.
- [x] Cân bằng theo bảng DPS đo bằng selftest (`ua_dps.txt`): cận chiến đơn mục tiêu nằm trong 10,7–18,6; giảm Dual/Fist, tăng Heavy/Crusher, halberd, scythe, nỏ, repeater, cannon; cung thường tăng theo cấp.
- [x] Cân bằng ở cấp cao (Soulforged cấp 30/60): tier nhân theo tỉ lệ thay vì cộng phẳng; Strength cho wraps/gauntlets/claws còn +0,7%/điểm; đòn thường tầm xa không ăn bonus rank của kỹ năng và tăng theo cấp theo tỉ lệ; longbow ×1,75; súng giảm nhẹ. Cận chiến giữ 0,78–1,32× trung vị ở mọi mốc.
- [ ] Chơi thử: cảm giác combo, độ trễ khi đánh xa, animation trong game, cân bằng talent và affix.

## Phép: nền tảng và tinh thông nguyên tố (0.8.0)
- [x] Sửa xung đột op 25: thả gồng phép không còn bị hiểu thành đòn tầm với (đòn tầm với chuyển sang op 28; entity id gửi bằng chuỗi nên không tràn).
- [x] Power có trần `20 + Magic/2` (tối đa 70), kẹp khi lưu và khi cast; cost của power tăng tuyến tính. Mỗi vòng gồng +25% mana, bằng mức +25% sát thương.
- [x] Nguyên tố thứ 2 của cùng một lần cast không tự phản ứng với nguyên tố 1; cần phép khác hoặc vũ khí.
- [x] Ultimate chung tính theo vai trò hình dạng (đơn mục tiêu 11, diện rộng 9, còn lại 10) thay vì sát thương gốc.
- [x] Phép On Parry tốn 50% mana.
- [x] Thưởng đa dạng: đổi phép +6%/bước (tối đa +30%), lặp lại −8%/lần (tối thiểu −32%), reset sau 8 s; hiện trên HUD.
- [x] Học đủ 8 nguyên tố từ Magic 0, miễn phí, vĩnh viễn.
- [x] Tinh thông riêng từng nguyên tố (cấp 1–10, XP = sát thương phép thực lên quái/boss; đường cong ở `balance.json` `masteryCurve`). Mỗi cấp +3% sát thương, −1,5% mana cho nguyên tố đó.
- [x] 72 nhánh (8 nguyên tố × cấp 3/6/9 × 3 lựa chọn) áp lên mọi phép của nguyên tố đó; đổi nhánh 150 coin/nhánh.
- [x] 8 Ultimate nguyên tố ở cấp 10: Sun Core, Ice Age, Thunder God, Eye of the Storm, Earthquake, Eclipse Night, Judgement, Pandemic.
- [x] Giao diện cây tinh thông (click nguyên tố đã học trong Grimoire); ô nguyên tố hiện cấp và thanh XP; tooltip phép hiện cấp và nhánh.
- [x] Zombie của mod nhận Poison (trước đây là undead nên miễn Poison vanilla, nguyên tố Độc gần như vô dụng với chúng).
- [ ] Chơi thử: giao diện, hình ảnh các nhánh và 8 Ultimate, cân bằng nhánh, tốc độ lên cấp thật.
- [x] Cơ chế 2: kẻ địch học phép và Lich Gương (0.9.0, mục dưới).
- [x] Cơ chế 3: vũ khí khắc phép (0.10.0, mục dưới).
- [x] Cơ chế 4: cuộn phép và Thư viện phép (0.11.0, mục dưới).
- [ ] Cơ chế tiếp theo (mỗi cái một plan riêng): ma pháp trận, thời gian, luật vùng, hợp phép, biến hình.

## Kẻ địch học phép và Lich Gương (0.9.0)
- [x] Thích nghi theo từng người chơi: sát thương phép lên zombie/boss được nhớ theo nguyên tố, giảm một nửa sau mỗi 5 phút. Từ 1.500 sát thương gần đây, nguyên tố chiếm >40/55/70% thì horde kháng nó 15/30/45% (mức I/II/III), và nhận +20% từ nguyên tố khắc chế (Lửa↔Băng, Sét↔Đất, Gió↔Độc, Bóng tối↔Ánh sáng). Đòn vũ khí không bị kháng. Cấu hình `adapt*` trong `balance.json`.
- [x] Hiển thị: dòng "⚠ Horde adapted" trên HUD, chat khi lên/xuống mức, `/uazombie info`, hạt kháng và hạt khắc chế khi trúng đòn.
- [x] Boss Lich Gương (id 19, `mirror_lich`, 340 HP): P1 mảnh gương, vòng băng, dịch chuyển; P2 chép phép cast nhiều nhất của người chơi gần đó và niệm lại (17 hình dạng diễn lại thành đòn boss có cảnh báo, chỉ trúng người chơi, hiệu ứng theo nguyên tố); P3 chép phép thứ hai, phép 10 vòng thành Ultimate (cảnh báo 3 s, ×2, 30 s một lần), phản 30% sát thương của nguyên tố đã chép.
- [x] Mirror Sigil (ban đêm, cần một phép đã cast 20 lần), có trong Boss Night; rơi thêm 1–2 Arcane Scroll.
- [ ] Chơi thử: hình và màu Lich, độ dễ đọc của cảnh báo, độ khó P3, cảm giác "phải đổi nguyên tố" khi farm.

## Vũ khí khắc phép (0.10.0)
- [x] Khắc 1 phép của Grimoire lên vũ khí cận chiến (nút ⚒ trong Grimoire: bấm đúp để khắc, giá 150 coin; Shift-click để xoá, miễn phí). Vũ khí giữ bản chụp graph, tên phép và người khắc; đổi chủ vẫn dùng được, nhưng luôn tính mana, Magic, mastery và trần power của người cầm. Không cho khắc Restore Mana, Cast Spell, event khác On Cast, và cung/súng/catalyst/vũ khí ném.
- [x] Mỗi nhát gồng ≥ 90% sinh phép theo hình nhát (35% sát thương, 12% mana): Chém (cung 140° + sóng lưỡi liềm 6 ô), Chém rộng (220°), Đâm (tia 8 ô), Nện (nổ phía trước, hất lên), Xoay (nova), Lướt. Kiểu nhát theo archetype và bước combo; scythe/glaive/halberd/staff kết liễu bằng Xoay.
- [x] Đòn kết liễu bung cả graph đã khắc vào mục tiêu phía trước (70% sức mạnh, 50% mana, hồi riêng 3 s, không tính mastery slot).
- [x] Phép 2 nguyên tố đổi nguyên tố từng nhát nên combo tự kích phản ứng. Sát thương là sát thương phép: cộng XP tinh thông, bị horde thích nghi.
- [x] Tooltip "⚒ Engraved", gợi ý thứ tự nhát; hạt nguyên tố quanh tay; chương GuideBook "Spell Engraving". Cấu hình `engrave*` trong `balance.json`.
- [ ] Chơi thử: Fx có khớp animation vung không, tần suất và mana mỗi nhát, độ mạnh so với cast thường, nút Khắc trong Grimoire.

## Cuộn phép và Thư viện phép (0.11.0)
- [x] Cuộn trắng (3 giấy + lapis + túi mực → 3 cuộn; Shop 15 coin). Cầm cuộn trắng, mở Grimoire, bấm đúp ✎ để viết phép thành Cuộn niệm: 3 lần dùng, tốn 30 coin và 150% mana một lần cast.
- [x] Cuộn niệm: chuột phải để cast ngay, không cần Grimoire, nguyên tố, mana hay gồng; hồi 1 s; hết lượt thì cháy thành tro. Sức mạnh của người viết được "đóng băng" (Magic, tinh thông, trần power, ×0.85), nên ai đọc cũng gây cùng sát thương. Người đọc không nhận XP tinh thông. Không cho Ultimate, Arcane Art, Restore Mana, Cast Spell và trigger On Hit/Kill/Hurt; cho phép Every X s.
- [x] Chia sẻ thiết kế dùng Spell Blueprint có sẵn (nút Print), không thêm item mới.
- [x] Thư viện phép (tab Library của Soul Exchange): đăng phép kèm giá 0–1000 (phí 20, tối đa 5 phép mỗi người), người mua nhận Blueprint, tác giả nhận 90% kể cả khi offline (trả lúc đăng nhập). Lưu ở `ua_library`.
- [x] Cổ cuộn: boss rơi 40%, là cuộn niệm của các combo mẫu (Steam Reaction, Shatterflame, Vortex Meteor…) ở Magic 60. Shift + chuột phải để nghiên cứu thành Blueprint.
- [x] Chương GuideBook "Spell Scrolls & the Spell Library". Cấu hình `scroll*`, `library*`, `ancientChance` trong `balance.json`.
- [ ] Chơi thử: tab Library, nút ✎, texture cuộn, giá và cân bằng (×0.85, 3 lượt, 30 coin cộng mana).

## Gỡ mod quái ngoài
Server còn 24 mod quái/liên quan. Có thể gỡ sớm vì trùng chức năng elite affix của mod: Champions, Rough Mobs 2
(Rough Mobs 2 còn gây lag worldgen ở Nether). Progressive Bosses xem lại khi có boss phe. Mỗi lần gỡ: thử trên world test trước.

## Đã chốt (2026-12-07)
1. Bảo vệ khối: khóa hết với người ngoài clan và liên minh (không phá/đặt khối, không mở rương, cửa, máy móc). Đồng minh dùng theo quyền khách.
2. Quan hệ clan: chỉ hợp tác PvE. Không có chiến tranh clan; thành viên và đồng minh không gây sát thương nhau.
3. Công thành Blood Moon: có. Shrine có máu, zombie trong vùng nhắm vào Shrine; vỡ = mất chặn spawn tới sáng.
4. NPC: 6 loại như mục NPC ở trên.
