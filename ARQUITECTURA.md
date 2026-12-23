# Arquitectura de Software — AudioNovelas Hero

> **Documento Maestro de Arquitectura (Single Source of Truth)**  
> **Versión:** 1.0 (Alcance V1 — Audiolibros Gratuitos/Abiertos)  
> **Estructura de Repositorio:** Monorepo estricto con `Front_end/` y `Back_end/` (respetar mayúsculas exactas en rutas, scripts, Docker y CI/CD).

---

## 1. Visión General y Stack Tecnológico Obligatorio

**AudioNovelas Hero** es una plataforma editorial de audiolibros dramatizados e independientes en español. Esta arquitectura define la transición desde el prototipo funcional en `Front_end/` (actualmente alimentado por `mockApi.ts` y síntesis Web Audio en `audioEngine.ts`) hacia una plataforma de producción respaldada por una API REST en `Back_end/`.

### 1.1 Stack Obligatorio

| Capa | Tecnología / Versión | Rol y Reglas Arquitectónicas |
| :--- | :--- | :--- |
| **Frontend** | React 19 + TypeScript + Vite (`:3000`) | SPA existente en `Front_end/`. Consume `/api/v1` vía JSON y carga/reproduce medios directo contra S3. |
| **Lenguaje Backend** | **Java 25 LTS** (Temurin 25) | Records inmutables, Pattern Matching, Virtual Threads opcionales para I/O ligero. `<java.version>25</java.version>`. |
| **Framework API** | **Spring Boot 4.2.x** (`4.2.1`) | Construcción mediante Maven Wrapper (`./mvnw` y `mvnw.cmd`). Uso de starters modulares de Spring Boot 4 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, etc.). Sin Flyway en V1. |
| **Base de Datos** | **PostgreSQL 16** (`:5432`) | Fuente de verdad relacional. Durante el desarrollo de V1 el esquema es gestionado automáticamente por Hibernate (`spring.jpa.hibernate.ddl-auto=update`) a partir de las entidades `@Entity`, manteniendo `spring.jpa.open-in-view=false`. La generación de migraciones versionadas con Flyway + `ddl-auto=validate` queda establecida como paso obligatorio previo al paso a producción. |
| **Caché y Estado Efímero** | **Redis 7** (`:6379`) | Caché de catálogo/destacados, lista negra de tokens JWT al cerrar sesión (`logout`), rate-limiting y buffer rápido de progreso de escucha. |
| **Object Storage (Dev)** | **SeaweedFS** (`:8333` S3 API) | Almacenamiento compatible con S3 (`chrislusf/seaweedfs`). **PROHIBIDO MinIO**. **PROHIBIDO exponer el puerto `8080` al host**. |
| **Object Storage (Prod)** | **Cloudflare R2** (S3 API) | Migración sin cambios de código (solo variables de entorno `S3_ENDPOINT`, `S3_REGION=auto`, `S3_PATH_STYLE_ACCESS=false`). |
| **Cliente S3** | **AWS SDK for Java v2** (`software.amazon.awssdk:s3`) | Uso exclusivo de `S3Client` (gestión de buckets/metadatos) y `S3Presigner` (URLs prefirmadas `PUT` y `GET`). |

### 1.2 Mapa Estricto de Puertos Locales (Prevención de Colisiones)

| Servicio | Puerto Host | Puerto Contenedor | Notas Críticas |
| :--- | :---: | :---: | :--- |
| `Front_end` (Vite) | `3000` | N/A (Host) | Origen permitido en CORS tanto en Spring Boot como en SeaweedFS S3 (`-s3.allowedOrigins`). |
| `Back_end` (Spring Boot) | `8080` | N/A (Host) | API REST bajo prefijo `/api/v1`. |
| `postgres` (PostgreSQL 16) | `5432` | `5432` | Base de datos `audionovelas_db`. |
| `redis` (Redis 7) | `6379` | `6379` | Autenticado con `REDIS_PASSWORD` y persistencia AOF. |
| `seaweedfs` (S3 Gateway) | **`8333`** | `8333` | **Único puerto expuesto al host por SeaweedFS.** Los puertos internos de SeaweedFS (`8080` Volume, `8888` Filer, `9333` Master) permanecen **aislados dentro del contenedor** para jamás chocar con Spring Boot (`:8080`). |

---

## 2. Auditoría de `Front_end/src/` y Delimitación de Alcance V1 vs. Fase V2

Tras inspeccionar `Front_end/src/services/mockApi.ts`, `audioEngine.ts`, `context/AudioContext.tsx`, `context/LibraryContext.tsx` y los componentes visuales, se establece la frontera funcional estricta entre **V1** y **Fase V2**:

### 2.1 Matriz de Alcance V1 vs. Fase V2

