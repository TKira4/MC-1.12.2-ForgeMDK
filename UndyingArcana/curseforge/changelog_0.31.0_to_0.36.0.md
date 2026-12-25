# Undying Arcana v0.36.0

Everything that is new since v0.30.0.

**Server and every player need this version: an older jar cannot join.**

## Tutorial
- A new character is guided one step at a time: spend stat points, make a weapon, use a skill, dodge, guard, practise on a dummy, get clean water, cook, get through the first night, claim the first reward. One card replaces the welcome text, the key list and the pop-ups, and your quests appear when it is done.
- It shows the keys you have set, in English or Vietnamese. Skip it or start it again with the button in the Journal. Characters you already have do not get it on their own.
- Quest tips no longer tell new players to use Z and C before those skills are open.

## Training Dummy
- Practise parries and dodges on a dummy that swings slowly and never hurts. After each blow a strip shows how early or late you pressed. Right-click it to switch between gold blows, red blows and both.
- The tutorial hands one out. More are made from 1 wool, 2 sticks and 1 wooden slab.

## Domain Expansion
- **Much bigger:** 30 blocks in radius (33 at Tier II, 35 at Tier III). Boss domains are 30 too, woven domains go from 6 to 32. A `balance.json` still holding the old default size gets the new one on load; your own values are kept.
- **No way out until it breaks:** monsters, other players, allies and the owner are all held inside. Pearls, chorus fruit, dashes, knockback, flight and portals do not get out. Anyone can still walk in. Gate dungeons may still move players, and woven domains can be left open.

## Smithing in the world
- Make weapons, guns and armor by hand: heat the piece in the **Smithing Forge**, strike it six times on the **Smithing Anvil**, quench it in the **Quenching Barrel**. Better timing gives better quality, up to Legendary; the same gear from a crafting table is Uncommon at best.
- What is in the barrel (water, oil, brine or lapis) picks a weapon's first affix or a piece of armor's enchantment.
- **Reforge** can raise quality by one, up to Exotic, and takes relics too.
- **Mythic** is the new highest quality: combine three Legendary weapons or relics at the Relic Altar for 1500 coins and a Mythic Core.

## Cooking Pot
- You see the food in the pot, the broth takes its colour, and a gauge shows how far it is.
- **Two fires:** magma or a lit furnace is gentle: the dish never burns and is kept warm. Fire or lava cooks twice as fast, but a dish left on it burns.
- **Quality:** stir with an empty hand when it bubbles up, add salt, use fresh food and take it at the right moment. A Perfect dish has a 20% stronger meal that lasts 50% longer. Left alone over a gentle fire it comes out as before.
- Raw meat and potatoes now count as cooked, but take longer. Cooking takes 12 to 26 seconds instead of 10. Food about to spoil makes a poor dish.

## The story, from the first night to the last morning
- Why do the dead get up, and why do you? After your first night, a girl with a lantern may look for you at dusk.
- Eight scenes, and twelve bosses that speak: the keepers of the last breaths have something to say when you meet them and when they fall. A missed or broken-off talk comes back another evening.
- Talks are played out as scenes: the camera moves, and she remembers what you said, when you missed her and how often you fell. Hold Space to skip. Being hurt ends a scene at once.
- What you hear depends on you: beat the ten in any order. The third scene shows what the first breath you took back has set right, the song comes once you have met the one who sings it, and firewood in your pack is noticed.
- Every scene has a place of its own: the graves Nell digs by the road, the vault of the ten candles, a market street on the far side of a gate, a palace nursery, an oak on a hill, a pass in a storm. They are only shown and change nothing in your world.
- When one of the ten falls, a light stays behind for ten minutes. Walk up to it to see who they were.
- **The Room of Ten Candles:** once she has told you of the red moon, every Soul Shrine has a way in, with or without a clan. One candle burns for each breath you took back, and everybody sees their own. Look into a flame to see that memory again, or ask Nell for an old story.
- **The end:** with all ten breaths, Nell tells you the rest in that room. Then call the Undying King and beat him. After that, be near open ground just before sunrise.
- The King can still be beaten at any time, with the same loot and quests, but without all ten breaths he gets up again and the story goes on. If you beat him together, each of you gets the end that fits your own story.
- What stays behind is a lantern. It gives light and nothing else, and it cannot be lost for good: look at the empty chair in the room.
- **After the end:** one debt is still open. Listen to the Traveling Arcane Merchant, then beat the Astral Calamity. It remembers that night too, and what you win changes the lantern for good. Beaten before the end, it says it will come again.
- The room is no hiding place: it stays shut in a fight, in a Blood Moon and while bandits raid your base. Nothing can be built, broken, hurt or left there, and you always come back to where you went in. Server owners: it uses dimension 78 (`roomDimension` in balance.json, same on server and clients).
- Whoever has beaten the Astral Calamity finds a fallen star in the Room of Ten Candles. It shows that memory again.
- Beaten bosses open a memory in the Bestiary. Bosses you beat before this update count, and older characters hear the scenes in order, one an evening. Only the Undying King, and the Astral Calamity after him, have to be beaten once more.
- The **Story** button in the Journal shows what to do next and lets you read scenes again, or turn the story down or off. It gives no power and holds nothing back.

