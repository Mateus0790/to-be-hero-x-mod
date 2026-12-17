//! Game rules of the To Be Hero X fan mod, shared by the Horizon mod and mirrored by the
//! NeoForge and Forge ports (`docs/DESIGN.md` is the human-readable copy of every number here).
//!
//! The anime's premise: a hero's power is the **Trust Value** the public gives them. Lose the
//! public's trust and you lose your power; hurt the public and you feed **Fear**, which makes
//! villains. The top-ranked hero carries the title **X**.
//!
//! Everything a power does is expressed as vanilla commands, run as the player with their
//! output silenced. Vanilla commands behave the same on Horizon (26.3) and on Java Edition, so
//! one plan drives every platform. This crate has no dependencies and no game access, so its
//! rules are unit tested on their own.

#![forbid(unsafe_code)]

mod text;

pub use text::{Msg, json_escape};

/// The mod id and namespace on every platform.
pub const MOD_ID: &str = "tobeherox";

/// Trust a new player starts with: the public gives everyone a little benefit of the doubt.
pub const STARTING_TRUST: i32 = 100;
/// Trust and Fear are clamped to this.
pub const MAX_VALUE: i32 = 999_999;
/// Fear needed (and Fear above Trust) to be seen as a villain.
pub const VILLAIN_FEAR: i32 = 50;
/// The #1 hero needs at least this much trust to be crowned X.
pub const X_TRUST: i32 = 1_000;
/// Seconds between "the public is watching" checks.
pub const PUBLIC_WATCH_SECONDS: u64 = 30;
/// Trust gained when villagers watch you work.
pub const PUBLIC_WATCH_TRUST: i32 = 2;
/// Seconds between Fear decaying by one point.
pub const FEAR_DECAY_SECONDS: u64 = 60;

/// The scoreboard objective mirroring Trust in the tab list (the public ranking).
pub const OBJ_TRUST: &str = "herox_trust";
/// The scoreboard objective counting damage taken (Dragon Boy's pain power).
pub const OBJ_DAMAGE: &str = "herox_dmg";
/// A scratch objective for counted selectors.
pub const OBJ_TMP: &str = "herox_tmp";
/// The entity tag the data pack ships: the mobs heroes are trusted for fighting.
pub const HOSTILE_TAG: &str = "#tobeherox:hostile";

/// A hero of the anime the mod lets a player become.
#[derive(Clone, Copy, Debug, PartialEq, Eq, Hash)]
pub enum Hero {
    /// Nice: the hero Lin Ling is made to replace. Flight, speed, strength.
    Nice,
    /// Lucky Cyan: supernatural luck.
    LuckyCyan,
    /// Queen: the Law of All Things, a domain whose rules she writes ("Shield", levitation).
    Queen,
    /// Ghostblade: superhuman speed and blades; hates crowds and noise.
    Ghostblade,
    /// Dragon Boy: grows stronger the more pain he takes; breathes Fear.
    DragonBoy,
    /// Loli: no trust power at all, a mech suit instead, so trust does not limit her.
    Loli,
    /// The Johnnys: Little Johnny talks to animals, Big Johnny becomes a monster.
    Johnny,
    /// Ahu: the circus dog with several hero personas.
    Ahu,
    /// X: the #1 hero. Ideogenesis: what he imagines becomes real.
    X,
}

impl Hero {
    /// Every hero, in the order the help lists them.
    pub const ALL: [Hero; 9] = [
        Hero::Nice,
        Hero::LuckyCyan,
        Hero::Queen,
        Hero::Ghostblade,
        Hero::DragonBoy,
        Hero::Loli,
        Hero::Johnny,
        Hero::Ahu,
        Hero::X,
    ];

