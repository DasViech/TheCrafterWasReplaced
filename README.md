# *TheCrafterWasReplaced*

A Fabric mod for Minecraft inspired by the automation game [The Farmer Was Replaced](https://store.steampowered.com/app/2060160/The_Farmer_Was_Replaced/).

## *Overview*

TheCrafterWasReplaced aims to make learning programming more accessible and enjoyable by bringing it into a familiar and interactive environment: Minecraft.

The idea is to teach programming concepts through gameplay rather than traditional lessons. Players can write their own scripts to control drones, automate tasks, and interact with Minecraft.

Whether you're completely new to programming or already have some experience, TheCrafterWasReplaced can be a fun way for you to improve your coding skills.

## Requirements

The following software is required to run this mod:

- **Minecraft:** 26.3
- **Mod Loader:** [Fabric Loader](https://fabricmc.net/use/installer/)
- **Fabric API:** Required
- **GeckoLib:** Version 5.5.7 or compatible
- **Java:** 25 or newer

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.3.
2. Download and install [Fabric API](https://modrinth.com/mod/fabric-api).
3. Download and install [GeckoLib](https://modrinth.com/mod/geckolib) (version 5.5.7 or compatible).
4. Download the latest **TheCrafterWasReplaced** `.jar` file.
5. Place the mod and its dependencies into your Minecraft `mods` folder.
6. Start Minecraft using the Fabric profile.

For multiplayer, the mod and its required dependencies must also be installed on the server.

## Usage

### Crafting the Drone

The Drone can be crafted using the following recipe:

![Drone Crafting Recipe](docs/images/drone-recipe.png)

### Using the Drone

Right-click a Drone to open its user interface.

![Drone User Interface](docs/images/drone-ui.png)

The interface consists of three sections:

- **Script List (Left):** Displays the available scripts. Select the script you want the Drone to execute.
- **Inventory (Center):** Shows the items currently stored in the Drone's inventory.
- **Start Button (Right):** Starts the currently selected script.

## Scripting Language

For a complete overview of the scripting language, its syntax,
built-in functions and available drone commands, see the
[Scripting Language Documentation](docs/scripting-language.md).

## *License*

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.