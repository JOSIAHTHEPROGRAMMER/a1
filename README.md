# The Last Stand

![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/GUI-Java%20Swing-5382A1?style=for-the-badge&logo=java&logoColor=white)
![Status](https://img.shields.io/badge/Status-Complete-brightgreen?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-yellow?style=for-the-badge)
![Contributors](https://img.shields.io/badge/Contributors-2-orange?style=for-the-badge)
![Waves](https://img.shields.io/badge/Waves-15-red?style=for-the-badge)
![Bullet Types](https://img.shields.io/badge/Bullet%20Types-9-purple?style=for-the-badge)

> A 2D wave-based shooter built in Java. Protect the treasure, eliminate enemies, and master nine unique projectile types across fifteen escalating waves, or survive as long as you can in Endless mode.

---

## Table of Contents

1. [Overview](#overview)
2. [Team](#team)
3. [Gameplay](#gameplay)
4. [Controls](#controls)
5. [Entities](#entities)
6. [Bullet Types](#bullet-types)
7. [Underground System](#underground-system)
8. [Wave and Level Progression](#wave-and-level-progression)
9. [Game Modes](#game-modes)
10. [Menus, Settings and Leaderboard](#menus-settings-and-leaderboard)
11. [Architecture](#architecture)
12. [Project Structure](#project-structure)
13. [Getting Started](#getting-started)
14. [Asset Credits](#asset-credits)

---

## Overview

<img width="1192" height="662" alt="Image" src="https://github.com/user-attachments/assets/bf065601-c321-4da1-89e2-d654fcf78352" />
The Last Stand is a 2D wave survival game built entirely in Java using Swing for rendering. Inspired by survival modes such as Terraria's Old One's Army, the player defends a central treasure chest against waves of monsters advancing from both sides of a scrolling battlefield. The core loop demands that the player read each enemy type, select the appropriate projectile, and manage positioning across both the surface and an underground zone.

The game ships with nine enemy types, nine projectile types with distinct mechanics, a parallax scrolling surface environment, a procedurally decorated underground dungeon, portal-based enemy spawning, a coin economy tied to damage upgrades, four game modes, a top 10 leaderboard, adjustable audio, and a save/load system with autosave that persists progress between sessions.

---

## Team

| Contributor                                                 | Responsibilities                                                                                                                                                                                                             |
| ----------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [**Adrian Deo**](https://github.com/Adrian-Deo)             | Controls and player mechanics, all bullet types and the `AnimatedBullet` class, bullet-monster interaction logic, underground background and pack system, UI buttons, `SolidObjectManager` level design, `GameWindow` rework |
| [**Josiah Alexis**](https://github.com/JOSIAHTHEPROGRAMMER) | Player and monster animations, `WaveManager`, `BackgroundManager` parallax, `Treasure`, portals and fireballs, `Monster` abstract class, status effects (burn, freeze), original Assignment 1 codebase, UI button art        |

---

## Gameplay

The player spawns near the treasure at the center of the map. Enemies emerge from portals distributed across the level and march toward the treasure. Each wave increases in enemy count, variety, and speed. Every third wave marks the end of a level, at which point a summary screen displays unlocked bullet types before the next level begins.

When the treasure's HP reaches zero the game ends in defeat. In Easy, Medium and Hard, surviving all fifteen waves across five levels triggers a win. Your score is the number of monsters killed.

At any point during play, the player may descend underground by pressing Shift. The underground contains health packs that restore treasure HP and damage packs that permanently amplify the player's attack power in exchange for coins earned from kills. Combat on the surface continues while you are below, so do not stay too long.

A single-row bar at the top of the screen shows the wave, level, score, coins, damage multiplier (once upgraded) and selected bullet.

---

## Controls

| Input               | Action                       |
| ------------------- | ---------------------------- |
| `A` / `D`           | Move left / right            |
| `Space`             | Jump                         |
| `Left Mouse Button` | Shoot toward cursor          |
| `Mouse Drag`        | Continuous fire              |
| `1` through `9`     | Switch bullet type           |
| `Shift`             | Toggle underground / surface |
| `Escape`            | Pause / resume               |
| `Enter`             | Submit high score name       |

---

## Entities

### Player

The player character is a keyboard-and-mouse-controlled unit capable of horizontal movement, jumping, and directional shooting. The player stores the currently selected bullet type and a damage multiplier that scales with purchased upgrades. Stomping on enemies while falling deals 40 damage and bounces the player upward.

### Treasure

The treasure is the object the player must protect. It maintains an HP value, takes damage from any enemy that reaches it, and changes visually as its health decreases. The game ends when it is destroyed.

### Enemies

| Enemy               | Key Trait                                    | Recommended Counter                              |
| ------------------- | -------------------------------------------- | ------------------------------------------------ |
| **Ghost**           | Immune to physical damage, cannot be stomped | Spirit Bullet                                    |
| **Snake**           | High HP, tanky                               | Freeze Bullet for instant elimination            |
| **Shadow Walker**   | Invisible during movement                    | Electric Bullet reveals it                       |
| **Armored Turtle**  | Very high defense                            | Piercing Bullet bypasses armor                   |
| **Fire Imp**        | Ranged attacker, fires projectiles           | Freeze Bullet to slow and interrupt              |
| **Split Slime**     | Splits into three Mini Slimes on death       | Fire or Freeze prevents splitting                |
| **Healer**          | Restores HP to nearby allies                 | Prioritize immediately                           |
| **Shield Guardian** | Frontal shield blocks bullets                | Attack from behind, or use Explosive or Teleport |
| **Berserker Orc**   | Enters a rage state at low HP                | Freeze Bullet before the rage triggers           |

---

## Bullet Types

All nine bullet types are unlocked progressively through level completions. Keys `1` through `9` cycle between them in-game.

| Key | Type      | Mechanic                                                    |
| --- | --------- | ----------------------------------------------------------- |
| `1` | Basic     | Standard projectile, no special effect                      |
| `2` | Fire      | Applies a burn-over-time status effect                      |
| `3` | Freeze    | Slows the target and can prevent Split Slime from splitting |
| `4` | Electric  | Chains lightning between nearby enemies                     |
| `5` | Spirit    | Effective against Ghosts; applies knockback                 |
| `6` | Rapid     | Reduced cooldown, high fire rate                            |
| `7` | Piercing  | Passes through multiple enemies in a line                   |
| `8` | Explosive | Deals area-of-effect damage on impact                       |
| `9` | Teleport  | Displaces the target away from the treasure                 |

Attempting to use a locked bullet type displays a warning in the HUD without switching.

---

## Underground System

Pressing `Shift` during gameplay initiates a transition animation and moves the player into the underground zone. The transition takes twelve ticks, darkening the screen at the midpoint before revealing the dungeon.

The underground is a hand-decorated cavern with animated torch lights and floating glowing particles. It contains two categories of pickup:

**Health Packs** are scattered at four fixed positions across the world. Walking over one heals the treasure and removes the pack. If all four are collected, a respawn timer begins and restores them. The heal amount and timer depend on the game mode. A countdown is displayed when packs are absent.

**Damage Packs** are tiered upgrades (Bronze, Silver, Gold) that multiply the player's bullet damage for the rest of the run. Each has a coin cost deducted from the player's total on collection. Purchased packs become unavailable for the rest of the run.

Bullets fired on the surface are cleared upon descending, and the player loses access to platform collision while underground.

---

## Wave and Level Progression

The game is divided into five levels, each comprising three waves, for a total of fifteen waves. The `WaveManager` maintains the ordered list of waves, the set of unlocked enemies, and the set of unlocked bullet types. Each call to `nextWave` advances the internal pointer and returns a `SpawnData` object describing the current wave number, level, and list of monster types to spawn.

Enemy spawning is portal-based. Monsters are placed in a queue and released one at a time at an interval set by the game mode, preventing frame-rate spikes from simultaneous instantiation. Each monster is assigned a portal at random and directed toward the treasure on spawn.

From Level 3 onward, Split Slimes can fall from above the visible area onto the player's current camera position. The game checks for a drop more often as levels rise.

Upon completing every third wave a `LEVEL_COMPLETE` screen appears, listing the current score, coins, and all bullet types unlocked so far. Progress is also saved automatically after every wave, and the pause screen has a Save button. On the main menu a Continue button appears when a save file is present. Continue starts from the beginning of the saved wave and keeps the mode, score, coins, treasure HP and damage upgrades.

---

## Game Modes

Choose a mode after pressing Start Game.

| Setting            | Easy  | Medium | Hard   | Endless |
| ------------------ | ----- | ------ | ------ | ------- |
| Monsters per wave  | 0.7x  | 1x     | 1.5x   | 1x      |
| Spawn interval     | 2.5 s | 1.75 s | 1.1 s  | 1.75 s  |
| Monster health     | 0.75x | 1x     | 1.4x   | 1x      |
| Monster damage     | 0.6x  | 1x     | 1.4x   | 1x      |
| Monster speed      | 0.7x  | 1x     | 1.3x   | 1x      |
| Treasure HP        | 150   | 100    | 80     | 100     |
| Health pack heal   | 100   | 75     | 40     | 75      |
| Health pack return | 13 s  | 18 s   | 26 s   | 18 s    |
| Damage pack costs  | 2/4/6 | 3/5/8  | 5/8/12 | 3/5/8   |

Endless continues past wave 15. Waves get larger, and monster health and damage rise by 5% per wave.

---

## Menus, Settings and Leaderboard

- **Main menu:** Continue (when a save exists), Start Game, Exit, Ranks and Settings.
- **Pause menu:** Resume, Save, Settings, Main Menu and Exit.
- **Settings:** separate music and sound effect volume, using the sliders or the `-` / `+` buttons. The mute buttons drop a slider to 0% and restore it when pressed again.
- **Leaderboard:** the top 10 scores with names and dates. A qualifying score prompts for a name of up to 12 characters.

---

## Architecture

The codebase follows a layered object-oriented design with the Java sources organized into packages under `src/`.

**`app.GameApplication`** is the entry point. It instantiates `ui.GameWindow` and launches the game.

**`ui.GameWindow`** is the central controller. It owns the game loop, state transitions, saving and double-buffered rendering, and passes input to the current screen.

**`game.GameSession`** is one run of the game and holds everything in the world. It hands the rules to `MonsterSpawner` (portal waves and sky drops), `Combat` (bullets, stomps and deaths) and `Supplies` (underground packs and coins).

**`ui.screens`** holds one class per screen (menu, mode select, pause, settings and so on), all extending `Screen` and sharing the `Button` class. A screen reaches the game only through the `Game` interface.

**`entities.monsters.Monster`** is the abstract monster base class. It runs the shared update, damage, death and drawing steps, and each monster overrides only what differs.

**`entities.bullets.Bullet`** is the abstract bullet base class. It defines velocity, active state, previous position tracking for swept collision, and `onHit()` behavior. `entities.bullets.AnimatedBullet` extends this with sprite animation support, and `BulletType` creates each bullet and holds its cooldown.

**`world.Mode`** holds every setting that changes with difficulty.

**`fx`** holds the visual effects. `PixelFX` is the base for recolouring a frame and `SpriteFX` for one shot animations.

**`ui.WorldRenderer`** and **`ui.Hud`** draw the world and the overlay. **`ui.Camera`** follows the player.

**`save.SaveManager`** reads and writes progress and **`save.HighScoreManager`** stores and ranks high scores.

**`world.WaveManager`** drives level and wave progression, enemy unlocking, and bullet type availability.

**`world.SolidObjectManager`** loads level geometry and provides platform collision data to the player and portal placement to the spawner.

**`world.BackgroundManager`** manages background layers with independent parallax factors for the surface environment.

**`util.SoundManager`** loads and caches sound clips from `sounds/`.

**`util.ImageManager`** loads and caches sprite images from `images/`.

The class relationship can be visualized as:

```
app.GameApplication
    └── ui.GameWindow
            ├── ui.screens.Screen ──► ui.screens.Button
            ├── world.BackgroundManager ──► world.Background
            └── game.GameSession
                    ├── game.MonsterSpawner ──► world.MonsterType ──► entities.monsters.Monster
                    ├── game.Combat ──► entities.bullets.Bullet ──► entities.bullets.AnimatedBullet ──► concrete bullets
                    ├── game.Supplies ──► entities.HealthPack, entities.DamagePack
                    ├── world.WaveManager
                    ├── entities.Player ──► entities.bullets.BulletType
                    └── entities.Treasure
```

---

## Project Structure

```
project-root/
├── fonts/
│   └── PressStart2P-Regular.ttf
├── data/
│   └── save.dat               Auto-generated after each wave
├── images/                    Sprite sheets and game art, with button art in gui/
├── sounds/                    Sound effects and music
├── src/
│   ├── app/
│   │   └── GameApplication.java
│   ├── ui/
│   │   ├── Camera.java
│   │   ├── GameWindow.java
│   │   ├── Hud.java
│   │   ├── UndergroundTransition.java
│   │   ├── WorldRenderer.java
│   │   └── screens/
│   │       ├── Backdrop.java
│   │       ├── Button.java
│   │       ├── EndScreen.java
│   │       ├── Game.java
│   │       ├── GameState.java
│   │       ├── LeaderboardScreen.java
│   │       ├── LevelCompleteScreen.java
│   │       ├── MenuScreen.java
│   │       ├── ModeSelectScreen.java
│   │       ├── NameEntryScreen.java
│   │       ├── PauseScreen.java
│   │       ├── PlayingScreen.java
│   │       ├── Screen.java
│   │       ├── SettingsScreen.java
│   │       ├── TextPainter.java
│   │       └── VolumeControl.java
│   ├── game/
│   │   ├── Combat.java
│   │   ├── GameSession.java
│   │   ├── MonsterSpawner.java
│   │   ├── Notifier.java
│   │   ├── Outcome.java
│   │   └── Supplies.java
│   ├── save/
│   │   ├── HighScoreManager.java
│   │   └── SaveManager.java
│   ├── world/
│   │   ├── Background.java
│   │   ├── BackgroundManager.java
│   │   ├── SolidObject.java
│   │   ├── SolidObjectManager.java
│   │   ├── SpawnData.java
│   │   ├── WaveManager.java
│   │   ├── Mode.java
│   │   ├── MonsterType.java
│   │   └── WorldConfig.java
│   ├── util/
│   │   ├── Animation.java
│   │   ├── ImageManager.java
│   │   └── SoundManager.java
│   ├── fx/
│   │   ├── BurnFX.java
│   │   ├── ChainFX.java
│   │   ├── DisappearFX.java
│   │   ├── ElectricFX.java
│   │   ├── FlickerDeathFX.java
│   │   ├── FreezeFX.java
│   │   ├── PixelFX.java
│   │   ├── SpriteFX.java
│   │   └── TintFX.java
│   └── entities/
│       ├── DamagePack.java
│       ├── HealthPack.java
│       ├── Pickup.java
│       ├── Player.java
│       ├── Portal.java
│       ├── Treasure.java
│       ├── bullets/
│       │   ├── AnimatedBullet.java
│       │   ├── BasicBullet.java
│       │   ├── Bullet.java
│       │   ├── BulletType.java
│       │   ├── ElectricBullet.java
│       │   ├── ExplosiveBullet.java
│       │   ├── FireBullet.java
│       │   ├── FreezeBullet.java
│       │   ├── PiercingBullet.java
│       │   ├── RapidBullet.java
│       │   ├── SpiritBullet.java
│       │   └── TeleportBullet.java
│       └── monsters/
│           ├── ArmoredTurtle.java
│           ├── BerserkerOrc.java
│           ├── FireImp.java
│           ├── Ghost.java
│           ├── Healer.java
│           ├── MiniSlime.java
│           ├── Monster.java
│           ├── ShadowWalker.java
│           ├── Shield.java
│           ├── ShieldGuardian.java
│           ├── Snake.java
│           ├── SplitSlime.java
│           └── projectiles/
│               └── Fireball.java
```

---

## Getting Started

**Requirements:** Java 17 or later. No external libraries or build tools are required.

Run both commands from the project root, the folder containing `images/`, `sounds/` and `fonts/`.

**Compile:**

```bash
javac -d out -sourcepath src src/app/GameApplication.java
```

**Run:**

```bash
java -cp out app.GameApplication
```

The game window opens at 960×540 pixels and is not resizable. All assets are loaded relative to the working directory. If you see `Pixel font not loaded`, check that `fonts/PressStart2P-Regular.ttf` exists in the project root.

**Save data** is written to `data/save.dat` automatically after each wave, or at any time with the Save button on the pause screen. It keeps the mode, wave, score, coins, treasure HP and damage upgrades. Continue starts from the beginning of the saved wave. Delete this file to clear saved progress.

---

## Asset Credits

### UI Button Art

The buttons in `images/gui/` were made for this game by [**Josiah Alexis**](https://github.com/JOSIAHTHEPROGRAMMER). Some are reused across screens. If an image is missing, the game draws a plain text button in its place.

| Screen | Buttons |
| ------ | ------- |
| Main menu | <img src="images/gui/start.png" alt="start" height="32"> <img src="images/gui/continue.png" alt="continue" height="32"> <img src="images/gui/rank.png" alt="rank" height="32"> <img src="images/gui/settings.png" alt="settings" height="32"> <img src="images/gui/exit.png" alt="exit" height="32"> |
| Mode select | <img src="images/gui/easy.png" alt="easy" height="32"> <img src="images/gui/medium.png" alt="medium" height="32"> <img src="images/gui/hard.png" alt="hard" height="32"> <img src="images/gui/endless.png" alt="endless" height="32"> |
| Pause menu | <img src="images/gui/resume.png" alt="resume" height="32"> <img src="images/gui/save.png" alt="save" height="32"> <img src="images/gui/menu.png" alt="menu" height="32"> |
| Settings | <img src="images/gui/minus.png" alt="minus" height="32"> <img src="images/gui/plus.png" alt="plus" height="32"> <img src="images/gui/music.png" alt="music" height="32"> <img src="images/gui/no%20music.png" alt="no music" height="32"> <img src="images/gui/sound.png" alt="sound" height="32"> <img src="images/gui/no%20sound.png" alt="no sound" height="32"> |
| Name entry | <img src="images/gui/submit.png" alt="submit" height="32"> |
| Back button | <img src="images/gui/back.png" alt="back" height="32"> |

### Sprites

| Asset                     | Source                                                                                                                      |
| ------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| All bullet sprites        | [pimen.itch.io](https://pimen.itch.io/)                                                                                     |
| Snake, Ghost              | [github.com/JOSIAHTHEPROGRAMMER/Snake-game](https://github.com/JOSIAHTHEPROGRAMMER/Snake-game)                              |
| Fire Imp                  | [trevor-pupkin.itch.io — Roguelike Dungeon Asset Bundle](https://trevor-pupkin.itch.io/roguelike-dungeon-asset-bundle)      |
| Berserker Orc             | [craftpix.net — Free Top-Down Orc Character](https://craftpix.net/freebies/free-top-down-orc-game-character-pixel-art/)     |
| Split Slime / Mini Slime  | [craftpix.net — Free Slime Mobs Sprite Pack](https://craftpix.net/freebies/free-slime-mobs-pixel-art-top-down-sprite-pack/) |
| Healer                    | [free-game-assets.itch.io — Free Yokai Sprite Sheets](https://free-game-assets.itch.io/free-yokai-pixel-sprite-sheets)      |
| Armored Turtle            | [spriters-resource.com](https://www.spriters-resource.com/pc_computer/koumajoudensetsuiistrangersrequiem/asset/89113)       |
| Shield Guardian           | [spriters-resource.com](https://www.spriters-resource.com/neo_geo_ngcd/bluesjourneyraguy/asset/169761/)                     |
| Shadow Walker             | [spriters-resource.com — FF6](https://www.spriters-resource.com/snes/ff6/asset/6702/)                                       |
| Player                    | [gandalfhardcore.itch.io — 2D Pixel Art Warrior](https://gandalfhardcore.itch.io/2d-pixel-art-male-and-female-character)    |
| Fireball                  | [xzany.itch.io — Flying Demon 2D Pixel Art](https://xzany.itch.io/flying-demon-2d-pixel-art)                                |
| Portal                    | [elthen.itch.io — 2D Pixel Art Portal Sprites](https://elthen.itch.io/2d-pixel-art-portal-sprites)                          |
| Surface Backgrounds       | [craftpix.net — Free Fantasy 2D Battlegrounds](https://craftpix.net/freebies/free-pixel-art-fantasy-2d-battlegrounds/)      |
| Electric Chain / Shock FX | [frostwindz.itch.io — Pixel Art Lightning Animations](https://frostwindz.itch.io/pixel-art-skill-animations-lightning)      |

### Font

[Press Start 2P](https://fonts.google.com/specimen/Press+Start+2P), licensed under the SIL Open Font License.

### Sound Effects

| File                     | Source                                                                                                    |
| ------------------------ | --------------------------------------------------------------------------------------------------------- |
| `slime_die.wav`          | [pixabay.com](https://pixabay.com/sound-effects/film-special-effects-hurt-sound-435314/)                  |
| `ShadowWalker_die.wav`   | [pixabay.com](https://pixabay.com/sound-effects/film-special-effects-slap-hurt-pain-sound-effect-262618/) |
| `BerserkerOrc_die.wav`   | [pixabay.com](https://pixabay.com/sound-effects/film-special-effects-small-monster-attack-195712/)        |
| `Healer_die.wav`         | [pixabay.com](https://pixabay.com/sound-effects/film-special-effects-heal-sound-2-409138/)                |
| `ShieldGuardian_die.wav` | [pixabay.com](https://pixabay.com/sound-effects/film-special-effects-falling-rock-105396/)                |
| `Shield_die.wav`         | [pixabay.com](https://pixabay.com/sound-effects/film-special-effects-shield-guard-6963/)                  |
| `ghost_die.wav`          | [freesound.org](https://freesound.org/people/guilledcf/sounds/832370/)                                    |
| `snake_die.wav`          | [freesound.org](https://freesound.org/search/?q=snake)                                                    |
| `background.wav`         | [incompetech.com — Dentaneosuchus Hunt](https://incompetech.com/music/royalty-free/music.html)            |

---

## License

The source code in this repository is released under the [MIT License](LICENSE).

The third-party sprites, audio files and font located in the `images/`, `sounds/` and `fonts/` directories are not covered by this license. Each asset retains the terms of its original author or distributor, as listed in the [Asset Credits](#asset-credits) section above.
