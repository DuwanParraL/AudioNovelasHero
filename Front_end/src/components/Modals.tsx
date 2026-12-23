import React, { useEffect, useState } from 'react';
import {
  CheckCircle2,
  Crown,
  Headphones,
  LogIn,
  LogOut,
  Pencil,
  Plus,
  Shield,
  ShieldAlert,
  Trash2,
  User,
  UserCheck,
  UserPlus,
  X,
} from 'lucide-react';
import {
  FORMAT_LABELS,
  GENRE_LABELS,
  type ChapterInput,
  type Work,
  type WorkFormat,
  type WorkGenre,
  formatDuration,
} from '../services/mockApi';
import { useLibrary } from '../context/LibraryContext';
import { useAudio } from '../context/AudioContext';

interface GlobalModalsProps {
  allWorks: Work[];
  onOpenWork: (work: Work) => void;
  onUnlockAndPlay?: (work: Work, chapterId: string) => void;
}

export const GlobalModals: React.FC<GlobalModalsProps> = ({
  allWorks,
  onOpenWork,
  onUnlockAndPlay,
}) => {
  const {
    currentUser,
    isAdmin,
    login,
    register,
    logout,
    authModalOpen,
    authModalTab,
    openAuthModal,
    closeAuthModal,
    ageModalOpen,
    closeAgeModal,
    verifyAge,
    premiumModalOpen,
    pendingPremiumTarget,
    closePremiumModal,
    activatePremium,
    isPremiumMember,
    uploadModalOpen,
    closeUploadModal,
    publishWork,
    editingWork,
    openEditModal,
    openUploadModal,
    saveEditedWork,
    profileDrawerOpen,
    closeProfileDrawer,
    followedAuthorIds,
    isAgeVerified,
    createdWorksCount,
    openPremiumModal,
    toasts,
    dismissToast,
  } = useLibrary();

  const { progressMap } = useAudio();

  // --- Estado de autenticación ---
  const [authTab, setAuthTab] = useState<'login' | 'register'>(authModalTab);
  const [authUsername, setAuthUsername] = useState('');
  const [authDisplayName, setAuthDisplayName] = useState('');
  const [authPassword, setAuthPassword] = useState('');
  const [authError, setAuthError] = useState('');
  const [authSubmitting, setAuthSubmitting] = useState(false);

  useEffect(() => {
    setAuthTab(authModalTab);
    setAuthError('');
  }, [authModalTab, authModalOpen]);

  const handleAuthSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setAuthError('');
    setAuthSubmitting(true);
    try {
      if (authTab === 'login') {
        await login({ username: authUsername, password: authPassword });
      } else {
        await register({
          username: authUsername,
          displayName: authDisplayName,
          password: authPassword,
        });
      }
      setAuthUsername('');
      setAuthDisplayName('');
      setAuthPassword('');
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : 'No se pudo completar la operación.');
    } finally {
      setAuthSubmitting(false);
    }
  };

  // --- Estado del formulario Subir / Editar Obra ---
  const [title, setTitle] = useState('');
  const [authorName, setAuthorName] = useState('');
  const [format, setFormat] = useState<WorkFormat>('audiobook');
  const [genre, setGenre] = useState<WorkGenre>('suspenso');
  const [shortSynopsis, setShortSynopsis] = useState('');
  const [fullSynopsis, setFullSynopsis] = useState('');
  const [firstChapterTitle, setFirstChapterTitle] = useState('Capítulo 1 · El comienzo');
  const [firstChapterDurationMin, setFirstChapterDurationMin] = useState(18);
  const [firstChapterText, setFirstChapterText] = useState('');
  const [isNsfw, setIsNsfw] = useState(false);
  const [editChapters, setEditChapters] = useState<ChapterInput[]>([]);
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!uploadModalOpen) return;
    setFormError('');
    if (editingWork) {
      setTitle(editingWork.title);
      setAuthorName(editingWork.author.name);
      setFormat(editingWork.format);
      setGenre(editingWork.genre);
      setShortSynopsis(editingWork.shortSynopsis);
      setFullSynopsis(editingWork.fullSynopsis);
      setIsNsfw(editingWork.isNsfw);
      setEditChapters(
        editingWork.chapters.map((ch) => ({
          id: ch.id,
          title: ch.title,
          durationMin: Math.max(1, Math.round(ch.durationSec / 60)),
          isPremium: ch.isPremium,
          summary: ch.summary,
          novelText: ch.novelParagraphs?.join('\n\n') ?? '',
        }))
      );
    } else {
      setTitle('');
      setAuthorName('');
      setFormat('audiobook');
      setGenre('suspenso');
      setShortSynopsis('');
      setFullSynopsis('');
      setFirstChapterTitle('Capítulo 1 · El comienzo');
      setFirstChapterDurationMin(18);
      setFirstChapterText('');
      setIsNsfw(false);
      setEditChapters([]);
    }
  }, [editingWork, uploadModalOpen]);

  const handleWorkSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !authorName.trim() || !shortSynopsis.trim()) {
      setFormError('Completa el título, el nombre del autor y la sinopsis corta.');
      return;
    }

    setFormError('');
    setSubmitting(true);
    try {
      if (editingWork) {
        if (editChapters.length === 0) {
          setFormError('La obra debe conservar al menos un capítulo.');
          setSubmitting(false);
          return;
        }
        const updated = await saveEditedWork({
          id: editingWork.id,
          title,
          authorName,
          format,
          genre,
          shortSynopsis,
          fullSynopsis: fullSynopsis.trim() || shortSynopsis.trim(),
          isNsfw,
          chapters: editChapters,
        });
        onOpenWork(updated);
      } else {
        const created = await publishWork({
          title,
          authorName,
          format,
          genre,
          shortSynopsis,
          fullSynopsis: fullSynopsis.trim() || shortSynopsis.trim(),
          isNsfw,
          firstChapterTitle: firstChapterTitle.trim() || 'Capítulo 1',
          firstChapterDurationMin: Number(firstChapterDurationMin) || 15,
          firstChapterText,
        });
        onOpenWork(created);
      }
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Error al guardar la obra.');
    } finally {
      setSubmitting(false);
    }
  };

  const updateEditChapter = (idx: number, patch: Partial<ChapterInput>) => {
    setEditChapters((prev) => prev.map((ch, i) => (i === idx ? { ...ch, ...patch } : ch)));
  };

  const addEditChapter = () => {
    setEditChapters((prev) => [
      ...prev,
      {
        title: `Capítulo ${prev.length + 1}`,
        durationMin: 15,
        isPremium: false,
        summary: '',
        novelText: '',
      },
    ]);
  };

  const removeEditChapter = (idx: number) => {
    setEditChapters((prev) => prev.filter((_, i) => i !== idx));
  };

  // Obras/autores para el panel de perfil
  const followedWorks = allWorks.filter((w) => followedAuthorIds.includes(w.author.id));
  const uniqueFollowedAuthors = Array.from(
    new Map(followedWorks.map((w) => [w.author.id, w.author])).values()
  );

  const historyItems = Object.values(progressMap)
    .sort((a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime())
    .map((prog) => {
      const work = allWorks.find((w) => w.id === prog.workId);
      const chapter = work?.chapters.find((c) => c.id === prog.chapterId);
      return work && chapter ? { work, chapter, prog } : null;
    })
    .filter((item): item is NonNullable<typeof item> => item !== null)
    .slice(0, 5);

  return (
    <>
      {/* Modal de Inicio de Sesión / Crear Cuenta */}
      {authModalOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="auth-modal-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
        >
          <div className="w-full max-w-md rounded-2xl border border-[#2f2923] bg-[#151210] p-6 sm:p-7 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <div>
                <h2 id="auth-modal-title" className="font-display text-2xl font-semibold text-[#f4efe6]">
                  {authTab === 'login' ? 'Iniciar sesión' : 'Crear cuenta de usuario'}
                </h2>
                <p className="mt-1 text-xs text-[#a69c8f]">
                  {authTab === 'login'
                    ? 'Accede con tu cuenta para continuar.'
                    : 'Todos los perfiles nuevos tendrán el rol de usuario.'}
                </p>
              </div>
              <button
                type="button"
                onClick={closeAuthModal}
                aria-label="Cerrar"
                className="text-[#8f8579] hover:text-[#f4efe6] cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Selector de pestañas */}
            <div className="mt-5 grid grid-cols-2 gap-1 rounded-lg border border-[#24201c] bg-[#0f0d0b] p-1">
              <button
                type="button"
                onClick={() => {
                  setAuthTab('login');
                  setAuthError('');
                }}
                className={`rounded-md py-2 text-xs font-semibold transition-colors cursor-pointer ${
                  authTab === 'login'
                    ? 'bg-amber-600 text-[#0c0b0a]'
                    : 'text-[#a69c8f] hover:text-[#f4efe6]'
                }`}
              >
                Iniciar sesión
              </button>
              <button
                type="button"
                onClick={() => {
                  setAuthTab('register');
                  setAuthError('');
                }}
                className={`rounded-md py-2 text-xs font-semibold transition-colors cursor-pointer ${
                  authTab === 'register'
                    ? 'bg-amber-600 text-[#0c0b0a]'
                    : 'text-[#a69c8f] hover:text-[#f4efe6]'
                }`}
              >
                Crear cuenta
              </button>
            </div>

            <form onSubmit={(e) => void handleAuthSubmit(e)} className="mt-5 space-y-4">
              {authError && (
                <div className="rounded-lg border border-amber-600/50 bg-amber-600/10 px-3.5 py-2.5 text-xs text-amber-300">
                  {authError}
                </div>
              )}

              <div>
                <label htmlFor="auth-user" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                  Nombre de usuario
                </label>
                <input
                  id="auth-user"
                  type="text"
                  autoComplete="username"
                  value={authUsername}
                  onChange={(e) => setAuthUsername(e.target.value)}
                  placeholder={authTab === 'login' ? 'Ej. usuario o admin' : 'Ej. sofia_lectora'}
                  className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2.5 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none"
                />
              </div>

              {authTab === 'register' && (
                <div>
                  <label htmlFor="auth-display" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                    Nombre visible
                  </label>
                  <input
                    id="auth-display"
                    type="text"
                    value={authDisplayName}
                    onChange={(e) => setAuthDisplayName(e.target.value)}
                    placeholder="Ej. Sofía Paredes"
                    className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2.5 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none"
                  />
                </div>
              )}

              <div>
                <label htmlFor="auth-pass" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                  Contraseña
                </label>
                <input
                  id="auth-pass"
                  type="password"
                  autoComplete={authTab === 'login' ? 'current-password' : 'new-password'}
                  value={authPassword}
                  onChange={(e) => setAuthPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2.5 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none"
                />
              </div>

              <div className="flex items-center justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={closeAuthModal}
                  className="rounded-lg border border-[#302923] px-4 py-2.5 text-sm font-medium text-[#d9cfc2] hover:bg-[#1e1a16] transition-colors cursor-pointer"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={authSubmitting}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-amber-600 px-5 py-2.5 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 disabled:opacity-60 transition-colors cursor-pointer"
                >
                  {authTab === 'login' ? (
                    <>
                      <LogIn className="h-4 w-4" aria-hidden="true" />
                      {authSubmitting ? 'Entrando...' : 'Entrar'}
                    </>
                  ) : (
                    <>
                      <UserPlus className="h-4 w-4" aria-hidden="true" />
                      {authSubmitting ? 'Creando...' : 'Crear usuario'}
                    </>
                  )}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal de verificación de edad +18 */}
      {ageModalOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="age-modal-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
        >
          <div className="w-full max-w-md rounded-2xl border border-[#2f2923] bg-[#151210] p-6 sm:p-7 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-amber-600/15 text-amber-400">
                <ShieldAlert className="h-5 w-5" aria-hidden="true" />
              </div>
              <button
                type="button"
                onClick={closeAgeModal}
                aria-label="Cerrar"
                className="text-[#8f8579] hover:text-[#f4efe6] cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <h2 id="age-modal-title" className="mt-4 font-display text-2xl font-semibold text-[#f4efe6]">
              Confirmación de edad (+18)
            </h2>
            <p className="mt-2 text-sm text-[#b7ada0] leading-relaxed">
              Esta obra contiene temática madura o violencia gótica destinada exclusivamente a mayores de 18 años. Al confirmar, se desbloquearán las portadas +18 durante esta sesión.
            </p>

            <div className="mt-6 flex items-center justify-end gap-3">
              <button
                type="button"
                onClick={closeAgeModal}
                className="rounded-lg border border-[#302923] px-4 py-2.5 text-sm font-medium text-[#d9cfc2] hover:bg-[#1e1a16] transition-colors cursor-pointer"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={verifyAge}
                className="rounded-lg bg-amber-600 px-5 py-2.5 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
              >
                Sí, soy mayor de 18
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal de membresía simulada Audionovelas Hero Plus */}
      {premiumModalOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="plus-modal-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
        >
          <div className="w-full max-w-md rounded-2xl border border-amber-600/40 bg-[#151210] p-6 sm:p-7 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-amber-600/20 text-amber-400">
                <Crown className="h-5 w-5" aria-hidden="true" />
              </div>
              <button
                type="button"
                onClick={closePremiumModal}
                aria-label="Cerrar"
                className="text-[#8f8579] hover:text-[#f4efe6] cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <h2 id="plus-modal-title" className="mt-4 font-display text-2xl font-semibold text-[#f4efe6]">
              Audionovelas Hero Plus
            </h2>
            <p className="mt-2 text-sm text-[#c2b8aa] leading-relaxed">
              {pendingPremiumTarget
                ? `“${pendingPremiumTarget.chapter.title}” es un capítulo exclusivo para miembros.`
                : 'Desbloquea todos los capítulos Premium de audiolibros dramatizados y novelas independientes.'}
            </p>

            <ul className="mt-5 space-y-2.5 text-sm text-[#e3dbd0]">
              <li className="flex items-center gap-2.5">
                <CheckCircle2 className="h-4 w-4 text-amber-400 shrink-0" aria-hidden="true" />
                Acceso inmediato a todas las temporadas completas
              </li>
              <li className="flex items-center gap-2.5">
                <CheckCircle2 className="h-4 w-4 text-amber-400 shrink-0" aria-hidden="true" />
                Audio binaural sin pausas y progreso sincronizado
              </li>
              <li className="flex items-center gap-2.5">
                <CheckCircle2 className="h-4 w-4 text-amber-400 shrink-0" aria-hidden="true" />
                Apoya directamente a escritores y narradores independientes
              </li>
            </ul>

            <div className="mt-6 rounded-xl border border-[#2a2520] bg-[#100e0c] px-4 py-3 flex items-baseline justify-between">
              <span className="text-xs text-[#9c9286]">Simulación interactiva · Sin cobro real</span>
              <span className="text-base font-semibold text-[#f4efe6] tabular-nums">
                4,99 € <span className="text-xs font-normal text-[#9c9286]">/ mes</span>
              </span>
            </div>

            <div className="mt-6 flex items-center justify-end gap-3">
              <button
                type="button"
                onClick={closePremiumModal}
                className="rounded-lg border border-[#302923] px-4 py-2.5 text-sm font-medium text-[#d9cfc2] hover:bg-[#1e1a16] transition-colors cursor-pointer"
              >
                Ahora no
              </button>
              <button
                type="button"
                onClick={() => {
                  const target = pendingPremiumTarget;
                  activatePremium();
                  if (target && onUnlockAndPlay) {
                    onUnlockAndPlay(target.work, target.chapter.id);
                  }
                }}
                className="rounded-lg bg-amber-600 px-5 py-2.5 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
              >
                Activar Plus (simular)
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal de Subir / Editar Obra (solo Administrador) */}
      {uploadModalOpen && isAdmin && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="upload-modal-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-4 overflow-y-auto"
        >
          <div className="my-auto w-full max-w-2xl rounded-2xl border border-[#2f2923] bg-[#151210] p-6 sm:p-7 shadow-2xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-start justify-between gap-4 border-b border-[#24201c] pb-4">
              <div>
                <p className="text-[11px] font-semibold text-amber-400 tracking-wide inline-flex items-center gap-1.5">
                  <Shield className="h-3.5 w-3.5" aria-hidden="true" />
                  Panel de Administrador
                </p>
                <h2 id="upload-modal-title" className="mt-1 font-display text-2xl font-semibold text-[#f4efe6]">
                  {editingWork ? `Editar “${editingWork.title}”` : 'Subir nueva novela o audiolibro'}
                </h2>
              </div>
              <button
                type="button"
                onClick={closeUploadModal}
                aria-label="Cerrar formulario"
                className="text-[#8f8579] hover:text-[#f4efe6] cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={(e) => void handleWorkSubmit(e)} className="mt-5 space-y-4">
              {formError && (
                <div className="rounded-lg border border-amber-600/50 bg-amber-600/10 px-3.5 py-2.5 text-xs text-amber-300">
                  {formError}
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label htmlFor="up-title" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                    Título de la obra *
                  </label>
                  <input
                    id="up-title"
                    type="text"
                    value={title}
                    onChange={(e) => setTitle(e.target.value)}
                    placeholder="Ej. Faros bajo el hielo"
                    className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="up-author" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                    Autor o seudónimo *
                  </label>
                  <input
                    id="up-author"
                    type="text"
                    value={authorName}
                    onChange={(e) => setAuthorName(e.target.value)}
                    placeholder="Ej. Mateo Roldán"
                    className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label htmlFor="up-format" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                    Formato
                  </label>
                  <select
                    id="up-format"
                    value={format}
                    onChange={(e) => setFormat(e.target.value as WorkFormat)}
                    className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] focus:border-amber-600 focus:outline-none"
                  >
                    {(Object.keys(FORMAT_LABELS) as WorkFormat[]).map((f) => (
                      <option key={f} value={f} className="bg-[#141210]">
                        {FORMAT_LABELS[f]}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor="up-genre" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                    Género principal
                  </label>
                  <select
                    id="up-genre"
                    value={genre}
                    onChange={(e) => setGenre(e.target.value as WorkGenre)}
                    className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] focus:border-amber-600 focus:outline-none"
                  >
                    {(Object.keys(GENRE_LABELS) as WorkGenre[]).map((g) => (
                      <option key={g} value={g} className="bg-[#141210]">
                        {GENRE_LABELS[g]}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label htmlFor="up-short" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                  Sinopsis corta *
                </label>
                <textarea
                  id="up-short"
                  rows={2}
                  value={shortSynopsis}
                  onChange={(e) => setShortSynopsis(e.target.value)}
                  placeholder="Resume en dos líneas el gancho de la historia..."
                  className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none resize-none"
                />
              </div>

              <div>
                <label htmlFor="up-full" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                  Sinopsis completa (opcional)
                </label>
                <textarea
                  id="up-full"
                  rows={3}
                  value={fullSynopsis}
                  onChange={(e) => setFullSynopsis(e.target.value)}
                  placeholder="Desarrolla el mundo, tono y conflicto principal..."
                  className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none resize-none"
                />
              </div>

              {/* Sección de capítulos: creación simple vs edición completa */}
              {!editingWork ? (
                <>
                  <div className="grid grid-cols-1 sm:grid-cols-[1fr_130px] gap-4">
                    <div>
                      <label htmlFor="up-ch-title" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                        Título del Capítulo 1
                      </label>
                      <input
                        id="up-ch-title"
                        type="text"
                        value={firstChapterTitle}
                        onChange={(e) => setFirstChapterTitle(e.target.value)}
                        className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] focus:border-amber-600 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label htmlFor="up-ch-dur" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                        Duración (min)
                      </label>
                      <input
                        id="up-ch-dur"
                        type="number"
                        min={1}
                        max={180}
                        value={firstChapterDurationMin}
                        onChange={(e) => setFirstChapterDurationMin(Number(e.target.value))}
                        className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] tabular-nums focus:border-amber-600 focus:outline-none"
                      />
                    </div>
                  </div>

                  {format === 'novel' && (
                    <div>
                      <label htmlFor="up-ch-text" className="block text-xs font-medium text-[#c9bfb2] mb-1.5">
                        Fragmento inicial de la novela
                      </label>
                      <textarea
                        id="up-ch-text"
                        rows={3}
                        value={firstChapterText}
                        onChange={(e) => setFirstChapterText(e.target.value)}
                        placeholder="Escribe los primeros párrafos para que los lectores puedan probar el lector..."
                        className="w-full rounded-lg border border-[#2f2923] bg-[#0f0d0b] px-3 py-2 text-sm text-[#f4efe6] placeholder:text-[#6e655a] focus:border-amber-600 focus:outline-none resize-none"
                      />
                    </div>
                  )}
                </>
              ) : (
                <div className="space-y-3 pt-2 border-t border-[#24201c]">
                  <div className="flex items-center justify-between">
                    <h3 className="text-xs font-semibold text-[#c9bfb2] tracking-wide">
                      Capítulos ({editChapters.length})
                    </h3>
                    <button
                      type="button"
                      onClick={addEditChapter}
                      className="inline-flex items-center gap-1 text-xs font-medium text-amber-400 hover:text-amber-300 cursor-pointer"
                    >
                      <Plus className="h-3.5 w-3.5" aria-hidden="true" />
                      Añadir capítulo
                    </button>
                  </div>

                  <div className="space-y-3 max-h-64 overflow-y-auto pr-1">
                    {editChapters.map((ch, idx) => (
                      <div
                        key={ch.id ?? `new-${idx}`}
                        className="rounded-xl border border-[#2a2520] bg-[#0f0d0b] p-3.5 space-y-2.5"
                      >
                        <div className="flex items-center gap-2">
                          <span className="text-xs font-semibold text-[#8f8579] tabular-nums">
                            {String(idx + 1).padStart(2, '0')}.
                          </span>
                          <input
                            type="text"
                            value={ch.title}
                            onChange={(e) => updateEditChapter(idx, { title: e.target.value })}
                            placeholder="Título del capítulo"
                            className="flex-1 rounded-md border border-[#2f2923] bg-[#141210] px-2.5 py-1.5 text-xs text-[#f4efe6] focus:border-amber-600 focus:outline-none"
                          />
                          <input
                            type="number"
                            min={1}
                            max={240}
                            value={ch.durationMin}
                            onChange={(e) =>
                              updateEditChapter(idx, { durationMin: Number(e.target.value) })
                            }
                            aria-label="Duración en minutos"
                            className="w-16 rounded-md border border-[#2f2923] bg-[#141210] px-2 py-1.5 text-xs text-[#f4efe6] tabular-nums focus:border-amber-600 focus:outline-none"
                          />
                          <span className="text-[11px] text-[#8f8579]">min</span>
                          {editChapters.length > 1 && (
                            <button
                              type="button"
                              onClick={() => removeEditChapter(idx)}
                              aria-label="Eliminar capítulo"
                              className="p-1 text-[#8f8579] hover:text-amber-400 cursor-pointer"
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                            </button>
                          )}
                        </div>

                        <input
                          type="text"
                          value={ch.summary}
                          onChange={(e) => updateEditChapter(idx, { summary: e.target.value })}
                          placeholder="Resumen breve del capítulo"
                          className="w-full rounded-md border border-[#2f2923] bg-[#141210] px-2.5 py-1.5 text-xs text-[#d9cfc2] focus:border-amber-600 focus:outline-none"
                        />

                        {format === 'novel' && (
                          <textarea
                            rows={2}
                            value={ch.novelText ?? ''}
                            onChange={(e) => updateEditChapter(idx, { novelText: e.target.value })}
                            placeholder="Texto del capítulo de novela (separa párrafos con Enter)..."
                            className="w-full rounded-md border border-[#2f2923] bg-[#141210] px-2.5 py-1.5 text-xs text-[#d9cfc2] focus:border-amber-600 focus:outline-none resize-none"
                          />
                        )}

                        <label className="inline-flex items-center gap-2 text-xs text-[#a69c8f] cursor-pointer">
                          <input
                            type="checkbox"
                            checked={ch.isPremium}
                            onChange={(e) =>
                              updateEditChapter(idx, { isPremium: e.target.checked })
                            }
                            className="h-3.5 w-3.5 accent-amber-600"
                          />
                          Capítulo Premium (requiere Plus)
                        </label>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <label className="flex items-center gap-2.5 text-sm text-[#d9cfc2] cursor-pointer pt-1">
                <input
                  type="checkbox"
                  checked={isNsfw}
                  onChange={(e) => setIsNsfw(e.target.checked)}
                  className="h-4 w-4 rounded border-[#3a332c] bg-[#0f0d0b] accent-amber-600"
                />
                Marcar como contenido adulto (+18) con portada desenfocada
              </label>

              <div className="flex items-center justify-end gap-3 pt-4 border-t border-[#24201c]">
                <button
                  type="button"
                  onClick={closeUploadModal}
                  className="rounded-lg border border-[#302923] px-4 py-2.5 text-sm font-medium text-[#d9cfc2] hover:bg-[#1e1a16] transition-colors cursor-pointer"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="rounded-lg bg-amber-600 px-5 py-2.5 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 disabled:opacity-60 transition-colors cursor-pointer"
                >
                  {submitting
                    ? 'Guardando...'
                    : editingWork
                    ? 'Guardar cambios'
                    : 'Publicar obra'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Drawer lateral de Perfil de Usuario / Administrador */}
      {profileDrawerOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Perfil de usuario"
          className="fixed inset-0 z-50 flex justify-end bg-black/70 backdrop-blur-sm"
          onClick={closeProfileDrawer}
        >
          <div
            className="h-full w-full max-w-sm border-l border-[#2a2520] bg-[#141210] p-6 overflow-y-auto flex flex-col"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Cabecera del perfil */}
            <div className="flex items-center justify-between border-b border-[#24201c] pb-4">
              <div className="flex items-center gap-3 min-w-0">
                <div
                  className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-full border ${
                    isAdmin
                      ? 'bg-amber-500/20 border-amber-500 text-amber-300'
                      : 'bg-[#211c17] border-[#332c25] text-amber-400'
                  }`}
                >
                  {isAdmin ? (
                    <Shield className="h-5 w-5" aria-hidden="true" />
                  ) : (
                    <User className="h-5 w-5" aria-hidden="true" />
                  )}
                </div>
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-[#f4efe6] truncate">
                    {currentUser ? currentUser.displayName : 'Invitado'}
                  </p>
                  <p className="text-xs text-[#a69c8f] truncate">
                    {isAdmin
                      ? 'Administrador · Cuenta única'
                      : currentUser
                      ? `@${currentUser.username} · Usuario`
                      : 'Sin sesión iniciada'}
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={closeProfileDrawer}
                aria-label="Cerrar perfil"
                className="text-[#8f8579] hover:text-[#f4efe6] cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Invitado: acceso / registro */}
            {!currentUser && (
              <div className="mt-5 rounded-xl border border-[#2d2721] bg-[#0f0d0b] p-4 space-y-3">
                <p className="text-xs text-[#d9cfc2] leading-relaxed">
                  Inicia sesión con tu cuenta o crea un nuevo perfil de <strong className="text-[#f4efe6]">Usuario</strong>. La administración está reservada a la cuenta única <code className="text-amber-400">admin</code>.
                </p>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      closeProfileDrawer();
                      openAuthModal('login');
                    }}
                    className="rounded-lg bg-amber-600 py-2 text-xs font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
                  >
                    Iniciar sesión
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      closeProfileDrawer();
                      openAuthModal('register');
                    }}
                    className="rounded-lg border border-[#332c25] bg-[#181512] py-2 text-xs font-medium text-[#f4efe6] hover:border-amber-500/50 transition-colors cursor-pointer"
                  >
                    Crear cuenta
                  </button>
                </div>
              </div>
            )}

            {/* Herramientas exclusivas de Administrador */}
            {isAdmin && (
              <div className="mt-5 space-y-4">
                <div className="rounded-xl border border-amber-500/40 bg-amber-500/10 p-4">
                  <div className="flex items-center gap-2 text-amber-300 text-sm font-semibold">
                    <Shield className="h-4 w-4" aria-hidden="true" />
                    Permisos de Administrador
                  </div>
                  <p className="mt-1 text-xs text-[#d9cfc2] leading-relaxed">
                    Puedes subir nuevas novelas o audiolibros y editar cualquiera de las obras existentes en el catálogo.
                  </p>
                  <button
                    type="button"
                    onClick={() => {
                      closeProfileDrawer();
                      openUploadModal();
                    }}
                    className="mt-3 w-full inline-flex items-center justify-center gap-1.5 rounded-lg bg-amber-600 py-2 text-xs font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
                  >
                    <Plus className="h-3.5 w-3.5" aria-hidden="true" />
                    Subir nueva novela
                  </button>
                </div>

                <div>
                  <h3 className="text-xs font-semibold text-[#8f8579] tracking-wide">
                    Editar obras subidas ({allWorks.length})
                  </h3>
                  <ul className="mt-2.5 space-y-2 max-h-56 overflow-y-auto pr-1">
                    {allWorks.map((work) => (
                      <li
                        key={work.id}
                        className="flex items-center justify-between gap-2 rounded-lg border border-[#24201c] bg-[#0f0d0b] px-3 py-2"
                      >
                        <div className="min-w-0">
                          <p className="text-xs font-semibold text-[#f4efe6] truncate">
                            {work.title}
                          </p>
                          <p className="text-[11px] text-[#9c9286] truncate">
                            {FORMAT_LABELS[work.format]} · {work.chapters.length} cap.
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            closeProfileDrawer();
                            openEditModal(work);
                          }}
                          className="inline-flex items-center gap-1 rounded-md border border-amber-500/40 bg-amber-500/10 px-2.5 py-1 text-[11px] font-medium text-amber-300 hover:bg-amber-500/20 shrink-0 cursor-pointer"
                        >
                          <Pencil className="h-3 w-3" aria-hidden="true" />
                          Editar
                        </button>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            )}

            {/* Membresía Plus para usuarios/invitados */}
            {!isAdmin && !isPremiumMember && (
              <div className="mt-5 rounded-xl border border-amber-600/35 bg-amber-600/10 p-4">
                <div className="flex items-center gap-2 text-amber-400 text-sm font-semibold">
                  <Crown className="h-4 w-4" aria-hidden="true" />
                  Audionovelas Hero Plus
                </div>
                <p className="mt-1 text-xs text-[#d9cfc2] leading-relaxed">
                  Activa la prueba simulada para desbloquear todos los capítulos Premium del catálogo.
                </p>
                <button
                  type="button"
                  onClick={() => {
                    closeProfileDrawer();
                    openPremiumModal();
                  }}
                  className="mt-3 w-full rounded-lg bg-amber-600 py-2 text-xs font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
                >
                  Ver membresía
                </button>
              </div>
            )}

            <div className="mt-6 grid grid-cols-2 gap-3 text-center">
              <div className="rounded-xl border border-[#24201c] bg-[#0f0d0b] py-3 px-2">
                <p className="font-display text-xl font-semibold text-[#f4efe6] tabular-nums">
                  {uniqueFollowedAuthors.length}
                </p>
                <p className="text-[11px] text-[#9c9286]">Autores seguidos</p>
              </div>
              <div className="rounded-xl border border-[#24201c] bg-[#0f0d0b] py-3 px-2">
                <p className="font-display text-xl font-semibold text-[#f4efe6] tabular-nums">
                  {isAdmin ? createdWorksCount : historyItems.length}
                </p>
                <p className="text-[11px] text-[#9c9286]">
                  {isAdmin ? 'Subidas hoy' : 'En progreso'}
                </p>
              </div>
            </div>

            <div className="mt-7">
              <h3 className="text-xs font-semibold text-[#8f8579] tracking-wide">
                Continuar escuchando o leyendo
              </h3>
              {historyItems.length === 0 ? (
                <p className="mt-3 text-xs text-[#a69c8f]">Aún no tienes capítulos en progreso.</p>
              ) : (
                <ul className="mt-3 space-y-2.5">
                  {historyItems.map(({ work, chapter, prog }) => {
                    const pct = Math.min(
                      100,
                      Math.round((prog.positionSec / Math.max(1, prog.durationSec)) * 100)
                    );
                    return (
                      <li key={chapter.id}>
                        <button
                          type="button"
                          onClick={() => {
                            closeProfileDrawer();
                            onOpenWork(work);
                          }}
                          className="w-full rounded-xl border border-[#24201c] bg-[#0f0d0b] p-3 text-left hover:border-amber-500/40 transition-colors cursor-pointer"
                        >
                          <div className="flex items-center justify-between gap-2">
                            <p className="text-xs font-semibold text-[#f4efe6] truncate">
                              {chapter.title}
                            </p>
                            <span className="text-[11px] text-amber-400 tabular-nums shrink-0">
                              {pct}%
                            </span>
                          </div>
                          <p className="mt-0.5 text-[11px] text-[#9c9286] truncate">
                            {work.title} · {formatDuration(prog.positionSec)} / {formatDuration(prog.durationSec)}
                          </p>
                          <div className="mt-2 h-1 w-full rounded-full bg-[#24201c] overflow-hidden">
                            <div className="h-full bg-amber-500" style={{ width: `${pct}%` }} />
                          </div>
                        </button>
                      </li>
                    );
                  })}
                </ul>
              )}
            </div>

            <div className="mt-7">
              <h3 className="text-xs font-semibold text-[#8f8579] tracking-wide">
                Autores seguidos
              </h3>
              {uniqueFollowedAuthors.length === 0 ? (
                <p className="mt-3 text-xs text-[#a69c8f]">Aún no sigues a ningún autor.</p>
              ) : (
                <ul className="mt-3 space-y-2">
                  {uniqueFollowedAuthors.map((author) => (
                    <li
                      key={author.id}
                      className="flex items-center gap-2.5 text-sm text-[#e3dbd0]"
                    >
                      <UserCheck className="h-4 w-4 text-amber-400 shrink-0" aria-hidden="true" />
                      <span className="truncate">{author.name}</span>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            <div className="mt-auto pt-6 space-y-3">
              {currentUser && (
                <button
                  type="button"
                  onClick={() => void logout()}
                  className="w-full inline-flex items-center justify-center gap-2 rounded-lg border border-[#332c25] bg-[#191512] py-2.5 text-xs font-semibold text-[#e3dbd0] hover:border-amber-500/50 hover:text-amber-300 transition-colors cursor-pointer"
                >
                  <LogOut className="h-4 w-4" aria-hidden="true" />
                  Cerrar sesión
                </button>
              )}

              <div className="pt-3 border-t border-[#24201c] text-xs text-[#8f8579] flex items-center justify-between">
                <span className="inline-flex items-center gap-1.5">
                  <Headphones className="h-3.5 w-3.5" aria-hidden="true" />
                  Filtro +18
                </span>
                <span className={isAgeVerified ? 'text-amber-400' : 'text-[#a69c8f]'}>
                  {isAgeVerified ? 'Confirmado (+18)' : 'Protegido'}
                </span>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Notificaciones Toast */}
      {toasts.length > 0 && (
        <div
          aria-live="polite"
          className="fixed bottom-24 right-4 z-50 flex flex-col gap-2 max-w-xs sm:max-w-sm"
        >
          {toasts.map((toast) => (
            <div
              key={toast.id}
              className={`flex items-center justify-between gap-3 rounded-xl border px-4 py-3 text-xs sm:text-sm shadow-2xl ${
                toast.tone === 'amber'
                  ? 'border-amber-600/45 bg-[#191511] text-[#f4efe6]'
                  : 'border-[#332c25] bg-[#171411] text-[#e3dbd0]'
              }`}
            >
              <span>{toast.text}</span>
              <button
                type="button"
                onClick={() => dismissToast(toast.id)}
                aria-label="Cerrar notificación"
                className="text-[#8f8579] hover:text-[#f4efe6] shrink-0 cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            </div>
          ))}
        </div>
      )}
    </>
  );
};
