//! To Be Hero X for Horizon (Minecraft 26.3 in Rust).
//!
//! The rules live in `herox-core` (Trust Value, Fear, ranking, the heroes' powers as vanilla
//! commands). This crate connects them to the game:
//!
//! - each player's Trust, Fear and hero are an attachment saved with the player;
//! - every hero has an emblem item; right-click runs the power;
//! - `/herox` chooses a hero, shows the status and the ranking;
//! - kills and deaths move Trust and Fear; villagers watching you add Trust;
//! - once a second the "wrist display" (action bar) and the tab-list ranking update, and the
//!   #1 hero with enough Trust is crowned X.

use std::collections::HashMap;
use std::sync::Mutex;
use std::sync::atomic::{AtomicBool, AtomicU64, Ordering};

use herox_core::{self as core, Hero, HeroData, Msg, PowerContext, Refusal, Standing};
use mod_api::{
    AttachmentCodec, AttachmentError, AttachmentType, Command, CommandArgumentValue,
    CommandInvocation, CommandSource, Compound, Flow, Holder, Hooks, HostSide, InteractionResult,
    ItemPart, PermissionLevel, PlayerRef, Registrar, RegistrationContext, ServerHost,
    ServerTickEvent, ServerTickPhase, Tag, UseItemEvent,
};

/// A player's Trust, Fear, hero and mode, saved with the player and kept through death.
static DATA: AttachmentType<HeroData> = AttachmentType {
    namespace: "tobeherox",
    name: "hero",
    default: HeroData::default,
    codec: Some(AttachmentCodec {
        encode: |d: &HeroData| {
            Ok([
                ("trust".into(), Tag::Int(d.trust)),
                ("fear".into(), Tag::Int(d.fear)),
                ("hero".into(), Tag::Int(d.hero.map_or(0, Hero::index))),
                ("mode".into(), Tag::Int(d.mode)),
            ]
            .into())
        },
        decode: |c: &Compound| {
            let int = |key: &str| match c.get(&key.into()) {
                Some(Tag::Int(n)) => Ok(*n),
                _ => Err(AttachmentError::Decode),
            };
            Ok(HeroData {
                trust: int("trust")?,
                fear: int("fear")?,
                hero: Hero::from_index(int("hero")?),
                mode: int("mode").unwrap_or(0),
            })
        },
    }),
    copy_on_death: true,
    sync: false,
};

/// Server ticks counted by this mod.
static TICKS: AtomicU64 = AtomicU64::new(0);
/// Whether the scoreboards were created on this server.
static SET_UP: AtomicBool = AtomicBool::new(false);

/// What lives only while the server runs.
#[derive(Default)]
struct Session {
    /// The tick at which each player's power is ready again.
    ready_at: HashMap<u128, u64>,
    /// The name of the player last crowned X.
    crowned: Option<String>,
    /// A small random generator for Lucky Cyan and Big Johnny.
    seed: u64,
}

static SESSION: Mutex<Option<Session>> = Mutex::new(None);

fn session<R>(f: impl FnOnce(&mut Session) -> R) -> R {
    let mut guard = SESSION.lock().unwrap_or_else(|e| e.into_inner());
    f(guard.get_or_insert_with(Session::default))
}

fn roll() -> u32 {
    session(|s| {
        // xorshift64*, seeded by the tick count on first use.
        if s.seed == 0 {
            s.seed = TICKS.load(Ordering::Relaxed) ^ 0x9E37_79B9_7F4A_7C15;
        }
        s.seed ^= s.seed >> 12;
        s.seed ^= s.seed << 25;
        s.seed ^= s.seed >> 27;
        (s.seed.wrapping_mul(0x2545_F491_4F6C_DD1D) >> 32) as u32
    })
}

fn load(host: &mut dyn ServerHost, uuid: u128) -> HeroData {
    DATA.get(host, Holder::Player(uuid)).unwrap_or_default()
}

fn save(host: &mut dyn ServerHost, uuid: u128, data: HeroData) {
    if let Err(e) = DATA.set(host, Holder::Player(uuid), data) {
        eprintln!("[tobeherox] could not save {}: {e:?}", core::uuid_string(uuid));
    }
}

