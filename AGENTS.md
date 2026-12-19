# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`invisibility` is a client-side [Fabric](https://fabricmc.net/) mod for Minecraft: Java Edition that lets the player see invisible entities: drawn translucent, the way vanilla shows invisible teammates, or drawn normally, as if they were not invisible.

[urntt/nojumpdelay](https://github.com/urntt/nojumpdelay) 1.2.1 is the model for the configuration modes, the configuration screen, the scene rules, the optional OneConfig integration, the client game tests, and CI. It follows [urntt/noclip](https://github.com/urntt/noclip)'s house configuration. Keep the mods consistent in style and behavior where they overlap, and consider changes to the shared design for the other mods too.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- Development started on Minecraft 26.4.1 with Java 25. `gradle.properties` is the single source of truth for the mod, Minecraft, Fabric Loader, Loom, Fabric API, Mod Menu, OneConfig, and Java versions. `build.gradle`, `fabric.mod.json`, the mixin config, and the CI workflows read them from there; do not restate them elsewhere.
- Follow the latest official Fabric template ([FabricMC/fabric-example-mod](https://github.com/FabricMC/fabric-example-mod), also available from the [template generator](https://fabricmc.net/develop/template/)): the `net.fabricmc.fabric-loom` Gradle plugin, Mojang's official names with no `mappings` dependency, and `implementation` (not `modImplementation`) for dependencies. Do not use Yarn.
- Pin `loom_version` to a release version instead of the template's `-SNAPSHOT`, so builds are reproducible.
- Target only the latest stable (release) Minecraft version. Updates, fixes, and new features are always developed against it. Snapshots, pre-releases, and release candidates are not supported targets.
- Do not maintain older Minecraft versions and do not set up multi-version builds (no per-version branches, no Stonecutter or other preprocessors). When a new stable version is released, port the mod to it and drop the previous one.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `invisibility` |
| Display name | `invisibility` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.invisibility` |
| Version format | `<SemVer>+<Minecraft version>`, for example `1.0.0+26.4.1` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+<Minecraft version>` suffix is build metadata naming the Minecraft version the build targets. Version numbers start at `1.0.0`.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.
- `README.md` must clearly warn that showing invisible entities gives an advantage that many servers forbid: using the mod on some multiplayer servers can get the player kicked or banned. It must also state that the mod does not try to bypass any anti-cheat, that it does not try to reveal entities hidden in other ways, and that it is disabled in multiplayer until the player enables it: in custom mode through the multiplayer mode on the configuration screen, and in OneConfig mode, where the feature is off until the player turns it on and then applies on every server.

### Scope and behavior

- Client-only: `fabric.mod.json` declares `"environment": "client"`. There is no server-side component and no networking.
- The mod only changes how the client draws entities that the server sent with the invisibility flag (`Entity.isInvisible()`: the invisibility effect, the `Invisible` tag of armor stands and item frames, and so on). It does not try to reveal entities hidden in other ways: entities the server never sends (vanish plugins, anti-ESP), players in spectator mode (the server marks them invisible, but they are hidden by their game mode), entities hidden by resource packs or other mods. The first-person hand stays vanilla.
- The main toggle turns the feature on or off. Off means vanilla invisibility. On, invisible entities that the entity filter includes are drawn in the display style:
  - Translucent (the default): living entities are drawn the way vanilla draws invisible teammates of a team that sees friendly invisibles (a translucent body, everything else as vanilla). Item frames, the only other entities vanilla hides while invisible, have no translucent look and are drawn normally.
  - Visible: the entity is drawn as if it were not invisible, including its layers, cape, and shadow.
  - In both styles, the entity counts as visible to the player for its name tag, so name tags follow vanilla's rules for visible entities, including the team's name tag visibility.
- The entity filter is a blacklist (the default) or a whitelist of entity type IDs. Entries are normalized to full IDs (`armor_stand` becomes `minecraft:armor_stand`). The list editor only accepts registered entity types; unknown IDs already in the configuration file are kept and ignored. The default is an empty blacklist, which includes every entity type.
- `InvisibilityController` is the single owner of whether the feature is active (the main toggle is on and the current scene is allowed) and of how an entity is drawn (`appearance(Entity)`). The mixins only ask it.
- Configuration mode, shown as the first button of the configuration screen, as in nojumpdelay:
  - Disabled: the feature is never active, and the toggle key changes nothing and only reports that the mod is disabled in its settings.
  - Custom: the mod's own settings apply: the main toggle, the display style, the entity filter, and the scene rules (the scene defaults, the reset rules, the multiplayer mode, and the server list).
  - OneConfig: the settings registered with OneConfig apply. The toggle on the mod's card is the main toggle, off by default. The mod's own OneConfig page holds the display style, the filter mode, and the entity list. There are no scene rules: once the toggle is on, the feature applies in singleplayer and on every server, and OneConfig's profiles take the place of server lists. The mod's own screen shows OneConfig's values greyed out, without the defaults, reset, and multiplayer sections, next to an "Open in OneConfig" button that opens the mod's page in OneConfig, and the mode button's tooltip repeats the multiplayer warning. This mode is only offered when OneConfig is installed.
  - The mode is stored only once the player picks one with the mode button. Until then, OneConfig mode applies while OneConfig is installed and Custom mode otherwise. If the configuration file selects OneConfig mode but OneConfig is missing, the mod behaves as in Custom mode and keeps the saved mode until the player changes it.
- The main toggle is off by default. A configurable key binding toggles it. It is unbound by default. Each toggle changes the settings of the configuration mode (the mod's own in custom mode, OneConfig's in OneConfig mode), shows the new state on the action bar, and saves it; in disabled mode it changes nothing.
- The scene rules exist only in custom mode. Defaults depend on the scene: a singleplayer default (worlds hosted by this client, including ones opened to LAN) and a server default (servers the multiplayer mode allows). Both are off by default. Reset rules restore the scene's default when the player joins an allowed scene: "reset on world exit" for every world, and "reset on game exit" for the first allowed world after the game starts. Both are off by default.
- The multiplayer mode is a hard limit: `DISABLED` (the default) rules out every server, `WHITELIST` allows only servers in the server list, and `BLACKLIST` allows every server except those in it. On a ruled-out server the feature stays off and the toggle key only reports that it is disabled there. Joining another player's LAN world or a Realm counts as multiplayer. Server list entries match by host (case-insensitive, after IDN conversion, and required to be a valid domain name or IP address) and by port only when the entry specifies one.
- The configuration screen is built from vanilla widgets and opens through Mod Menu, a second key binding, "open settings", which is also unbound by default, and the "Original menu" link on OneConfig's page. Keep the binding names `key.invisibility.toggle` and `key.invisibility.open_settings` stable.

### Localization

- All user-facing text, including key binding names, the key binding category, action bar messages, and the configuration screen, uses translation keys. `SettingKeys` holds the settings' keys as compile-time constants, so OneConfig's annotations can use them. Never hard-code display strings.
- Provide translations for `en_us` and `zh_cn`, and keep both complete whenever a translation key is added or changed.

### Dependencies

- Required: Fabric Loader and Fabric API.
- Optional: Mod Menu, declared under `suggests` in `fabric.mod.json`. The mod must load and work normally without it, so Mod Menu classes may only be referenced from the Mod Menu entrypoint.
- Optional: [OneConfig](https://modrinth.com/mod/oneconfig), declared under `suggests`. The build only compiles against its API (`clientCompileOnly`); it is never bundled. OneConfig classes may only be referenced from the `com.urntt.invisibility.compat.oneconfig` package, which OneConfig reaches through its `oneconfig:config` entrypoint, so the mod loads and works normally without it. The rest of the mod reaches it only through `compat.OneConfigBridge`.
- Test-only: OneConfig and its dependencies (Fabric Language Kotlin, PolyCompose), from the Modrinth Maven repository at the Modrinth version ids in `gradle.properties` next to `oneconfig_version`, are loaded into the development client only with `-PoneConfigRuntime=true`. Update the ids together with `oneconfig_version`.
- Configuration is hand-written without a config library: a JSON file in the Fabric config directory, serialized with Gson (bundled with Minecraft). Any configuration screen uses vanilla widgets.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds only `fabric.mod.json` and the icon. All code and client resources live in `src/client`, and the client game tests live in `src/gametest`.
- Mixins: prefer the MixinExtras injectors bundled with Fabric Loader (for example `@ModifyExpressionValue` and `@WrapOperation`) over `@Redirect` and `@Overwrite`, to stay compatible with other mods and keep porting work small.
- OneConfig settings are written through their property in the config tree (`getTree().getProp(...).setAs(...)`), never by assigning the field: OneConfig's card and menus only follow changes made through the property. A property change is not written to OneConfig's file until OneConfig saves for another reason (for example when its screen closes), so the OneConfig config calls `save()` after each change, as every setter of the mod's own configuration saves. The property ids, which are the fields' names and the keys in OneConfig's file, are constants in `OneConfigBridge`.
- OneConfig stores its settings in the same config directory as the mod's own `invisibility.json` and watches its files, so its config file must keep a different name (`invisibility-oneconfig.json`).

### Testing

- The client game tests in `src/gametest` start Minecraft and check how invisible entities are drawn, the toggle key, the configuration, and the screens. Keep them passing and extend them when behavior changes.
- Headless machines such as CI render with Mesa's lavapipe, a Vulkan driver that runs on the CPU, because Xvfb offers no sRGB-capable OpenGL visuals. Since 26.4, Minecraft's Vulkan backend skips CPU devices unless the system property `renderpearl.vulkan.allowcpudevice` is set, so `build.gradle` sets it for the `clientGameTest` run only. Without a backend the game shows a blocking error dialog, so a headless run then hangs instead of failing.
- After porting to a new Minecraft version, run the client game tests. A successful build does not prove that the mixins still have the intended effect.
- `README.md` describes how to run them, including on a headless machine.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project and runs the client game tests on every push and pull request.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- Release only when the user asks. Claude Code cloud sessions cannot push tags, so start the release workflow through the GitHub Actions API instead.

## Engineering principles

- Fix root causes, not symptoms. Diagnose the underlying cause before implementing a permanent fix. If an immediate mitigation is necessary, treat it as temporary and follow through with a root-cause fix.
- Prefer configuration-driven design for values that are expected to vary by environment, deployment, or product requirements. Avoid unexplained or duplicated magic values, but do not introduce configuration where a well-named constant is the clearer source of truth.
- Preserve a single source of truth and clear ownership for data, state, configuration, business logic, and authoritative documentation. Avoid duplicating canonical information across multiple locations.
- Do not maintain parallel legacy and replacement implementations without an explicit migration and removal plan.

## Documentation

- Keep documentation aligned with the code. When a code change affects documented behavior, APIs, architecture, configuration, workflows, or usage, update the relevant documentation in the same change.
- Keep each document's responsibility clear. For example, use `README.md` for project overview and usage, and `VISION.md` for product direction, architectural principles, or long-term decisions.
- Always specify a language identifier for fenced code blocks in Markdown.

## Language

- Communicate with the user in Chinese, including explanations, progress updates, and user-facing planning.
- Use English for development artifacts, including source code, comments, docstrings, documentation, READMEs, Git branch names, commit messages, and other deliverables intended to live in the repository.
- As an exception, `README.md` may include a Simplified Chinese translation alongside the English text.

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game tests pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