| Capacidad detectada en `Front_end/src/` | Ubicación actual en Frontend | Estado en **V1 (Actual)** | Estado en **Fase V2 (Futuro)** |
| :--- | :--- | :--- | :--- |
| **Catálogo de Audiolibros (`format: 'audiobook'`)** | `CatalogSection.tsx`, `HeroCarousel.tsx`, `WorkDetailView.tsx` | **INCLUIDO (100% Gratuito/Abierto)**. Filtros por género, búsqueda, orden (`popular`, `recent`, `rating`) y destacados (`week`, `day`). | Se mantiene y amplía a múltiples formatos. |
| **Reproductor Persistente y Streaming Real** | `PersistentPlayer.tsx`, `AudioContext.tsx`, `audioEngine.ts` | **INCLUIDO**. Transición de síntesis Web Audio a streaming HTML5 `<audio>` sobre URLs prefirmadas `GET` con soporte `Byte-Range` (`206 Partial Content`), velocidad `1x–2x`, saltos `±15s` y temporizador de sueño. | Múltiples calidades / HLS adaptativo opcional. |
| **Sincronización de Progreso (`interval-30s`, `pause`, `complete`)** | `AudioContext.tsx` (`persistProgress`), `Modals.tsx` (Drawer historial) | **INCLUIDO**. Persistencia real por usuario y capítulo (`Redis` + `PostgreSQL`). | Sincronización unificada de lectura de texto/cómic y escucha. |
| **Autenticación, Roles y Seguimiento de Autores** | `LibraryContext.tsx`, `Modals.tsx`, `WorkDetailView.tsx` | **INCLUIDO**. JWT Stateless (`admin`, `user`), cuenta `admin`, subida/edición de audiolibros y `follow/unfollow` de autores. | Cuentas de creadores verificados con panel propio. |
| **Filtro NSFW (+18)** | `CatalogSection.tsx`, `WorkCover.tsx`, `Modals.tsx` (solo blur cliente) | **INCLUIDO EN SERVIDOR**. Filtrado real en SQL/API y bloqueo `403` si no existe confirmación +18. | Preferencias granulares de contenido sensible por perfil. |
| **Moderación de Contenido** | No existe en `mockApi.ts` | **INCLUIDO**. Módulo `moderation` para reportes, revisión administrativa, marcado NSFW forzoso y suspensión de obras. | Moderación asistida y flujos de apelación para creadores. |
| **Novelas de Texto y Cómics (`format: 'novel'`, `'comic'`)** | `NovelReader.tsx`, `novelParagraphs`, `firstChapterText`, `novelText`, pestaña "Novelas" | **EXCLUIDO DE V1 (Documentado Fase V2)**. La columna `works.format` nace extensible (`VARCHAR(32)`), pero el servicio V1 solo acepta/sirve `AUDIOBOOK`. | **FASE V2**: Activación de `NOVEL` (lector editorial) y `COMIC` (visor paginado). |
| **Capítulos Premium y Membresía Plus (`4,99 €/mes`)** | `chapter.isPremium`, `isPremiumMember`, modal `Audionovelas Hero Plus` en `Modals.tsx` | **EXCLUIDO DE V1 (Sin pasarela de pagos)**. Todos los capítulos V1 son abiertos y devuelven `isPremium: false` para compatibilidad con la UI. | **FASE V2**: Integración con pasarela de pagos (ej. Stripe), suscripciones y desbloqueo de capítulos premium. |

---

## 3. Mapa de Contratos: `Front_end` (`mockApi.ts`) → API REST (`/api/v1`)

### 3.1 Equivalencia de Tipos y Regla de Paginación 1-Indexed

En `Front_end/src/services/mockApi.ts` (líneas 97–103) y `App.tsx` (líneas 53 y 65), la interfaz espera exactamente este contrato de paginación **basado en página `1`** (`page: 1`):

```typescript
export interface PagedResponse<T> {
  items: T[];
  total: number;
  page: number;       // 1-indexed (page >= 1)
  pageSize: number;   // acotado en servidor: 1 <= pageSize <= 50
  totalPages: number;
}
```

El Record Java `PagedResponse<T>` en `common` replicará **exactamente** estos nombres de campo (`items`, `total`, `page`, `pageSize`, `totalPages`) traduciendo internamente el índice `0-based` de Spring Data `PageRequest.of(page - 1, safePageSize)` para mantener compatibilidad 1:1 con el frontend.

### 3.2 Catálogo de Endpoints REST V1