/// Runs `line` as the player, silently, with game-master permission (the mod's own effects).
fn run_as(host: &mut dyn ServerHost, player: PlayerRef, line: &str) -> bool {
    // The published SDK (7ec3f5b) has no run_command_silent yet; switch to it once an SDK ships it.
    player.entity().run_command(host, line, PermissionLevel::Gamemasters)
}

fn tell(host: &mut dyn ServerHost, player: PlayerRef, msg: &Msg) {
    run_as(host, player, &msg.tellraw("@s"));
}

fn broadcast(host: &mut dyn ServerHost, msg: &Msg) {
    host.commands().run_command(&msg.tellraw("@a"));
}

fn online(host: &dyn ServerHost) -> Vec<PlayerRef> {
    host.players().server_players()
}

fn name_of(host: &dyn ServerHost, player: PlayerRef) -> String {
    player.name(host).map(|n| n.to_string()).unwrap_or_default()
}

/// The online ranking: `(name, trust, player)`, best first.
fn ranked(host: &mut dyn ServerHost) -> Vec<(String, i32, PlayerRef)> {
    let players = online(host);
    let entries: Vec<(String, i32, PlayerRef)> = players
        .into_iter()
        .map(|p| {
            let trust = load(host, p.uuid()).trust;
            (name_of(host, p), trust, p)
        })
        .collect();
    core::ranking(&entries)
}

fn rank_of(ranked: &[(String, i32, PlayerRef)], uuid: u128) -> Option<usize> {
    ranked.iter().position(|e| e.2.uuid() == uuid)
}

fn is_x(ranked: &[(String, i32, PlayerRef)], uuid: u128) -> bool {
    core::crowned(ranked).is_some_and(|top| top.2.uuid() == uuid)
}

/// Uses `hero`'s power as `player`, if the public lets them.
fn use_power(host: &mut dyn ServerHost, player: PlayerRef, emblem: Option<Hero>) {
    let uuid = player.uuid();
    let mut data = load(host, uuid);
    // Holding an emblem before choosing a hero chooses it (X still needs the #1 rank).
    if data.hero.is_none()
        && let Some(hero) = emblem.filter(|h| *h != Hero::X)
    {
        data.hero = Some(hero);
        data.mode = 0;
        save(host, uuid, data);
        tell(host, player, &chosen_message(hero));
    }
    if let (Some(e), Some(h)) = (emblem, data.hero)
        && e != h
    {
        tell(
            host,
            player,
            &Msg::new(
                "msg.tobeherox.wrong_emblem",
                "That is %s's emblem. The public knows you as %s.",
            )
            .arg(e.name())
            .arg(h.name()),
        );
        return;
    }
    let ranked = ranked(host);
    let hero = match data.can_use_power(is_x(&ranked, uuid)) {
        Ok(hero) => hero,
        Err(refusal) => {
            tell(host, player, &refusal.message().color("red"));
            return;
        }
    };
    // Sneak + use: X picks his next ability instead of using one (no cooldown).
    if let Some(select) = core::select_plan(hero, &data)
        && run_as(host, player, core::sneaking_command())
    {
        for line in &select.commands {
            run_as(host, player, line);
        }
        data.mode = select.next_mode;
        save(host, uuid, data);
        return;
    }
    let now = TICKS.load(Ordering::Relaxed);
    let ready = session(|s| s.ready_at.get(&uuid).copied().unwrap_or(0));
    if now < ready {
        let left = (ready - now).div_ceil(20);
        tell(host, player, &Refusal::Cooldown(left).message().color("red"));
        return;
    }
    let used_mode = data.mode;
    let plan = core::power_plan(&PowerContext {
        hero,
        data,
        uuid,
        roll: roll(),
    });
    for line in &plan.commands {
        if !run_as(host, player, line) && !line.starts_with("execute") {
            // `execute if ...` lines fail when their condition is false; anything else is a bug.
            eprintln!("[tobeherox] {} failed: {line}", hero.id());
        }
    }
    if plan.next_mode != data.mode {
        data.mode = plan.next_mode;
        save(host, uuid, data);
    }
    session(|s| {
        s.ready_at.insert(uuid, now + core::power_cooldown_seconds(hero, used_mode) * 20);
    });
}