    /// The id used in commands, item names and saved data.
    pub fn id(self) -> &'static str {
        match self {
            Hero::Nice => "nice",
            Hero::LuckyCyan => "lucky_cyan",
            Hero::Queen => "queen",
            Hero::Ghostblade => "ghostblade",
            Hero::DragonBoy => "dragon_boy",
            Hero::Loli => "loli",
            Hero::Johnny => "johnny",
            Hero::Ahu => "ahu",
            Hero::X => "x",
        }
    }

    /// The hero's display name (the same in every language).
    pub fn name(self) -> &'static str {
        match self {
            Hero::Nice => "Nice",
            Hero::LuckyCyan => "Lucky Cyan",
            Hero::Queen => "Queen",
            Hero::Ghostblade => "Ghostblade",
            Hero::DragonBoy => "Dragon Boy",
            Hero::Loli => "Loli",
            Hero::Johnny => "Johnny",
            Hero::Ahu => "Ahu",
            Hero::X => "X",
        }
    }

    /// The hero's chat color, a vanilla color name.
    pub fn color(self) -> &'static str {
        match self {
            Hero::Nice => "aqua",
            Hero::LuckyCyan => "dark_aqua",
            Hero::Queen => "gold",
            Hero::Ghostblade => "gray",
            Hero::DragonBoy => "red",
            Hero::Loli => "light_purple",
            Hero::Johnny => "green",
            Hero::Ahu => "yellow",
            Hero::X => "white",
        }
    }

    /// The emblem item that triggers the hero's power.
    pub fn emblem(self) -> String {
        format!("{MOD_ID}:{}_emblem", self.id())
    }

    /// Seconds before the power can be used again.
    pub fn cooldown_seconds(self) -> u64 {
        match self {
            Hero::Nice | Hero::Ahu => 15,
            Hero::LuckyCyan | Hero::Ghostblade | Hero::Johnny => 20,
            Hero::Queen | Hero::DragonBoy | Hero::Loli => 25,
            Hero::X => 30,
        }
    }

    /// Whether the power works without trust. Loli's suit is technology, not faith.
    pub fn ignores_trust(self) -> bool {
        self == Hero::Loli
    }

    /// The index stored in saved data (stable: append new heroes at the end).
    pub fn index(self) -> i32 {
        Hero::ALL.iter().position(|h| *h == self).unwrap_or(0) as i32 + 1
    }

    /// The hero a saved index names; 0 or unknown is no hero.
    pub fn from_index(index: i32) -> Option<Hero> {
        usize::try_from(index - 1)
            .ok()
            .and_then(|i| Hero::ALL.get(i).copied())
    }

    /// The hero a command word or item id names (`lucky_cyan`, `luckycyan` and `cyan` all work).
    pub fn parse(word: &str) -> Option<Hero> {
        let w = word.trim().to_ascii_lowercase().replace(['-', ' '], "_");
        let w = w.strip_prefix("tobeherox:").unwrap_or(&w);
        let w = w.strip_suffix("_emblem").unwrap_or(w);
        Some(match w {
            "nice" => Hero::Nice,
            "lucky_cyan" | "luckycyan" | "cyan" => Hero::LuckyCyan,
            "queen" => Hero::Queen,
            "ghostblade" | "ghost_blade" => Hero::Ghostblade,
            "dragon_boy" | "dragonboy" | "dragon" => Hero::DragonBoy,
            "loli" => Hero::Loli,
            "johnny" | "johnnys" | "little_johnny" | "big_johnny" => Hero::Johnny,
            "ahu" => Hero::Ahu,
            "x" | "hero_x" => Hero::X,
            _ => return None,
        })
    }
}

/// What the public sees a player as.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Standing {
    /// Trusted: powers work with the strength of their trust tier.
    Hero,
    /// Feared more than trusted: powers feed on Fear and spread it.
    Villain,
    /// No trust and not feared: powers are gone, as in the anime.
    Powerless,
}

/// A player's saved state.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct HeroData {
    /// Trust Value: what the public believes about you.
    pub trust: i32,
    /// Fear Value: what the public fears about you.
    pub fear: i32,
    /// The chosen hero, or `None` before choosing.
    pub hero: Option<Hero>,
    /// A per-hero mode: Ahu's persona, or Johnny's Little/Big form.
    pub mode: i32,
}

impl Default for HeroData {
    fn default() -> Self {
        Self {
            trust: STARTING_TRUST,
            fear: 0,
            hero: None,
            mode: 0,
        }
    }
}

impl HeroData {
    /// How the public sees this player.
    pub fn standing(&self) -> Standing {
        if self.fear >= VILLAIN_FEAR && self.fear > self.trust {
            Standing::Villain
        } else if self.trust <= 0 {
            Standing::Powerless
        } else {
            Standing::Hero
        }
    }

    /// The power tier, 0 to 3, from Trust (or Fear for a villain).
    pub fn tier(&self) -> u8 {
        match self.standing() {
            Standing::Villain => tier_of(self.fear),
            _ => tier_of(self.trust),
        }
    }

    /// Adds (or removes) trust, clamped to `0..=MAX_VALUE`.
    pub fn add_trust(&mut self, delta: i32) {
        self.trust = (self.trust.saturating_add(delta)).clamp(0, MAX_VALUE);
    }

