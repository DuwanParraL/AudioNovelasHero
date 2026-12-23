// Capa de servicios simulada para Audionovelas Hero.
// Diseñada con contratos claros para facilitar la futura migración a una API REST real.

export type WorkFormat = 'audiobook' | 'novel';
export type WorkGenre = 'terror' | 'scifi' | 'suspenso' | 'fantasia' | 'comedia';
export type SortOption = 'popular' | 'recent' | 'rating';
export type FeaturedSlot = 'week' | 'day';
export type UserRole = 'admin' | 'user';

export interface UserProfile {
  id: string;
  username: string;
  displayName: string;
  role: UserRole;
  createdAt: string;
}

export interface AuthSession {
  user: UserProfile;
  token: string;
}

export interface LoginInput {
  username: string;
  password: string;
}

export interface RegisterInput {
  username: string;
  displayName: string;
  password: string;
}

export interface AuthorProfile {
  id: string;
  name: string;
  bio: string;
  followersCount: number;
  location: string;
}

export interface Chapter {
  id: string;
  workId: string;
  order: number;
  title: string;
  durationSec: number; // Para novelas representa tiempo estimado de lectura en segundos
  isPremium: boolean;
  summary: string;
  audioProfile?: WorkGenre;
  novelParagraphs?: string[];
}

export interface ChapterInput {
  id?: string;
  title: string;
  durationMin: number;
  isPremium: boolean;
  summary: string;
  novelText?: string;
}

export type CoverVariant =
  | 'pension-eclipse'
  | 'archivo-susurros'
  | 'manual-fantasmas'
  | 'sangre-terciopelo'
  | 'custom-amber'
  | 'custom-crimson'
  | 'custom-slate';

export interface Work {
  id: string;
  title: string;
  author: AuthorProfile;
  format: WorkFormat;
  genre: WorkGenre;
  shortSynopsis: string;
  fullSynopsis: string;
  rating: number;
  ratingCount: number;
  views: number;
  isNsfw: boolean;
  featured?: FeaturedSlot;
  publishedAt: string; // ISO date
  coverUrl?: string;
  heroUrl?: string;
  coverVariant?: CoverVariant;
  narrator?: string;
  chapters: Chapter[];
  isUserCreated?: boolean;
}

export interface PlaybackProgress {
  workId: string;
  chapterId: string;
  positionSec: number;
  durationSec: number;
  updatedAt: string;
  completed: boolean;
}

export interface PagedResponse<T> {
  items: T[];
  total: number;
  page: number;
  pageSize: number;
  totalPages: number;
}

export interface WorkFilters {
  query?: string;
  format?: WorkFormat | 'all';
  genre?: WorkGenre | 'all';
  sort?: SortOption;
  page?: number;
  pageSize?: number;
}

export interface CreateWorkInput {
  title: string;
  authorName: string;
  format: WorkFormat;
  genre: WorkGenre;
  shortSynopsis: string;
  fullSynopsis: string;
  isNsfw: boolean;
  firstChapterTitle: string;
  firstChapterDurationMin: number;
  firstChapterText?: string;
}

export interface UpdateWorkInput {
  id: string;
  title: string;
  authorName: string;
  format: WorkFormat;
  genre: WorkGenre;
  shortSynopsis: string;
  fullSynopsis: string;
  isNsfw: boolean;
  chapters: ChapterInput[];
}

export const FORMAT_LABELS: Record<WorkFormat, string> = {
  audiobook: 'Audiolibro',
  novel: 'Novela',
};

export const GENRE_LABELS: Record<WorkGenre, string> = {
  terror: 'Terror',
  scifi: 'Sci-Fi',
  suspenso: 'Suspenso',
  fantasia: 'Fantasía',
  comedia: 'Comedia',
};

export const SORT_LABELS: Record<SortOption, string> = {
  popular: 'Populares',
  recent: 'Recientes',
  rating: 'Mejor calificados',
};

// --- Autenticación simulada con roles (admin único y usuarios estándar) ---
interface StoredAccount extends UserProfile {
  passwordHash: string;
}

const AUTH_SALT = 'audionovelas-hero-salt:';
const ADMIN_USERNAME = 'admin';
// Resumen SHA-256 con sal de la contraseña inicial de la cuenta única de administrador
const ADMIN_PASSWORD_HASH = '42f451abdfb265d08c188a1f500b9e907ec1e2c67005e9bd9b04697317905bf6';