fn chosen_message(hero: Hero) -> Msg {
    Msg::new(
        "msg.tobeherox.chosen",
        "You are now %s. The public is watching: earn their Trust.",
    )
    .arg(hero.name())
    .color(hero.color())
}

/// `/herox status`: the wrist display, in full.
fn status(host: &mut dyn ServerHost, player: PlayerRef) {
    let uuid = player.uuid();
    let data = load(host, uuid);
    let ranked = ranked(host);
    let rank = rank_of(&ranked, uuid);
    let standing = match data.standing() {
        Standing::Hero => Msg::new("standing.tobeherox.hero", "Hero"),
        Standing::Villain => Msg::new("standing.tobeherox.villain", "Villain"),
        Standing::Powerless => Msg::new("standing.tobeherox.powerless", "Powerless"),
    };
    let line = Msg::new(
        "msg.tobeherox.status",
        "Hero: %s · Trust: %s · Fear: %s · Rank: %s · %s · %s",
    )
    .arg(data.hero.map_or("-", Hero::name))
    .arg(data.trust.to_string())
    .arg(data.fear.to_string())
    .arg(rank.map_or("-".to_owned(), |r| format!("#{}", r + 1)))
    .arg(standing.plain())
    .arg(core::tier_name(data.tier()).plain())
    .color("aqua");
    tell(host, player, &line);
}

/// `/herox ranking`: the top ten, as the Hero Ranking announces it.
fn ranking(host: &mut dyn ServerHost, player: PlayerRef) {
    let ranked = ranked(host);
    tell(
        host,
        player,
        &Msg::new("msg.tobeherox.ranking", "— Hero Ranking —").color("gold"),
    );
    let crowned = core::crowned(&ranked).map(|e| e.2.uuid());
    for (i, (name, trust, p)) in ranked.iter().take(10).enumerate() {
        let hero = load(host, p.uuid()).hero.map_or("-", Hero::name);
        let title = if Some(p.uuid()) == crowned { " [X]" } else { "" };
        let line = Msg::new("msg.tobeherox.ranking_line", "#%s %s%s · %s · Trust %s")
            .arg((i + 1).to_string())
            .arg(name.clone())
            .arg(title)
            .arg(hero)
            .arg(trust.to_string());
        tell(host, player, &line);
    }
}

fn help(host: &mut dyn ServerHost, player: PlayerRef) {
    let heroes: Vec<&str> = Hero::ALL.iter().map(|h| h.id()).collect();
    for msg in [
        Msg::new("msg.tobeherox.help.title", "To Be Hero X — your power is the public's Trust.")
            .color("gold"),
        Msg::new("msg.tobeherox.help.choose", "/herox choose <hero>: become a hero (%s).")
            .arg(heroes.join(", ")),
        Msg::new("msg.tobeherox.help.power", "/herox power, or right-click your emblem: use your power."),
        Msg::new("msg.tobeherox.help.status", "/herox status · /herox ranking: your Trust and the Hero Ranking."),
        Msg::new(
            "msg.tobeherox.help.rules",
            "Defeat monsters to gain Trust; villagers watching you add more. Hurting people breeds Fear and makes you a villain.",
        ),
    ] {
        tell(host, player, &msg);
    }
}

/// `/herox choose <hero>`.
fn choose(host: &mut dyn ServerHost, player: PlayerRef, word: &str) {
    let Some(hero) = Hero::parse(word) else {
        tell(
            host,
            player,
            &Msg::new("msg.tobeherox.unknown_hero", "No hero is called %s.")
                .arg(word)
                .color("red"),
        );
        return;
    };
    let uuid = player.uuid();
    if hero == Hero::X {
        let ranked = ranked(host);
        if !is_x(&ranked, uuid) {
            tell(host, player, &Refusal::NotX.message().color("red"));
            return;
        }
    }
    let mut data = load(host, uuid);
    data.hero = Some(hero);
    data.mode = 0;
    save(host, uuid, data);
    tell(host, player, &chosen_message(hero));
    run_as(host, player, &core::give_command(&hero.emblem()));
}

