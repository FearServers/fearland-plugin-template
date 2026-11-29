# FearLand plugin template

Starting point for a new first-party FearLand **Paper** plugin: the Gradle build, a minimal plugin and the
deployment-target contract (`deploy-targets.json`) and the pull-request build caller (`.github/workflows/build.yml`). Flow, branches
and production releases are documented once, in the workspace: `docs/deployment.md`.

## New plugin

1. **Use this template** (GitHub: *Use this template*), name the repository `FearServers/fearland-<name>`, clone it into
   `plugins/` of the FearLand workspace and create `dev` from `main`.
2. Give it its identity (a Velocity plugin is not covered by this template):
   - `settings.gradle.kts`: `rootProject.name = "fearland-<name>"`;
   - rename the package `br.fearland.example` and `ExamplePlugin`;
   - `src/main/resources/plugin.yml`: `name`, `main`, `description` (keep `depend`);
   - `deploy-targets.json`: `id` and `prefix` are the jar base name (`fearland-<name>`); `destinations` are servers that
     exist in `fearland-server/servers/` (or are listed in its `deferred-servers`).
   - `.github/workflows/build.yml`: add the sibling plugins you compile from source under `siblings` (usually none).
3. **Owner**: add a `[[repo]]` entry (`kind = "plugin"`, `lifecycle = "active"`) to `tools/workspace.toml` of the workspace, then run
   `tools/fl ci sync` (sets the `FEARLAND_CHECKOUT_TOKEN` Actions secret on the new repository).
4. **Developer**: build, test locally, then try it on staging.

### Agent instructions during onboarding

`AGENTS.md` discovers the common FearLand rules; `CLAUDE.md` imports that local bridge for Claude.
Both files work without renaming or editing, including when maintaining this template. Discovery checks
the checkout's ancestors or, for an external worktree, the main checkout through Git's common directory.
If discovery fails, provide the authorized meta-repository location and revision to the session. If that
source cannot be validated, report the limitation before making decisions that depend on its rules.

A newly created plugin may be prepared before it appears in `tools/workspace.toml`, when that onboarding
is authorized. This does not authorize changing the inventory or configuring infrastructure; the owner
step above remains separate. Registered components must match the inventory's checkout identity.
Skills and subagents come from the canonical workspace catalogs, without copying them into the plugin.
Verify loaded instructions in the client; if Antigravity does not discover the bridge, explicitly provide
`AGENTS.md` to the session. Do not assume Claude imports work in other clients.

## Build and check

```bash
./gradlew build          # compile, jar; never deploys
```

A build needs `br.fearland:core` and `br.fearland:paper` in the local Maven repository: `tools/fl workspace setup` publishes
`fearland-api` there.

Before a staging deploy: copy the jar into the matching local server (`fearland-server/ops/local/dev restart <server>`) and
confirm in the log that the plugin is enabled.

## Test on staging

```bash
tools/fl deploy          # from this directory: pushes the branch, builds once on GitHub, installs on staging, restarts
./gradlew deployStaging  # the same `fl deploy`, for the IDE Gradle panel (group: deployment); -PnoRestart installs without restarting
```

`deployStaging` only runs `fl deploy` (`..\..\tools\fl.cmd` on Windows): it holds no credential and is not part of `build`.
Production is released by `fl promote`, which copies what is on staging.

## CI

No CI runs for `dev`. `build.yml` builds a pull request to `main` once it is ready for review (not a draft, not docs only) and
cancels the older run when new commits arrive. The merge is not built again.
