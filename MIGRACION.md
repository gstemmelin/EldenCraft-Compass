# Guía de Migración — EldenCraft Compass

El proyecto está diseñado para que **el núcleo (`core/`) no dependa de Fabric, Minecraft ni LWJGL**, y los adaptadores de plataforma y de versión estén aislados en pocas clases dentro de `fabric/`.

---

## 1. Resumen de arquitectura

```text
EldenRingCompass/
├── core/                         # Java 17 puro (0 imports de Fabric/MC/LWJGL/SLF4J)
│   ├── compass/                  # Ángulos, FOV, proyección, fade, contraste de color
│   ├── waypoint/                 # Modelo, paleta (Default + 8 colores), storage JSON, muerte/auto-borrado
│   ├── style/                    # CompassStyle, OrnamentMode, IconColorMode (tinte/escala grises), StyleRegistry
│   ├── config/                   # HudAnchor (9 puntos), HudRect, CompassSettings
│   ├── icon/                     # WaypointIcon, IconSource, IconRegistry
│   └── platform/                 # Interfaces: ModLogger, PlatformPaths, WorldContext
├── fabric/                       # Capa Fabric + Minecraft 26.2 (y recursos assets/ compartidos)
│   ├── EldenRingCompassClient    # Entrypoint ClientModInitializer
│   ├── platform/                 # Implementación Fabric de ModLogger y PlatformPaths
│   ├── compat/modmenu/           # Integración opcional con Mod Menu
│   └── mc/                       # Clases dependientes de la versión de Minecraft
└── ports/                        # Ports standalone (NeoForge, Forge, Fabric 1.21.1 y 1.20.1)
    ├── neoforge-26.2/            # ModDevGradle 2.0.151 (Java 25)
    ├── forge-26.2/               # ForgeGradle 7 (EventBus 7, Java 25)
    ├── mc1211-ui/                # UI/pantallas compartidas MC 1.21.1 (Java 21)
    ├── fabric-1.21.1/            # Loom remap (Java 21)
    ├── neoforge-1.21.1/          # ModDevGradle 2.0.151 (Java 21)
    ├── forge-1.21.1/             # ForgeGradle 7 (Java 21)
    ├── mc1201-ui/                # UI/pantallas compartidas MC 1.20.1 (Java 17)
    ├── fabric-1.20.1/            # Loom remap (Java 17)
    ├── neoforge-1.20.1/          # Compilado con Forge 47.4.32 (API-compatible NeoForge 47.1.x, Java 17)
    └── forge-1.20.1/             # ForgeGradle 7 + renamer SRG (Java 17)
```

### Auditoría verificada (Fabric 26.2)
- `core/`: **0** imports de `net.fabricmc`, `net.minecraft`, `com.mojang`, `com.terraformersmc` u `org.slf4j`.
- Todo el proyecto: **0** imports de `org.lwjgl` / `GLFW`.
- Únicas 3 clases dentro de `fabric/mc/` con hooks de Fabric API:
  1. `CompassHudRenderer.java` (solo implementa `HudElement`)
  2. `HudRegistrar.java` (`HudElementRegistry` + `VanillaHudElements`)
  3. `KeybindRegistrar.java` (`ClientTickEvents` + `KeyMappingHelper`)

> El resto de pantallas (`ConfigScreen`, `HudEditorScreen`, `StyleSelectorScreen`, `WaypointListScreen`, `WaypointEditScreen`, `IconPickerScreen`, `ThemeChrome`, `ThemedButton`, `FabricIconManager`, `FabricWorldContext`) solo usan APIs cliente estándar de Minecraft y se reutilizan casi sin cambios en NeoForge o Forge.

---

## 2. Qué NO necesitas tocar al migrar

- **Todo `core/`** (cálculo del compás, waypoints, JSON, muerte/auto-borrado, anclaje, estilos, iconos, tintado dinámico).
- **Todos los tests JUnit** en `core/src/test/`.
- **Todos los recursos gráficos y traducciones**:
  - `fabric/src/main/resources/assets/eldenringcompass/icon.png`
  - `fabric/src/main/resources/assets/eldenringcompass/textures/waypoints/*.png`
  - `fabric/src/main/resources/assets/eldenringcompass/lang/en_us.json` y `es_es.json`
  *(Al añadir `neoforge/` o `forge/`, conviene mover `assets/eldenringcompass/` a un módulo o directorio compartido de recursos).*

