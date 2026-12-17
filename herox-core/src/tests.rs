use super::*;

fn data(trust: i32, fear: i32, hero: Option<Hero>) -> HeroData {
    HeroData {
        trust,
        fear,
        hero,
        mode: 0,
    }
}

#[test]
fn every_hero_round_trips_through_its_id_index_and_emblem() {
    for hero in Hero::ALL {
        assert_eq!(Hero::parse(hero.id()), Some(hero));
        assert_eq!(Hero::from_index(hero.index()), Some(hero));
        assert_eq!(Hero::parse(&hero.emblem()), Some(hero));
    }
    assert_eq!(Hero::from_index(0), None);
    assert_eq!(Hero::from_index(99), None);
    assert_eq!(Hero::parse("Lucky Cyan"), Some(Hero::LuckyCyan));
    assert_eq!(Hero::parse("batman"), None);
}

#[test]
fn tiers_follow_the_trust_brackets() {
    assert_eq!(tier_of(0), 0);
    assert_eq!(tier_of(99), 0);
    assert_eq!(tier_of(100), 1);
    assert_eq!(tier_of(999), 1);
    assert_eq!(tier_of(1_000), 2);
    assert_eq!(tier_of(10_000), 3);
}

#[test]
fn standing_follows_trust_and_fear() {
    assert_eq!(data(100, 0, None).standing(), Standing::Hero);
    assert_eq!(data(0, 0, None).standing(), Standing::Powerless);
    assert_eq!(data(10, 60, None).standing(), Standing::Villain);
    // Fear must pass both the threshold and the trust.
    assert_eq!(data(500, 60, None).standing(), Standing::Hero);
    assert_eq!(data(10, 40, None).standing(), Standing::Hero);
}

#[test]
fn killing_monsters_builds_trust_and_killing_the_public_builds_fear() {
    let mut d = data(100, 0, Some(Hero::Nice));
    assert_eq!(d.on_kill("minecraft:zombie"), KillOutcome { trust: 5, fear: 0 });
    assert_eq!(d.trust, 105);
    d.on_kill("minecraft:villager");
    assert_eq!((d.trust, d.fear), (55, 25));
    d.on_kill("minecraft:villager");
    assert_eq!((d.trust, d.fear), (5, 50));
    assert_eq!(d.standing(), Standing::Villain);
    // A villain gets half the credit.
    assert_eq!(d.on_kill("minecraft:wither").trust, 250);
    assert_eq!(kill_outcome("minecraft:pig"), KillOutcome::default());
}

#[test]
fn values_stay_in_range() {
    let mut d = data(10, 0, None);
    d.add_trust(-1_000);
    assert_eq!(d.trust, 0);
    d.add_trust(i32::MAX);
    assert_eq!(d.trust, MAX_VALUE);
    d.add_fear(-5);
    assert_eq!(d.fear, 0);
}

#[test]
fn dying_costs_a_tenth_of_trust_but_at_least_five() {
    let mut d = data(1_000, 0, None);
    assert_eq!(d.on_death(), 100);
    assert_eq!(d.trust, 900);
    let mut d = data(20, 0, None);
    assert_eq!(d.on_death(), 5);
    let mut d = data(3, 0, None);
    assert_eq!(d.on_death(), 3);
    assert_eq!(d.trust, 0);
}

#[test]
fn powers_need_a_hero_trust_and_for_x_the_top_rank() {
    assert_eq!(data(100, 0, None).can_use_power(true), Err(Refusal::NoHero));
    assert_eq!(data(0, 0, Some(Hero::Nice)).can_use_power(true), Err(Refusal::NoTrust));
    // Loli's suit works without trust.
    assert_eq!(data(0, 0, Some(Hero::Loli)).can_use_power(false), Ok(Hero::Loli));
    assert_eq!(data(5_000, 0, Some(Hero::X)).can_use_power(false), Err(Refusal::NotX));
    assert_eq!(data(5_000, 0, Some(Hero::X)).can_use_power(true), Ok(Hero::X));
    // A villain still has power: Fear.
    assert_eq!(data(0, 80, Some(Hero::Queen)).can_use_power(false), Ok(Hero::Queen));
}