| Función actual en `mockApi.ts` / Flujo UI | Método y Ruta REST V1 | Módulo | Autenticación / Reglas Clave |
| :--- | :--- | :--- | :--- |
| Healthcheck de infraestructura | `GET /api/v1/health` | `common` | Público. Valida `SELECT 1` en PostgreSQL y `PING` en Redis. |
| `registerApi(input)` | `POST /api/v1/auth/register` | `auth` | Público. Crea usuario con rol `USER` (reserva `admin`), retorna `AuthSessionResponse`. |
| `loginApi(input)` | `POST /api/v1/auth/login` | `auth` | Público. Valida credenciales BCrypt, emite JWT (`token`, `expiresAt`, `user`). |
| `logoutApi(token)` | `POST /api/v1/auth/logout` | `auth` | Bearer JWT. Registra `jti` del token en Redis con TTL restante. |
| Perfil actual + estado +18 | `GET /api/v1/auth/me` | `auth` | Bearer JWT. Retorna `UserProfileResponse` incluyendo `ageVerified`. |
| `verifyAge()` (confirmación +18) | `POST /api/v1/auth/verify-age` | `auth` | Bearer JWT (persiste `age_verified_at` en BD). Para usuarios autenticados prevalece exclusivamente `users.age_verified_at` en BD; `X-Age-Verified: true` aplica solo a visitantes no registrados. |
| `fetchFeaturedWorks()` | `GET /api/v1/works/featured` | `catalog` | Público (aplica filtro NSFW servidor; cacheado en Redis). Retorna `{ week, day }`. |
| `fetchWorks(filters)` | `GET /api/v1/works` | `catalog` | Público. Query params: `query`, `genre`, `sort` (`popular`\|`recent`\|`rating`), `page`, `pageSize`, `includeNsfw`. En V1 filtra `format = AUDIOBOOK` y `status = PUBLISHED`. Para usuarios autenticados prevalece `users.age_verified_at` en BD (se ignora `X-Age-Verified`). |
| `fetchWorkById(workId)` | `GET /api/v1/works/{workId}` | `catalog` | Público para obras estándar; **exige verificación +18** (`403 ProblemDetail`) si `isNsfw = true` (`users.age_verified_at` para autenticados; `X-Age-Verified: true` únicamente para visitantes no registrados). Incluye capítulos ordenados. |
| `createWorkApi(input)` | `POST /api/v1/works` | `catalog` | Rol `ADMIN`. Valida `format == AUDIOBOOK` en V1. |
| `updateWorkApi(input)` | `PUT /api/v1/works/{workId}` | `catalog` | Rol `ADMIN`. Actualiza metadatos editoriales, portadas (`objectKey`) y bandera `isNsfw`. |
| `toggleFollowAuthorApi(authorId)` | `POST /api/v1/authors/{authorId}/follow` y `DELETE /api/v1/authors/{authorId}/follow` | `catalog` | Bearer JWT. Idempotente; actualiza `author_follows` y contador `followers_count`. |
| Autores seguidos por el usuario | `GET /api/v1/authors/followed` | `catalog` | Bearer JWT. Alimenta el Drawer de perfil. |
| Gestión granular de capítulos | `POST /api/v1/works/{workId}/chapters`, `PUT /api/v1/works/{workId}/chapters/{chapterId}`, `DELETE /api/v1/works/{workId}/chapters/{chapterId}` | `chapters` | Rol `ADMIN`. Mantiene unicidad y orden secuencial (`chapter_order`). |
| Solicitar URL prefirmada de subida | `POST /api/v1/media/presigned-upload` | `media` | Rol `ADMIN`. Valida MIME (`audio/mpeg`, `audio/mp4`, `audio/ogg`, `image/jpeg`, `image/webp`) y tamaño máximo; registra `media_assets` en `PENDING` y devuelve URL `PUT` firmada hacia SeaweedFS/R2. |
| Confirmar subida multimedia | `POST /api/v1/media/{assetId}/confirm` | `media` | Rol `ADMIN`. Verifica existencia con `HeadObject` en S3 y marca `READY`. |
| Obtener URL de reproducción de capítulo | `GET /api/v1/chapters/{chapterId}/stream` | `media` / `chapters` | Público (bloquea con `403` si la obra es `isNsfw` sin verificación +18). Retorna URL `GET` prefirmada hacia SeaweedFS/R2 lista para peticiones `Range: bytes=...` (`206 Partial Content`). |
| `getInitialProgressMap()` | `GET /api/v1/playback/progress` | `playback` | Bearer JWT. Retorna mapa/lista de `PlaybackProgressResponse` del usuario ("Continuar escuchando"). |
| `savePlaybackProgress(progress, reason)` | `PUT /api/v1/playback/progress/{chapterId}` | `playback` | Bearer JWT. Recibe `positionSec`, `durationSec`, `completed`, `reason` (`interval-30s`, `pause`, `chapter-change`, `complete`). Escritura rápida en Redis + upsert en PostgreSQL. |
| Reportar obra/capítulo | `POST /api/v1/moderation/reports` | `moderation` | Bearer JWT. Crea reporte (`UNMARKED_NSFW`, `COPYRIGHT`, `CORRUPT_AUDIO`, `SPAM_ABUSE`, `OTHER`). |
| Bandeja y acciones de moderación | `GET /api/v1/moderation/reports`, `PATCH /api/v1/moderation/reports/{id}`, `PATCH /api/v1/moderation/works/{workId}` | `moderation` | Rol `ADMIN` / `MODERATOR`. Permite forzar `isNsfw = true` o cambiar estado a `SUSPENDED` invalidando caché Redis. |

---

## 4. Arquitectura del Backend: Monolito Modular y Reglas No Negociables

### 4.1 Diagrama de Contenedores y Flujo de Red

```mermaid
flowchart LR
    Browser["Navegador Usuario - Front_end React + Vite (:3000)"]
    API["Back_end - Spring Boot 4.2 + Java 25 (:8080)"]
    PG[("PostgreSQL 16 (:5432)")]
    RD[("Redis 7 (:6379)")]
    S3["SeaweedFS S3 (:8333 Dev) / Cloudflare R2 (Prod)"]

    Browser -->|"1. JSON REST /api/v1 (CORS localhost:3000)"| API
    API -->|"JPA + ddl-auto=update (V1)"| PG
    API -->|"Cache / JWT Blacklist / Progress Buffer"| RD
    API -->|"AWS SDK v2 (HeadObject / BucketMgmt / Firma local S3Presigner)"| S3
    Browser -->|"2. Subida Directa HTTP PUT (URL Prefirmada)"| S3
    Browser -->|"3. Streaming Audio HTTP GET Byte-Range 206 (URL Prefirmada)"| S3
```

