# EldenCraft Compass

**Autor:** `gstemmelin` · **Licencia:** MIT · **Plataforma actual:** Minecraft `26.2` (Fabric, solo cliente)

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

## Requisitos para compilar y ejecutar

- **JDK 25** (p. ej. Eclipse Temurin 25)
- Gradle wrapper incluido (`9.9.4`)

```powershell
# Compilar y ejecutar tests unitarios
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot"
.\gradlew.bat build

# Compilar y abrir Minecraft 26.2 en desarrollo
.\gradlew.bat build :fabric:runClient
```

El JAR final compilado (independiente, sin librerías extra) se genera en:
`fabric/build/libs/eldenringcompass-fabric-0.1.0.jar`

## Estructura y migración

Consulta [MIGRACION.md](MIGRACION.md) para la arquitectura `core/` + `fabric/` y los pasos detallados para portar a **Minecraft 26.3+ (SDL3)**, **1.21.x**, **NeoForge** o **Forge**.