#[test]
fn ranking_crowns_x_only_above_the_threshold() {
    let entries = vec![
        ("ana".to_owned(), 900, ()),
        ("bia".to_owned(), 1_500, ()),
        ("caio".to_owned(), 1_500, ()),
    ];
    let ranked = ranking(&entries);
    assert_eq!(ranked[0].0, "bia");
    assert_eq!(ranked[1].0, "caio");
    assert_eq!(crowned(&ranked).map(|e| e.0.as_str()), Some("bia"));
    let low = ranking(&[("ana".to_owned(), 999, ())]);
    assert!(crowned(&low).is_none());
}

#[test]
fn uuids_format_for_selectors_and_nbt() {
    let uuid = 0x0123_4567_89ab_cdef_0123_4567_89ab_cdefu128;
    assert_eq!(uuid_string(uuid), "01234567-89ab-cdef-0123-456789abcdef");
    assert_eq!(
        uuid_int_array(uuid),
        "[I;19088743,-1985229329,19088743,-1985229329]"
    );
    assert_eq!(uuid_string(0), "00000000-0000-0000-0000-000000000000");
}

#[test]
fn every_power_runs_only_well_formed_commands() {
    for hero in Hero::ALL {
        for (trust, fear) in [(50, 0), (500, 0), (5_000, 0), (50_000, 0), (0, 100)] {
            for mode in 0..12 {
                for roll in [0, 1, 2, 3, 4, 99] {
                    let mut d = data(trust, fear, Some(hero));
                    d.mode = mode;
                    let plan = power_plan(&PowerContext {
                        hero,
                        data: d,
                        uuid: 42,
                        roll,
                    });
                    assert!(!plan.commands.is_empty(), "{hero:?}");
                    for c in &plan.commands {
                        assert!(!c.starts_with('/'), "{c}");
                        assert_eq!(c.trim(), c, "{c}");
                        let first = c.split(' ').next().unwrap();
                        assert!(
                            [
                                "effect", "particle", "playsound", "execute", "tellraw", "summon",
                                "scoreboard", "tp", "damage", "tag", "kill"
                            ]
                            .contains(&first),
                            "unexpected command {c}"
                        );
                        assert_eq!(c.matches('{').count(), c.matches('}').count(), "{c}");
                        assert_eq!(c.matches('[').count(), c.matches(']').count(), "{c}");
                        // Effect amplifiers stay in vanilla's useful range.
                        if let Some(rest) = c.strip_prefix("effect give @s ") {
                            let amp: u8 = rest.split(' ').nth(2).unwrap().parse().unwrap();
                            assert!(amp <= 7, "{c}");
                        }
                    }
                }
            }
        }
    }
}

#[test]
fn modes_cycle_for_ahu_and_johnny() {
    let mut d = data(500, 0, Some(Hero::Ahu));
    let mut seen = Vec::new();
    for _ in 0..4 {
        seen.push(d.mode);
        d.mode = power_plan(&PowerContext { hero: Hero::Ahu, data: d, uuid: 1, roll: 0 }).next_mode;
    }
    assert_eq!(seen, [0, 1, 2, 0]);
    let d = data(500, 0, Some(Hero::Johnny));
    assert_eq!(power_plan(&PowerContext { hero: Hero::Johnny, data: d, uuid: 1, roll: 0 }).next_mode, 1);
    let d = data(500, 0, Some(Hero::Nice));
    assert_eq!(power_plan(&PowerContext { hero: Hero::Nice, data: d, uuid: 1, roll: 0 }).next_mode, 0);
}

#[test]
fn villains_spread_fear() {
    let d = data(0, 200, Some(Hero::Nice));
    let plan = power_plan(&PowerContext { hero: Hero::Nice, data: d, uuid: 1, roll: 0 });
    assert!(plan.commands.iter().any(|c| c.contains("darkness")));
    let d = data(200, 0, Some(Hero::Nice));
    let plan = power_plan(&PowerContext { hero: Hero::Nice, data: d, uuid: 1, roll: 0 });
    assert!(!plan.commands.iter().any(|c| c.contains("darkness")));
}