> [!IMPORTANT]
> **Cero Bytes Multimedia en la JVM:** Spring Boot **jamás** recibe `MultipartFile` de audio ni actúa como proxy de bytes de reproducción. Toda transferencia binaria ocurre directamente entre el navegador (`:3000`) y el endpoint S3 (`SeaweedFS :8333` en desarrollo, `Cloudflare R2` en producción) mediante URLs prefirmadas temporales generadas en memoria con `S3Presigner`.

### 4.2 Estructura de Paquetes del Monolito Modular

Raíz de código en `Back_end/src/main/java/com/audionovelashero/api/`:

```text
com.audionovelashero.api
├── AudionovelasHeroApplication.java
├── common/          # Transversal: GlobalExceptionHandler (RFC 7807), PagedResponse<T>, CorsConfig, BaseEntity, /api/v1/health
│   ├── config/
│   ├── dto/
│   ├── exception/
│   ├── health/
│   └── persistence/
├── auth/            # Identidad: JWT Stateless, SecurityFilterChain, Login/Register/Logout, verificación +18
│   ├── controller/
│   ├── dto/
│   ├── domain/
│   ├── repository/
│   ├── security/
│   └── service/
├── catalog/         # Obras y Autores: CRUD Audiolibros V1, destacados (week/day), búsqueda, follows, filtro NSFW servidor
│   ├── controller/
│   ├── dto/
│   ├── domain/
│   ├── repository/
│   └── service/
├── chapters/        # Capítulos: Orden secuencial, metadatos de duración, vínculo con objectKey de audio
│   ├── controller/
│   ├── dto/
│   ├── domain/
│   ├── repository/
│   └── service/
├── media/           # Storage S3: AWS SDK v2 (S3Client + S3Presigner), validación MIME/tamaño, ciclo PENDING -> READY
│   ├── config/
│   ├── controller/
│   ├── dto/
│   ├── domain/
│   ├── repository/
│   └── service/
├── playback/        # Reproducción: Latidos cada 30s, pausa y completado (Redis write-through/buffer + PostgreSQL upsert)
│   ├── controller/
│   ├── dto/
│   ├── domain/
│   ├── repository/
│   └── service/
└── moderation/      # Gobernanza: Reportes de comunidad, revisión, etiquetado NSFW forzoso y suspensión de obras
    ├── controller/
    ├── dto/
    ├── domain/
    ├── repository/
    └── service/
```

**Reglas de Frontera entre Módulos:**
1. Ningún `Controller` o `Repository` de un módulo puede ser inyectado directamente en otro módulo.
2. La comunicación inter-módulo se realiza únicamente a través de interfaces/fachadas `Service` públicas del módulo propietario o eventos de dominio síncronos (`ApplicationEventPublisher`), evitando ciclos de dependencia.

### 4.3 Las 7 Reglas de Ingeniería No Negociables

1. **Separación Estricta de Capas (`Controller -> Service -> Repository`):**
   - `Controllers` ultradelgados: solo enrutamiento HTTP, `@Valid`, extracción del principal autenticado y retorno de `ResponseEntity<RecordDTO>`. Cero lógica de negocio ni acceso a `Repository`.
   - `Services`: demarcación transaccional (`@Transactional` / `@Transactional(readOnly = true)`), invariantes de negocio, validación de permisos y filtro NSFW.
   - `Repositories`: interfaces Spring Data JPA / consultas JPQL o SQL parametrizadas sin lógica de presentación.
2. **Java Records como DTOs con `@Valid`:**
   - Todo payload de entrada y salida es un `record` inmutable validado con Jakarta Validation (`@NotBlank`, `@Size`, `@Min`, `@Max`, `@Pattern`).
   - **Prohibido** serializar entidades `@Entity` de JPA hacia o desde la capa HTTP.
3. **Manejo Centralizado de Errores con RFC 7807 (`ProblemDetail`):**
   - `@RestControllerAdvice` único en `common.exception.GlobalExceptionHandler`.
   - Toda respuesta de error (`400`, `401`, `403`, `404`, `409`, `422`, `500`, `503`) devuelve `Content-Type: application/problem+json` usando `org.springframework.http.ProblemDetail` con propiedades estándar (`type`, `title`, `status`, `detail`, `instance`) más extensiones estructuradas (`timestamp`, `errors` por campo en fallos de `@Valid`). Jamás se exponen trazas internas ni nombres de tablas SQL al cliente.
4. **Paginación Segura `PagedResponse<T>`:**
   - Ningún listado abierto devuelve `List<T>` sin límite.
   - Se impone `page >= 1` y `1 <= pageSize <= 50` (`MAX_PAGE_SIZE = 50`), devolviendo `PagedResponse<T>(items, total, page, pageSize, totalPages)`.
