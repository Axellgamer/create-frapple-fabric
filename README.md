# Create: Frapple — Fabric 26.3 port

Unofficial Fabric 26.3 port of **Create: Frapple 1.1.0** by GalaxiHD (original NeoForge 1.21.1 mod).
Ported with the author's permission to decompile the published jar.

Requires:
- Minecraft 26.3
- Fabric Loader 0.20.1+
- Fabric API 0.165.2+26.3
- [Create-Fly](https://modrinth.com/mod/create-fly) 26.3-6.0.9-3

## Build

```bash
gradle build
```

(or run `gradle wrapper` once to generate `gradlew`, then `./gradlew build`)

The mod jar is written to `build/libs/`.

## What is included

- The Frapple item, charges/slingshot fuel, durability and backtank air mode
- Extendo Tongue, Ripp It, Leapfrog and Flycatcher enchantments
- Swinging, reeling, dual hooks, vaulting, swinging on anchors, belt/mount/seat riding, wrenching
- Advancements, damage type, recipe and config (config uses Create's config system)

## Known limitations of this port

- Crosshair is not ported
- The custom tongue shader is not ported; the tongue uses the normal entity cutout render type
- Dyed colours on the 3D item tip and glove are not ported (the tongue and 2D item still dye)
- Tooltips are not ported
- Create chain conveyor riding integration is disabled
- Sable / Create Aeronautics compatibility is stubbed (the Frappleman advancement is removed)
- Cloth config screen is not included; use the JSON config files
- Not tested in a real client session; the dev server starts with the mod loaded

## Credits

Original mod and assets: GalaxiHD. Create-Fly by ZurrTum and contributors.
