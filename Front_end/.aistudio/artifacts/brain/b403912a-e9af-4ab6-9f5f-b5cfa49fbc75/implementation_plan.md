# Nocturna — Plataforma de Audiolibros Dramatizados, Novelas y Cómics Independientes

Nocturna es una aplicación web responsiva (*mobile-first*) en modo oscuro cinematográfico diseñada para descubrir, escuchar y leer obras independientes de ficción en español. Combina una estética editorial de carbón profundo y ámbar cálido con un reproductor de audio persistente real, un lector de novelas, un visor de cómics y una capa de servicios simulados lista para conectarse a un backend real.

## Decisiones Confirmadas

> [!IMPORTANT]
> Estas preferencias fueron confirmadas y guiarán todo el diseño e implementación.

- **Nombre e identidad**: **Nocturna**, evocando misterio nocturno y audio inmersivo de autor.
- **Paleta visual**: Carbón profundo con ámbar cálido cinematográfico.
- **Experiencia de lectura**: Lector integrado para **Novelas** (texto completo legible con ajuste tipográfico) y visor secuencial de páginas/viñetas para **Cómics**.
- **Funciones simuladas**: Modal de membresía **Nocturna Plus** para desbloquear capítulos Premium durante la sesión y formulario local funcional **Subir Obra** que publica nuevas entradas directamente en el catálogo.
- **Audio real sin dependencias externas**: Síntesis atmosférica cinematográfica con Web Audio API (paisajes sonoros distintos según género: terror, ciencia ficción, suspenso, fantasía y comedia) para garantizar reproducción inmediata, control real de velocidad, seek, volumen y temporizador de apagado.

---

## 1. Visión General y Concepto Principal

- **Qué ofrece**: Un catálogo curado de **8 obras ficticias originales en español** (entre audiolibros dramatizados, novelas por entregas y cómics independientes), sin textos de relleno, con carrusel destacado, filtros dinámicos, protección `+18` con confirmación de edad, vista de detalle con seguimiento de autores y reproducción/lectura continua.
- **Público objetivo**: Oyentes nocturnos, lectores de ficción de género (terror, sci-fi, suspenso, fantasía, comedia) y creadores independientes que desean publicar series episódicas.
- **Valor principal**: Continuidad total de la experiencia. El usuario puede iniciar un audiolibro dramatizado, navegar al catálogo, consultar la ficha de otra obra o leer un cómic sin que el audio se detenga ni se reinicie, mientras el progreso se sincroniza de forma simulada cada 30 segundos o al pausar.

---

## 2. Experiencia de Usuario y Diseño Visual

### Flujos de Usuario Principales

1. **Exploración inicial y Hero**: El usuario aterriza en la barra superior minimalista y el carrusel panorámico que alterna entre **Obra de la Semana** y **Obra del Día**, mostrando portada widescreen, formato y género, calificación promedio, sinopsis breve y botón directo *Escuchar Capítulo 1*.
2. **Búsqueda y filtrado en el catálogo**: Al escribir en el buscador (con *debounce* de 300 ms) o seleccionar filtros de formato (*Todos*, *Audiolibro*, *Novela*, *Cómic*), género (*Terror*, *Sci-Fi*, *Suspenso*, *Fantasía*, *Comedia*) y orden (*Populares*, *Recientes*, *Mejor Calificados*), la cuadrícula se actualiza mostrando estado de carga sutil o estado vacío accionable.
3. **Protección de contenido `+18`**: Las obras marcadas como contenido adulto aparecen con desenfoque óptico y un botón de confirmación. Una vez verificada la mayoría de edad en la sesión, se revelan todas las portadas `+18` de forma instantánea.
4. **Ficha de detalle de la obra**: Presenta portada vertical, sinopsis completa, autor con botón *Seguir / Siguiendo*, calificación, contador de vistas y la lista ordenada de capítulos con duración, estado (*Gratis* o *Premium* con candado) y barra de progreso individual.
5. **Reproducción de audio persistente**: Al reproducir cualquier capítulo de audio, se activa y actualiza la barra fija inferior. Permite pausar/reanudar, desplazarse en la línea de tiempo (*seek*), saltar `-15s / +15s`, cambiar velocidad (`1x`, `1.25x`, `1.5x`, `2x`), ajustar volumen y configurar el temporizador de apagado (*Apagado*, `5`, `15`, `30`, `60 min` o *Fin del capítulo*). En móvil, los controles secundarios se compactan limpiamente para mantener la altura fija controlada y una navegación cómoda con el pulgar.
6. **Lector de novela y visor de cómic**: Abrir un capítulo gratuito de novela despliega una vista de lectura inmersiva en columna cómoda (`65–72ch`) con ajuste de tamaño de fuente y progreso automático. Abrir un capítulo gratuito de cómic despliega un visor de viñetas/páginas con navegación anterior/siguiente y modo de ajuste. El reproductor de audio sigue sonando en paralelo si estaba activo.
7. **Desbloqueo Premium y Subir Obra**: Al tocar un capítulo con candado se abre un modal claro de membresía *Nocturna Plus* que permite activar la prueba simulada y desbloquear todos los capítulos al instante. Al pulsar *Subir Obra* se abre un formulario validado donde el creador define título, formato, género, autor, sinopsis, clasificación `+18`, y capítulos iniciales; al enviarlo, la obra aparece inmediatamente en el catálogo y en el perfil del usuario.
8. **Perfil de usuario**: Panel lateral/modal con acceso rápido a autores seguidos, obras creadas, progreso de escucha/lectura y estado de membresía.