async function hashPassword(password: string): Promise<string> {
  const data = new TextEncoder().encode(`${AUTH_SALT}${password}`);
  const buffer = await crypto.subtle.digest('SHA-256', data);
  return Array.from(new Uint8Array(buffer))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

let accountsStore: StoredAccount[] = [
  {
    id: 'usr-admin-unique',
    username: ADMIN_USERNAME,
    displayName: 'Administrador',
    role: 'admin',
    createdAt: '2026-01-01T00:00:00Z',
    passwordHash: ADMIN_PASSWORD_HASH,
  },
];

let activeSessions = new Map<string, UserProfile>();

function createSessionToken(): string {
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

function toPublicProfile(account: StoredAccount): UserProfile {
  return {
    id: account.id,
    username: account.username,
    displayName: account.displayName,
    role: account.role,
    createdAt: account.createdAt,
  };
}

function assertAdminSession(session: AuthSession | null): void {
  if (!session) {
    throw new Error('Debes iniciar sesión como administrador para realizar esta acción.');
  }
  const verified = activeSessions.get(session.token);
  if (!verified || verified.role !== 'admin') {
    throw new Error('Solo la cuenta de administrador puede subir o editar novelas.');
  }
}

export async function loginApi(input: LoginInput): Promise<AuthSession> {
  await delay(180);
  const username = input.username.trim().toLowerCase();
  const password = input.password;

  if (!username || !password) {
    throw new Error('Ingresa tu nombre de usuario y contraseña.');
  }

  const account = accountsStore.find((acc) => acc.username.toLowerCase() === username);
  if (!account) {
    throw new Error('Usuario o contraseña incorrectos.');
  }

  const candidateHash = await hashPassword(password);
  if (candidateHash !== account.passwordHash) {
    throw new Error('Usuario o contraseña incorrectos.');
  }

  const profile = toPublicProfile(account);
  const token = createSessionToken();
  activeSessions.set(token, profile);
  return { user: profile, token };
}

export async function registerApi(input: RegisterInput): Promise<AuthSession> {
  await delay(200);
  const username = input.username.trim().toLowerCase();
  const displayName = input.displayName.trim() || input.username.trim();
  const password = input.password;

  if (!/^[a-z0-9_.-]{3,24}$/.test(username)) {
    throw new Error(
      'El usuario debe tener entre 3 y 24 caracteres (solo letras, números, puntos o guiones).'
    );
  }
  if (password.length < 4) {
    throw new Error('La contraseña debe tener al menos 4 caracteres.');
  }
  if (username === ADMIN_USERNAME) {
    throw new Error('El nombre de usuario "admin" está reservado para la cuenta única de administrador.');
  }
  if (accountsStore.some((acc) => acc.username.toLowerCase() === username)) {
    throw new Error('Ese nombre de usuario ya está registrado. Elige otro.');
  }

  const passwordHash = await hashPassword(password);
  // Todos los perfiles creados se asignan estrictamente como 'user'
  const newAccount: StoredAccount = {
    id: `usr-${Date.now()}`,
    username,
    displayName,
    role: 'user',
    createdAt: new Date().toISOString(),
    passwordHash,
  };

  accountsStore = [...accountsStore, newAccount];

  const profile = toPublicProfile(newAccount);
  const token = createSessionToken();
  activeSessions.set(token, profile);
  return { user: profile, token };
}

export async function logoutApi(token?: string): Promise<void> {
  await delay(60);
  if (token) {
    activeSessions.delete(token);
  }
}

// Catálogo inicial con 8 obras ficticias originales en español (4 audiolibros y 4 novelas)
let worksStore: Work[] = [
  {
    id: 'work-estacion-silencio',
    title: 'La Estación del Silencio',
    author: {
      id: 'auth-valeria-montes',
      name: 'Valeria Montes',
      bio: 'Guionista sonora y dramaturga especializada en horror atmosférico de montaña.',
      followersCount: 18420,
      location: 'Valdivia, Chile',
    },
    format: 'audiobook',
    genre: 'terror',
    featured: 'week',
    narrator: 'Elenco completo · 6 voces en audio binaural',
    shortSynopsis:
      'En una torre meteorológica clausurada desde 1994, una técnica nocturna empieza a recibir grabaciones con su propia voz advirtiéndole que no baje la escalera.',
    fullSynopsis:
      'Cuando Elena acepta cubrir el turno de invierno en la antigua estación de radio de Cerro Negro, cree que el mayor peligro será la tormenta eléctrica. Sin embargo, al tercer día el transmisor analógico despierta solo cada madrugada a las 03:17. Al otro lado de la estática se escucha la voz de personas que aún no han subido a la montaña… incluida la suya, suplicándole que apague el farol antes de que el bosque aprenda a imitarla.',
    rating: 4.9,
    ratingCount: 3180,
    views: 142600,
    isNsfw: false,
    publishedAt: '2026-11-28',
    heroUrl: '/src/assets/images/hero_estacion_silencio_1798044105968.jpg',
    coverUrl: '/src/assets/images/cover_estacion_silencio_1798044107548.jpg',
    chapters: [
      {
        id: 'ch-es-1',
        workId: 'work-estacion-silencio',
        order: 1,
        title: 'Frecuencia 03:17',
        durationSec: 1455,
        isPremium: false,
        audioProfile: 'terror',
        summary: 'Elena enciende el viejo generador diésel y descubre un carrete de cinta magnética aún tibio.',
      },
      {
        id: 'ch-es-2',
        workId: 'work-estacion-silencio',
        order: 2,
        title: 'La escotilla del norte',
        durationSec: 1690,
        isPremium: false,
        audioProfile: 'terror',
        summary: 'La tormenta corta el cable telefónico y los primeros golpes resuenan desde abajo.',
      },
      {
        id: 'ch-es-3',
        workId: 'work-estacion-silencio',
        order: 3,
        title: 'El operador que no volvió',
        durationSec: 1840,
        isPremium: true,
        audioProfile: 'terror',
        summary: 'Un diario de guardia revela que los turnos anteriores nunca estuvieron solos en la torre.',
      },
      {
        id: 'ch-es-4',
        workId: 'work-estacion-silencio',
        order: 4,
        title: 'Voces en la escarcha',
        durationSec: 2015,
        isPremium: true,
        audioProfile: 'terror',
        summary: 'El transmisor reproduce la conversación exacta que Elena está a punto de tener.',
      },
      {
        id: 'ch-es-5',
        workId: 'work-estacion-silencio',
        order: 5,
        title: 'Última señal antes del alba',
        durationSec: 2280,
        isPremium: true,
        audioProfile: 'terror',
        summary: 'Con el combustible agotándose, Elena debe decidir si destruye la antena o responde.',
      },
    ],
  },
  {
    id: 'work-orbita-ceniza',
    title: 'Órbita de Ceniza',
    author: {
      id: 'auth-martin-salazar',
      name: 'Martín Salazar',
      bio: 'Ingeniero acústico y autor de ciencia ficción intimista ambientada en misiones de frontera.',
      followersCount: 15290,
      location: 'Ciudad de México',
    },
    format: 'audiobook',
    genre: 'scifi',
    featured: 'day',
    narrator: 'Sofía Herrero y Diego Carvajal',
    shortSynopsis:
      'La única botánica de un invernadero orbital dañado descubre que las semillas rescatadas de la Tierra crecen más rápido cada vez que recuerda un nombre prohibido.',
    fullSynopsis:
      'Sobre un planeta envuelto en ceniza permanente gira la estación botánica Helicona-4. Su tripulación original evacuó hace ocho meses dejando atrás a Nara y a un archivista sintético averiado que confunde los recuerdos con coordenadas estelares. Mientras las cúpulas de vidrio pierden presión lentamente, ambos deben reconstruir qué ocurrió en la superficie y por qué alguien saboteó el último mensaje de rescate.',
    rating: 4.8,
    ratingCount: 2490,
    views: 118900,
    isNsfw: false,
    publishedAt: '2026-12-08',
    heroUrl: '/src/assets/images/hero_orbita_ceniza_1798044106877.jpg',
    coverUrl: '/src/assets/images/cover_orbita_ceniza_1798044108503.jpg',
    chapters: [
      {
        id: 'ch-oc-1',
        workId: 'work-orbita-ceniza',
        order: 1,
        title: 'Polen en gravedad cero',
        durationSec: 1320,
        isPremium: false,
        audioProfile: 'scifi',
        summary: 'Nara detecta una fuga térmica en la cúpula B y un brote imposible en el suelo estéril.',
      },
      {
        id: 'ch-oc-2',
        workId: 'work-orbita-ceniza',
        order: 2,
        title: 'Memoria de latón',
        durationSec: 1545,
        isPremium: false,
        audioProfile: 'scifi',
        summary: 'El sintético reproduce una llamada cifrada con música de piano de hace cuarenta años.',
      },
      {
        id: 'ch-oc-3',
        workId: 'work-orbita-ceniza',
        order: 3,
        title: 'El eclipse de las doce horas',
        durationSec: 1710,
        isPremium: true,
        audioProfile: 'scifi',
        summary: 'Sin luz solar, la estación despierta protocolos de cultivo que Nara jamás autorizó.',
      },
      {
        id: 'ch-oc-4',
        workId: 'work-orbita-ceniza',
        order: 4,
        title: 'Descenso hacia el ocre',
        durationSec: 1960,
        isPremium: true,
        audioProfile: 'scifi',
        summary: 'Una cápsula fantasma solicita permiso de acople utilizando la firma biológica de Nara.',
      },
    ],
  },
  {
    id: 'work-ultimo-cartografo',
    title: 'El Último Cartógrafo de Sombras',
    author: {
      id: 'auth-clara-mendizabal',
      name: 'Clara Mendizábal',
      bio: 'Novelista de fantasía oscura y bibliotecaria apasionada por los mapas antiguos.',
      followersCount: 12040,
      location: 'Sevilla, España',
    },
    format: 'novel',
    genre: 'fantasia',
    shortSynopsis:
      'En una ciudad inundada donde las calles cambian de lugar cada luna nueva, un aprendiz dibuja el único mapa capaz de encontrar puertas que no quieren ser abiertas.',
    fullSynopsis:
      'Bajo los canales negros de Vaelor duerme la Biblioteca Sumergida, cuyos anaqueles guardan mapas de reinos que nunca existieron o que fueron borrados de la historia. Bruno, un aprendiz con dedos siempre manchados de tinta de hierro, hereda el astrolabio de su maestro desaparecido. Cada trazo correcto le devuelve un recuerdo de la ciudad seca; cada error hunde un barrio entero bajo el agua templada de las velas.',
    rating: 4.7,
    ratingCount: 1820,
    views: 94300,
    isNsfw: false,
    publishedAt: '2026-11-12',
    coverUrl: '/src/assets/images/cover_ultimo_cartografo_1798044109712.jpg',
    chapters: [
      {
        id: 'ch-uc-1',
        workId: 'work-ultimo-cartografo',
        order: 1,
        title: 'La tinta que recuerda',
        durationSec: 960,
        isPremium: false,
        audioProfile: 'fantasia',
        summary: 'Bruno desciende por primera vez al arco inundado cuando las mareas retroceden al anochecer.',
        novelParagraphs: [
          'Las velas de la Biblioteca Sumergida no se apagaban con la humedad, pero sí inclinaban sus llamas hacia quien les mentía. Bruno lo descubrió la noche en que tuvo que jurar ante el guardián de piedra que no llevaba plumas robadas en el bolsillo.',
          'El agua le llegaba hasta los tobillos y olía a cedro mojado, ceniza y hierro dulce. Sobre la superficie flotaban pliegos de pergamino intactos, cuyos trazos dorados seguían moviéndose como si los ríos dibujados todavía buscaran una salida hacia el mar.',
          '—No traces primero la muralla —le había escrito su maestro en el margen del último cuaderno—. Dibuja lo que la ciudad teme perder. Solo entonces las escaleras se detienen.',
          'Bruno sacó el astrolabio de bronce que pesaba más que su propia mano. Al girarlo contra la luz ámbar del arco, tres líneas finas surgieron en el aire entre los estantes hundidos: un pasillo que no figuraba en ningún plano oficial, una puerta sin cerradura y el nombre de su hermano escrito en tinta fresca.',
          'Mientras se acercaba, escuchó detrás del muro el rumor acompasado de unas prensas de imprenta. Alguien llevaba décadas imprimiendo mapas de una Vaelor que aún ardía al sol del mediodía.',
        ],
      },
      {
        id: 'ch-uc-2',
        workId: 'work-ultimo-cartografo',
        order: 2,
        title: 'El callejón de las siete linternas',
        durationSec: 1140,
        isPremium: false,
        audioProfile: 'fantasia',
        summary: 'Una mercader de brújulas le exige un precio imposible por cruzar el puente móvil.',
        novelParagraphs: [
          'Al emerger por el sótano del antiguo mercado, el cielo de Vaelor conservaba ese tono de cobre oxidado que anunciaba marea alta. Las barcas esperaban en silencio bajo siete linternas encendidas, cada una con un color ligeramente distinto de ámbar.',
          'La mercader se llamaba Inés y jamás tocaba el papel con las manos desnudas. Usaba guantes de cuero fino remendados con hilo de plata y sonreía solo cuando alguien pronunciaba un nombre equivocado.',
          '—Tu maestro vino aquí antes de desaparecer —dijo mientras pesaba un frasco de tinta negra—. Pagó con un recuerdo entero. ¿Tú qué traes para el peaje?',
          'Bruno apretó el cuaderno contra el pecho. Sabía que un cartógrafo sin memoria era apenas un dibujante de líneas muertas, pero al mirar el reflejo de las linternas en el canal entendió que la puerta del arco no esperaría al amanecer.',
        ],
      },
      {
        id: 'ch-uc-3',
        workId: 'work-ultimo-cartografo',
        order: 3,
        title: 'Cartografía del olvido',
        durationSec: 1380,
        isPremium: true,
        audioProfile: 'fantasia',
        summary: 'El verdadero origen del hundimiento de Vaelor emerge entre las páginas selladas.',
        novelParagraphs: [
          'El salón superior de la biblioteca estaba seco, iluminado por un óculo circular por el que no se veía la luna sino el envés de un océano suspendido. Allí descansaba el Gran Mapa de las Mareas, tejido sobre lino oscuro.',
          'Bruno comprendió entonces que la ciudad no había sido devorada por el río: sus fundadores la sumergieron voluntariamente para esconder lo que dormía debajo del faro oriental.',
        ],
      },
    ],
  },
  {
    id: 'work-ciudad-neblina',
    title: 'Ciudad bajo la Neblina',
    author: {
      id: 'auth-tomas-ferreira',
      name: 'Tomás Ferreira',
      bio: 'Autor de novela negra atmosférica ambientada en puertos lluviosos y redacciones nocturnas.',
      followersCount: 21350,
      location: 'Montevideo, Uruguay',
    },
    format: 'novel',
    genre: 'suspenso',
    shortSynopsis:
      'Un inspector retirado acepta un último encargo cuando las farolas del barrio del puerto empiezan a apagarse en el mismo orden en que desaparecen los testigos.',
    fullSynopsis:
      'En el puerto viejo nunca deja de llover y nadie paga dos veces por el mismo secreto. Cuando el forense Julián Pardo encuentra una fotografía sin rostro dentro de su propio abrigo, comienza a seguir una red de favores nocturnos que conecta al teatro abandonado con la redacción del periódico matutino. Una novela noir por entregas que avanza al ritmo de un reloj que marca minutos prestados.',
    rating: 4.8,
    ratingCount: 2950,
    views: 129400,
    isNsfw: false,
    publishedAt: '2026-12-14',
    coverUrl: '/src/assets/images/cover_ciudad_neblina_1798044108098.jpg',
    chapters: [
      {
        id: 'ch-cn-1',
        workId: 'work-ciudad-neblina',
        order: 1,
        title: 'El callejón del farol',
        durationSec: 840,
        isPremium: false,
        audioProfile: 'suspenso',
        summary: 'Pardo recibe un sobre húmedo bajo la lluvia y reconoce la caligrafía de un caso cerrado hace diez años.',
        novelParagraphs: [
          'En el puerto viejo la lluvia no limpia nada. Solo hace brillar lo que la ciudad intenta esconder bajo los adoquines y el humo del carbón.',
          'Julián Pardo esperó bajo el alero del teatro hasta que las farolas del muelle parpadearon dos veces. Cuando Vera cruzó la esquina norte, traía un sobre sellado con lacre oscuro y la respiración entrecortada.',
          '—Llegas tarde, Vera. Y este sobre ya estaba abierto cuando dejaste el tren —le dijo en voz baja mientras observaba el reflejo dorado en el charco.',
          'Al sacar la tercera fotografía, comprendió que la fecha del reverso correspondía a dos días después del incendio del teatro. Alguien en la redacción del matutino había impreso la verdad antes de que sucediera.',
        ],
      },
      {
        id: 'ch-cn-2',
        workId: 'work-ciudad-neblina',
        order: 2,
        title: 'Tinta húmeda',
        durationSec: 920,
        isPremium: false,
        audioProfile: 'suspenso',
        summary: 'El archivo del periódico matutino fue saqueado, pero la rotativa guardó un último molde.',
        novelParagraphs: [
          'El sótano de plomo olía a disolvente recién abierto. La edición de madrugada había sido sustituida en menos de diez minutos, pero el cilindro principal todavía conservaba el relieve del titular prohibido.',
          '—No apagues la lámpara —susurró Pardo—. Si nos ven salir por el patio, no llegaremos al puente antes del amanecer.',
        ],
      },
      {
        id: 'ch-cn-3',
        workId: 'work-ciudad-neblina',
        order: 3,
        title: 'Último tranvía al muelle',
        durationSec: 1050,
        isPremium: true,
        audioProfile: 'suspenso',
        summary: 'El encuentro final sobre el puente levadizo decide quién conserva la copia original.',
        novelParagraphs: [
          'El último tranvía cruzó el viaducto con las luces interiores apagadas y un solo pasajero sentado en el vagón de cola, sosteniendo un reloj detenido a las cuatro menos cinco.',
        ],
      },
    ],
  },
  {
    id: 'work-pension-eclipse',
    title: 'Pensión del Eclipse',
    author: {
      id: 'auth-renata-solis',
      name: 'Renata Solís',
      bio: 'Creadora de thrillers psicológicos y ficciones sonoras de cámara para oyentes nocturnos.',
      followersCount: 9840,
      location: 'Bogotá, Colombia',
    },
    format: 'audiobook',
    genre: 'suspenso',
    narrator: 'Camila Ortiz y voces invitadas',
    shortSynopsis:
      'Siete desconocidos quedan incomunicados en una antigua casa de huéspedes durante un eclipse solar que dura demasiado tiempo.',
    fullSynopsis:
      'La invitación llegó sin remitente y prometía silencio absoluto durante un fin de semana. Al llegar a la Pensión del Eclipse, ninguno de los siete huéspedes reconoce el lugar, pero todos encuentran en su habitación un objeto que creían perdido en la infancia. Cuando el mediodía se convierte en una penumbra perpetua y la puerta principal desaparece bajo un muro de yeso, el verdadero propósito del anfitrión sale a la luz.',
    rating: 4.6,
    ratingCount: 1510,
    views: 76200,
    isNsfw: false,
    publishedAt: '2026-10-30',
    coverVariant: 'pension-eclipse',
    chapters: [
      {
        id: 'ch-pe-1',
        workId: 'work-pension-eclipse',
        order: 1,
        title: 'Llave de la habitación 7',
        durationSec: 1580,
        isPremium: false,
        audioProfile: 'suspenso',
        summary: 'Los huéspedes firman el libro de registro y descubren que sus firmas ya estaban trazadas.',
      },
      {
        id: 'ch-pe-2',
        workId: 'work-pension-eclipse',
        order: 2,
        title: 'La cena sin anfitrión',
        durationSec: 1730,
        isPremium: true,
        audioProfile: 'suspenso',
        summary: 'Un gramófono se enciende solo en el salón y reproduce una confesión incompleta.',
      },
      {
        id: 'ch-pe-3',
        workId: 'work-pension-eclipse',
        order: 3,
        title: 'Coronas de sombra',
        durationSec: 1920,
        isPremium: true,
        audioProfile: 'suspenso',
        summary: 'El pasillo del segundo piso añade una puerta nueva cada vez que alguien miente.',
      },
    ],
  },
  {
    id: 'work-sangre-terciopelo',
    title: 'Sangre de Terciopelo',
    author: {
      id: 'auth-damian-ibarra',
      name: 'Damián Ibarra',
      bio: 'Autor de novela gótica adulta ambientada en óperas y teatros decadentes.',
      followersCount: 14120,
      location: 'Buenos Aires, Argentina',
    },
    format: 'novel',
    genre: 'terror',
    shortSynopsis:
      'Detrás del telón de una ópera subterránea reservada para unos pocos, la nueva soprano descubre el costo real de alcanzar una nota perfecta.',
    fullSynopsis:
      'Obra dirigida a público adulto (+18) por su violencia gótica, atmósfera sensual oscura y temas maduros. El Teatro del Subsuelo abre sus puertas solo entre la una y las cuatro de la madrugada. Cuando Nadia reemplaza a la diva desaparecida, comprende que los aplausos del palco central provienen de espectadores que llevan siglos sin respirar, y que cada aria le roba un poco más de su propio reflejo.',
    rating: 4.5,
    ratingCount: 1980,
    views: 108500,
    isNsfw: true,
    publishedAt: '2026-12-01',
    coverVariant: 'sangre-terciopelo',
    chapters: [
      {
        id: 'ch-st-1',
        workId: 'work-sangre-terciopelo',
        order: 1,
        title: 'Acto I · El palco vacío',
        durationSec: 900,
        isPremium: false,
        audioProfile: 'terror',
        summary: 'Nadia ensaya a puerta cerrada hasta que una voz en el balcón le corrige el compás.',
        novelParagraphs: [
          'El teatro olía a cera caliente, vino dulce y terciopelo guardado durante un siglo entero. Las butacas permanecían cubiertas por sábanas oscuras que crujían ligeramente cada vez que Nadia probaba una escala.',
          '—No respires entre el tercer y cuarto verso —indicó una voz pausada desde el palco superior—. El foso prefiere el silencio absoluto antes de la caída.',
          'Al inclinarse frente al espejo del camerino para quitarse la máscara de ensayo, Nadia notó que su reflejo tardó tres segundos largos en imitar el gesto.',
        ],
      },
      {
        id: 'ch-st-2',
        workId: 'work-sangre-terciopelo',
        order: 2,
        title: 'Acto II · Bastidores de seda',
        durationSec: 1020,
        isPremium: true,
        audioProfile: 'terror',
        summary: 'El verdadero pacto del director sale a la luz antes del estreno de medianoche.',
        novelParagraphs: [
          'Nadie abandona el escenario principal sin dejar un recuerdo escrito en el libro de honor que descansa junto al foso de orquesta.',
        ],
      },
    ],
  },
  {
    id: 'work-archivo-susurros',
    title: 'El Archivo de los Susurros',
    author: {
      id: 'auth-elena-corral',
      name: 'Elena Corral',
      bio: 'Investigadora de folklore y autora de novela negra sobrenatural para adultos.',
      followersCount: 8320,
      location: 'Madrid, España',
    },
    format: 'novel',
    genre: 'suspenso',
    shortSynopsis:
      'Una restauradora de cintas judiciales hereda un archivo clasificado con confesiones anónimas grabadas en hoteles de carretera durante los años ochenta.',
    fullSynopsis:
      'Contenido adulto (+18) por temas criminales oscuros y lenguaje maduro. Al aceptar la restauración digital de noventa casetes deteriorados, Irene encuentra un patrón inquietante: distintas voces, en ciudades separadas por cientos de kilómetros, describen la misma habitación y el mismo reloj detenido. Pronto descubre que la persona que compró el archivo está escuchando sus notas de voz en tiempo real.',
    rating: 4.4,
    ratingCount: 1120,
    views: 61400,
    isNsfw: true,
    publishedAt: '2026-09-22',
    coverVariant: 'archivo-susurros',
    chapters: [
      {
        id: 'ch-as-1',
        workId: 'work-archivo-susurros',
        order: 1,
        title: 'Casete 14 · Motel Horizonte',
        durationSec: 1080,
        isPremium: false,
        audioProfile: 'suspenso',
        summary: 'Irene transcribe la primera grabación con auriculares de estudio y detecta un susurro detrás del hablante.',
        novelParagraphs: [
          'La cinta número catorce venía guardada dentro de una caja de puros sin sello postal. Cuando Irene la insertó en el reproductor de bobina, el contador avanzó con un chasquido metálico que le recordó el seguro de una puerta.',
          'Durante los primeros cuarenta segundos solo se oyó el zumbido de un tubo fluorescente y el tráfico lejano de una autopista mojada. Luego, una voz tranquila de hombre enumeró la hora, el número de habitación y el motivo por el que nunca debería encenderse la lámpara del baño.',
          'Irene rebobinó dos veces. Debajo de la frase final había una respiración demasiado cercana al micrófono, y después un golpe seco contra el vidrio.',
          'Anotó la transcripción en su libreta, guardó el casete y apagó el monitor. Solo cuando el teléfono vibró con un mensaje sin remitente comprendió que el archivo no estaba incompleto: esperaba una nueva voz.',
        ],
      },
      {
        id: 'ch-as-2',
        workId: 'work-archivo-susurros',
        order: 2,
        title: 'Casete 29 · El recepcionista',
        durationSec: 1210,
        isPremium: true,
        audioProfile: 'suspenso',
        summary: 'El testigo asegura haber atendido a la propia Irene tres años antes de que naciera.',
        novelParagraphs: [
          'El segundo casete tenía la etiqueta escrita a lápiz y una marca de café que coincidía con la taza que Irene acababa de dejar sobre el escritorio.',
        ],
      },
    ],
  },
  {
    id: 'work-manual-fantasmas',
    title: 'Manual para Fantasmas de Apartamento',
    author: {
      id: 'auth-lucas-benitez',
      name: 'Lucas Benítez',
      bio: 'Guionista de comedia absurda y relatos urbanos con humor seco y ritmo rápido.',
      followersCount: 16450,
      location: 'Lima, Perú',
    },
    format: 'audiobook',
    genre: 'comedia',
    narrator: 'Gabriel Ríos y Ana Paula Cruz',
    shortSynopsis:
      'Cuando un diseñador insomne descubre que su piso barato está ocupado por un espectro obsesionado con el orden, deciden firmar un contrato de convivencia.',
    fullSynopsis:
      'El alquiler del estudio 4B era demasiado bueno para ser cierto. La letra pequeña no mencionaba que Don Ramiro, un burócrata fallecido en 1978, seguía allí dispuesto a criticar la decoración, mover las llaves cuando no se pagaba la luz y dar consejos sentimentales de dudosa utilidad. Una comedia dramatizada cálida, aguda e ideal para acompañar noches largas.',
    rating: 4.9,
    ratingCount: 3420,
    views: 158300,
    isNsfw: false,
    publishedAt: '2026-12-19',
    coverVariant: 'manual-fantasmas',
    chapters: [
      {
        id: 'ch-mf-1',
        workId: 'work-manual-fantasmas',
        order: 1,
        title: 'Cláusula de la tostadora',
        durationSec: 1125,
        isPremium: false,
        audioProfile: 'comedia',
        summary: 'Mateo conoce a su nuevo compañero invisible cuando las tazas deciden alinearse por color.',
      },
      {
        id: 'ch-mf-2',
        workId: 'work-manual-fantasmas',
        order: 2,
        title: 'Reunión de consorcio astral',
        durationSec: 1290,
        isPremium: false,
        audioProfile: 'comedia',
        summary: 'La vecina del quinto también oculta un inquilino ruidoso y propone una tregua.',
      },
      {
        id: 'ch-mf-3',
        workId: 'work-manual-fantasmas',
        order: 3,
        title: 'Cómo seducir usando notas en el espejo',
        durationSec: 1410,
        isPremium: true,
        audioProfile: 'comedia',
        summary: 'Don Ramiro intenta ayudar a Mateo en una primera cita con resultados desastrosos.',
      },
    ],
  },
];

// Progreso inicial realista para mostrar barras de avance desde el primer momento
let progressStore: Record<string, PlaybackProgress> = {
  'ch-es-1': {
    workId: 'work-estacion-silencio',
    chapterId: 'ch-es-1',
    positionSec: 492,
    durationSec: 1455,
    updatedAt: '2026-12-22T22:40:00Z',
    completed: false,
  },
  'ch-oc-1': {
    workId: 'work-orbita-ceniza',
    chapterId: 'ch-oc-1',
    positionSec: 1320,
    durationSec: 1320,
    updatedAt: '2026-12-21T23:15:00Z',
    completed: true,
  },
  'ch-uc-1': {
    workId: 'work-ultimo-cartografo',
    chapterId: 'ch-uc-1',
    positionSec: 480,
    durationSec: 960,
    updatedAt: '2026-12-20T21:05:00Z',
    completed: false,
  },
  'ch-cn-1': {
    workId: 'work-ciudad-neblina',
    chapterId: 'ch-cn-1',
    positionSec: 380,
    durationSec: 840,
    updatedAt: '2026-12-22T20:10:00Z',
    completed: false,
  },
};

const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

export async function fetchFeaturedWorks(): Promise<{ week?: Work; day?: Work }> {
  await delay(120);
  return {
    week: worksStore.find((w) => w.featured === 'week') ?? worksStore[0],
    day: worksStore.find((w) => w.featured === 'day') ?? worksStore[1],
  };
}

export async function fetchWorks(filters: WorkFilters = {}): Promise<PagedResponse<Work>> {
  await delay(180);

  const query = (filters.query ?? '').trim().toLowerCase();
  const format = filters.format ?? 'all';
  const genre = filters.genre ?? 'all';
  const sort = filters.sort ?? 'popular';
  const page = filters.page ?? 1;
  const pageSize = filters.pageSize ?? 12;

  let filtered = worksStore.filter((work) => {
    if (format !== 'all' && work.format !== format) return false;
    if (genre !== 'all' && work.genre !== genre) return false;
    if (query) {
      const haystack = `${work.title} ${work.author.name} ${work.shortSynopsis} ${GENRE_LABELS[work.genre]} ${FORMAT_LABELS[work.format]}`.toLowerCase();
      return haystack.includes(query);
    }
    return true;
  });

  filtered = [...filtered].sort((a, b) => {
    if (sort === 'recent') {
      return new Date(b.publishedAt).getTime() - new Date(a.publishedAt).getTime();
    }
    if (sort === 'rating') {
      if (b.rating !== a.rating) return b.rating - a.rating;
      return b.ratingCount - a.ratingCount;
    }
    return b.views - a.views;
  });

  const total = filtered.length;
  const totalPages = Math.max(1, Math.ceil(total / pageSize));
  const safePage = Math.min(Math.max(1, page), totalPages);
  const start = (safePage - 1) * pageSize;

  return {
    items: filtered.slice(start, start + pageSize),
    total,
    page: safePage,
    pageSize,
    totalPages,
  };
}

export async function fetchWorkById(workId: string): Promise<Work | null> {
  await delay(100);
  return worksStore.find((w) => w.id === workId) ?? null;
}

export function getInitialProgressMap(): Record<string, PlaybackProgress> {
  return { ...progressStore };
}

export async function savePlaybackProgress(
  progress: PlaybackProgress,
  reason: 'interval-30s' | 'pause' | 'chapter-change' | 'complete' | 'reading'
): Promise<PlaybackProgress> {
  // Simulación explícita solicitada para integración futura con backend
  console.log('Guardando progreso en servidor...', {
    reason,
    workId: progress.workId,
    chapterId: progress.chapterId,
    positionSec: Math.round(progress.positionSec),
    durationSec: progress.durationSec,
    completed: progress.completed,
    timestamp: progress.updatedAt,
  });

  progressStore = {
    ...progressStore,
    [progress.chapterId]: progress,
  };

  return progress;
}

export async function toggleFollowAuthorApi(
  authorId: string,
  follow: boolean
): Promise<{ authorId: string; following: boolean }> {
  await delay(80);
  worksStore = worksStore.map((work) => {
    if (work.author.id !== authorId) return work;
    const delta = follow ? 1 : -1;
    return {
      ...work,
      author: {
        ...work.author,
        followersCount: Math.max(0, work.author.followersCount + delta),
      },
    };
  });
  return { authorId, following: follow };
}

export async function createWorkApi(
  input: CreateWorkInput,
  session: AuthSession | null
): Promise<Work> {
  assertAdminSession(session);
  await delay(220);

  const id = `work-user-${Date.now()}`;
  const authorId = `auth-user-${Date.now()}`;
  const chapterId = `ch-user-${Date.now()}-1`;
  const durationSec = Math.max(60, Math.round(input.firstChapterDurationMin * 60));

  const coverVariant: CoverVariant =
    input.genre === 'terror'
      ? 'custom-crimson'
      : input.genre === 'scifi' || input.genre === 'suspenso'
      ? 'custom-slate'
      : 'custom-amber';

  const newChapter: Chapter = {
    id: chapterId,
    workId: id,
    order: 1,
    title: input.firstChapterTitle.trim(),
    durationSec,
    isPremium: false,
    audioProfile: input.genre,
    summary: input.shortSynopsis.trim(),
    novelParagraphs:
      input.format === 'novel'
        ? (input.firstChapterText?.trim() || input.fullSynopsis.trim())
            .split(/\n+/)
            .filter(Boolean)
        : undefined,
  };

  const newWork: Work = {
    id,
    title: input.title.trim(),
    author: {
      id: authorId,
      name: input.authorName.trim(),
      bio: 'Creador publicado en Audionovelas Hero.',
      followersCount: 1,
      location: 'Publicación independiente',
    },
    format: input.format,
    genre: input.genre,
    shortSynopsis: input.shortSynopsis.trim(),
    fullSynopsis: input.fullSynopsis.trim(),
    rating: 5.0,
    ratingCount: 1,
    views: 1,
    isNsfw: input.isNsfw,
    publishedAt: new Date().toISOString().slice(0, 10),
    coverVariant,
    narrator: input.format === 'audiobook' ? 'Producción independiente' : undefined,
    chapters: [newChapter],
    isUserCreated: true,
  };

  worksStore = [newWork, ...worksStore];
  return newWork;
}

export async function updateWorkApi(
  input: UpdateWorkInput,
  session: AuthSession | null
): Promise<Work> {
  assertAdminSession(session);
  await delay(200);

  const index = worksStore.findIndex((w) => w.id === input.id);
  if (index === -1) {
    throw new Error('No se encontró la novela seleccionada.');
  }

  const existing = worksStore[index];
  const updatedChapters: Chapter[] = input.chapters.map((ch, idx) => ({
    id: ch.id || `ch-${existing.id}-${Date.now()}-${idx + 1}`,
    workId: existing.id,
    order: idx + 1,
    title: ch.title.trim() || `Capítulo ${idx + 1}`,
    durationSec: Math.max(60, Math.round((ch.durationMin || 10) * 60)),
    isPremium: Boolean(ch.isPremium),
    summary: ch.summary.trim(),
    audioProfile: input.genre,
    novelParagraphs:
      input.format === 'novel'
        ? (ch.novelText ?? ch.summary)
            .split(/\n+/)
            .map((p) => p.trim())
            .filter(Boolean)
        : undefined,
  }));

  const updated: Work = {
    ...existing,
    title: input.title.trim(),
    author: {
      ...existing.author,
      name: input.authorName.trim() || existing.author.name,
    },
    format: input.format,
    genre: input.genre,
    shortSynopsis: input.shortSynopsis.trim(),
    fullSynopsis: input.fullSynopsis.trim() || input.shortSynopsis.trim(),
    isNsfw: input.isNsfw,
    chapters: updatedChapters,
  };

  worksStore = worksStore.map((w) => (w.id === existing.id ? updated : w));
  return updated;
}

export function formatDuration(seconds: number): string {
  const safe = Math.max(0, Math.floor(seconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export function formatViews(views: number): string {
  if (views >= 1000000) return `${(views / 1000000).toFixed(1)}M`;
  if (views >= 1000) return `${(views / 1000).toFixed(1).replace('.0', '')}k`;
  return String(views);
}