5. **Filtro NSFW (+18) Obligatorio en el Servidor:**
   - Las consultas de listado (`GET /api/v1/works`, `GET /api/v1/works/featured`) excluyen en SQL `is_nsfw = true` por defecto (`WHERE status = 'PUBLISHED' AND format = 'AUDIOBOOK' AND (:includeNsfw = true OR is_nsfw = false)`), habilitando `includeNsfw = true` únicamente según la siguiente regla estricta de precedencia:
     - **Usuarios autenticados (con JWT):** prevalece **exclusivamente** `users.age_verified_at IS NOT NULL` persistido en base de datos; cualquier cabecera `X-Age-Verified` enviada en la petición HTTP se ignora.
     - **Visitantes no registrados (anónimos):** la cabecera `X-Age-Verified: true` aplica **únicamente** como confirmación temporal de sesión para visitantes sin cuenta iniciada.
   - El acceso directo por ID (`GET /api/v1/works/{id}` o `GET /api/v1/chapters/{id}/stream`) a una obra con `is_nsfw = true` sin verificación +18 activa es rechazado en el servidor con `403 Forbidden` (`ProblemDetail` tipo `https://audionovelas.hero/problems/age-verification-required`).
6. **Multimedia 100% por URLs Prefirmadas S3 (`PUT` / `GET Byte-Range`):**
   - Subidas mediante URL prefirmada `PUT` con `Content-Type` y `Content-Length` firmados (TTL corto: 15 min).
   - Reproducción mediante URL prefirmada `GET` (TTL: 120 min) consumida directamente por el elemento `<audio>` del navegador, aprovechando el soporte nativo `Accept-Ranges: bytes` / `206 Partial Content` de SeaweedFS S3 y Cloudflare R2.
7. **Aislamiento de Puertos y Compatibilidad S3 Agnóstica:**
   - SeaweedFS expone exclusivamente `8333:8333` al host.
   - Prohibido cualquier acoplamiento a APIs propietarias de SeaweedFS o MinIO; solo operaciones estándar S3 vía AWS SDK v2 para garantizar portabilidad inmediata a Cloudflare R2.

---

## 5. Flujos Críticos y Migración a Cloudflare R2

### 5.1 Flujo de Subida Directa de Audio (`PUT` Prefirmado)

```mermaid
sequenceDiagram
    autonumber
    actor Admin as Admin (Front_end :3000)
    participant API as Spring Boot (:8080)
    participant DB as PostgreSQL 16 (:5432)
    participant S3 as SeaweedFS (:8333) / R2

    Admin->>API: POST /api/v1/media/presigned-upload (filename, contentType, sizeBytes, purpose)
    API->>API: Validar rol ADMIN, MIME permitido (audio/mpeg, etc.) y límite tamaño
    API->>DB: INSERT media_assets (status = 'PENDING', object_key)
    API->>API: S3Presigner.presignPutObject (TTL 15m, Content-Type firmado)
    API-->>Admin: 201 Created { assetId, objectKey, uploadUrl, expiresAt }
    Admin->>S3: HTTP PUT uploadUrl (Bytes binarios directos del archivo)
    S3-->>Admin: 200 OK (ETag)
    Admin->>API: POST /api/v1/media/{assetId}/confirm
    API->>S3: S3Client.headObject(bucket, objectKey)
    S3-->>API: Metadatos reales (Content-Length, Content-Type)
    API->>DB: UPDATE media_assets SET status = 'READY', confirmed_at = NOW()
    API-->>Admin: 200 OK { assetId, objectKey, status: "READY" }
```

### 5.2 Flujo de Streaming `Byte-Range` y Guardado de Progreso (Cada 30s)

```mermaid
sequenceDiagram
    autonumber
    actor User as Oyente (Front_end :3000)
    participant API as Spring Boot (:8080)
    participant RD as Redis 7 (:6379)
    participant DB as PostgreSQL 16 (:5432)
    participant S3 as SeaweedFS (:8333) / R2

    User->>API: GET /api/v1/chapters/{chapterId}/stream
    API->>DB: Consultar capítulo + obra (verificar status=PUBLISHED y regla NSFW +18)
    API->>API: S3Presigner.presignGetObject (TTL 120m)
    API-->>User: 200 OK { streamUrl, expiresAt, durationSec, mimeType }
    User->>S3: GET streamUrl (Header: Range: bytes=0-)
    S3-->>User: 206 Partial Content (Content-Range, stream de audio directo)
    loop Cada 30s de reproducción / Pausa / Fin de capítulo
        User->>API: PUT /api/v1/playback/progress/{chapterId} (positionSec, completed, reason)
        API->>RD: SET playback:progress:{userId}:{chapterId} (TTL 24h)
        API->>DB: UPSERT playback_progress (ON CONFLICT DO UPDATE)
        API-->>User: 200 OK PlaybackProgressResponse
    end
```

### 5.3 Estrategia de Migración Zero-Code: SeaweedFS (Local) → Cloudflare R2 (Producción)

El módulo `media` configura `S3Client` y `S3Presigner` exclusivamente a través de `@ConfigurationProperties(prefix = "app.storage.s3")`:

| Propiedad / Variable de Entorno | Valor Desarrollo (SeaweedFS) | Valor Producción (Cloudflare R2) |
| :--- | :--- | :--- |
| `S3_ENDPOINT` | `http://localhost:8333` | `https://<ACCOUNT_ID>.r2.cloudflarestorage.com` |
| `S3_REGION` | `us-east-1` | `auto` |
| `S3_PATH_STYLE_ACCESS` | `true` | `false` (o `true`, R2 soporta virtual-hosted y path-style) |
| `S3_ACCESS_KEY` | Credencial local `.env` | Token API R2 (Read & Write) |
| `S3_SECRET_KEY` | Secreto local `.env` | Secret Access Key R2 |
| `S3_BUCKET_AUDIO` | `audionovelas-audio` | `audionovelas-prod-audio` |
| `S3_BUCKET_COVERS` | `audionovelas-covers` | `audionovelas-prod-covers` |

---

## 6. Modelo de Datos PostgreSQL 16 (Entidades JPA en V1) y Claves Redis

### 6.1 Diagrama Entidad-Relación (PostgreSQL 16)

```mermaid
erDiagram
    USERS ||--o{ AUTHOR_FOLLOWS : "sigue"
    USERS ||--o{ PLAYBACK_PROGRESS : "registra"
    USERS ||--o{ MEDIA_ASSETS : "sube"
    USERS ||--o{ MODERATION_REPORTS : "reporta"
    AUTHORS ||--o{ WORKS : "escribe"
    AUTHORS ||--o{ AUTHOR_FOLLOWS : "tiene seguidores"
    WORKS ||--|{ CHAPTERS : "contiene"
    WORKS ||--o{ PLAYBACK_PROGRESS : "asocia"
    WORKS ||--o{ MODERATION_REPORTS : "recibe"
    CHAPTERS ||--o{ PLAYBACK_PROGRESS : "posiciona"

    USERS {
        uuid id PK
        varchar username UK
        varchar email UK "Nullable, unique si no es nulo"
        varchar display_name
        varchar password_hash
        varchar role "ADMIN | MODERATOR | USER"
        timestamptz age_verified_at
        boolean is_active
        timestamptz created_at
    }
    AUTHORS {
        uuid id PK
        varchar slug UK
        varchar name
        text bio
        varchar location
        int followers_count
    }
    WORKS {
        uuid id PK
        varchar slug UK
        varchar title
        uuid author_id FK
        varchar format "AUDIOBOOK (V1) | NOVEL (V2) | COMIC (V2)"
        varchar genre "TERROR | SCIFI | SUSPENSO | FANTASIA | COMEDIA"
        varchar short_synopsis
        text full_synopsis
        varchar narrator
        varchar cover_object_key
        varchar hero_object_key
        varchar cover_variant
        boolean is_nsfw
        varchar featured_slot "WEEK | DAY | NULL"
        varchar status "DRAFT | PUBLISHED | SUSPENDED"
        numeric rating_avg
        int rating_count
        bigint views_count
        timestamptz published_at
    }
    CHAPTERS {
        uuid id PK
        uuid work_id FK
        int chapter_order
        varchar title
        varchar summary
        int duration_sec
        varchar audio_object_key
        varchar audio_mime_type
        bigint audio_size_bytes
        boolean is_published
    }
    MEDIA_ASSETS {
        uuid id PK
        varchar object_key UK
        varchar bucket_name
        varchar purpose "CHAPTER_AUDIO | WORK_COVER | WORK_HERO"
        varchar content_type
        bigint size_bytes
        varchar status "PENDING | READY | DELETED"
        uuid uploaded_by FK
    }
    PLAYBACK_PROGRESS {
        uuid id PK
        uuid user_id FK
        uuid work_id FK
        uuid chapter_id FK
        int position_sec
        int duration_sec
        boolean completed
        timestamptz updated_at
    }
    MODERATION_REPORTS {
        uuid id PK
        uuid reporter_id FK
        uuid work_id FK
        uuid chapter_id FK
        varchar reason
        varchar status "OPEN | RESOLVED | DISMISSED"
        timestamptz created_at
    }
```

### 6.2 Decisiones de Mapeo JPA para `ddl-auto=update` (V1) y Transición Pre-Producción a Flyway

- **Gestión de esquema en V1 (sin SQL manual):** Las tablas, claves foráneas, `uniqueConstraints` e `@Index` se declaran directamente en las entidades `@Entity` dentro de los paquetes `domain/` de cada módulo. Hibernate 7 (`spring.jpa.hibernate.ddl-auto=update`, con `open-in-view=false`) crea y actualiza el esquema automáticamente en PostgreSQL 16 al arrancar.
- **Campo opcional `email` en `User`:** `@Column(name = "email", length = 255, nullable = true)` respaldado por `@UniqueConstraint(name = "uq_users_email", columnNames = "email")`. Es opcional (`nullable`) y único cuando no es nulo (comportamiento estándar `UNIQUE` de PostgreSQL), permitiendo incorporar recuperación de contraseña y verificación por correo más adelante sin alterar el login actual por `username`.
- **Tipos `VARCHAR` con `@Enumerated(EnumType.STRING)` en lugar de `ENUM` nativo de Postgres:** Permite agregar nuevos formatos (`NOVEL`, `COMIC`) o géneros en Fase V2 sin bloqueos de tipo en la base de datos.
- **Mapeo exacto de columnas en entidades JPA:**
  - `UUID` ↔ `java.util.UUID`
  - `TIMESTAMPTZ` ↔ `java.time.Instant`
  - `TEXT` ↔ `String` anotado con `@Column(columnDefinition = "TEXT")`
  - `NUMERIC(3,2)` ↔ `java.math.BigDecimal` con `@Column(precision = 3, scale = 2)`
