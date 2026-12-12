# FTB Teams 1.7.10 port: context for whoever works here

Port of FTB Teams (upstream, MC 26.1.2) to Forge 1.7.10, on the FTB Library port (Akashiic/FTB-Library) and base of
the FTB Chunks port (Akashiic/FTB-Chunks), for **private tests** in the TEOF modpack (upstream is All Rights
Reserved). Read `docs/PORT-1.7.10.md` first, then FTB Library's.

* Work on the session branch, PR into `1.7.10`; no force-push.
* FTB Library from mavenLocal: `VERSION=0.1.0-port ./gradlew publishToMavenLocal` in its checkout, after any change
  there.
* `./gradlew spotlessApply build`, then `scripts/check-jvmdg-stubs.sh`. Checkstyle refuses star imports: FTB
  Library's `scripts/expand_star_imports.py` expands them.
* Keep upstream names, structure and behaviour; change only what 1.7.10 forces, and say why in a comment when it is
  not obvious. Missing modern calls go into FTB Library's `modern` tree (`ServerCompat` for server/player calls), not
  here.
* The real client is the TEOF modpack (216 mods, Java 8, LWJGL 2, Angelica). What is not verified in game is written
  as "to be checked" in the docs.
