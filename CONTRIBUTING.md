# Contributing to UltimateDonutSmp2

Thank you for your interest in contributing to **UltimateDonutSmp2**! We welcome bug reports, feature requests, documentation fixes, and pull requests from the community.

---

## Code of Conduct & Rules

- **Respect Licensing**: UltimateDonutSmp2 is released under a proprietary license. Contributions submitted to this repository become part of the project under its existing licensing terms. See [LICENSE.md](LICENSE.md).
- **Maintain Clean Code**: Follow the existing Java and Maven project structure. Write readable, well-structured code and keep new code consistent with the surrounding style.
- **Test Before Submitting**: Make sure the project builds and the unit tests pass (`mvn clean test`, then `mvn package -DskipTests`) before opening a pull request.
- **Bring Your Own Work**: Code, texts, and images have to be your own, or come with a license that allows using them here.
- **Keep Docs In Sync**: If you add or change a command, permission node, or configuration key, update [README.md](README.md) and the matching page under [`docs/wiki/`](docs/wiki) in the same pull request.

---

## Development Environment

| Item | Value |
| --- | --- |
| Language level | Java 21 (`maven.compiler.release`) |
| JDK for building | 25 or newer. `paper-api` is built for Java 25, so older JDKs can't read it. CI uses Temurin 25 |
| Build system | Apache Maven (`mvn`) |
| Target platforms | Paper/Spigot `26.1.2` – `26.4.1`, Folia `26.1.2` – `26.3` |
| Hard dependencies | PlaceholderAPI, ProtocolLib (declared under `depend` in `plugin.yml`) |
| Soft dependencies | LuckPerms, Vault, Apollo, Multiverse-Core, floodgate, voicechat (declared under `softdepend` in `plugin.yml`) |
| Database drivers | SQLite, MySQL, HikariCP, MongoDB, and Jedis are `provided` in `pom.xml`. The server downloads them from the `libraries` list in `plugin.yml`, which takes the versions from the same properties |
| Bundled libraries | Adventure and what it needs, added by the shade plugin |
| Unit tests | JUnit 6, under `src/test/java` |

Guard every soft dependency behind a runtime availability check (for example
`Bukkit.getPluginManager().isPluginEnabled("LuckPerms")`) so the plugin still loads when it is absent.
Hard dependencies may be used directly.

The plugin compiles against the oldest supported Spigot API, so a method that only newer servers have breaks the build instead of a server. Classes from `io.papermc.paper` belong in the `dialogs` package only, which Spigot never loads. Schedule work through `SpigotScheduler` and not through Bukkit's scheduler, or it fails on Folia.

Useful commands:

```bash
mvn clean test
```

```bash
mvn package -DskipTests
```

On Windows you can also run `build.bat`, which wraps `mvn clean package`.
The build writes `target/UltimateDonutSmp2-<version>.jar`, one jar for Paper, Spigot, and Folia. Leave the file that starts with `original-` alone; it has no Adventure in it.

---

## How to Contribute

### 1. Reporting Issues & Suggestions

- Search the existing [GitHub Issues](https://github.com/BeestoXd/UltimateDonutSMP-V2/issues) before opening a new one to avoid duplicates.
- Use the matching issue form: **Bug Report**, **Feature Request**, or **Documentation**. Blank issues are disabled.
- Include the plugin version, server software and version, Java version, stack traces, and clear reproduction steps.
- For setup questions and general help, use the [Discord community](https://dsc.gg/hellstarr) instead of the issue tracker.
- Never post database credentials, Redis passwords, Discord webhook URLs, or other secrets in an issue.
- Report dupes, permission bypasses, and other security problems privately, as described in [SECURITY.md](SECURITY.md).

### 2. Submitting Pull Requests (PRs)

1. **Fork** the repository and create a branch for your change:
   ```bash
   git checkout -b fix/my-bug-fix
   ```
2. **Make your changes**, following the project's existing conventions.
3. **Build and test locally**:
   ```bash
   mvn clean test
   ```
4. **Commit** with a clear, descriptive message.
5. **Push to your fork** and open a **Pull Request** against the `main` branch.
6. Fill in the pull request description. An empty or very short description fails CI.

### 3. Pull Request Requirements

A PR that touches `src/`, `pom.xml`, or the workflows runs `.github/workflows/pr-checks.yml`. The title and description rules apply to every other PR as well. The workflow checks:

- **Conventional PR title** — `type(scope): summary`, where `type` is one of
  `feat`, `fix`, `chore`, `docs`, `style`, `refactor`, `perf`, `test`, `ci`, `build`.
  A scope is optional but encouraged, e.g. `fix(folia): stop resolving inventory holders off-region`.
- **Non-empty PR description** — at least 10 characters of real explanation.
- **Build & test on JDK 25** — `mvn clean test` followed by `mvn package -DskipTests`.
- **Dependency review scan** on any dependency change.

Templates are available under `.github/PULL_REQUEST_TEMPLATE/` for bug fixes, features, and
maintenance work. Reference the issue your PR closes (for example `Closes #111`).

---

## Changing Settings and Texts

Servers keep their config files when they update, so a change to a shipped file needs a second look:

- **A renamed setting** goes into `src/main/resources/renamed-settings.yml`, old name first. Servers then keep the value they had.
- **A new setting that changes how the game plays** gets the new behaviour in the shipped file and the old one in `updated-server-defaults.yml`. New servers start with it, and running servers stay as they are.
- **A text players read** belongs in all eight files under `src/main/resources/languages/`.
- **A default text you reword** needs the checksum of its old wording in `former-default-texts.txt`. The header of that file says how to compute it. Without the checksum, a running server treats its old default as the owner's own text and stops translating it.

---

## Documentation Contributions

Long-form documentation lives in [`docs/wiki/`](docs/wiki) and mirrors the published GitHub Wiki:

- `Commands-and-Permissions.md` — command syntax, aliases, and permission nodes
- `Configuration-Reference.md` and the `Config-*.yml.md` pages — per-file configuration keys
- Feature guides such as `Economy-and-Marketplaces.md`, `Duels-and-FFA.md`, and `Staff-and-Security.md`

Keep the command and permission tables in `README.md`, `docs/wiki/Commands-and-Permissions.md`,
and `src/main/resources/plugin.yml` consistent with one another.

The unit tests check the links and headings in `docs/wiki/`. For a faster look, run `python docs/wiki/_check_links.py`; `python docs/wiki/_audit.py` lists config keys that the wiki doesn't mention.

---

Thank you for helping make UltimateDonutSmp2 better!
