# invisibility

## English

English | [中文](#中文)

A client-side Fabric mod for Minecraft: Java Edition that lets you see invisible entities, either translucent (the way vanilla shows invisible teammates) or drawn normally, as if they were not invisible. An editable blacklist or whitelist of entity types decides which entities it applies to.

## Multiplayer warning

**This mod is disabled in multiplayer by default.**

In custom mode, it stays off on every server until you allow servers in the multiplayer settings on its configuration screen. In OneConfig mode, the mod is off until you turn it on in OneConfig, and then it applies on every server you join.

Seeing invisible entities gives you an advantage that many servers forbid. **Using this mod on some multiplayer servers can get you kicked or banned.** Check each server's rules before enabling it there, and use it in multiplayer at your own risk.

This mod does not try to bypass any anti-cheat. It only changes how your client draws entities that the server has already sent to it marked as invisible, for example with the Invisibility effect or the `Invisible` tag of armor stands and item frames. It does not try to reveal entities hidden in other ways: entities the server does not send to you (such as players hidden by a vanish plugin), players in spectator mode, or entities hidden by resource packs or other mods.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar from this repository's [Releases](https://github.com/urntt/invisibility/releases) page. Each release supports a single Minecraft version, shown after the `+` in its version number. For example, `1.0.0+26.4.1` is for Minecraft 26.4.1.
3. Put the jar into your `.minecraft/mods` folder.

[Mod Menu](https://modrinth.com/mod/modmenu) is optional. When installed, it opens the mod's configuration screen from its mod list.

[OneConfig](https://modrinth.com/mod/oneconfig) is optional. When installed, it can manage the mod's settings; see [Configuration modes](#configuration-modes).

## Usage

The mod is off until you turn it on. In custom mode, it stays off on multiplayer servers until you allow them in the multiplayer settings.

While the mod is on, invisible entities that the entity filter includes are drawn in the chosen style:

- **Translucent** (the default): mobs, players, and armor stands are drawn the way vanilla shows invisible teammates of a team that can see friendly invisibles. Item frames have no translucent look and are drawn normally.
- **Visible**: invisible entities are drawn as if they were not invisible, including their shadows and capes.

In both styles, name tags of invisible entities follow the same rules as for visible entities, including a team's name tag visibility. Your own first-person hand stays as it is in vanilla.

The mod adds two key bindings in **Options → Controls → Key Binds**, both unbound by default:

- **Toggle Show Invisible Entities** turns the mod on or off and shows the new state on the action bar. On a server that the multiplayer settings rule out, it only shows that the mod is disabled there.
- **Open invisibility Settings** opens the configuration screen. With Mod Menu installed, you can also open it from the mod list, and with OneConfig installed, from the **Original menu** link on the mod's OneConfig page.

The toggle key changes the setting of the current configuration mode: the mod's own setting in custom mode, and OneConfig's in OneConfig mode. In disabled mode it changes nothing and only shows that the mod is disabled in its settings.

### Configuration modes

The first button on the configuration screen chooses where the settings come from:

| Mode | Meaning |
| --- | --- |
| Disabled | Invisible entities always stay hidden, and the toggle key changes nothing. |
| Custom | The settings on the mod's own configuration screen apply. |
| OneConfig | The toggle on the mod's card in OneConfig's mod list, which is off by default, turns the mod on and off: the card's name bar is blue while the mod is on. The mod's page in OneConfig holds the style, the filter, and the entity list; OneConfig locks them while the toggle is off. OneConfig has no defaults, reset rules, or multiplayer settings: once you turn the mod on there, it applies in singleplayer and on every server you join. To use a different setting on some servers, use OneConfig profiles. The mod's own screen then shows the values OneConfig applies without letting you change them, and its **Open in OneConfig** button opens the mod's page in OneConfig. This mode is only offered when OneConfig is installed. |

Until you choose a mode, OneConfig mode applies when OneConfig is installed, and custom mode otherwise. Your choice is saved, and if you choose OneConfig mode and later remove OneConfig, the custom settings apply until you install it again or choose another mode.

### Settings

The mod's own settings are saved to `config/invisibility.json` as soon as you change them. In OneConfig mode, OneConfig saves its settings itself. The settings below can only be changed in custom mode; the defaults, reset, and multiplayer settings only exist there.

| Setting | Default | Meaning |
| --- | --- | --- |
| Show Invisible Entities | Off | The current state, the same one the toggle key switches. |
| Style | Translucent | **Translucent** or **Visible**, as described under [Usage](#usage). |
| Filter | Blacklist | **Blacklist**: every entity type except those in the entity list is shown. **Whitelist**: only the entity types in the entity list are shown. |
| Entity List | Empty | The entity types the filter uses, for example `minecraft:armor_stand`. |
| Singleplayer Default | Off | The state a reset restores in singleplayer worlds, including worlds you open to LAN. |
| Server Default | Off | The state a reset restores on servers that the multiplayer mode allows. |
| Reset on World Exit | Off | Every world starts from its default state instead of keeping the last state. |
| Reset on Game Exit | Off | After restarting the game, the first world where the mod is allowed starts from its default state. |
| Multiplayer Mode | Disabled | **Disabled**: never active on servers. **Whitelist**: active only on servers in the server list. **Blacklist**: active on all servers except those in the server list. |
| Server List | Empty | The addresses the whitelist and blacklist modes use. |

Entity list entries are entity type IDs. An ID without a namespace, such as `armor_stand`, means `minecraft:armor_stand`, and upper and lower case do not matter. The entity list screen marks entity types that the game does not know in red and does not save until they are fixed or removed. Entries for entity types of a mod you have removed stay in the configuration file and are ignored.

The multiplayer mode is a hard limit: on a server it rules out, the mod stays off whatever the current state is. Joining another player's LAN world or a Realm counts as multiplayer.

Server list entries are compared with the address you connect to, ignoring upper and lower case. An entry without a port, such as `mc.example.com`, matches the server on any port, while an entry with a port, such as `mc.example.com:25566`, matches only that port. The server list screen marks invalid addresses in red and does not save until they are fixed or removed.

## Development

Building requires the JDK version set by `java_version` in `gradle.properties`.

Build the mod:

```bash
./gradlew build
```

The jar is written to `build/libs/`.

Run the client game tests, which start Minecraft and check how invisible entities are drawn in singleplayer and on a local dedicated server, the entity filter, players in spectator mode, the key bindings, the configuration modes and settings screens and their tooltips, the reset rules, the multiplayer modes, and the saved configuration:

```bash
./gradlew runClientGameTest
```

Run them again with OneConfig and its dependencies (Fabric Language Kotlin and PolyCompose) loaded in the development client, which also checks OneConfig mode. Their Modrinth version ids are set next to `oneconfig_version` in `gradle.properties`:

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

While OneConfig has no build for the Minecraft version in `gradle.properties`, those ids are empty, so this run stops with a message saying so, and CI skips it.

The game tests need a display. On a headless Linux machine, run them under Xvfb. Xvfb offers no sRGB-capable OpenGL visuals, so install Mesa's Vulkan driver (`mesa-vulkan-drivers` on Ubuntu), which renders on the CPU. The test run lets the game's Vulkan backend use such a CPU device, which it skips otherwise:

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

The multiplayer tests start a local dedicated server, so the test setup in `build.gradle` accepts the [Minecraft EULA](https://aka.ms/MinecraftEULA) for that test server.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个让玩家看见隐形实体的客户端 Fabric 模组：可以让隐形实体以半透明显示（就像原版中看到隐身的队友那样），也可以像没有隐形一样正常显示。可编辑的实体类型黑名单或白名单决定对哪些实体生效。

## 多人游戏警告

**该模组在多人游戏下默认禁用。**

在自定义模式下，它会在所有服务器上保持关闭，但是可以在配置界面的多人游戏设置中针对相关服务器手动开启。在 OneConfig 模式下，模组默认关闭，但是可以在 OneConfig 的界面中手动开启，并在每个服务器上生效。

看见隐形实体是许多服务器禁止的优势。**在一些多人服务器中使用该模组可能会被踢出或封禁。**请在多人游戏使用前查看各服务器的规则，并自行承担使用风险。

此模组不会尝试绕过任何反作弊系统。它只改变客户端如何绘制服务器已经发送过来、并标记为隐形的实体，例如带有隐身效果的实体，或带有 `Invisible` 标签的盔甲架和展示框。它不会尝试抓取以其他手段隐藏的实体：服务器没有发送给你的实体（例如被隐身插件隐藏的玩家）、旁观模式的玩家，以及被资源包或其他模组隐藏的实体。

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/) 和 [Fabric API](https://modrinth.com/mod/fabric-api)。
2. 从仓库的[发布页](https://github.com/urntt/invisibility/releases)下载模组。每个模组版本都支持一个特定的 Minecraft 版本（模组版本号中加号后面那部分就对应这个版本的模组支持的 Minecraft 版本，比如模组版本 `1.0.0+26.4.1` 对应 Minecraft 26.4.1）。
3. 将下载的模组 jar 放进 `.minecraft/mods` 文件夹。

可选安装 [Mod Menu](https://modrinth.com/mod/modmenu)。安装后，该模组的配置界面可以从它的模组列表中打开。

可选安装 [OneConfig](https://modrinth.com/mod/oneconfig)。安装后，可以通过它管理该模组的设置，详见下方[配置模式](#配置模式)。

## 使用

该模组默认禁用，需要手动开启。在自定义模式下，在多人游戏中使用需要额外的手动开启步骤。

模组开启时，实体筛选包含的隐形实体会按所选样式显示：

- **半透明**（默认）：生物、玩家和盔甲架以半透明显示，就像原版中看到隐身的队友那样。展示框没有半透明效果，会正常显示。
- **正常显示**：隐形实体会像没有隐形一样显示，包括阴影和披风。

两种样式下，隐形实体的名牌都按可见实体的规则显示，包括队伍的名牌可见性设置。你自己的第一人称手臂保持原版。

该模组在**选项 → 按键控制 → 按键绑定**中添加了两个可绑定项，默认均未绑定：

- **切换显示隐形实体**会开启或关闭模组并在动作栏中发出提示。在被配置排除的服务器中使用则会提示该模组已禁用。
- **打开 invisibility 设置**会打开配置界面。若安装了 Mod Menu，可以从模组列表打开配置界面；若安装了 OneConfig，可以从该模组的 OneConfig 界面上的 **Original menu** 链接打开配置界面。

切换快捷键会根据当前配置模式修改对应设置：在自定义模式下会修改模组自己的开关设置，在 OneConfig 模式下则会修改 OneConfig 中的开关设置。在禁用模式下它不会修改任何设置，只会提示模组已在配置中禁用。

### 配置模式

配置界面的第一个按钮用于选择模组设置的来源。

| 模式 | 说明 |
| --- | --- |
| 禁用 | 隐形实体始终保持隐形，切换快捷键也不会改变任何设置。 |
| 自定义 | 使用模组自身配置界面中的设置。 |
| OneConfig | 通过 OneConfig 模组列表中对应模组卡片上的开关控制模组，默认关闭。模组启用时，卡片的名称栏会显示为蓝色。样式、筛选和实体列表在该模组的 OneConfig 页面中设置，开关关闭时 OneConfig 会锁定它们。只有安装了 OneConfig 后才能选择此模式。该模式下，模组自身的配置界面会显示 OneConfig 当前生效的值，但不能在这里修改。OneConfig 不提供默认值、恢复默认规则或多人游戏设置：在 OneConfig 中启用模组后，会在单人游戏和加入的所有服务器上生效。如需按服务器区分，请使用 OneConfig profile。**在 OneConfig 中打开**按钮会打开该模组的 OneConfig 页面。 |

在手动选择配置模式之前，如果已经安装了 OneConfig，默认会使用 OneConfig 模式。如果没有安装 OneConfig，则默认使用自定义模式。选择的配置模式会被保存。如果选择了 OneConfig 模式，但随后卸载了 OneConfig，那么模组会暂时使用自定义设置，直到重新安装 OneConfig 或选择其他模式。

### 设置

模组自身的设置保存在 `config/invisibility.json`。每次修改设置时，配置文件都会立即保存。在 OneConfig 模式下，设置由 OneConfig 自行保存。以下设置只能在自定义模式下修改。默认状态、重置规则和多人游戏设置也只存在于该模式中。

| 设置 | 默认值 | 说明 |
| --- | --- | --- |
| 显示隐形实体 | 关闭 | 当前是否显示隐形实体，和切换快捷键控制的是同一个设置。 |
| 样式 | 半透明 | **半透明**或**正常显示**，见上方[使用](#使用)。 |
| 筛选 | 黑名单 | **黑名单**：显示除实体列表中的类型以外的所有隐形实体。**白名单**：只显示实体列表中这些类型的隐形实体。 |
| 实体列表 | 空 | 筛选使用的实体类型，例如 `minecraft:armor_stand`。 |
| 单人模式默认启用 | 关闭 | 需要恢复默认时，单人世界里显示隐形实体恢复成的状态，包括开放至局域网的世界。 |
| 服务器默认启用 | 关闭 | 需要恢复默认时，在多人模式允许的服务器上显示隐形实体恢复成的状态。 |
| 退出世界时恢复默认 | 关闭 | 每个世界都从默认状态开始，而不是沿用上次的状态。 |
| 退出游戏时恢复默认 | 关闭 | 重启游戏后，第一个允许生效的世界从默认状态开始。 |
| 多人模式 | 全部禁用 | **全部禁用**：在所有多人服务器上都不允许生效。**白名单**：只在服务器列表中的服务器上允许生效。**黑名单**：在服务器列表以外的服务器上允许生效。 |
| 服务器列表 | 空 | 白名单和黑名单模式使用的服务器地址。 |

实体列表的条目是实体类型 ID。不写命名空间的 ID（例如 `armor_stand`）表示 `minecraft:armor_stand`，且不区分大小写。实体列表界面会以红色标记游戏中不存在的实体类型，在修正或删除之前无法保存。已卸载模组的实体类型条目会保留在配置文件中，但不会生效。

多人模式限制是一个强限制。如果当前服务器被多人模式排除，那么无论当前开关状态如何，模组都不会生效。加入其他玩家开放的局域网世界或 Realm 也视为多人游戏。

服务器列表中的条目会与实际连接的服务器地址进行比较，不区分大小写。不带端口的条目（例如 `mc.example.com`）会匹配该服务器的所有端口，而带端口的条目（例如 `mc.example.com:25566`）只会匹配指定端口。服务器列表界面会以红色标记无效地址，在修正或删除这些地址之前无法保存。

## 开发

构建模组需要使用 `gradle.properties` 中 `java_version` 指定的 JDK 版本。

构建模组：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。

运行客户端游戏测试。测试会启动 Minecraft，检查单人游戏和本地专用服务器上隐形实体的绘制方式、实体筛选、旁观模式的玩家、快捷键绑定、配置模式、设置界面及其提示框、恢复默认规则、多人模式以及配置文件的保存情况：

```bash
./gradlew runClientGameTest
```

在开发客户端中同时加载 OneConfig 及其依赖（Fabric Language Kotlin 和 PolyCompose），再次运行测试，以检查 OneConfig 模式。这些依赖的 Modrinth 版本 ID 在 `gradle.properties` 中与 `oneconfig_version` 一起配置：

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

如果 OneConfig 尚未提供适用于 `gradle.properties` 中指定 Minecraft 版本的构建，这些版本 ID 将为空，因此该测试会显示相应提示并停止运行，CI 也会跳过此测试。

游戏测试需要图形显示环境。在无图形界面的 Linux 机器上，需要通过 Xvfb 运行测试。由于 Xvfb 不提供支持 sRGB 的 OpenGL 图形配置，因此需要安装 Mesa 的 Vulkan 驱动（Ubuntu 上的软件包为 `mesa-vulkan-drivers`），以使用 CPU 进行渲染。测试运行时会允许游戏的 Vulkan 后端使用这类通常会被跳过的 CPU 设备：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

测试生成的截图保存在 `build/run/clientGameTest/screenshots/`。

多人游戏测试会启动本地专用服务器，因此 `build.gradle` 中的测试配置会为该测试服务器接受 [Minecraft EULA](https://aka.ms/MinecraftEULA)。

## 许可证

[MIT](LICENSE)
