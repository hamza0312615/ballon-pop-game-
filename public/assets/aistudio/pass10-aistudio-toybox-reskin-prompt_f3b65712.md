# Pass 10 — AI Studio Prompt: Direction B "Toybox Stage" FULL RESKIN (user-approved 2026-11-10)

Base: GitHub main b53da62 (Pass 9). Route: AI Studio Gemini builds on account 1 → ZIP export → Muse diff-reviews → push → compile-verify.

---

You are doing a FULL VISUAL RESKIN of the Balloon Pop Deluxe Android project (Kotlin/Compose) to the user-approved design direction "TOYBOX STAGE" (Peak Games / Toon Blast "juicy UI" language). This is a look change ONLY: every feature, behaviour, number, ad rule, save key and persisted ID must stay exactly as it is. Keep versionCode 6 / versionName "1.4". Do not touch AdMob code or ad policy. The project must build with zero errors when you finish.

THE TOYBOX STAGE SYSTEM — apply it to EVERY screen and dialog (Home, Level Map, Gameplay, Shop, all stage dialogs, Daily Wheel, Daily Gifts, Quests, Achievements, Star Road, Settings, Pause, Custom Challenge):
- WORLD: a toy theatre. Backgrounds are deep magenta-burgundy stage gradients #7A1E46 → #33103D with a soft vignette and warm spotlight glow from the top; gameplay keeps each zone's scenery but re-staged as theatrical backdrop flats over this stage world (curtain-dark edges, spotlight pool in the middle).
- PANELS: deep violet #55277D panels with chunky bevelled rims, inner glow and multi-layer shadows — toy plastic, never flat. Dialogs are violet theatre panels with a coloured header plank.
- BUTTONS: chunky beveled plastic — thick darker bottom edge (the squish shelf), inner top glow, bold shadow; pressing visibly sinks the button. The HERO button (exactly one per screen: PLAY / NEXT / CLAIM) is lime green gradient #A6F750 → #63C70A with bottom edge #4A9605. Other actions use violet toy buttons or toy orange #F97D0C. This replaces the old JewelButton look everywhere — restyle JewelButton itself into this ToyButton so all call sites inherit it.
- TYPOGRAPHY: ultra-bold rounded poster type; labels in ALL CAPS, white with a dark outline/shadow (poster style). Numbers are the biggest text on any screen.
- HOME: stage diorama — Popster (the existing mascot vector art) centre stage on wooden floorboards #C07F3A with his balloon buddies around him, chunky circular event badges floating at the sides (trophy, gift with timer, wheel), top bar in chunky beveled pills (hearts, coins, gems, gear), ONE giant lime "PLAY · LEVEL n" button, chunky toy bottom navigation on a violet bar.
- MAP: golden star-medallion nodes with thick bevels winding across stage backdrops; cleared = gold with star stamps; current node extra large, pulsing, Popster standing on it; every 9th (HARD) node wears a flaming red frame; 10th node = golden boss gate; locked nodes dark violet.
- GAMEPLAY: almost no chrome — one slim deep-violet top strip holding LEVEL n, one big timer pill, and picture-goals (icons with counts, including the Pass 9 objective label and colour-focus dots in this style). Boosters sit in a WOODEN TOY TRAY #C07F3A with dark wood edge #7A4A16: five chunky square toy buttons with bevelled frames and fat count badges. Praise banners in poster caps. Popster reacts from a small stage-side medallion when time runs low or combos climb.
- SHOP: wooden shelves #C07F3A against the violet wall under a warm spotlight; items are chunky toy packages with bevelled violet frames; price pills in toy orange; featured skin card (live balloon preview) at the top; the Pass 9 premium skins (Rose Gold, Pearl Opal, Midnight Velvet) keep their prices and IDs.
- DIALOGS (victory/fail/intro/pause/Daily Gifts/Daily Wheel/quests): violet theatre panels, header planks in poster caps, gold rivets in the corners if cheap to add; victory = star medallions stamping in sequence (keep the existing sequential star animation and the coin count-ups + coin flight), one lime NEXT hero; fail = dimmed stage lights, ONE lime revive hero, quieter violet Retry/Map buttons; Daily Gifts day cards become toy packages on a shelf — claimed = gold stamp, today = spotlight glow, day 7 = the big toy chest.
- TOKENS: replace the Golden Storybook design tokens (cream surfaces, StoryGold, plum ink, sunset JewelButton) with Toybox tokens in the theme/design files so the whole app inherits the new language from shared components rather than per-screen hacks. No cream, no plum, no sunset gradients anywhere when you finish; zero neon.

HARD RULES:
- NO logic changes: game rules, spawn system, stage recipes/objectives, kindness assist, win streak, daily track state and rewards, ad triggers/cooldowns, shop prices/IDs, save format and integrity signature — all byte-for-byte behaviour-identical. Currency/boosters only through the repository setters, as before.
- Use the EXISTING mascot/balloon vector artwork (restyle colours/framing to the stage language) — do not invent new image assets or add binary files.
- Every existing screen must still work and be reachable exactly as before; only its clothes change.

When finished, run a build verification and report: files changed, how the token swap was done, confirmation that no logic/save/ad code changed, and the build result. Do NOT push to GitHub.