    /// Adds (or removes) fear, clamped to `0..=MAX_VALUE`.
    pub fn add_fear(&mut self, delta: i32) {
        self.fear = (self.fear.saturating_add(delta)).clamp(0, MAX_VALUE);
    }

    /// What happens when this player dies: the public loses a tenth of its faith (at least 5).
    pub fn on_death(&mut self) -> i32 {
        let loss = (self.trust / 10).max(5).min(self.trust);
        self.add_trust(-loss);
        loss
    }

    /// Applies a kill this player made; returns the change for the message.
    pub fn on_kill(&mut self, kind: &str) -> KillOutcome {
        let outcome = kill_outcome(kind);
        let trust = if self.standing() == Standing::Villain && outcome.trust > 0 {
            // Nobody cheers a villain: half the credit.
            outcome.trust / 2
        } else {
            outcome.trust
        };
        self.add_trust(trust);
        self.add_fear(outcome.fear);
        KillOutcome { trust, ..outcome }
    }

    /// Whether this player may use their power now (ignoring the cooldown).
    pub fn can_use_power(&self, is_top_ranked: bool) -> Result<Hero, Refusal> {
        let hero = self.hero.ok_or(Refusal::NoHero)?;
        if hero == Hero::X && !is_top_ranked {
            return Err(Refusal::NotX);
        }
        if self.standing() == Standing::Powerless && !hero.ignores_trust() {
            return Err(Refusal::NoTrust);
        }
        Ok(hero)
    }
}

/// Why a power was refused.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Refusal {
    /// The player has not chosen a hero.
    NoHero,
    /// Trust is zero: the public stopped believing.
    NoTrust,
    /// Only the #1 hero can be X.
    NotX,
    /// The power is cooling down; seconds left.
    Cooldown(u64),
}

impl Refusal {
    /// The message telling the player why.
    pub fn message(self) -> Msg {
        match self {
            Refusal::NoHero => Msg::new(
                "msg.tobeherox.no_hero",
                "You are nobody's hero yet. Choose one with /herox choose <hero>.",
            ),
            Refusal::NoTrust => Msg::new(
                "msg.tobeherox.no_trust",
                "Nobody believes in you anymore. Your power is gone.",
            ),
            Refusal::NotX => Msg::new(
                "msg.tobeherox.not_x",
                "Only the #1 hero, with at least 1000 Trust, can be X.",
            ),
            Refusal::Cooldown(s) => {
                Msg::new("msg.tobeherox.cooldown", "Your power returns in %s s.").arg(s.to_string())
            }
        }
    }
}

/// The power tier of a Trust (or Fear) value: 0 below 100, 1 below 1000, 2 below 10000, else 3.
pub fn tier_of(value: i32) -> u8 {
    match value {
        i32::MIN..=99 => 0,
        100..=999 => 1,
        1_000..=9_999 => 2,
        _ => 3,
    }
}

/// The name of a tier, for the status line.
pub fn tier_name(tier: u8) -> Msg {
    match tier {
        0 => Msg::new("tier.tobeherox.0", "Rookie"),
        1 => Msg::new("tier.tobeherox.1", "Rising Hero"),
        2 => Msg::new("tier.tobeherox.2", "Top Hero"),
        _ => Msg::new("tier.tobeherox.3", "Legend"),
    }
}

/// What a kill is worth.
#[derive(Clone, Copy, Debug, PartialEq, Eq, Default)]
pub struct KillOutcome {
    /// Trust gained (negative: lost).
    pub trust: i32,
    /// Fear gained.
    pub fear: i32,
}

