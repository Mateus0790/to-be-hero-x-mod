# Lore notes — what the mod takes from *To Be Hero X*

Research done in December 2026 from public sources (wiki pages, reviews, forums).
Where sources disagree or are vague, the mod picks a playable reading and says so here.
Spoilers for season 1.

## The world

| In the anime | Certainty | In the mod |
|---|---|---|
| Everyone's **Trust Value** is shown on their wrist; it is how much the public believes in them. | well sourced | `herox_trust` scoreboard (tab list) + Trust Meter item + action bar. |
| Heroes' powers come **from** public trust. Zero trust → no powers. | well sourced | Trust ≤ 0 → *Powerless*, emblems refuse to work (`NoTrust`). |
| Trust is earned by being **seen** saving people; heroes perform for the public. | well sourced | Kill hostile mobs (more for bosses/raids); +2 every 30 s while villagers are within 24 blocks. |
| **Fear Value** creates villains (the *Spotlight Organization* exploits it). | well sourced, mechanics vague | Hurting villagers/golems/players/pets gives Fear; Fear ≥ 50 and above Trust → *Villain*: your powers spread Darkness. Fear decays 1 every 60 s. |
| Heroes compete in a **top-10 ranking**; #1 is called **X**. | well sourced | `/herox ranking`; the top player with ≥ 1000 Trust is crowned X, only X can use the X emblem. Losing first place takes the emblem's power away. |
| Lin Ling inherits the **Nice** persona (Nice 2.0) via a fabricated story; trust makes the lie real. | well sourced | An X who loses the crown falls back to Nice. Using any emblem with no hero picked makes it your hero. |

## The heroes