---

## 3. Migrar entre versiones de Minecraft (Fabric)

### 3.1. Fabric 26.2 → 26.3+ (transición a SDL3)
1. Actualiza versiones en `gradle.properties`: `minecraft_version`, `loader_version`, `loom_version`, `fabric_api_version`, `modmenu_version`.
2. **Entrada / teclado / ratón**: no usamos `GLFW` directo. Revisa solo:
   - `KeybindRegistrar.java`: constantes `InputConstants.KEY_*` y `InputConstants.Type.KEYSYM`.
   - `HudEditorScreen.java` y `IconPickerScreen.java`: `MouseButtonEvent`, `InputConstants.MOUSE_BUTTON_LEFT`, `mouseClicked/Dragged/Released/Scrolled`.
3. **HUD / GUI**: comprueba con `javap` contra el nuevo JAR:
   - `HudElementRegistry` / `HudElement#extractRenderState`
   - `GuiGraphicsExtractor` (`fill`, `outline`, `enableScissor`, `pose()`, `text`, `blit` de 13 argumentos)
   - `AbstractButton#extractContents` en `ThemedButton.java`
   - `Screen#extractRenderState`, `minecraft.gui.setScreen(...)` / `minecraft.gui.screen()`
4. **Texturas**: verifica `NativeImage`, `DynamicTexture` y `RenderPipelines.GUI_TEXTURED` en `FabricIconManager.java`.
5. **Versiones 26.4+**: verifica también cambios de Loom/Gradle en las notas oficiales de Fabric.

### 3.2. Fabric 26.2 → 1.21.x (rama heredada, Java 21)
Si alguna vez haces *backport* a 1.21.x:
- Cambia Java release de `25` a `21` y usa el plugin remapeador (`fabric-loom` / `net.fabricmc.fabric-loom-remap` + `modImplementation`).
- En `fabric/mc/` adapta los nombres que cambiaron en 26.x:
  - `GuiGraphicsExtractor` → `GuiGraphics`
  - `extractRenderState` → `render` (`AbstractButton#extractContents` → `renderWidget`)
  - `minecraft.gui.setScreen(...)` / `minecraft.gui.screen()` → `minecraft.setScreen(...)` / `minecraft.screen`
  - `ResourceKey#identifier()` → `ResourceKey#location()` (Mojang mappings) o `getValue()` (Yarn)
  - `Identifier.fromNamespaceAndPath(...)` → `ResourceLocation.fromNamespaceAndPath(...)` (Mojang) o `Identifier.of(...)` (Yarn)
  - `player.sendOverlayMessage(...)` → `player.displayClientMessage(..., true)`
  - `NativeImage#getPixel` / `setPixel` (en 1.21.x algunos métodos eran ABGR: `getPixelRGBA` / `setPixelRGBA`).
- **Compás y HUD**: si la versión es `< 1.21.6`, reemplaza `HudElementRegistry` por `HudRenderCallback`.

---

## 4. Portar a NeoForge (26.x)

1. Crea el submódulo `neoforge/` y añádelo a `settings.gradle`:
   ```groovy
   include 'core', 'fabric', 'neoforge'
   ```
2. En `neoforge/build.gradle`:
   - Usa `net.neoforged.moddev` (ModDevGradle), Java 25, e `implementation project(':core')`.
   - Empaqueta `project(':core').sourceSets.main.output` en el JAR final (igual que `fabric/build.gradle`).
   - Declara `META-INF/neoforge.mods.toml` con `modId = "eldenringcompass"`, `displayName = "EldenCraft Compass"`, `authors = "gstemmelin"`.
3. Implementa las adaptaciones mínimas (misma API de `core/`):