- **Índices estratégicos declarados vía `@Table(indexes = ..., uniqueConstraints = ...)`:**
  - `idx_works_catalog_filter` sobre `(status, format, is_nsfw, genre)` para filtrado instantáneo del catálogo.
  - `idx_works_popular` sobre `(views_count)`, `idx_works_recent` sobre `(published_at)` e `idx_works_rating` sobre `(rating_avg, rating_count)`.
  - Índice/constraint sobre `featured_slot` (en el hardening Flyway pre-producción se añadirá índice único parcial `WHERE featured_slot IS NOT NULL`).
  - Restricción única `(work_id, chapter_order)` en `chapters` y `(user_id, chapter_id)` en `playback_progress`.

> [!NOTE]
> **Hardening Pre-Producción (Flyway + `validate`):** Antes de desplegar a producción se congelará el DDL generado por Hibernate en `db/migration/V1__init_schema.sql` (incluyendo restricciones `CHECK` e índice único parcial `uq_works_featured_slot`), se incorporarán `spring-boot-starter-flyway` y `org.flywaydb:flyway-database-postgresql`, y se cambiará `spring.jpa.hibernate.ddl-auto` de `update` a `validate`.

### 6.3 Espacios de Claves (Keyspaces) en Redis 7

| Patrón de Clave | Estructura | TTL | Uso |
| :--- | :--- | :---: | :--- |
| `auth:denylist:{jti}` | `String ("1")` | Restante del JWT | Revocación inmediata de tokens tras `POST /api/v1/auth/logout`. |
| `catalog:featured:{nsfwFlag}` | `JSON` | `10 min` | Caché de obras destacadas (`week`/`day`) separada por visibilidad NSFW. |
| `playback:progress:{userId}:{chapterId}` | `Hash / JSON` | `24 h` | Lectura/escritura ultrarrápida de posición en latidos de 30s. |
| `ratelimit:auth:{ip}` | `Counter` | `1 min` | Protección contra fuerza bruta en `/api/v1/auth/login`. |

---

## 7. Plan de Ejecución — Etapa 2 (Infraestructura + Esqueleto Backend)

Las siguientes 4 subtareas atómicas están diseñadas en orden estricto de dependencias para ser delegadas a los agentes de programación (**Neon** / **Helium**):

### Tarea A — Infraestructura Local (`docker-compose.yml` y `.env.example` en la raíz)
- **Ubicación:** Raíz `AudioNovelas_Hero/` (`docker-compose.yml`, `.env.example`).
- **Especificación:**
  1. Servicio `postgres` (`postgres:16-alpine`), puerto `5432:5432`, volumen `postgres_data`, `healthcheck` con `pg_isready`.
  2. Servicio `redis` (`redis:7-alpine`), puerto `6379:6379`, `--appendonly yes --requirepass ${REDIS_PASSWORD}`, volumen `redis_data`, `healthcheck` con `redis-cli`.
  3. Servicio `seaweedfs` (`chrislusf/seaweedfs:latest`, **prohibido MinIO**):
     - **Puertos al host:** Exclusivamente `"${S3_PORT:-8333}:8333"`. **Jamás publicar `8080`, `8888` ni `9333` al host.**
     - Generar `/tmp/s3.json` al arranque desde `${S3_ACCESS_KEY}` y `${S3_SECRET_KEY}` para no versionar secretos estáticos y lanzar `weed server -dir=/data -s3 -s3.port=8333 -s3.config=/tmp/s3.json -s3.allowedOrigins=${CORS_ALLOWED_ORIGINS:-http://localhost:3000} -ip.bind=0.0.0.0`.
     - Volumen persistente `seaweedfs_data:/data` y `healthcheck` sobre el puerto `8333`.
  4. `.env.example` documentando todas las variables de PostgreSQL, Redis, SeaweedFS / Cloudflare R2, CORS (`http://localhost:3000`), puerto `8080` y JWT.
- **Verificación:** `docker compose config` válido; contenedores en estado `healthy`; puerto `8080` libre en el host.