/// What killing an entity of `kind` (`minecraft:zombie`) is worth to the public.
pub fn kill_outcome(kind: &str) -> KillOutcome {
    let k = kind.strip_prefix("minecraft:").unwrap_or(kind);
    let (trust, fear) = match k {
        // Disasters the whole world watches.
        "ender_dragon" | "wither" => (500, 0),
        "warden" => (200, 0),
        "elder_guardian" => (100, 0),
        // Raids threaten a whole village.
        "ravager" | "evoker" => (25, 0),
        "pillager" | "vindicator" | "illusioner" | "witch" | "vex" => (15, 0),
        "piglin_brute" | "breeze" | "creaking" => (12, 0),
        "zombie" | "husk" | "drowned" | "skeleton" | "stray" | "bogged" | "creeper" | "spider"
        | "cave_spider" | "enderman" | "slime" | "magma_cube" | "phantom" | "blaze"
        | "ghast" | "wither_skeleton" | "zombie_villager" | "zoglin" | "hoglin" | "silverfish"
        | "endermite" | "shulker" | "guardian" | "zombified_piglin" | "piglin" | "parched"
        | "camel_husk" => (5, 0),
        // The public: hurting them is what villains do.
        "villager" | "wandering_trader" => (-50, 25),
        "iron_golem" | "snow_golem" | "copper_golem" => (-30, 15),
        "player" => (-30, 20),
        "cat" | "wolf" | "parrot" | "horse" | "donkey" | "mule" | "llama" | "fox" | "allay"
        | "axolotl" | "sniffer" | "happy_ghast" => (-10, 5),
        _ => (0, 0),
    };
    KillOutcome { trust, fear }
}

/// Orders `(name, trust)` pairs into the ranking: highest trust first, then by name.
pub fn ranking<T: Clone>(entries: &[(String, i32, T)]) -> Vec<(String, i32, T)> {
    let mut v = entries.to_vec();
    v.sort_by(|a, b| b.1.cmp(&a.1).then_with(|| a.0.cmp(&b.0)));
    v
}

/// Whether the leader of a ranking (as `ranking` returns it) is crowned X.
pub fn crowned<T>(ranked: &[(String, i32, T)]) -> Option<&(String, i32, T)> {
    ranked.first().filter(|top| top.1 >= X_TRUST)
}

/// A UUID as text with hyphens, the form commands select a player by.
pub fn uuid_string(uuid: u128) -> String {
    let h = format!("{uuid:032x}");
    format!(
        "{}-{}-{}-{}-{}",
        &h[0..8],
        &h[8..12],
        &h[12..16],
        &h[16..20],
        &h[20..32]
    )
}

/// A UUID as the four-int array NBT stores (`[I;a,b,c,d]`), most significant first.
pub fn uuid_int_array(uuid: u128) -> String {
    let parts = [
        (uuid >> 96) as u32 as i32,
        (uuid >> 64) as u32 as i32,
        (uuid >> 32) as u32 as i32,
        uuid as u32 as i32,
    ];
    format!("[I;{},{},{},{}]", parts[0], parts[1], parts[2], parts[3])
}

/// The commands to run once on a server so the mod's scoreboards exist.
pub fn setup_commands() -> Vec<String> {
    vec![
        format!("scoreboard objectives add {OBJ_TRUST} dummy {{\"text\":\"Trust\",\"color\":\"aqua\"}}"),
        format!("scoreboard objectives setdisplay list {OBJ_TRUST}"),
        format!("scoreboard objectives add {OBJ_DAMAGE} minecraft.custom:minecraft.damage_taken"),
        format!("scoreboard objectives add {OBJ_TMP} dummy"),
    ]
}

/// What a power does, as commands run as the player (`@s` is the player, `~` their position).
#[derive(Clone, Debug, PartialEq, Eq)]
pub struct PowerPlan {
    /// The commands, in order.
    pub commands: Vec<String>,
    /// The hero's mode after the use (Ahu's next persona, Johnny's next form).
    pub next_mode: i32,
}

/// Everything a power needs to know.
#[derive(Clone, Copy, Debug)]
pub struct PowerContext {
    /// The hero whose power runs.
    pub hero: Hero,
    /// The player's data.
    pub data: HeroData,
    /// The player's UUID (for wolves' owner and `damage ... by`).
    pub uuid: u128,
    /// A random number from the caller (Lucky Cyan's luck, Big Johnny's loss of control).
    pub roll: u32,
}

fn effect(id: &str, seconds: u32, amplifier: u8) -> String {
    format!("effect give @s minecraft:{id} {seconds} {amplifier} true")
}

fn particle(id: &str, dy: f32, spread: f32, speed: f32, count: u32) -> String {
    format!("particle minecraft:{id} ~ ~{dy} ~ {spread} {spread} {spread} {speed} {count}")
}

fn sound(id: &str, pitch: f32) -> String {
    format!("playsound minecraft:{id} player @a[distance=..32] ~ ~ ~ 1 {pitch}")
}

/// Runs `cmd` as every hostile mob within `radius` blocks, at its position.
fn on_hostiles(radius: u32, cmd: &str) -> String {
    format!("execute as @e[type={HOSTILE_TAG},distance=..{radius}] at @s run {cmd}")
}