| Clase en `fabric/` | Equivalente en `neoforge/` |
|---|---|
| `EldenRingCompassClient` | Clase `@Mod(value = "eldenringcompass", dist = Dist.CLIENT)` |
| `FabricPaths` (`FabricLoader.getConfigDir()`) | `FMLPaths.CONFIGDIR.get().resolve("eldenringcompass")` |
| `FabricLogger` | `LoggerFactory.getLogger(...)` (SLF4J igual) |
| `HudRegistrar` (`HudElementRegistry`) | `RegisterGuiLayersEvent#registerAbove` / `registerBelow(VanillaGuiLayers.CHAT, ...)` |
| `KeybindRegistrar` (`KeyMappingHelper` + `ClientTickEvents`) | `RegisterKeyMappingsEvent` + `ClientTickEvent.Post` en `NeoForge.EVENT_BUS` |
| `ModMenuIntegration` (`ModMenuApi`) | `IConfigScreenFactory` vía `modContainer.registerExtensionPoint(...)` |
| Resto de `fabric/mc/*` | Copiar casi tal cual a `neoforge/mc/` (mismos mappings oficiales de Mojang en 26.x) |

---

## 5. Portar a Forge

1. Crea el submódulo `forge/` con ForgeGradle (ajustando la versión de Java que requiera esa versión de Forge).
2. Configura `META-INF/mods.toml` e `implementation project(':core')`.
3. Tabla de reemplazos equivalentes:

| Clase en `fabric/` | Equivalente en `forge/` |
|---|---|
| `EldenRingCompassClient` | Clase `@Mod("eldenringcompass")` verificando cliente físico (`DistExecutor` o listener cliente) |
| `FabricPaths` | `FMLPaths.CONFIGDIR.get().resolve("eldenringcompass")` |
| `HudRegistrar` | `RegisterGuiOverlaysEvent` / `AddGuiOverlayLayersEvent` (según versión de Forge) |
| `KeybindRegistrar` | `RegisterKeyMappingsEvent` + `TickEvent.ClientTickEvent` (`Phase.END`) |
| `ModMenuIntegration` | `ConfigScreenHandler.ConfigScreenFactory` vía `ModLoadingContext` |

---

## 6. Extender estilos e iconos sin tocar la arquitectura

### Añadir un nuevo estilo
En cualquier inicialización (por ejemplo antes de abrir pantallas):
```java
StyleRegistry.register(new CompassStyle(
    "crimson",
    "style.eldenringcompass.crimson",
    0x991A0909, 0x28CC4444, 0xCC993333, 0x88FF7766,
    0xFFFFE5E0, 0xFFCC9A92, 0xFFFFD8D0, 0xFFFFFFFF,
    0xFFDD6655, 0x99AA4433, 0x55773322, 0xFFFF8866,
    0xFFFFE5E0, 0xDD140606,
    OrnamentMode.ORNATE,
    IconColorMode.ORIGINAL
));
```
Aparecerá automáticamente en **Estilos**, aplicará su paleta a **todos los menús y botones**, y adaptará los iconos que tengan color **Por defecto**.

### Añadir nuevos iconos
- **Integrados**: coloca archivos `.png` RGBA (recomendado `64×64` transparentes, nombre en minúsculas `[a-z0-9_]+.png`) en `assets/eldenringcompass/textures/waypoints/`.
- **Externos (sin recompilar)**: colócalos en `<instancia>/config/eldenringcompass/icons/` y pulsa **Recargar** en el selector de iconos.

---

## 7. Checklist de verificación tras cada migración

- [ ] `.\gradlew.bat test` pasa en `:core`.
- [ ] `core/` sigue teniendo **0** imports de loader/Minecraft.
- [ ] **0** imports directos de `GLFW` / `LWJGL`.
- [ ] Las claves de `en_us.json` y `es_es.json` coinciden.
- [ ] `runClient` muestra el compás, desvanecido en bordes, cardinales localizados (`O/SO/NO` vs `W/SW/NW`).
- [ ] Crear (`N`), gestionar (`B`), editar color **Por defecto** y colores personalizados, elegir iconos, y probar muerte (`/kill`) + auto-borrado al pasar sobre el bloque.
- [ ] Alternar **Dorado / Gris / Oscuro** actualiza compás, iconos y todos los menús/botones.
- [ ] En **Editar HUD** (`O` → Editar HUD): arrastrar, redimensionar desde bordes/esquinas, rueda para escalar, anclaje al cambiar resolución o *GUI Scale*, **Guardar / Cancelar / Restablecer** sin pérdida de datos al volver a `ConfigScreen`.
- [ ] En **Mod Menu**: aparece **EldenCraft Compass**, autor `gstemmelin`, icono `icon.png`, descripción traducida y botón **Configurar**.
