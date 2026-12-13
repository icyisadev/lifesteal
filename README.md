<div align="center">
  <img src=".github/assets/banner.svg" alt="lifesteal" width="100%">
</div>

<br>

<div align="center">

![Java](https://img.shields.io/badge/Java%2025-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Paper](https://img.shields.io/badge/Paper%201.21.11-1e88e5?style=for-the-badge)
![Gradle](https://img.shields.io/badge/Gradle-02303A?style=for-the-badge&logo=gradle&logoColor=white)
![Version](https://img.shields.io/badge/version-1.2.0-FF4545?style=for-the-badge)
![License](https://img.shields.io/badge/license-MIT-2ea44f?style=for-the-badge)
![Price](https://img.shields.io/badge/price-100%25%20free-60DFFF?style=for-the-badge)

</div>

# About

**Lifesteal** is a lightweight, fully configurable lifesteal plugin for Paper servers. Kill players to steal their hearts, turn spare hearts into items you can trade or stash, and try not to hit zero, because running out of hearts gets you deathbanned. Friends can bring you back early with a **Revive Beacon**. Every message, recipe, ban length and difficulty setting can be changed in plain YAML, with no restart needed.

# Features

- Three difficulty modes: `easy`, `normal` and `hard`
- Heart items that drop on death and can be right-clicked to gain a heart
- `/withdraw` to turn your own hearts into heart items (you always keep at least 1)
- Configurable starting, maximum and revive heart counts
- Deathbans when you lose your last heart, with per-permission ban lengths (or permanent)
- Revive Beacon item with a paged GUI of every deathbanned player
- Craftable hearts and revive beacons, with recipes you can edit in `craft.yml`
- Hex color (`&#FF4545`) and legacy color code support in every message
- Custom ban screen that shows how long is left and how many hearts you'll return with
- Live reload of `config.yml` and `craft.yml`
- No dependencies, just drop in the jar

# Game modes

| Mode | What a death costs |
|---|---|
| `easy` | 1 heart, only when killed by a player |
| `normal` | 1 heart for every death |
| `hard` | 2 hearts for every death, 3 for fall damage, the Ender Dragon and the Wither |

One heart item drops for each heart lost.

# Installation

1. Download the latest `lifesteal-<version>.jar` (or build it, see below).
2. Drop it into your server's `plugins/` folder.
3. Start the server once to generate `config.yml` and `craft.yml`.
4. Tweak the configs, then run `/lifesteal reload`.

**Requirements:** Paper 1.21.11 and Java 25.

### Building from source

```
./gradlew build        (Windows: gradlew.bat build)
```

The jar ends up at `build/libs/lifesteal-1.2.0.jar`. If Java 25 isn't installed, Gradle's toolchain support will tell you what's missing.

# Commands

| Command | Description | Permission |
|---|---|---|
| `/withdraw [amount]` | Turn hearts into heart items | `lifesteal.withdraw` |
| `/lifesteal hearts` | See your hearts | none |
| `/lifesteal withdraw <amount>` | Same as `/withdraw` | `lifesteal.withdraw` |
| `/lifesteal hearts <player>` | See another player's hearts | `lifesteal.admin` |
| `/lifesteal give <player> <heart\|revive_beacon> [amount]` | Give custom items | `lifesteal.admin` |
| `/lifesteal set <player> <amount>` | Set a player's hearts (also lifts a deathban) | `lifesteal.admin` |
| `/lifesteal revive <player>` | Unban a deathbanned player | `lifesteal.admin` |
| `/lifesteal reload` | Reload `config.yml` and `craft.yml` | `lifesteal.admin` |

`/ls` works as an alias for `/lifesteal`.

# Permissions

| Permission | Description | Default |
|---|---|---|
| `lifesteal.admin` | Admin commands | op |
| `lifesteal.withdraw` | Use `/withdraw` | everyone |
| `lifesteal.use` | Right-click a heart item to gain a heart | everyone |
| `lifesteal.revivebeacon` | Use a revive beacon | everyone |
| `lifesteal.deathban.<name>` | Use the matching ban length from `deathban:` in `config.yml` | none |

# Configuration

### `config.yml`

```yaml
mode: normal          # easy, normal or hard
start-hearts: 10
max-hearts: 20
revive-hearts: 5
server-address: "gaiasmp.lol"   # shown on the heart item

withdraw:
  enabled: true

craftables: true      # false disables every recipe

deathban:             # first one the player has permission for wins
  warrior: 2h
  week: 1w
  default: 24h        # units: s, m, h, d, w (e.g. 1d12h) or "permanent"
```

Every chat message, the ban screen and the broadcast text live under `messages:` in the same file.

### `craft.yml`

| Item | Default recipe |
|---|---|
| Heart | Diamond Blocks, Netherite Ingots, Enchanted Golden Apples and a Nether Star (`DND / ESE / DND`) |
| Revive Beacon | Amethyst Shard + Beacon + Enchanted Golden Apple, in one row |

Each recipe can be turned on or off, and you can change its shape, ingredients and output amount.

### Data

Hearts and deathbans are saved in `plugins/lifesteal/data.yml`.

# Bug report or Feature request

If you find a bug or have an idea for a feature, please [open an issue](https://github.com/icyisadev/lifesteal/issues). Include your server version, plugin version and any errors from the console.

# Want to Contribute?

Pull requests are welcome! Fork the repo, make your changes on a new branch, and [open a pull request](https://github.com/icyisadev/lifesteal/pulls) with a short description of what you changed and why.

# License

Lifesteal is released under the [MIT License](LICENSE). It's free to use, modify and share.

# Credits

Made by **Icy** ([@icyisadev](https://github.com/icyisadev)).

# Support

If you enjoy Lifesteal, leave a ⭐ on the repo. It really helps!
