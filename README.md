# NevtunuzShop — Shop Editor addon source

OP-only GUI editor addon for DonutCore 1.1.3 Shop YAML. This is a separate plugin; it does **not** patch or replace DonutCore's built-in `/shop` command.

## Target server
- Java 21
- Paper 1.21.11
- Vault + an Economy provider (e.g. EssentialsX Economy)

## Build
Install Maven 3.9+ and Java 21, then run from this folder:

```bash
mvn clean package
```

Output: `target/NevtunuzShop.jar`

The build uses Paper API `1.21.11-R0.1-SNAPSHOT` and VaultAPI 1.7 as `provided` dependencies; neither API is bundled in the output JAR.

## Install
1. Copy `target/NevtunuzShop.jar` to the server `plugins/` folder.
2. Keep Vault and your Economy provider installed and enabled.
3. Keep DonutCore installed. Start/restart the server.
4. Run `/shopedit` as OP.
5. Shop data is expected in `plugins/DonutCore/Shop/config.yml` and `plugins/DonutCore/Shop/categories/*.yml`.
6. YAML backup files ending `.bak` are created before editor writes.

## Current editor features
- OP/permission-protected editor command `/shopedit`
- Main category menu and category item list
- Add item from main hand into a selected category
- Item settings menu
- Price +100 / -100 (writes to the category YAML)
- Rename shop display name from held item's custom name
- Delete shop entry
- Backup YAML before saving
- Vault Economy provider check/display

## Limitations
- This addon does not take over `/shop` and does not execute Buy/Sell transactions; DonutCore's existing Shop continues to handle those.
- DonutCore may cache its shop YAML at startup; reload/restart DonutCore/server if edits are not reflected in the live shop.
- Slot drag/drop, category creation/rename/icon editor, full Save/Cancel staging, and Preview are not implemented yet.
- Build is configured for Paper 1.21.11 and Java 21, but must be compiled in a Maven environment and tested on your server before production use.