#[test]
fn messages_render_as_escaped_components() {
    let m = Msg::new("k", "Hi \"%s\"").arg("a\\b").color("gold");
    assert_eq!(m.plain(), "Hi \"a\\b\"");
    assert_eq!(
        m.to_json(),
        r#"{"translate":"k","fallback":"Hi \"%s\"","with":["a\\b"],"color":"gold"}"#
    );
    assert_eq!(m.tellraw("@s"), format!("tellraw @s {}", m.to_json()));
    let status = status_line(&data(1_234, 0, Some(Hero::Queen)), Some(1));
    assert_eq!(status.plain(), "✦ Trust 1234 · #2 · Queen");
}

#[test]
fn every_second_mirrors_trust_and_warns_a_dethroned_x() {
    let d = data(1_234, 0, Some(Hero::X));
    let c = second_commands(&d, Some(0), "ana");
    assert_eq!(c[0], "scoreboard players set ana herox_trust 1234");
    assert!(!c.iter().any(|l| l.contains("lost_x")));
    let c = second_commands(&d, Some(1), "ana");
    assert!(c.iter().any(|l| l.contains("lost_x")));
}

fn plan_of(hero: Hero, trust: i32, mode: i32, roll: u32) -> Vec<String> {
    let mut d = data(trust, 0, Some(hero));
    d.mode = mode;
    power_plan(&PowerContext { hero, data: d, uuid: 7, roll }).commands
}

#[test]
fn dragon_boy_returns_pain_twofold() {
    // The damage objective counts tenths; the counter-attack is 2 x HP taken (score / 5).
    let plan = plan_of(Hero::DragonBoy, 500, 0, 0);
    for (range, damage) in [("0..39", 6), ("40..99", 8), ("100..199", 20), ("200..399", 40), ("400..", 80)] {
        let want = format!("matches {range} run execute as @e");
        let line = plan.iter().find(|c| c.contains(&want)).unwrap_or_else(|| panic!("no {range}"));
        assert!(line.contains(&format!("damage @s {damage} minecraft:dragon_breath")), "{line}");
    }
    // Past 400 he transforms.
    assert!(plan.iter().any(|c| c.contains("matches 400.. run effect give @s minecraft:resistance")));
}

#[test]
fn lucky_cyans_arrows_never_miss_and_luck_is_not_random() {
    let first = plan_of(Hero::LuckyCyan, 500, 0, 0);
    for roll in 0..100 {
        let plan = plan_of(Hero::LuckyCyan, 500, 0, roll);
        assert!(plan.iter().any(|c| c.contains("minecraft:arrow by")), "roll {roll}");
        assert!(!plan.iter().any(|c| c.contains("lightning")), "roll {roll}");
        assert_eq!(plan, first, "luck never depends on a roll");
    }
}

#[test]
fn nice_has_golden_armor_and_a_power_amplification() {
    let plan = plan_of(Hero::Nice, 500, 0, 0);
    assert!(plan.iter().any(|c| c.contains("absorption")));
    assert!(plan.iter().any(|c| c.contains("strength 5 4")));
}

#[test]
fn ghostblade_is_not_invisible() {
    assert!(!plan_of(Hero::Ghostblade, 500, 0, 0).iter().any(|c| c.contains("invisibility")));
}

#[test]
fn queen_stops_and_lifts_enemies_and_throws_spears() {
    let plan = plan_of(Hero::Queen, 500, 0, 0);
    assert!(plan.iter().any(|c| c.contains("levitation 3 1")));
    assert!(plan.iter().any(|c| c.contains("slowness 4 6")));
    assert!(plan.iter().any(|c| c.contains("limit=2,sort=nearest") && c.contains("damage @s 9")));
}

#[test]
fn loli_and_big_johnny_are_immune_to_fear_and_ahu_has_circus_tricks() {
    assert!(plan_of(Hero::Loli, 500, 0, 0).iter().any(|c| c == "effect clear @s minecraft:darkness"));
    assert!(plan_of(Hero::Johnny, 500, 1, 1).iter().any(|c| c == "effect clear @s minecraft:darkness"));
    assert!(plan_of(Hero::Ahu, 500, 1, 0).iter().any(|c| c.contains("player_attack") && c.contains("limit=2")));
    assert!(plan_of(Hero::Ahu, 500, 2, 0).iter().any(|c| c.contains("minecraft:in_fire")));
}