/// Runs `cmd` as the `limit` nearest hostile mobs within `radius` blocks, at their position.
fn nearest_hostiles(limit: u32, radius: u32, cmd: &str) -> String {
    format!("execute as @e[type={HOSTILE_TAG},distance=..{radius},limit={limit},sort=nearest] at @s run {cmd}")
}

/// The power of `ctx.hero`.
pub fn power_plan(ctx: &PowerContext) -> PowerPlan {
    let t = ctx.data.tier();
    let villain = ctx.data.standing() == Standing::Villain;
    // Loli's suit is the same at any trust.
    let t = if ctx.hero.ignores_trust() { t.max(1) } else { t };
    let secs = 8 + 4 * u32::from(t);
    let by = uuid_string(ctx.uuid);
    let mut c: Vec<String> = Vec::new();
    let mut next_mode = ctx.data.mode;
    let say = |m: Msg| m.tellraw("@s");

    match ctx.hero {
        Hero::Nice => {
            // The perfect hero: flight, grace, and a strong punch (gold gauntlets).
            c.push(effect("levitation", 1, 4));
            c.push(effect("slow_falling", secs + 4, 0));
            c.push(effect("speed", secs, t + 1));
            c.push(effect("strength", secs, t + 1));
            c.push(effect("jump_boost", secs, t + 1));
            // Body armor creation: the golden bracelet.
            c.push(effect("absorption", secs, t));
            // Power amplification: he strikes a pose, glows gold, and hits much harder for a moment.
            c.push(effect("strength", 5, t + 3));
            c.push(effect("glowing", 5, 0));
            c.push(nearest_hostiles(
                1,
                5,
                &format!("damage @s {} minecraft:player_attack by {by}", 6 + 3 * u32::from(t)),
            ));
            c.push(particle("end_rod", 0.5, 0.6, 0.08, 40));
            c.push(sound("item.elytra.flying", 1.4));
            c.push(say(Msg::new("power.tobeherox.nice", "Nice takes to the sky, gauntlets gleaming!")));
        }
        Hero::LuckyCyan => {
            // Good luck that never fails: arrows that never miss, luck shared with those near her,
            // a spray-paint barrier, and the locating yo-yo.
            c.push(effect("luck", secs * 2, t + 1));
            c.push(effect("absorption", secs, t + 1));
            c.push(format!("effect give @a[distance=0.1..8] minecraft:luck {secs} {t} true"));
            c.push(format!("effect give @a[distance=0.1..8] minecraft:absorption {secs} {t} true"));
            let arrow = format!("damage @s {} minecraft:arrow by {by}", 5 + 2 * u32::from(t));
            c.push(nearest_hostiles(1 + u32::from(t.min(2)), 16, &arrow));
            c.push(on_hostiles(24, "effect give @s minecraft:glowing 8 0 true"));
            c.push(particle("happy_villager", 1.0, 0.8, 0.1, 30));
            c.push(particle("end_rod", 1.0, 1.0, 0.05, 20));
            c.push(sound("block.amethyst_block.chime", 1.2));
            c.push(say(Msg::new("power.tobeherox.lucky_cyan", "Lucky Cyan's luck shines: every arrow finds its mark.")));
        }
        Hero::Queen => {
            // The Law of All Things: "Shield" for her, "Stop" and levitation for her enemies,
            // then "Meteorite" spears on the nearest of them.
            let radius = 8 + 2 * u32::from(t);
            c.push(effect("levitation", 2, 1)); // she flies freely
            c.push(effect("slow_falling", secs + 4, 0));
            c.push(effect("regeneration", secs, 0)); // enhanced recovery
            c.push(effect("absorption", secs, (t + 1) * 2 - 1));
            c.push(effect("resistance", secs, t.min(2)));
            c.push(on_hostiles(radius, "effect give @s minecraft:levitation 3 1 true"));
            c.push(on_hostiles(radius, &format!("effect give @s minecraft:slowness {} 6 true", 3 + t)));
            let spear = format!("damage @s {} minecraft:player_attack by {by}", 6 + 3 * u32::from(t));
            c.push(nearest_hostiles(1 + u32::from(t), radius, &spear));
            // "Lock On": a golden circle under each target.
            c.push(nearest_hostiles(1 + u32::from(t), radius, "particle minecraft:end_rod ~ ~0.1 ~ 0.8 0 0.8 0.02 25"));
            c.push(particle("wax_on", 1.0, radius as f32 / 2.0, 0.0, 120));
            c.push(particle("end_rod", 1.0, 1.2, 0.02, 30));
            c.push(sound("block.beacon.power_select", 1.0));
            c.push(say(Msg::new(
                "power.tobeherox.queen",
                "Shield! Stop! In Queen's domain, her rules are law.",
            )));
        }
        Hero::Ghostblade => {
            // A silent assassin: superhuman speed and leaps, blades. He resists Fear, but not crowds.
            let damage = 6 + 3 * u32::from(t);
            c.push(effect("speed", secs, t + 2));
            c.push(effect("jump_boost", secs, 1));
            c.push("effect clear @s minecraft:darkness".to_owned());
            c.push(on_hostiles(
                5 + u32::from(t),
                &format!("damage @s {damage} minecraft:player_attack by {by}"),
            ));
            c.push(particle("sweep_attack", 1.0, 2.5, 0.0, 12));
            c.push(particle("soul_fire_flame", 0.5, 2.0, 0.02, 25));
            c.push(sound("entity.player.attack.sweep", 0.7));
            c.push(say(Msg::new("power.tobeherox.ghostblade", "Ghostblade strikes in silence.")));
            // His weakness: crowds and noise (misophonia).
            c.push(format!(
                "execute store result score @s {OBJ_TMP} if entity @e[distance=0.1..6,type=!minecraft:item,type=!minecraft:experience_orb]"
            ));
            c.push(format!(
                "execute if score @s {OBJ_TMP} matches 6.. run effect give @s minecraft:nausea 6 0 true"
            ));
            c.push(format!(
                "execute if score @s {OBJ_TMP} matches 6.. run {}",
                Msg::new("power.tobeherox.ghostblade.crowd", "Too many people... too much noise...").tellraw("@s")
            ));
        }
        Hero::DragonBoy => {
            // Pain-induced strength: every step of damage taken doubles the power...
            for (score, amp) in [(40, 0), (100, 1), (200, 2), (400, 3)] {
                c.push(format!(
                    "execute if score @s {OBJ_DAMAGE} matches {score}.. run effect give @s minecraft:strength {secs} {amp} true"
                ));
            }
            c.push(effect("fire_resistance", secs, 0));
            // ...and he returns the damage twofold in a flaming counter-attack (2 x HP taken;
            // the objective counts tenths of a heart-point, so 2 x HP taken = score / 5).
            let base = 4 + 2 * u32::from(t);
            let brackets: [(u32, Option<u32>); 5] =
                [(0, Some(39)), (40, Some(99)), (100, Some(199)), (200, Some(399)), (400, None)];
            for (lo, hi) in brackets {
                let range = match hi {
                    Some(hi) => format!("{lo}..{hi}"),
                    None => format!("{lo}.."),
                };
                let strike = format!("damage @s {} minecraft:dragon_breath by {by}", base.max(lo / 5));
                c.push(format!(
                    "execute if score @s {OBJ_DAMAGE} matches {range} run {}",
                    on_hostiles(6, &strike)
                ));
            }
            // Past 400 he transforms: black skin, glowing tattoos, tougher than ever.
            c.push(format!(
                "execute if score @s {OBJ_DAMAGE} matches 400.. run effect give @s minecraft:resistance {secs} 2 true"
            ));
            c.push(format!(
                "execute if score @s {OBJ_DAMAGE} matches 400.. run effect give @s minecraft:glowing {secs} 0 true"
            ));
            c.push(format!("scoreboard players set @s {OBJ_DAMAGE} 0"));
            // Fear Rejection: he spits the substance out.
            c.push("effect clear @s minecraft:darkness".to_owned());
            c.push(particle("flame", 1.4, 1.5, 0.08, 60));
            c.push(particle("large_smoke", 1.4, 1.2, 0.02, 30));
            c.push(sound("entity.ender_dragon.growl", 1.3));
            c.push(say(Msg::new("power.tobeherox.dragon_boy", "Dragon Boy: all the pain returns twofold!")));
        }
        Hero::Loli => {
            // The Gecko armor: strength gauntlets, air bags, a rocket bat and missiles. It
            // keeps Trust and Fear (Darkness) from touching her.
            c.push(effect("resistance", secs, 1));
            c.push(effect("jump_boost", secs, 2));
            c.push(effect("slow_falling", secs, 0));
            c.push(effect("haste", secs, 1));
            c.push(effect("strength", secs, 1));
            c.push(effect("absorption", secs, 1)); // holographic shields and air bags
            c.push("effect clear @s minecraft:darkness".to_owned());
            // Rocket bat: a hit that launches the nearest enemy.
            let bat = format!("damage @s {} minecraft:player_attack by {by}", 6 + 2 * u32::from(t));
            c.push(nearest_hostiles(1, 6, &bat));
            c.push(nearest_hostiles(1, 6, "effect give @s minecraft:levitation 1 2 true"));
            // Missiles: explosions on two enemies, with sticky adhesive that slows them.
            let missile = format!("damage @s {} minecraft:player_explosion by {by}", 4 + 2 * u32::from(t));
            c.push(nearest_hostiles(2, 16, &missile));
            c.push(nearest_hostiles(2, 16, "effect give @s minecraft:slowness 4 6 true"));
            c.push(nearest_hostiles(2, 16, "particle minecraft:explosion ~ ~1 ~ 0.2 0.2 0.2 0 3"));
            c.push(particle("crit", 1.0, 0.7, 0.2, 40));
            c.push(particle("electric_spark", 1.0, 0.7, 0.1, 30));
            c.push(sound("block.anvil.use", 1.6));
            c.push(say(Msg::new(
                "power.tobeherox.loli",
                "Gecko armor online! Trust and Fear can't touch Loli.",
            )));
        }
        Hero::Johnny => {
            if ctx.data.mode % 2 == 0 {
                // Little Johnny talks to animals (wolves answer his call) and throws his boomerang.
                let owner = uuid_int_array(ctx.uuid);
                for _ in 0..(1 + u32::from(t).min(2)) {
                    c.push(format!("summon minecraft:wolf ~ ~ ~ {{Owner:{owner}}}"));
                }
                let boomerang = format!("damage @s {} minecraft:player_attack by {by}", 4 + u32::from(t));
                c.push(nearest_hostiles(1, 12, &boomerang));
                // Smoke bomb: a smokescreen over the enemies near him.
                c.push(on_hostiles(6, "effect give @s minecraft:blindness 4 0 true"));
                c.push(effect("regeneration", secs, 0));
                c.push(particle("note", 1.5, 1.0, 1.0, 15));
                c.push(sound("entity.wolf.ambient", 1.2));
                c.push(say(Msg::new(
                    "power.tobeherox.johnny.little",
                    "Little Johnny calls his animal friends and throws his boomerang!",
                )));
            } else {
                // Big Johnny: an alien monster, immune to Fear, that is hard to control.
                c.push(effect("strength", secs, t + 1));
                c.push(effect("resistance", secs, 1));
                c.push(effect("speed", secs, 0));
                c.push("effect clear @s minecraft:darkness".to_owned());
                if ctx.roll % 4 == 0 {
                    c.push(effect("nausea", 8, 0));
                    c.push(effect("hunger", 10, 1));
                    c.push(say(Msg::new(
                        "power.tobeherox.johnny.lost",
                        "Big Johnny is losing control!",
                    )));
                } else {
                    c.push(say(Msg::new("power.tobeherox.johnny.big", "Big Johnny unleashes the monster!")));
                }
                c.push(particle("angry_villager", 1.5, 0.6, 0.1, 10));
                c.push(sound("entity.ravager.roar", 1.0));
            }
            next_mode = (ctx.data.mode + 1) % 2;
        }
        Hero::Ahu => {
            // The circus dog's personas, one after another: acrobat, karate and fire-breather.
            match ctx.data.mode % 3 {
                0 => {
                    c.push(effect("speed", secs, t + 2));
                    c.push(effect("jump_boost", secs, 2));
                    c.push(effect("slow_falling", secs, 0));
                    // Axe throwing.
                    let axe = format!("damage @s {} minecraft:player_attack by {by}", 4 + u32::from(t));
                    c.push(nearest_hostiles(1, 10, &axe));
                    c.push(say(Msg::new("power.tobeherox.ahu.acrobat", "Ahu, the acrobat persona!")));
                }
                1 => {
                    c.push(effect("strength", secs, t + 1));
                    c.push(effect("resistance", secs, 0));
                    let chop = format!("damage @s {} minecraft:player_attack by {by}", 5 + 2 * u32::from(t));
                    c.push(nearest_hostiles(2, 4, &chop));
                    c.push(say(Msg::new("power.tobeherox.ahu.karate", "Ahu, the karate persona!")));
                }
                _ => {
                    c.push(effect("fire_resistance", secs, 0));
                    let flames = format!("damage @s {} minecraft:in_fire by {by}", 4 + 2 * u32::from(t));
                    c.push(on_hostiles(7, &flames));
                    c.push(particle("flame", 1.0, 1.5, 0.1, 60));
                    c.push(say(Msg::new("power.tobeherox.ahu.fire", "Ahu, the fire-breather persona!")));
                }
            }
            c.push(sound("entity.wolf.ambient", 0.9));
            c.push(particle("poof", 0.8, 0.6, 0.05, 20));
            next_mode = (ctx.data.mode + 1) % 3;
        }
        Hero::X => {
            // Ideogenesis: with a snap, X flattens what he points at like paper, then imagines
            // himself somewhere else, and he is there.
            let flatten = format!("damage @s {} minecraft:player_attack by {by}", 20 + 10 * u32::from(t));
            c.push(nearest_hostiles(3, 8, &flatten));
            c.push(nearest_hostiles(3, 8, "effect give @s minecraft:slowness 5 4 true"));
            c.push("execute anchored eyes run tp @s ^ ^ ^12".to_owned());
            c.push(effect("regeneration", secs, 2));
            c.push(effect("strength", secs, 2));
            c.push(effect("resistance", secs, 1));
            c.push(effect("speed", secs, 1));
            c.push("effect clear @s minecraft:nausea".to_owned()); // dimension hops never make him dizzy
            c.push(on_hostiles(16, "effect give @s minecraft:glowing 15 0 true"));
            c.push(on_hostiles(16, "effect give @s minecraft:weakness 15 1 true"));
            c.push(particle("totem_of_undying", 1.0, 1.0, 0.5, 80));
            c.push(sound("block.beacon.activate", 1.5));
            c.push(say(Msg::new("power.tobeherox.x", "Ideogenesis: with a snap, X rewrites reality.")));
        }
    }

    if villain {
        // Fear spreads from a villain's every move.
        c.push("effect give @a[distance=0.1..12] minecraft:darkness 6 0 true".to_owned());
        c.push(particle("smoke", 1.0, 1.5, 0.02, 40));
        c.push(say(Msg::new(
            "power.tobeherox.villain",
            "Your power feeds on Fear. Those around you tremble.",
        )));
    }

    PowerPlan { commands: c, next_mode }
}

