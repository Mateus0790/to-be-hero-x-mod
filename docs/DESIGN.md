# Design

## One rule set, three loaders

```
herox-core/          pure Rust rules (no dependencies, unit-tested)
common/              the same rules in pure Java 17 (checked identical by tools/check_parity.sh)
horizon/             Horizon mod (wasm), the primary target
mc-common/           Minecraft glue shared by the Java ports (APIs identical in 1.20.1 and 1.21.1)
neoforge/            NeoForge 1.21.1 entry point
forge/               Forge 1.20.1 entry point
mc-common/src/gametest  in-game tests shared by both Java ports (+ each loader's src/gametest)
tools/gen_assets.py  generates textures, models, lang, tags and recipes for all three
tools/gen_gametest_data.py  generates the tests' command list and test room
```

## Tests

1. `herox-core`: unit tests of the rules.
2. `tools/check_parity.sh`: the Java rules print exactly what the Rust rules print.
3. `./gradlew runGameTestServer` (NeoForge and Forge): a game test server loads the mod and runs
   `HeroGameTests`. A mock player uses each hero's power next to a zombie and the test checks the
   result in the world; other tests cover refusals, cooldowns, kills, death, `/herox` and the
   recipe. `everyCommandParses` runs every command the rules can produce through that Minecraft
   version's command parser, which is how a command written for one version is caught on another.
   The server's exit code is the number of failed tests, so CI fails on any of them.
4. `tools/check_commands_vanilla.py 26.3`: for Horizon, which reimplements vanilla 26.3, every
   command is written as a data pack function and loaded by Mojang's 26.3 server; a function that
   doesn't parse is refused at load. A deliberately broken control function proves the check ran.

Every power is a **plan**: a list of vanilla commands run silently *as the player* with
permission level 2. The rules decide the plan; each loader only runs it. That is why the
Horizon mod and the Java ports behave the same, and why `check_parity.sh` can prove it:
it prints every plan for 9 heroes × a grid of Trust/Fear/mode/roll values from Rust and from
Java, plus the once-a-second world commands, X's selection and the cooldowns, and diffs them (93,603 lines).

## Numbers

| Rule | Value |
|---|---|
| Starting Trust | 100 |
| Max Trust / Fear | 999,999 |
| Villain at | Fear ≥ 50 and Fear > Trust |
| X needs Trust ≥ | 1,000 and rank #1 |
| Seen by villagers (24 blocks) | +2 Trust every 30 s |
| Fear decay | −1 every 60 s |
| Death | lose max(Trust/10, 5), never below 0 |
| Villain kills | only half the positive Trust |
| Tiers | 0: <100 · 1: <1,000 · 2: <10,000 · 3: 10,000+ (powers scale with tier) |
| Cooldowns | Nice, Ahu 15 s · Lucky Cyan, Ghostblade, Johnny 20 s · Queen, Dragon Boy, Loli 25 s · X per ability, 5–90 s (see LORE) |

### Kills

| Victim | Trust | Fear |
|---|---|---|
| Ender Dragon, Wither | +500 | |
| Warden | +200 | |
| Elder Guardian | +100 | |
| Ravager, Evoker | +25 | |
| Pillager, Vindicator, Illusioner, Witch, Vex | +15 | |
| Piglin Brute, Breeze, Creaking | +12 | |
| Common hostiles | +5 | |
| Villager, Wandering Trader | −50 | +25 |
| Iron/Snow/Copper Golem | −30 | +15 |
| Player | −30 | +20 |
| Pets (cat, wolf, parrot, horse, fox, allay, …) | −10 | +5 |

## Commands

| Command | |
|---|---|
| `/herox` or `/herox help` | help |
| `/herox status` | your Trust, Fear, standing, tier, hero, rank |
| `/herox ranking` | the top 10 |
| `/herox power` | use your hero's power (same as the emblem) |
| `/herox choose <hero>` | pick a hero and receive the emblem (`x` only for the crowned X) |
| `/herox trust <player> <n>` / `/herox fear <player> <n>` | ops: set values |

## Data

Horizon: a player attachment (`trust`, `fear`, `hero`, `mode`), copied on death.
Java ports: the `tobeherox` compound in the player's persistent data, copied on respawn.
The `herox_trust` scoreboard is a mirror for display; the attachment/persistent data is the truth.

## X's abilities and the world plan

X has 12 abilities (`X_ABILITIES`); his saved `mode` is the selected one. Sneak + use runs
`select_plan` (next ability, no cooldown); the loaders learn sneaking from `sneaking_command()`
(the `tobeherox:sneaking` predicate) on Horizon and `isShiftKeyDown()` on the Java ports. The
cooldown is `power_cooldown_seconds(hero, mode)`.

Timed effects use the `herox_timer` scoreboard on entities and `world_second_commands()`, run once a
second **as the server** by every loader: it folds and gives back paper, builds and clears the
battlespace arena and the 4D realm, and brings everyone home when a dimension closes.

| Tag / entity | Meaning |
|---|---|
| marker `herox_home` (+ `herox_prison`/`herox_battle`/`herox_4d`) | where to come back to; forceloaded; its timer closes the dimension at 0 |
| `herox_away` | entities to bring back when the home closes |
| marker `herox_gate`, tag `herox_in2d` | 2D world travel: the dimension and place it was entered from |
| `herox_folded`, block display `herox_paper`/`herox_fx` | paper: the frozen enemy and its cut-out |

Data shipped for X (generated by `tools/gen_assets.py`): dimensions `tobeherox:paper_world` (flat
white concrete) and `tobeherox:tesseract` (void, own dimension type with the End's sky; Horizon uses
the overworld type), entity tags `projectile`, `matter`, `image`, and the `sneaking` predicate.

The game-test server only creates the overworld, the Nether and the End (it ignores data pack
dimensions), so the four tests that open a dimension (prison, battlespace, 2D world, 4D) need a real
server: they skip with a note on the game-test server and run on a dedicated server with `/test runall`.
