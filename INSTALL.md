# Developer Setup

## Prerequisites

- Java 17 JDK
- Apache Ant 1.10+
- Eclipse IDE for Java Developers (Mars or later) — optional, for IDE support
- Git

## Workspace Layout

This project expects `jameica` and `hibiscus` checkouts as siblings:

```
workspace/
├── jameica/          ← https://github.com/willuhn/jameica
├── hibiscus/         ← https://github.com/willuhn/hibiscus
└── HibiscusRevolut/  ← this project
```

Clone the required repos:

```bash
git clone https://github.com/willuhn/jameica.git
git clone https://github.com/willuhn/hibiscus.git
git clone <this-repo-url> HibiscusRevolut
```

Build `jameica` and `hibiscus` first (follow their respective README instructions) so that the `bin/` directories exist.

## Build

First-time setup — download the Maven Resolver Ant Tasks bootstrap JAR:

```bash
cd HibiscusRevolut
ant -f build/build.xml bootstrap
```

Then build (downloads `org.json`, compiles, packages):

```bash
ant fast
```

This will:
1. Download `org.json` via Maven Resolver into `lib/ext/`
2. Compile all sources to `bin/`
3. Package `build/HibiscusRevolut.jar`
4. Create `build/HibiscusRevolut.zip` (ready to install)

## Eclipse Setup

1. **File → Import → Existing Projects into Workspace** → select the `HibiscusRevolut` directory.
2. Run `ant resolve` once to download `lib/ext/json-20240303.jar`.
3. Check that `.classpath` points correctly to your local `jameica` and `hibiscus` builds.
4. If SWT errors appear, add the SWT jar from `jameica/lib/swt/` to the build path.

## Running Locally (with Jameica)

1. Build and install Jameica + Hibiscus into a local Jameica installation.
2. Copy `build/HibiscusRevolut.zip` to `~/.jameica/plugins/` (or extract it there).
3. Launch Jameica from Eclipse using the Jameica launch configuration, adding this plugin dir.

## Sandbox Testing

1. Create a Revolut Business sandbox account at [developer.revolut.com](https://developer.revolut.com).
2. Use the sandbox credentials and set `sandbox=true` in the account sync settings.
3. The sandbox base URL is `https://sandbox-b2b.revolut.com/api/1.0`.

## API Reference

- Revolut Business API: https://developer.revolut.com/docs/guides/manage-accounts/
- Hibiscus plugin development: https://www.willuhn.de/wiki/doku.php?id=develop:eclipse
- Reference plugin (SyncusGnampfus): https://github.com/gnampf1/SyncusGnampfus