fn x_plan(mode: i32) -> Vec<String> {
    plan_of(Hero::X, 5_000, mode, 0)
}

fn has(plan: &[String], part: &str) -> bool {
    plan.iter().any(|c| c.contains(part))
}

#[test]
fn every_x_ability_starts_with_the_snap_and_no_dizziness() {
    for mode in 0..12 {
        let plan = x_plan(mode);
        assert!(plan[0].contains("block.note_block.hat"), "mode {mode}");
        assert!(has(&plan, "effect clear @s minecraft:nausea"), "mode {mode}");
        assert!(has(&plan, "speed"), "mode {mode}");
    }
}

#[test]
fn x_abilities_follow_the_wiki() {
    assert!(has(&x_plan(0), "squid_ink") && has(&x_plan(0), "damage @s 60 minecraft:player_attack"));
    assert!(has(&x_plan(1), "minecraft:block_display") && has(&x_plan(1), "{NoAI:1b}"));
    assert!(has(&x_plan(2), "minecraft:thrown") && has(&x_plan(2), "levitation 1 7"));
    assert!(has(&x_plan(3), "on origin") && has(&x_plan(3), "kill @e[type=#tobeherox:projectile"));
    assert!(has(&x_plan(4), "give @s minecraft:iron_sword"));
    assert!(has(&x_plan(5), "summon minecraft:horse"));
    assert!(has(&x_plan(6), "tp @a[tag=herox_with]") && has(&x_plan(6), "tp @s ~ ~15 ~"));
    assert!(has(&x_plan(7), "invisibility") && has(&x_plan(7), "resistance 10 4"));
    assert!(has(&x_plan(8), "herox_prison") && has(&x_plan(8), PAPER_WORLD));
    assert!(has(&x_plan(9), "herox_battle") && has(&x_plan(9), "tag @s add herox_away"));
    assert!(has(&x_plan(10), "herox_gate") && has(&x_plan(10), "spreadplayers"));
    assert!(has(&x_plan(11), "herox_4d") && has(&x_plan(11), "night_vision"));
}

#[test]
fn x_selects_abilities_with_sneak_and_keeps_the_selection() {
    let mut d = data(5_000, 0, Some(Hero::X));
    for i in 1..=13 {
        let plan = select_plan(Hero::X, &d).unwrap();
        assert_eq!(plan.next_mode, i % 12);
        assert!(plan.commands[0].contains(X_ABILITIES[(i % 12) as usize]), "{}", plan.commands[0]);
        d.mode = plan.next_mode;
    }
    assert!(select_plan(Hero::Ahu, &d).is_none());
    d.mode = 4;
    let plan = power_plan(&PowerContext { hero: Hero::X, data: d, uuid: 7, roll: 0 });
    assert_eq!(plan.next_mode, 4, "using a power keeps the selected ability");
    assert_eq!(power_cooldown_seconds(Hero::X, 2), 8);
    assert_eq!(power_cooldown_seconds(Hero::X, 11), 90);
    assert_eq!(power_cooldown_seconds(Hero::Nice, 11), 15);
}

#[test]
fn fear_does_not_corrupt_x() {
    let mut d = data(1_000, 5_000, Some(Hero::X));
    d.mode = 0;
    let plan = power_plan(&PowerContext { hero: Hero::X, data: d, uuid: 7, roll: 0 }).commands;
    assert!(!has(&plan, "darkness"));
}

#[test]
fn the_world_closes_what_x_opens() {
    let w = world_second_commands();
    assert!(w[0].starts_with("scoreboard players remove"));
    assert!(has(&w, "time add 6000"));
    assert!(has(&w, "tp @e[tag=herox_away] ~ ~ ~"));
    assert!(has(&w, "{NoAI:0b}"));
    assert!(w.last().unwrap().contains("spreadplayers"));
    for c in &w {
        assert_eq!(c.matches('{').count(), c.matches('}').count(), "{c}");
    }
}

#[test]
fn a_dethroned_x_leaves_the_2d_world() {
    let d = data(5_000, 0, Some(Hero::X));
    assert!(has(&second_commands(&d, Some(3), "ana"), "herox_in2d"));
    assert!(!has(&second_commands(&d, Some(0), "ana"), "herox_in2d"));
}