## Frying Pan and Cutting Board
- **Frying Pan:** fry 1 to 3 foods over a fire, flip them at the right moment, then take them out. No water or bowl needed, and fried dishes stack to 8. The two fires work as for the pot.
- **Six pan recipes:** Bacon & Eggs, Mushroom Omelette, Pancakes, Fish & Chips, Caramel Apple, and Stir-Fry (from chopped food only).
- **Cutting Board and Kitchen Knife:** chop up to 8 meat, fish, vegetables or fruit at once. Chopped food cooks faster and makes a better dish, in the pot and the pan.
- The recipe viewer has a page for each.

## Water Dispenser
- A water tank block for your base. Put in a Cloth, Charcoal or Relic filter, pour in dirty water and drink it clean.

## Gate dungeons
- Clanmates and allies can enter a gate at any time, even after it has sealed.
- When one player steps into a room that seals, the whole party is drawn in.
- Monsters that pass through a wall no longer leave the run stuck.
- Wild gates appear less often and fewer stand at once.
- Rooms are lit well enough to fight in: rune tiles in the floor glow, and no corner is pitch black.

## Screen
- A new panel shows nearby bosses: distance, direction, coordinates and health.
- The gate map, tutorial card, allies and boss panels move below boss, event and domain bars instead of being covered by them.
- The gate map shows full names instead of cutting them off.
- What bosses say no longer runs into the chat or the quest list at large GUI scales: the chat moves up for a few seconds.
- The menu tabs show their full names, and the Bestiary no longer prints a boss title over its Echo Tier.
- Names of gates, events and domains stand under the boss bars instead of across the crosshair, and fit every screen size.
- The quest list slides away while you fight a boss. A boss with its bar on the screen is no longer listed a second time.
- Perks, blessings, boss notes and quest tips show their whole text.

## Bosses
- **Bosses above 1024 health really have it.** The game cut every creature off there: the Astral Calamity had 1024 of its 1400, and rank S gates, large groups and deep tower floors lost the rest. Those fights last longer now.
- **Every boss comes in its own way**: the Bone Colossus digs itself out of the ground, the Infernal Brute drops from the sky, the liches sink down over their runes. They cannot be hurt until they stand.
- **Every boss dies in its own way**, then crumbles before the burst.
- Bosses circle, close in and keep their eyes on you between moves. They rest for a moment after each move: that is your opening.
- Boss and zombie animations keep their timing for players who arrive late or log back in.
- Bosses stay visible at night and in dark arenas.
- **Every boss has a voice of its own**: it growls, roars as it comes and changes phase, and speaks its last. The twelve great bosses also have a warning call that is always the same: learn it, and you know when to get away.
- Blows of the bosses (blades, slams, ice, fire, lightning, wind) use the recordings of the mod, with many versions each.

## Fighting
- **Plain hits have weight:** a short pause on each hit, with a push and a sound that fit the weapon. A dagger flicks, a hammer stops you both.
- Fast weapons land every blow. Some used to be swallowed by the half second in which a hit creature cannot be hurt.
- Flowing Palm strikes with the open palm, the golem form punches straight ahead, and the storm form throws real lightning from one enemy to the next.
- Several skills no longer send their beam or lightning off in a wrong direction, and spears no longer sound like bows.

## Camps, lairs and bases
- **Bandit camps and the four lairs have land of their own:** a robbed cart by the road, a legion graveyard with open graves, the ribs of something large, a crater where a spell went wrong. Only new ones; those already in your world stay as they are.
- The prisoner of a bandit camp can be seen in the cage, and walks out of it when the chief falls.
- Archers, mages and brutes sound like what they hit with.
- A ring of runes burns around a clan's Base Core. It grows with the level, turns red in a Blood Moon and goes out when the core is broken.

## Playing together
- The Domain Clash bar is no longer hidden behind the boss bar. Only the owner of the domain is shown the keys; everyone else sees who holds the line.
- The allies panel stays up inside gates, under the map.
- Players who join over the network keep their thirst and temperature bars after the difficulty is changed.
- Leaders, events and raids use the same style of bar as the great bosses.

## Sound and music
- New sounds for 27 weapons, spells and events, with six versions each. The mod's explosions and zombies have their own sounds; TNT, creepers and normal zombies keep theirs.
- Music for bosses, the Undying King, Blood Moons, gates and victories. It follows the Music slider; turn it off with **Battle Music** in the client settings.

## Fixes
- Fixed a crash in world events.
- The Abyssal Key can be crafted again. A Gate Key of any rank will do.
- The Hollow Amulet keeps hunger away again.
- The guide book lists all 166 relics and where the newest legendaries drop.
- The recipe viewer shows the real Cooking Pot dishes.
