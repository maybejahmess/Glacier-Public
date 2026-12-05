# PortalMod: Glacier — Next Steps

Your project is set up and ready to integrate into your main Portal mod.

## What's already done
- Build system (Gradle + Crystaelix Loom 1.13, Forge 1.16.5-36.2.42)
- All three Java source files (EmitterBlock, EmitterTileEntity, FieldBlock)
- All blockstate, model, and loot table JSONs
- Language file (en_us.json)
- mods.toml, pack.mcmeta, portalmod.mixins.json

## What you still need to do

### 1. Add registrations to your Portal mod's init classes
See SETUP.md for exact snippets to paste into:
- BlockInit.java
- ItemInit.java
- TileEntityTypeInit.java
- ClientModEvents.java

### 2. Create 6 texture PNGs
Place in src/main/resources/assets/portalmod/textures/:
- block/morality_sensitivity_sensor_emitter.png
- block/morality_sensitivity_sensor_field_bottom_green.png
- block/morality_sensitivity_sensor_field_top_green.png
- block/morality_sensitivity_sensor_field_bottom_red.png
- block/morality_sensitivity_sensor_field_top_red.png
- item/morality_sensitivity_sensor_emitter.png

Copy .png.mcmeta animation files from your existing fizzler field textures.

### 3. Fill in gradle.properties
- mod_author — your name
- curseforge_project_id / modrinth_project_id — if publishing

### 4. Generate sources
./gradlew genSources