/// The mod's commands; true when handled.
fn run_command(host: &mut dyn ServerHost, source: &CommandSource, cmd: &CommandInvocation) -> bool {
    let literals: Vec<&str> = cmd.literals.iter().map(String::as_str).collect();
    if literals.first() != Some(&"herox") {
        return false;
    }
    // Admin commands work from the console too.
    if let ["herox", what @ ("trust" | "fear")] = literals.as_slice() {
        let (Some(CommandArgumentValue::Player(target)), Some(CommandArgumentValue::Integer(n))) =
            (cmd.argument("target"), cmd.argument("amount"))
        else {
            return true;
        };
        let target = *target;
        let mut data = load(host, target.uuid());
        if *what == "trust" {
            data.trust = (*n).clamp(0, core::MAX_VALUE);
        } else {
            data.fear = (*n).clamp(0, core::MAX_VALUE);
        }
        save(host, target.uuid(), data);
        status(host, target);
        return true;
    }
    let CommandSource::Player { player, .. } = source else {
        return true;
    };
    let player = *player;
    match literals.as_slice() {
        ["herox"] | ["herox", "help"] => help(host, player),
        ["herox", "status"] => status(host, player),
        ["herox", "ranking"] => ranking(host, player),
        ["herox", "power"] => use_power(host, player, None),
        ["herox", "choose"] => {
            if let Some(CommandArgumentValue::String(word)) = cmd.argument("hero") {
                let word = word.clone();
                choose(host, player, &word);
            }
        }
        _ => return false,
    }
    true
}

/// Once a second: the wrist display, the tab-list ranking and the crown of X.
fn every_second(host: &mut dyn ServerHost, seconds: u64) {
    // X's timed powers (folded paper, open dimensions) run once a second as the server.
    for line in core::world_second_commands() {
        host.commands().run_command(&line);
    }
    let ranked = ranked(host);
    let crowned = core::crowned(&ranked).map(|e| e.0.clone());
    let previous = session(|s| s.crowned.clone());
    if crowned != previous {
        if let Some(name) = &crowned {
            broadcast(
                host,
                &Msg::new("msg.tobeherox.crowned", "%s is the #1 hero: the new X!")
                    .arg(name.clone())
                    .color("gold"),
            );
        }
        session(|s| s.crowned = crowned.clone());
    }
    for (i, (name, _, player)) in ranked.iter().enumerate() {
        let uuid = player.uuid();
        let mut data = load(host, uuid);
        let mut changed = false;
        // The public is watching: villagers nearby add Trust.
        if seconds % core::PUBLIC_WATCH_SECONDS == 0
            && data.standing() != Standing::Villain
            && run_as(host, *player, core::public_watch_command())
        {
            data.add_trust(core::PUBLIC_WATCH_TRUST);
            changed = true;
        }
        // Fear fades with time.
        if seconds % core::FEAR_DECAY_SECONDS == 0 && data.fear > 0 {
            data.add_fear(-1);
            changed = true;
        }
        // A dethroned X falls back to Nice's path: X is a title, not a power one keeps.
        let rank = Some(i);
        let x_now = crowned.as_deref() == Some(name.as_str());
        let lines = core::second_commands(&data, rank, name);
        for line in &lines {
            if line.contains("msg.tobeherox.lost_x") && x_now {
                continue;
            }
            run_as(host, *player, line);
        }
        if data.hero == Some(Hero::X) && !x_now {
            data.hero = Some(Hero::Nice);
            changed = true;
        }
        if changed {
            save(host, uuid, data);
        }
    }
}

fn player_by_entity(host: &dyn ServerHost, id: i64) -> Option<PlayerRef> {
    if id <= 0 {
        return None;
    }
    online(host)
        .into_iter()
        .find(|p| i64::from(p.entity().id()) == id)
}

/// An emblem: right-click uses its hero's power.
struct Emblem(Hero);

#[mod_api::horizon_part]
impl ItemPart for Emblem {
    fn use_item(
        &self,
        host: HostSide<'_>,
        event: &mut UseItemEvent<'_>,
    ) -> Option<InteractionResult> {
        if let HostSide::Server(host) = host
            && let Some(player) = host.player(event.player)
        {
            use_power(host, player, Some(self.0));
        }
        Some(InteractionResult::Success)
    }
}

/// The Trust meter: the wrist display the whole world wears in the anime.
struct TrustMeter;

