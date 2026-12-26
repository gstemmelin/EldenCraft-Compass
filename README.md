# EldenCraft Compass

**Autor:** `gstemmelin` · **Licencia:** MIT · **Plataformas:** Minecraft `26.2`, `1.21.1` y `1.20.1` en **Fabric, NeoForge y Forge** (solo cliente)

Compás HUD personalizable inspirado en *Elden Ring*, con waypoints por mundo/dimensión, iconos adaptativos al estilo y color, marcador automático de muerte, editor visual del HUD y arquitectura lista para migrar a otros loaders y versiones.

## Características

- **Compás HUD**: barra horizontal con puntos cardinales e intermedios localizados (`N/NE/E/SE/S/SO/O/NO` en español; `N/NE/E/SE/S/SW/W/NW` en inglés), marcas de grados y bordes con desvanecido suave.
- **Waypoints persistentes**: guardados en JSON separados por mundo/servidor y filtrados por dimensión. Muestra **nombre y distancia** al apuntar hacia un waypoint, y flechas **↑ / ↓** según umbral de altura configurable (por defecto `5` bloques).
- **16 iconos integrados + soporte automático**: si un waypoint no tiene icono, muestra la **inicial del nombre** con contraste automático. Soporta añadir PNG extra en `config/eldenringcompass/icons/`.
- **Iconos y menús dinámicos**:
  - **Dorado (`gold`, por defecto)**: inspirado en Elden Ring, fino y ornamentado.
  - **Gris (`gray`)**: estilo vanilla de Minecraft con biseles e iconos en escala de grises.
  - **Oscuro (`dark`)**: casi negro, semitransparente y minimalista con iconos monocromo fríos.
  - Todos los **paneles, títulos, separadores y botones** se adaptan automáticamente al estilo activo.
  - Color **`Por defecto`** en waypoints para seguir el tema del compás, o colores explícitos con tintado dinámico que preserva contornos y brillos.
- **Waypoint de muerte automático**: crea un waypoint con el icono de calavera (`skull`) al morir y se elimina solo al pasar por encima del bloque exacto (ambas opciones activadas por defecto y configurables).
- **Editor visual del HUD**: arrastrar para mover, 8 tiradores en bordes/esquinas para redimensionar, rueda del ratón para escalar, campos numéricos (`X`, `Y`, `Ancho`, `Alto`, `Escala`, `Opacidad %`), 9 puntos de anclaje, **Guardar / Cancelar / Restablecer**.
- **Configuración e idiomas**: accesible con tecla y desde **Mod Menu**. Español e inglés completos.

## Controles por defecto (reasignables en Controles)

| Tecla | Acción |
|---|---|
| **`O`** | Abrir configuración de EldenCraft Compass |
| **`B`** | Abrir gestor de waypoints |
| **`N`** | Crear waypoint rápido en tu posición actual |

*(Los grados de rotación se activan/desactivan desde **`O` → Visualización → Grados**).*

## JARs compilados (9 combinaciones)

Todos los JARs finales (independientes, con `:core` y los recursos empaquetados) se encuentran en `releases/`:

| Minecraft | Loader | Java | Archivo en `releases/` | Versión objetivo |
|---|---|---|---|---|
| `26.2` | Fabric | 25 | `eldenringcompass-fabric-26.2-0.1.0.jar` | Fabric Loader `>=0.20.1`, Fabric API `0.161.2+26.2`, Mod Menu `20.0.5` (opcional) |
| `26.2` | NeoForge | 25 | `eldenringcompass-neoforge-26.2-0.1.0.jar` | NeoForge `>=26.2` (compilado con `26.2.0.95`) |
| `26.2` | Forge | 25 | `eldenringcompass-forge-26.2-0.1.0.jar` | Forge `>=65` (compilado con `26.2-65.1.10`) |
| `1.21.1` | Fabric | 21 | `eldenringcompass-fabric-1.21.1-0.1.0.jar` | Fabric Loader `>=0.20.1`, Fabric API `0.116.19+1.21.1`, Mod Menu `11.0.5` (opcional) |
| `1.21.1` | NeoForge | 21 | `eldenringcompass-neoforge-1.21.1-0.1.0.jar` | NeoForge `>=21.1` (compilado con `21.1.268`) |
| `1.21.1` | Forge | 21 | `eldenringcompass-forge-1.21.1-0.1.0.jar` | Forge `>=52` (compilado con `1.21.1-52.1.22`) |
| `1.20.1` | Fabric | 17 | `eldenringcompass-fabric-1.20.1-0.1.0.jar` | Fabric Loader `>=0.20.1`, Fabric API `0.92.13+1.20.1`, Mod Menu `7.2.2` (opcional) |
| `1.20.1` | NeoForge* | 17 | `eldenringcompass-neoforge-1.20.1-0.1.0.jar` | NeoForge `1.20.1` (`47.1.x`+, API-compatible con Forge `47.x`) |
| `1.20.1` | Forge | 17 | `eldenringcompass-forge-1.20.1-0.1.0.jar` | Forge `>=47` (compilado con `47.4.32`, remapeado a SRG) |

*\*Nota: `neoforge-1.20.1` se compiló contra `net.minecraftforge:forge:1.20.1-47.4.32`, ya que NeoForge `1.20.1` (`47.1.106`) mantiene compatibilidad de API con Forge `47.x` (su `META-INF/mods.toml` declara `versionRange="[47.1,)"`).*

## Requisitos para compilar y ejecutar

- **Daemon de Gradle**: **JDK 25** (requerido por Fabric Loom `1.20.2`, incluso al compilar ports `1.21.1` y `1.20.1`; Gradle usa automáticamente Toolchains **JDK 21 / JDK 17** para compilar esos targets).
- **Núcleo compartido (`core/`)**: Java **17** puro (compatible con `1.20.1`, `1.21.1` y `26.2`).
- Gradle wrapper incluido (`9.9.4`).

```powershell
# Compilar y ejecutar tests unitarios + Fabric 26.2
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot"
.\gradlew.bat build

# Compilar y abrir Minecraft 26.2 (Fabric) en desarrollo
.\gradlew.bat build :fabric:runClient

# Compilar cualquier port (ejemplo: NeoForge 1.21.1)
.\gradlew.bat -p ports\neoforge-1.21.1 build
```

## Estructura y migración

- `core/`: lógica común Java 17 (0 imports de loader/Minecraft/LWJGL).
- `fabric/`: implementación principal para Fabric `26.2` y recursos compartidos (`assets/`).
- `ports/`: proyectos standalone para `neoforge-26.2`, `forge-26.2`, `fabric-1.21.1`, `neoforge-1.21.1`, `forge-1.21.1`, `fabric-1.20.1`, `neoforge-1.20.1` y `forge-1.20.1`, con UI compartida en `ports/mc1211-ui/` y `ports/mc1201-ui/`.

Consulta [MIGRACION.md](MIGRACION.md) para los detalles de arquitectura y pasos para futuras versiones (como **Minecraft 26.3+ / SDL3**).