| Hero | What the wiki says | Mod power (on right-click of the emblem) |
|---|---|---|
| **Nice** | Flies at superhuman speed; immense strength, speed and reflexes; **body armor creation** (golden bracelet); ballet-based fighting; **power amplification** (a pose, golden aura, lost when hit). | Burst upward + glide, speed, strength, jump; golden armor (absorption); a 5 s golden aura (glowing + much stronger strength); a gauntlet punch on the nearest hostile within 5. |
| **Lucky Cyan** | Perfect luck, **never misses**; blesses others (touch, song); **energy arrows** from her guitar-bow; spray-paint **barriers** and **luck spray**; enchanted **locating yo-yo**. | Luck + a spray barrier (absorption) for her and players within 8; arrows that always hit the nearest hostiles (1 + tier, max 3); hostiles within 24 glow (the yo-yo). Nothing random. |
| **Queen** | *The Law of All Things*, inside her domain only: **flight**, **levitation** and telekinesis of others, **"Stop"**, **"Kneel"**, **"Shield"**, **"Lock On"**, **"Meteorite"**, **"Rush"**; enhanced durability and recovery. | She flies and glides, regenerates, Shield (absorption + resistance); hostiles in radius 8+2/tier float and are stopped (slowness VII); spears (with a golden circle) hit the nearest 1 + tier of them. |
| **Ghostblade** | Superhuman strength, speed and leaps; blades and CQC; resists Fear; **mute**; **misophonia** (crowds). Espionage skill; **no invisibility**. | Speed + jump boost, slashes every hostile nearby, clears Darkness; silent. If >= 6 entities are near he gets nausea. |
| **Dragon Boy** | **Pain-induced strength** (doubles with damage, **not** self-inflicted); **energy strikes** (returns it as flames); **transformation** after a severe beating; **Dragon Punch** in that form; **Fear Rejection**. | Strength grows with damage taken lately; counter-attack on hostiles within 6 deals twice the damage taken (8/20/40/80); at 40+ HP taken he transforms (resistance III + glowing). Clears Darkness. The game can't tell self-inflicted damage apart, so that weakness is not modeled. |
| **Loli** | **Gecko armor** (immune to Trust and Fear), strength gauntlets (rockets, adhesive), **rocket bat**, **missiles with sticky adhesive** (pins the target), holographic shields, air bags, laser cannons. | Resistance, strength II, absorption (shields), jump, slow fall, haste; rocket-bat hit that launches the nearest hostile; missiles on the 2 nearest within 16 that also pin them (slowness VII); clears Darkness. Works at any Trust. |
| **Johnny** (Little / Big) | Little Johnny talks to and controls animals (his animal is the wolf); throws a tomahawk, **boomerang** and **smoke bombs** (physically weak). Big Johnny is an alien immune to Trust and Fear who turns into a berserk monster. | Alternates: Little Johnny calls tamed wolves, throws his boomerang at the nearest hostile and a smoke bomb (blindness within 6); Big Johnny gets strength/resistance/speed and clears Darkness, but 1 in 4 times loses control (nausea, hunger). |
| **Ahu** | Circus dog with trust-given intelligence and speech; several humanoid forms with different fighting styles; tricks: **dancing, high diving, axe throwing, karate chops, fire breathing**. | Cycles personas: acrobat (speed, high jump, slow fall, axe throw) -> karate (strength, chops the 2 nearest within 4) -> fire-breather (fire resistance, flames burn hostiles within 7). |
| **X** | Ideogenesis, triggered by a snap: 2D/3D, paper, shadow, battlespace, dimension travel, 4D, image and matter manipulation, coin trickshots, no dizziness. Powers not from Trust or Fear. | 12 abilities, chosen with sneak + use; see [X's abilities](#xs-abilities). Only the crowned X can use them. |

## X's abilities

Source: the *Abilities* section of the [Hero X page](https://to-be-hero-x.fandom.com/wiki/Hero_X), read
in full (wiki source, December 2026). Every ability starts with the snap, gives speed ("moving at high
speed") and clears nausea (*Anti-Nauseate*). Sneak + use the emblem selects the next ability (no
cooldown); use runs the selected one.

| # | Wiki ability | In the mod | Cooldown |
|---|---|---|---|
| 1 | **Shadow**: flattens opponents into walls or floors, presumably killing them | The 1 + tier nearest hostiles within 10 take 30 + 15/tier damage, with a flat ink shadow on the floor | 20 s |
| 2 | **Paper**: the target becomes paper, is folded, returns to normal within seconds | The 2 + tier nearest within 10 are frozen (NoAI) and hidden behind a paper cut-out (block display) that folds in half after 1 s; after 6 s they are given back | 15 s |
| 3 | **Calculations / Trickshots / Coin**, **Force Manipulation** (the coin that sent Crash flying) | Ricochets on the 2 + tier nearest within 24: damage and launched into the air | 8 s |
| 4 | **Matter to Energy**: Bug's blast into a soda can, thrown back as energy; a coin into an **energy shield** | Projectiles within 12 are destroyed; those shot by hostiles hit their shooter back as magic damage; X gets absorption + resistance (the shield) | 12 s |
| 5 | **Matter Manipulation**: the car that tried to run him over became a sword | The nearest minecart or boat within 8 becomes an iron sword | 20 s |
| 6 | **Image Manifestation**: a Thundersteed car pulled out of a billboard | Needs a painting or item frame within 16: a fast, tamed horse (the Thundersteed) appears, plus a saddle if X has none | 60 s |
| 7 | **Teleportation**, choosing who comes along without contact; enemies reappearing in mid-air and falling | Teleports 16 blocks where he looks, with every player within 6; hostiles within 6 reappear 15 blocks up | 5 s |
| 8 | **2D Dimension** (becoming a 2D image on a surface to evade attacks) and **2D/3D Interaction** (still opening doors) | Invisible, resistance V (untouchable) and fast for 6 s + 2/tier; he can still use blocks | 15 s |
| 9 | **2D Dimension**: trapping opponents in 2D while he stays 3D | The 2 + tier nearest hostiles within 12 are held (slowness) and 2 s later go to the 2D world (`tobeherox:paper_world`) until the 20 s are up, then come back where X stood | 30 s |
| 10 | **Battlespace**: X and his opponents fight in a contained 2D realm, no damage outside; **Dimensional Manipulation** of the terrain | X and the 2 + tier nearest hostiles go to a closed paper arena (27 × 27, walls raised by X) in the 2D world for 20 s; the arena is removed after | 40 s |
| 11 | **Dimensional Travel**, **2D to 3D / 3D to 2D**, teleporting across locations by moving between 2D and 3D | Toggle: X and players within 6 go to the 2D world (an endless white flat world at the same x/z); snapping again brings them back to 3D at their new x/z, on the ground, in the dimension they left | 5 s |
| 12 | **4D Access** (void, black hole, glass floor, tesseract of shards), **Limited Omniscience**, **Time Manipulation** (time had passed when they came back) | Everything within 96 glows for 40 s (and X gets night vision); 2 s later X and players within 6 are in `tobeherox:tesseract`: a glass floor in a tinted-glass tesseract with a black hole and floating shards, for 15 s. On return, 6000 ticks (a quarter day) have passed | 90 s |

- **Powers not from Trust or Fear** (implied by the wiki): a villain X's powers don't spread Darkness. The
  crown still needs the #1 rank with 1,000 Trust: in the mod, X is the title.
- One dimension (prison, battlespace or 4D) is open at a time. A dethroned X still in the 2D world is
  sent back to 3D; a player found in X's dimensions with nothing to bring them back is sent to 0, 0.
- Not modelled: X's appearance changing art style, and the 4D realm's "history" (it isn't a story the
  mod can tell); omniscience is the glowing reveal.

Powers were rebuilt from the full Abilities sections of each hero's To Be Hero X Fandom wiki page (December 2026). Things
vanilla Minecraft can't do (2D flattening, shapeshifting, Big Johnny's giant form) are approximated with
damage, effects and teleports; the mod keeps the spirit, not a frame-by-frame copy.
Villains (Cheng Yaojin, God Eye/Enlighter, Bowa) are not playable in 0.1; being a Villain is a
state any player can fall into.

## Sources

- [To Be Hero X — Wikipedia](https://en.wikipedia.org/wiki/To_Be_Hero_X)
- [To Be Hero X Wiki (Fandom)](https://to-be-hero-x.fandom.com/) — pages *Trust Value*, *Queen*, *Ghostblade*, *Dragon Boy*, *Ahu*
- [TV Tropes — To Be Hero X](https://tvtropes.org/pmwiki/pmwiki.php/Anime/ToBeHeroX)
- Anime News Network, review of episodes 1–3
- Articles on CBR, Sportskeeda, Soap Central, FandomWire, BoomZapPow and Otaku Mantra about the
  ranking, Trust Value and the heroes' powers
