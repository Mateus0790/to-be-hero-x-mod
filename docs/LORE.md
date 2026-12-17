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
| **Nice** | Flight, superhuman strength, a strong punch; gold gauntlets in melee; ballet-like grace. | Burst upward + slow-falling glide, speed, strength, jump boost; a gauntlet punch (damage) on the nearest hostile within 5 blocks. |
| **Lucky Cyan** | Perfect luck; never misses; energy arrows from her guitar-bow; blesses others with luck (touch, song, luck spray); spray-paint barriers. | Luck + a random blessing for her, luck for players within 8 blocks, lucky arrows that always hit the nearest hostiles (1 + tier, max 3, within 16); chance (35% + 15%/tier) of a critical lucky shot. |
| **Queen** | *The Law of All Things*: a domain with her rules - flight/levitation, **"Stop"**, **"Shield"** (golden barrier), **"Lock On"/"Meteorite"** (golden spears). | Shield (absorption + resistance); hostiles in radius 8+2/tier float (levitation) and are *stopped* (slowness VII); spears hit the nearest 1 + tier of them. |
| **Ghostblade** | Superhuman speed and leaps with knives; resists Fear; **mute** (the public sees him as a silent assassin); **misophonia** - can't stand crowds. | Speed + jump + brief invisibility, slashes every hostile nearby, clears Darkness; no speech, only a silent action line. If >= 6 entities are near he gets nausea. |
| **Dragon Boy** | **Pain-induced strength** (damage taken doubles his power), **energy strikes** (returns it twofold as flames), **transformation** after a severe beating (black skin, glowing tattoos), **Fear Rejection** (spits it out). Can't power up by hurting himself. | Strength grows with damage taken lately (4/10/20/40 HP: strength I-IV). The counter-attack on hostiles within 6 blocks deals twice the damage taken (8/20/40/80); past 40 HP taken he transforms (resistance III + glowing). Clears Darkness. |
| **Loli** | Her power is engineering: the **Gecko armor** (immune to Trust and Fear), strength gauntlets, **rocket bat**, **missiles** with sticky adhesive, air bags. Her Trust fluctuates, so the suit works at any Trust. | Resistance, strength II, jump, slow fall, haste; rocket-bat hit that launches the nearest hostile; missiles (explosion damage) on the 2 nearest within 16 that also slow them; clears Darkness. Works at any Trust. |
| **Johnny** (Little / Big) | Little Johnny talks to and controls animals; fights with a tomahawk, **boomerang** and smoke bombs. Big Johnny is an alien, immune to Trust and Fear, who turns into a berserk monster. | Alternates: Little Johnny calls tamed wolves and throws his boomerang at the nearest hostile; Big Johnny gets strength/resistance/speed and clears Darkness, but 1 in 4 times loses control (nausea, hunger). |
| **Ahu** | A circus dog with trust-given intelligence; transforms into several personas with different fighting styles; circus tricks: acrobatics, karate chops, **fire breathing**, axe throwing. | Cycles personas: acrobat (speed, high jump, slow fall) -> karate (strength, chops the 2 nearest hostiles within 4) -> fire-breather (fire resistance, flames burn hostiles within 7). |
| **X** | Not powered by Trust or Fear; *ideogenesis*: with a snap he teleports, flattens ("paper"/"shadow") people and objects into 2D, changes the world. | A snap that flattens (damage + slowness V) the 3 nearest hostiles within 8, then teleports 12 blocks where you look, regeneration/strength/resistance/speed; hostiles within 16 glow and weaken. Only the crowned X can use it. |

Powers were reviewed against the To Be Hero X Fandom wiki pages of each hero (December 2026). Things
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