### Identidad Visual y Tema

- **Dirección estética**: Editorial nocturna y cinematográfica, inspirada en salas de escucha de vinilos oscuras y colecciones literarias de prestigio. Amplio respiro negativo, líneas divisorias sutiles y cero saturación visual.
- **Paleta cromática (60-30-10)**:
  - *Lienzo dominante (60%)*: Carbón profundo (`--background: #0c0b0a`).
  - *Superficies estructurales (30%)*: Ébano cálido y grafito ahumado (`--surface: #151311`, `--surface-elevated: #1e1b18`, bordes finos `#2c2722`), texto principal marfil suave (`#f5f1ea`) y secundario piedra cálida (`#a69c8f`).
  - *Acento estratégico (10%)*: Ámbar cinematográfico (`--primary: #d97706`, hover `#f59e0b`, foco `#fbbf24`), reservado para acciones principales, capítulo activo, barras de progreso y pestañas seleccionadas.
- **Tipografía y jerarquía**:
  - *Títulos y marca*: **Fraunces** (serif editorial expresiva con calidez cinematográfica y excelente presencia en modo oscuro).
  - *Cuerpo e interfaz*: **Plus Jakarta Sans** (legible, equilibrada y con ligera compensación de tracking para fondo oscuro).
  - *Cifras y tiempos*: Números tabulares (`tabular-nums`) para duraciones, calificaciones, contadores de vistas y marcas de tiempo del reproductor.
- **Disciplina de componentes**:
  - Sin cápsulas ni etiquetas decorativas amontonadas en las tarjetas: los metadatos (formato, género, calificación, vistas) se presentan como texto limpio con separadores tipográficos (`·`).
  - Portadas uniformes `3:4` en el catálogo y `16:9` panorámicas en el carrusel Hero con velos oscuros graduales (*scrims*) que aseguran contraste mínimo WCAG AA.
  - Micro-interacciones ágiles ($\le 200\text{ms}$) con propiedades suaves (`transform` y `opacity`) y objetivos táctiles de al menos `44px` en móvil.

### Estrategia de Arte y Portadas

- Se generarán **6 ilustraciones cinematográficas de alta fidelidad** en un único lote paralelo (2 escenas panorámicas `16:9` para el carrusel destacado y 4 portadas `3:4` para las obras principales del catálogo).
- Las 4 obras restantes utilizarán portadas editoriales compuestas con diseño tipográfico e ilustración vectorial geométrica minimalista en tonos carbón, ámbar y ocre, garantizando coherencia absoluta y cero imágenes rotas.

---

## 3. Decisiones Clave de Producto y Compromisos

- **Motor de audio sintetizado (Web Audio API)**
  - *Enfoque elegido*: Generador de paisajes sonoros dramatizados en tiempo real (capas de drones armónicos, lluvia filtrada, viento sutil y pulsos narrativos ajustados al género de la obra) conectado a un reloj de reproducción preciso que responde a seek, velocidad, volumen y temporizador.
  - *Por qué*: Funciona al 100% en cualquier navegador y entorno sin depender de URLs externas de MP3 que pueden fallar, bloquearse o tardar en cargar.
  - *Alternativas descartadas*: Usar URLs de audio externas de terceros (propensas a errores CORS o enlaces caídos).

- **Capa de API simulada desacoplada**
  - *Enfoque elegido*: Todos los contratos de datos (`Work`, `Chapter`, `PlaybackProgress`, `PagedResponse<T>`) y funciones asíncronas (búsqueda paginada, detalle de obra, seguimiento de autor, subida de obra y guardado de progreso) residen exclusivamente en un módulo de servicios dedicado.
  - *Por qué*: Permite reemplazar las llamadas simuladas por peticiones `fetch` / REST reales hacia un backend sin modificar los componentes visuales.

- **Guardado de progreso eficiente (throttled)**
  - *Enfoque elegido*: Registrar `"Guardando progreso en servidor..."` en la consola y actualizar el estado simulado únicamente cada **30 segundos de reproducción activa** o inmediatamente al **pausar** o cambiar de capítulo/obra.
  - *Por qué*: Reproduce el comportamiento de un cliente de streaming real evitando saturar el servidor con escrituras por segundo.