/// Commands run as a player once a second, whatever their hero.
pub fn second_commands(data: &HeroData, rank: Option<usize>, name: &str) -> Vec<String> {
    let mut c = Vec::new();
    c.push(format!("scoreboard players set {name} {OBJ_TRUST} {}", data.trust));
    c.push(status_line(data, rank).title_actionbar("@s"));
    if data.hero == Some(Hero::DragonBoy) {
        // Dragon Boy's passive: heavy damage taken wakes the dragon by itself.
        c.push(format!(
            "execute if score @s {OBJ_DAMAGE} matches 200.. run effect give @s minecraft:strength 5 1 true"
        ));
    }
    if data.hero == Some(Hero::X) && rank != Some(0) {
        c.push(Msg::new("msg.tobeherox.lost_x", "You are no longer #1. The title X passes on.").tellraw("@s"));
    }
    c
}

/// The command that checks whether villagers (the public) are watching this player.
pub fn public_watch_command() -> &'static str {
    "execute if entity @e[type=minecraft:villager,distance=..24]"
}

/// The wrist display: Trust, rank and hero, as the anime shows it on everyone's wrist.
pub fn status_line(data: &HeroData, rank: Option<usize>) -> Msg {
    let hero = data.hero.map(Hero::name).unwrap_or("-");
    let rank = rank.map(|r| format!("#{}", r + 1)).unwrap_or_else(|| "-".to_owned());
    match data.standing() {
        Standing::Villain => Msg::new("hud.tobeherox.villain", "☠ Fear %s · Trust %s · %s")
            .arg(data.fear.to_string())
            .arg(data.trust.to_string())
            .arg(hero.to_owned())
            .color("dark_red"),
        _ => Msg::new("hud.tobeherox.hero", "✦ Trust %s · %s · %s")
            .arg(data.trust.to_string())
            .arg(rank)
            .arg(hero.to_owned())
            .color("aqua"),
    }
}

/// A command that gives the player an item.
pub fn give_command(item: &str) -> String {
    format!("give @s {item} 1")
}

#[cfg(test)]
mod tests;