### Tarea B — Proyecto Maven Spring Boot 4.2 en `Back_end/` + `application.yml` + Entidades JPA Base
- **Ubicación:** `Back_end/` (respetando mayúscula exacta).
- **Especificación:**
  1. Incluir Maven Wrapper funcional (`Back_end/mvnw`, `Back_end/mvnw.cmd`, `Back_end/.mvn/wrapper/maven-wrapper.properties`) ya que los entornos limpios y Windows local pueden no tener `mvn` global.
  2. `Back_end/pom.xml` con `spring-boot-starter-parent` `4.2.1` (`4.2.x`), `<java.version>25</java.version>`, y starters modulares de Spring Boot 4 (**sin Flyway en V1**):
     - `spring-boot-starter-webmvc` (nota: reemplaza al antiguo `spring-boot-starter-web` en Spring Boot 4)
     - `spring-boot-starter-data-jpa`
     - `spring-boot-starter-data-redis`
     - `spring-boot-starter-validation`
     - `spring-boot-starter-security`
     - `spring-boot-starter-actuator`
     - `org.postgresql:postgresql`
     - AWS SDK v2 BOM + `software.amazon.awssdk:s3`
     - Test starters Spring Boot 4: `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`, `spring-security-test`.
  3. Crear `AudionovelasHeroApplication.java` y el esqueleto de paquetes de los 7 módulos (`common`, `auth`, `catalog`, `chapters`, `media`, `playback`, `moderation`).
  4. Configurar `Back_end/src/main/resources/application.yml` con `spring.jpa.hibernate.ddl-auto: update`, `spring.jpa.open-in-view: false`, Redis, propiedades S3 y `spring.mvc.problemdetails.enabled: true`.
  5. Crear directamente las entidades JPA (`@Entity`) base en los paquetes `domain/` de cada módulo (`BaseEntity` en `common/persistence`, `User` con `email` nullable único en `auth/domain`, `Author`, `AuthorFollow` y `Work` en `catalog/domain`, `Chapter` en `chapters/domain`, `MediaAsset` en `media/domain`, `PlaybackProgress` en `playback/domain`, `ModerationReport` en `moderation/domain`) con sus índices y restricciones únicas para que Hibernate cree el esquema automáticamente en PostgreSQL al arrancar.
- **Verificación:** `./mvnw clean compile` exitoso con Java 25; arranque limpio generando las 8 tablas en PostgreSQL 16 con `ddl-auto=update`.

### Tarea C — `GlobalExceptionHandler` (RFC 7807), CORS (`http://localhost:3000`), `PagedResponse<T>` y `GET /api/v1/health`
- **Ubicación:** `Back_end/src/main/java/com/audionovelashero/api/common/`.
- **Especificación:**
  1. `PagedResponse<T>` como Java Record `(List<T> items, long total, int page, int pageSize, int totalPages)` + helper de paginación segura 1-indexed (`MAX_PAGE_SIZE = 50`).
  2. Jerarquía base de excepciones de dominio + `GlobalExceptionHandler` (`@RestControllerAdvice`) que emite `ProblemDetail` (RFC 7807) consistente con `timestamp` y detalle de errores de validación por campo.
  3. Configuración CORS (`CorsConfigurationSource`) integrada con `SecurityFilterChain` stateless permitiendo `http://localhost:3000`, métodos REST, cabeceras `Authorization`, `Content-Type`, `X-Age-Verified`, `Range` y credenciales.
  4. Endpoint `GET /api/v1/health` (`HealthController` delgado -> `HealthService`) que ejecuta verificación activa en tiempo real contra PostgreSQL (`SELECT 1`) y Redis (`PING`), respondiendo `200 OK` cuando ambos están `UP` o `503 Service Unavailable` si alguno falla.
- **Verificación:** Respuesta `200 OK` en `GET /api/v1/health`, preflight CORS válido para `Origin: http://localhost:3000` y respuestas `application/problem+json` ante errores.

### Tarea D — Integración Continua `.github/workflows/backend-ci.yml` + Prueba Básica de Contexto
- **Ubicación:** `.github/workflows/backend-ci.yml` y `Back_end/src/test/java/com/audionovelashero/api/`.
- **Especificación:**
  1. Workflow `.github/workflows/backend-ci.yml` disparado en `push` y `pull_request` sobre rutas `Back_end/**` y `.github/workflows/backend-ci.yml` (respetando mayúscula exacta `Back_end`).
  2. Declarar `services:` reales en GitHub Actions (`postgres:16-alpine` y `redis:7-alpine` con `healthcheck`) para validar la creación automática del esquema con Hibernate `ddl-auto=update` sobre PostgreSQL 16 real + Redis 7 sin falsos positivos de bases en memoria.
  3. Configurar `actions/setup-java@v4` (`temurin`, `java-version: '25'`, caché Maven apuntando a `Back_end/pom.xml`) y ejecutar `./mvnw -B verify` con `working-directory: Back_end`.
  4. Implementar tests en `Back_end/src/test/` que levanten el contexto completo de Spring Boot 4.2, comprueben `GET /api/v1/health` (`200 OK` con Postgres y Redis `UP`), cabeceras CORS para `http://localhost:3000`, contrato `PagedResponse<T>` y formato `ProblemDetail` RFC 7807.
- **Verificación:** `./mvnw -B verify` en verde al 100%.

---

## 8. Hoja de Ruta Posterior (Etapas 3 y 4 — Referencia)

- **Etapa 3 (Módulos de Dominio V1):** Implementación progresiva de `auth` (JWT + cuenta `admin` + verificación +18), `media` (AWS SDK v2 + inicializador de buckets `audionovelas-audio` y `audionovelas-covers` en SeaweedFS), `catalog` + `chapters` (CRUD audiolibros, destacados, follows, filtro NSFW SQL), `playback` (sincronización cada 30s) y `moderation` (reportes y suspensión).
- **Etapa 4 (Conexión `Front_end/` ↔ `Back_end/`):** Sustitución de `mockApi.ts` por cliente HTTP real contra `http://localhost:8080/api/v1`, adaptación de `audioEngine.ts` / `AudioContext.tsx` a streaming `<audio>` con URLs prefirmadas `Byte-Range`, y ocultación/etiquetado limpio de controles exclusivos de Fase V2 (novelas y pasarela Plus).