---

## 4. Arquitectura Técnica y Estrategia de Datos

### Diagrama de Arquitectura y Flujo de Estado

```text
┌──────────────────────────────────────────────────────────────────────┐
│                         Capa de Servicios                            │
│  API simulada (latencia real, filtros, paginación y persistencia)    │
│  Interfaces: Work · Chapter · PlaybackProgress · PagedResponse<T>    │
└───────────────────────────────┬──────────────────────────────────────┘
                                │
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│                  Estado Global de la Aplicación                      │
│  · Contexto de Reproducción (motor Web Audio + reloj + sleep timer)  │
│    → Independiente de la vista activa (nunca se desmonta)            │
│    → Guardado simulado cada 30s de reproducción o al pausar          │
│  · Contexto de Sesión/Biblioteca (edad +18, autores seguidos,        │
│    membresía Plus simulada, progreso por capítulo, obras creadas)    │
└──────────────┬────────────────────────────────────────┬──────────────┘
               │                                        │
               ▼                                        ▼
┌──────────────────────────────┐       ┌───────────────────────────────┐
│     Vistas Navegables        │       │    Superficies Globales       │
│  · Inicio (Hero + Catálogo)  │       │  · Barra Superior (logo,      │
│  · Detalle de Obra           │       │    búsqueda debounce, filtros,│
│  · Lector de Novela          │       │    Subir Obra, Perfil)        │
│  · Visor de Cómic            │       │  · Reproductor Fijo Inferior  │
│                              │       │  · Modales (Edad +18, Plus,   │
│                              │       │    Subir Obra, Perfil)        │
└──────────────────────────────┘       └───────────────────────────────┘
```

### Modelo de Datos Principal

- **Obra (`Work`)**: Identificador, título, autor (con contador de seguidores), formato (`audiobook`, `novel`, `comic`), género (`terror`, `scifi`, `suspenso`, `fantasia`, `comedia`), sinopsis corta y completa, calificación promedio, contador de vistas, indicador `+18`, bandera de destacado (`week`, `day`), fecha de publicación, portada (imagen o tema editorial), y lista de capítulos.
- **Capítulo (`Chapter`)**: Identificador, número de orden, título, duración en segundos (o tiempo estimado de lectura), indicador `isPremium`, extracto descriptivo, perfil sonoro (para el sintetizador de audio), y contenido de lectura (párrafos para novela o viñetas estructuradas para cómic).
- **Progreso (`PlaybackProgress`)**: Mapa por `chapterId` con posición actual en segundos/porcentaje, `duration`, fecha de última actualización y bandera de completado.
- **Respuesta paginada (`PagedResponse<T>`)**: Arreglo `items`, `total`, `page`, `pageSize` y `totalPages` para que el catálogo sea directamente compatible con APIs REST.

### Mapeo de Interacciones y Estados

| Interacción | Efecto en el Estado y Comportamiento |
| --- | --- |
| Escribir en buscador | Espera 300 ms (*debounce*) y consulta la capa de servicios filtrando título, autor y sinopsis. |
| Cambiar formato / género / orden | Reconsulta la capa de servicios, actualiza el estado de carga y renderiza la cuadrícula o estado vacío. |
| Clic en tarjeta `+18` bloqueada | Abre el diálogo de verificación de edad; al confirmar, desbloquea visualmente todo el contenido `+18` de la sesión. |
| Clic en *Escuchar Capítulo 1* o capítulo de audio | Carga el capítulo en el contexto global de audio, inicia la síntesis sonora, actualiza el reproductor fijo inferior y mantiene la reproducción al cambiar de pantalla. |
| Pausar o cumplir 30 s reproduciendo | Dispara el registro en consola `"Guardando progreso en servidor..."` con el detalle de la obra/capítulo y sincroniza la barra de progreso en la ficha de detalle. |
| Cambiar velocidad o temporizador | Actualiza inmediatamente el ritmo del reloj/síntesis (`1x`–`2x`) o programa el auto-pausado al vencer el tiempo elegido o terminar el capítulo. |
| Clic en capítulo de novela o cómic | Abre el lector de novela o visor de cómic sin interrumpir ningún audio activo; guarda el progreso al avanzar de página o capítulo. |
| Clic en capítulo con candado | Abre el modal de *Nocturna Plus*; confirmar la suscripción simulada desbloquea los capítulos Premium y permite reproducir/leer de inmediato. |
| Enviar formulario *Subir Obra* | Valida los campos obligatorios, crea la entidad `Work` mediante la capa de servicios, la inserta al inicio del catálogo y muestra confirmación visual. |
