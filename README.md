# My Addon

A starting point for a [Myriad](https://myriadclient.dev/) addon (see the [developer docs](https://myriadclient.dev/docs/develop)). It has a module, a mixin-driven module and a
HUD element. It targets Minecraft 26.3 on Fabric with Mojang names, and needs JDK 25+. Working with a coding agent?
[`AGENTS.md`](AGENTS.md) has the rules and commands it needs.

## Getting started

1. Rename things: the mod id `my-addon` (in `fabric.mod.json`, `settings.gradle`, `gradle.properties`'
   `archives_base_name`, the mixin config's file name and the `assets/my-addon/` folder), the package
   `com.example.addon`, and the class `MyAddon`. Replace the blueprint `icon.png` with your own (Myriad's addons use
   one outlined square, a link of Myriad's logo, in their own colours). Point `contact.sources` in `fabric.mod.json`
   at your GitHub repository: that's where Myriad looks for your updates.
2. `./gradlew runClient` starts the game with Myriad, Myriad Essentials and your addon (`-PopenUi` opens the
   menu on the title screen). `./gradlew build` writes your jar to `build/libs/`. The build runs on Myriad's Gradle
   plugin, from its maven (`https://maven.myriadclient.dev/releases`): its version in `build.gradle` is the Myriad
   release you build against, and it brings Minecraft, Fabric and Myriad at that release's versions, the dev client
   and the check that you use only Myriad's API ([Setting up](https://myriadclient.dev/docs/develop/setup) lists all
   it does). To build against unreleased Myriad changes, build core's jar in a Myriad checkout next to this one
   (`./gradlew :core:jar`) and build here with `-PcoreDir=../myriad`.
3. To smoke-test every module, append `selftest` to `run/myriad-dev-inbox` while the game is in a world: each module
   is turned on for a second and off again, and the log reports any that failed or whose handlers threw. The file
   takes any Myriad command too (`.toggle greeter on`), and Myriad's `tools/grim-test/` drives it against a local
   Grim server.

Settings a player will want to change go on the module; a behaviour that would be on nearly always should simply be
on. Don't add a "Strict" option for anti-cheats: use the services' `forServer()` presets, which follow the player's
anti-cheat profile (Auto detects Grim per server).

For how to build real features (saved data, commands, windows, more HUD elements, services, talking to other
addons), read [`example-addon/`](https://github.com/MyriadClient/myriad-core/tree/master/example-addon) in the Myriad repository.
For anything that breaks, places, builds, rotates or moves items, use Myriad's services (`Myriad.breaking()`,
`placement()`, `building()`, `rotations()`, `inventory()`) rather than sending packets yourself: they're timed and
ordered to pass Grim, the anti-cheat on 2b2t, and they share the packet budget with every other addon.

## Releasing

Pushing a tag `v<version>` runs `.github/workflows/release.yml`: it builds the jar, makes a GitHub release with it,
and, once you've set up a key, signs it. Players' Myriad offers the release as an update from the Addons window.

### Signing (once per addon)

A signed addon takes only updates signed with your key, so nobody who gets into your GitHub account or your release
page can hand your players a different jar. The commands below use the [GitHub CLI](https://cli.github.com)
(`gh auth login` first); the repository's settings pages do the same by hand.

1. Make a key:
   ```bash
   ./gradlew generateSigningKey
   ```
   It prints your public key, its fingerprint, and where it wrote the private key
   (`build/signing/myriad-signing-key-<fingerprint>.txt`). The private key is never printed: don't open or print the
   file either, just pass its path.
2. Add the public key to `fabric.mod.json`, next to `depends`:
   ```json
   "custom": { "myriad": { "keys": ["ed25519:<the public key it printed>"] } }
   ```
3. Make a `release` environment that only `v*` tags can use and that waits for your approval (Settings, Environments,
   or):
   ```bash
   gh api -X PUT 'repos/{owner}/{repo}/environments/release' --input - <<EOF
   {"reviewers": [{"type": "User", "id": $(gh api user -q .id)}],
    "deployment_branch_policy": {"protected_branches": false, "custom_branch_policies": true}}
   EOF
   gh api -X POST 'repos/{owner}/{repo}/environments/release/deployment-branch-policies' -f name='v*' -f type=tag
   ```
   Required reviewers need a public repository (or a paid GitHub plan for a private one): on a free private
   repository, drop the `"reviewers"` line. Without a reviewer, anyone who can push a `v*` tag can get a release
   signed.
4. Store the private key as the environment's secret, straight from the file:
   ```bash
   gh secret set MYRIAD_SIGNING_KEY --env release < build/signing/myriad-signing-key-<fingerprint>.txt
   ```
5. Keep a copy of the key file in your password manager (GitHub never shows a secret again, and without the key your
   players would have to reinstall by hand to take another update), then delete it:
   `rm build/signing/myriad-signing-key-*.txt`.
6. Publish the fingerprint (in your README, say): players adding your addon from its link see it and can compare.

Never commit the key or paste it anywhere but the secret: anyone holding it can sign releases as you. `.gitignore`
keeps `build/` and key files out of git.

### Each release

1. Set `mod_version` in `gradle.properties` to the new version and add a `## <version>` section to `CHANGELOG.md`
   (it becomes the release notes).
2. Commit, push, and tag that exact version:
   ```bash
   git tag v1.0.1 && git push origin v1.0.1
   ```
   The workflow refuses a tag that doesn't match `mod_version`.
3. With a reviewer set, approve the run: the Actions tab, the release run, **Review deployments**
   (`gh run list --workflow release.yml` finds it). Nothing is signed until you do.
4. Check the release has both files:
   ```bash
   gh release view v1.0.1 --json assets -q '.assets[].name'   # my-addon-1.0.1.jar and my-addon-1.0.1.jar.sig
   ```
   A signed addon's release without the `.sig` isn't offered to players.

The release notes get a `Minecraft: ~26.3` line from the built jar, so Myriad offers it only to players on that
Minecraft version. Keep the plugin line in `build.gradle` as `id 'dev.myriadclient.addon' version 'x.y.z'`: the
release job reads it to fetch the matching signer.

Changing keys, losing a key, signing by hand, and hosting your own update feed (for a private addon) are in
[Publishing](https://myriadclient.dev/docs/develop/publishing).

The template is CC0, so your addon can use any license.
