# FTB Teams on Forge 1.7.10: how the port is done

This branch ports FTB Teams (upstream `main`, MC 26.1.2, NeoForge/Fabric) to Forge 1.7.10 for private tests in the
TEOF modpack, as the base of the FTB Chunks port (Akashiic/FTB-Chunks). Upstream is "All Rights Reserved" (Feed The
Beast Ltd): this port is not for public packs.

It is built on the FTB Library port (Akashiic/FTB-Library, branch `1.7.10`): read its `docs/PORT-1.7.10.md` first.
The modern Minecraft types the upstream code uses come from FTB Library's `dev.ftb.mods.ftblibrary.modern` tree, so
most of this port is imports; what is specific to Teams is listed below.

## Build

* GTNH convention (RetroFuturaGradle), JVM Downgrader to Java 8, as FTB Library.
* FTB Library comes from `mavenLocal()` (`dev.ftb.mods.ftblibrary:FTB-Library:0.1.0-port:dev`): publish it first,
  from the FTB Library checkout:
  ```bash
  VERSION=0.1.0-port ./gradlew publishToMavenLocal
  ```
  The CI workflow does the same with FTB Library's branch named in `.github/workflows/build.yml`.
* `./gradlew spotlessApply build`, then `scripts/check-jvmdg-stubs.sh` (every JVM Downgrader stub the jar calls must
  exist in the `jvmdowngrader-java-api` 1.3.5 that TEOF's GTNHLib downloads).
* `./gradlew runServer` starts a dev server with FTB Library and FTB Teams.

## Platform wiring

* `FTBTeams` is upstream's mod class and `FTBTeamsNeoForge` together, on FML lifecycle events (server about to
  start, started, stopped) and Forge/FML bus events (world save, player login/logout, chat, clone).
* The platform-neutral team events (`api.event.*Event.Data`) are posted on `MinecraftForge.EVENT_BUS` as
  `api.forge.FTBTeamsEvent.*` (upstream's `api.neoforge.FTBTeamsEvent`, same names). FTB Chunks listens to these.
* `client.FTBTeamsForgeClient` is upstream's `FTBTeamsNeoForgeClient`: the sidebar button's `ftbteams:open_gui`
  click, the "open team GUI" key and the team lives sidebar badge.
* Commands are Brigadier, registered through FTB Library's `BrigadierCommands` bridge as the 1.7.10 command
  `/ftbteams`.
* Team data is written in the world's save folder, `<world>/ftbteams/` (upstream's `LevelResource`), same JSON5
  files as upstream.

## Known differences

Anything not verified in game is "to be checked".

* **Not ported**: `/ftbteams nbtedit` (FTB Library's NBT editor is not ported), the KubeJS integration, and the
  argument type registration for clients (1.7.10 commands are not sent to clients; tab completion is done on the
  server).
* **Scoreboard teams** (`ScoreboardTeamHelper`): 1.7.10 limits a scoreboard team name to 16 characters, so the
  scoreboard team is named `ftbt` plus 12 hex characters of the team id; the team color is set as the name prefix
  (1.7.10 has no team color field), and the collision rule option is gone (1.7.10 has no collision rule). The
  name-tag visibility option is gone too.
* **Team argument**: player selectors are 1.7.10's (`@p`, `@a[r=5]`), matching exactly one player. A team is named
  by its short name (`Guardas#0183d63d`, as upstream), its UUID, or a player name.
* **Open team GUI key**: fires once per press (`consumeClick`) instead of upstream's `isDown`, which on 1.7.10 sent
  one request per tick while held.
* `Player#getName()` is the profile name as a literal (`ServerCompat.nameComponent`), as upstream.

## Verified

* Dev server (`runServer`): the mod loads, writes its config and `world/ftbteams/ftbteams.json5`, and the console
  commands `list`, `server create`, `info`, `server settings` (set and read), `server delete` (team file moved to
  `deleted/`) work.
* To be checked: everything with a player (party create/invite/join/leave, allies, team chat redirect, GUIs, sidebar
  button, key binding, sync to clients), in a dev client and in the TEOF modpack.
