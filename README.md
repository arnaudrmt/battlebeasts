<div align="center">

![BattleBeasts Banner](https://placehold.co/800x200/e67e22/ffffff?text=BattleBeasts&font=montserrat)

![Java](https://img.shields.io/badge/Java-8-blue?logo=openjdk&logoColor=white)
![Spigot API](https://img.shields.io/badge/Spigot-1.13.2-orange?logo=spigotmc)
![License](https://img.shields.io/badge/License-MIT-yellow?logo=opensourceinitiative)

</div>

**BattleBeasts** is my endeavor to build a complete, polished "deck-builder auto-battler" minigame within Minecraft. It was an exciting opportunity to master a wide range of advanced Spigot and NMS techniques, from creating a robust, multi-phase boss scripting system and per-player environmental effects with packets, to designing a dynamic, reactive AI for player-controlled mobs.

---

## Showcase: The Player Experience

This project is built to deliver a complete and satisfying gameplay loop: collect powerful monster cards, upgrade them in your personal lab, and lead them into epic battles against other players or colossal, scripted bosses. The focus is on strategic depth, rewarding progression, and spectacular, cinematic combat.

| Gameplay Moment                                             | Description                                                                                                                                                                                                                                                                                                            |
|:------------------------------------------------------------|:-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| ![PvP Showcase](.github/assets/pvp_showcase.gif)            | **Strategic PvP Combat:** Players face off in instanced arenas, strategically placing their custom-trained mobs. The battle unfolds automatically through a reactive AI system. Mobs intelligently re-target enemies that attack them, creating a dynamic and unpredictable battlefield.                               |
| ![Boss Entrances](.github/assets/boss_entrances.gif)        | **Grandiose Boss Encounters:** Face off against colossal, multi-phase bosses, each with a unique, heavily scripted set of abilities. These encounters feature cinematic entrances, arena-altering attacks, and per-player atmospheric effects like localized rain and thunder, controlled via NMS packets.             |
| ![Boss Attacks](.github/assets/boss_attacks.gif)            | **Advanced Visual Effects:** Boss abilities are brought to life with advanced, client-side visual effects. The ground itself erupts in seismic waves, pillars of soul-fire tear through the arena, and reality shatters as bosses enter the fight. All powered by NMS packets to ensure a smooth, lag-free spectacle.  |
| ![Lab Progression](.github/assets/lab_progression.gif)      | **The Player's Lab & Progression:** Between battles, players retreat to their personal, instanced lab. Here, they can hatch new monster eggs from boss figths they won, apply stat-boosting vials, and equip powerful weapons to their mobs, providing a deep and rewarding progression system.                        |

---

## Features

This plugin is a showcase of creating a complete, polished, and scalable `0-player` minigame from the ground up.

*   **Advanced AI Systems:**
    *   Custom, stateful AI for player-controlled mobs using NMS `PathfinderGoal`s.
    *   **Reactive Targeting:** Mobs intelligently switch aggro to attackers.
    *   Specialized AI profiles for different mob types (Melee, Kiting Mage).

*   **Boss Encounters:**
    *   A robust, **Boss Scripting System (`BossController`)** allowing for the rapid creation of unique, multi-phase fights.
    *   **Cinematic Abilities:** Scripted attacks that include area-denial, minion summoning, puzzle mechanics (illusions), and high-stakes DPS checks.
    *   **Grandiose Visuals:** Custom-scripted effects like seismic ground waves, erupting block pillars, and swooping Bézier curve attack paths.

*   **Packet-Based Systems & Visuals:**
    *   **Per-Player UI:** Team highlighting and the PvP "Tug-of-War" health bar are rendered individually for each player using `PacketPlayOutScoreboardTeam` and `PacketPlayOutBoss`.
    *   **Per-Player Environment:** Boss phase transitions trigger localized, client-side rain, thunder, and night-time effects via `PacketPlayOutGameStateChange` and `PacketPlayOutUpdateTime`, creating an immersive atmosphere without affecting the server.
    *   **Client-Side Block Changes:** The `Blight Trail` and `Reality Shatters` effects use `PacketPlayOutBlockChange` to create temporary, purely visual block modifications.

*   **Complete Gameplay Loop:**
    *   **Dynamic Instancing:** A generic `PlotManager` handles the allocation of grid-based plots for both personal labs and battle arenas, ensuring players are always in their own private space.
    *   **Progression Systems:** A comprehensive leveling system with exponential XP curves, a deep item system (Vials, Weapons, Eggs) identified by **NBT tags**, and a persistent Vault for storing rewards.
    *   **Matchmaking:** A queue-based system for initiating 1v1 PvP battles.

*   **Data-Driven Design:**
    *   Nearly all gameplay elements—Cards, Bosses, Weapons, Vials, Eggs, are defined in YAML configuration files, making the plugin incredibly easy to expand and balance.
    *   All player data, cards, decks are persistently stored in a **PostgreSQL** database, utilizing the high-performance **HikariCP** connection pool for efficient, asynchronous data handling.