#[mod_api::horizon_part]
impl ItemPart for TrustMeter {
    fn use_item(
        &self,
        host: HostSide<'_>,
        event: &mut UseItemEvent<'_>,
    ) -> Option<InteractionResult> {
        if let HostSide::Server(host) = host
            && let Some(player) = host.player(event.player)
        {
            status(host, player);
        }
        Some(InteractionResult::Success)
    }
}

#[derive(Default)]
struct Mod;

#[mod_api::horizon_mod]
impl Hooks for Mod {
    fn register(&self, registrar: &mut dyn Registrar, _cx: &RegistrationContext) {
        for hero in Hero::ALL {
            let item = registrar.item_key(&hero.emblem());
            registrar.item_part(item, Emblem(hero));
        }
        let meter = registrar.item_key("tobeherox:trust_meter");
        registrar.item_part(meter, TrustMeter);
    }

    fn register_commands(
        &self,
        _host: &mut dyn ServerHost,
        event: &mut mod_api::RegisterCommandsEvent<'_>,
    ) {
        for usage in [
            "herox",
            "herox help",
            "herox status",
            "herox ranking",
            "herox power",
            "herox choose <hero:word>",
        ] {
            event.commands.push(Command::new(usage));
        }
        for usage in [
            "herox trust <target:player> <amount:integer>",
            "herox fear <target:player> <amount:integer>",
        ] {
            event.commands.push(Command::op(usage, 2));
        }
    }

    fn run_mod_command(
        &self,
        host: &mut dyn ServerHost,
        event: &mut mod_api::RunModCommandEvent<'_>,
    ) -> Flow {
        if run_command(host, event.source, event.command) {
            Flow::Cancel
        } else {
            Flow::Continue
        }
    }

    fn player_logged_in(
        &self,
        host: &mut dyn ServerHost,
        event: &mut mod_api::PlayerLoggedInEvent<'_>,
    ) {
        let Some(player) = host.player(event.player) else {
            return;
        };
        if load(host, player.uuid()).hero.is_none() {
            help(host, player);
        }
    }

    fn server_tick(&self, host: &mut dyn ServerHost, event: &mut ServerTickEvent<'_>) {
        if !matches!(event.phase, ServerTickPhase::ServerTickEnd { .. }) {
            return;
        }
        let ticks = TICKS.fetch_add(1, Ordering::Relaxed) + 1;
        if !SET_UP.swap(true, Ordering::Relaxed) {
            for line in core::setup_commands() {
                // "objective already exists" is a failure we expect on every restart.
                host.commands().run_command(&line);
            }
        }
        if ticks % 20 == 0 {
            every_second(host, ticks / 20);
        }
    }

    fn living_death(
        &self,
        host: &mut dyn ServerHost,
        event: &mut mod_api::LivingDeathEvent<'_>,
    ) -> Flow {
        // A hero falls: the public's faith shakes.
        if event.kind == "minecraft:player"
            && let Some(victim) = player_by_entity(host, i64::from(event.entity))
        {
            let mut data = load(host, victim.uuid());
            let loss = data.on_death();
            save(host, victim.uuid(), data);
            tell(
                host,
                victim,
                &Msg::new("msg.tobeherox.died", "You fell in front of everyone. Trust -%s.")
                    .arg(loss.to_string())
                    .color("red"),
            );
        }
        let Some(killer) = player_by_entity(host, i64::from(event.source.causing)) else {
            return Flow::Continue;
        };
        let mut data = load(host, killer.uuid());
        let was = data.standing();
        let outcome = data.on_kill(event.kind);
        if outcome == core::KillOutcome::default() {
            return Flow::Continue;
        }
        save(host, killer.uuid(), data);
        if outcome.fear > 0 {
            tell(
                host,
                killer,
                &Msg::new("msg.tobeherox.feared", "The public saw that. Trust %s, Fear +%s.")
                    .arg(outcome.trust.to_string())
                    .arg(outcome.fear.to_string())
                    .color("dark_red"),
            );
        }
        if was != Standing::Villain && data.standing() == Standing::Villain {
            let name = name_of(host, killer);
            broadcast(
                host,
                &Msg::new("msg.tobeherox.became_villain", "The public now fears %s. A villain is born.")
                    .arg(name)
                    .color("dark_red"),
            );
        }
        Flow::Continue
    }
}
