# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+26.4.1`.

## [Unreleased]

## [1.0.0+26.4.1] - 2026-12-20

### Added

- Show invisible entities on the client: drawn translucent, the way vanilla shows invisible teammates, or drawn normally, as if they were not invisible. Item frames have no translucent look and are drawn normally in both styles. Name tags of invisible entities follow the rules for visible entities.
- Add an entity filter: a blacklist (the default, empty) or a whitelist of entity type IDs, edited on its own screen, which marks unknown entity types in red.
- Players in spectator mode, entities the server does not send, and entities hidden in other ways stay hidden.
- Add a key binding, unbound by default, that toggles the feature and shows the new state on the action bar, and a second one, also unbound, that opens the configuration screen.
- Add a configuration screen built from vanilla widgets, with configuration modes (**Disabled**, **Custom**, and **OneConfig**), the display style and entity filter, separate defaults for singleplayer worlds and allowed servers, reset on world exit or game exit, and multiplayer modes (disabled, whitelist, blacklist) with a server list.
- The feature is off by default and disabled on multiplayer servers until the multiplayer mode allows them.
- Add optional [Mod Menu](https://modrinth.com/mod/modmenu) support, which opens the configuration screen from its mod list.
- Add optional [OneConfig](https://modrinth.com/mod/oneconfig) support. OneConfig manages the toggle on the mod's card, which is off by default, and the display style and entity filter on the mod's page. It has no defaults, reset rules, or multiplayer settings: once the mod is turned on there, it applies in singleplayer and on every server, and OneConfig profiles take the place of server lists.
- Add English and Simplified Chinese translations.
- Add a mod icon: a figure whose left half is solid and right half faint.
