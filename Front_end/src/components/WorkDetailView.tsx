import React from 'react';
import {
  ArrowLeft,
  BookOpen,
  Check,
  Eye,
  Headphones,
  Lock,
  Pause,
  Pencil,
  Play,
  Star,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import {
  FORMAT_LABELS,
  GENRE_LABELS,
  type Chapter,
  type Work,
  formatDuration,
  formatViews,
} from '../services/mockApi';
import { useAudio } from '../context/AudioContext';
import { useLibrary } from '../context/LibraryContext';
import { WorkCover } from './WorkCover';

interface WorkDetailViewProps {
  work: Work;
  onBack: () => void;
  onOpenChapter: (work: Work, chapter: Chapter) => void;
}

export const WorkDetailView: React.FC<WorkDetailViewProps> = ({
  work,
  onBack,
  onOpenChapter,
}) => {
  const { currentChapter, isPlaying, progressMap, togglePlayPause } = useAudio();
  const {
    isAdmin,
    openEditModal,
    isPremiumMember,
    followedAuthorIds,
    toggleFollowAuthor,
    openPremiumModal,
  } = useLibrary();

  const isFollowing = followedAuthorIds.includes(work.author.id);

  const handleChapterClick = (chapter: Chapter) => {
    const locked = chapter.isPremium && !isPremiumMember;
    if (locked) {
      openPremiumModal({ work, chapter });
      return;
    }
    if (work.format === 'audiobook' && currentChapter?.id === chapter.id) {
      togglePlayPause();
      return;
    }
    onOpenChapter(work, chapter);
  };

  const firstChapter = work.chapters[0];
  const primaryLabel =
    work.format === 'audiobook'
      ? currentChapter?.workId === work.id && isPlaying
        ? 'Pausar reproducción'
        : 'Escuchar Capítulo 1'
      : 'Leer Capítulo 1';

  return (
    <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-8 sm:py-12">
      {/* Navegación de regreso */}
      <button
        type="button"
        onClick={onBack}
        className="inline-flex items-center gap-2 text-sm font-medium text-[#a69c8f] hover:text-[#f4efe6] transition-colors cursor-pointer"
      >
        <ArrowLeft className="h-4 w-4" aria-hidden="true" />
        Volver al catálogo
      </button>

      {/* Cabecera de la obra */}
      <div className="mt-6 grid grid-cols-1 md:grid-cols-[260px_1fr] lg:grid-cols-[300px_1fr] gap-8 lg:gap-12 items-start">
        <div className="w-full max-w-[260px] md:max-w-none mx-auto md:mx-0">
          <div className="overflow-hidden rounded-xl border border-[#2a2520] bg-[#141210]">
            <WorkCover work={work} aspect="portrait" />
          </div>
        </div>

        <div>
          <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs sm:text-sm font-medium text-[#a69c8f]">
            <span className="inline-flex items-center gap-1.5 text-amber-400">
              {work.format === 'audiobook' ? (
                <Headphones className="h-3.5 w-3.5" aria-hidden="true" />
              ) : (
                <BookOpen className="h-3.5 w-3.5" aria-hidden="true" />
              )}
              {FORMAT_LABELS[work.format]}
            </span>
            <span aria-hidden="true">·</span>
            <span>{GENRE_LABELS[work.genre]}</span>
            {work.isNsfw && (
              <>
                <span aria-hidden="true">·</span>
                <span className="text-amber-400 font-semibold">+18</span>
              </>
            )}
            <span aria-hidden="true">·</span>
            <span className="inline-flex items-center gap-1 text-[#f4efe6] tabular-nums">
              <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" aria-hidden="true" />
              {work.rating.toFixed(1)}/5 ({work.ratingCount.toLocaleString('es-ES')})
            </span>
            <span aria-hidden="true">·</span>
            <span className="inline-flex items-center gap-1 tabular-nums">
              <Eye className="h-3.5 w-3.5" aria-hidden="true" />
              {formatViews(work.views)} vistas
            </span>
          </div>

          <h1 className="mt-3 font-display text-3xl sm:text-4xl lg:text-5xl font-semibold tracking-tight text-[#f4efe6] leading-[1.1] [text-wrap:balance]">
            {work.title}
          </h1>

          {work.narrator && (
            <p className="mt-2 text-sm text-[#a69c8f]">
              Dirección sonora: <span className="text-[#e3dbd0]">{work.narrator}</span>
            </p>
          )}

          {/* Bloque de autor con botón Seguir */}
          <div className="mt-6 flex flex-wrap items-center justify-between gap-4 border-y border-[#24201c] py-4">
            <div className="min-w-0">
              <p className="text-xs text-[#8f8579]">Autor</p>
              <p className="text-base font-semibold text-[#f4efe6] truncate">
                {work.author.name}
              </p>
              <p className="text-xs text-[#a69c8f] tabular-nums">
                {work.author.location} · {work.author.followersCount.toLocaleString('es-ES')} seguidores
              </p>
            </div>

            <button
              type="button"
              onClick={() => void toggleFollowAuthor(work.author.id, work.author.name)}
              className={`inline-flex items-center gap-2 rounded-lg px-4 py-2.5 text-sm font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer border ${
                isFollowing
                  ? 'border-amber-500/60 bg-amber-500/15 text-amber-300 hover:bg-amber-500/20'
                  : 'border-[#332c25] bg-[#1c1815] text-[#f4efe6] hover:border-amber-500/50 hover:text-amber-300'
              }`}
            >
              {isFollowing ? (
                <>
                  <UserCheck className="h-4 w-4" aria-hidden="true" />
                  Siguiendo
                </>
              ) : (
                <>
                  <UserPlus className="h-4 w-4" aria-hidden="true" />
                  Seguir
                </>
              )}
            </button>
          </div>

          {/* Sinopsis completa */}
          <div className="mt-6">
            <h2 className="text-xs font-semibold text-[#8f8579] tracking-wide">
              Sinopsis completa
            </h2>
            <p className="mt-2 text-sm sm:text-base text-[#d9cfc2] leading-relaxed max-w-3xl">
              {work.fullSynopsis}
            </p>
          </div>

          {/* CTA principal y edición para administrador */}
          <div className="mt-7 flex flex-wrap items-center gap-3">
            {firstChapter && (
              <button
                type="button"
                onClick={() => handleChapterClick(firstChapter)}
                className="inline-flex items-center gap-2 rounded-lg bg-amber-600 px-5 py-3 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                {work.format === 'audiobook' && currentChapter?.workId === work.id && isPlaying ? (
                  <Pause className="h-4 w-4 fill-current" aria-hidden="true" />
                ) : (
                  <Play className="h-4 w-4 fill-current" aria-hidden="true" />
                )}
                {primaryLabel}
              </button>
            )}

            {isAdmin && (
              <button
                type="button"
                onClick={() => openEditModal(work)}
                className="inline-flex items-center gap-2 rounded-lg border border-amber-500/50 bg-amber-500/10 px-4 py-3 text-sm font-medium text-amber-300 hover:bg-amber-500/20 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Pencil className="h-4 w-4" aria-hidden="true" />
                Editar obra
              </button>
            )}

            {work.format !== 'audiobook' && !isAdmin && (
              <span className="text-xs text-[#9c9286]">
                Incluye paisaje sonoro atmosférico opcional desde el reproductor.
              </span>
            )}
          </div>
        </div>
      </div>

      {/* Lista ordenada de capítulos */}
      <section className="mt-12 sm:mt-16" aria-label="Lista de capítulos">
        <div className="flex items-end justify-between border-b border-[#24201c] pb-4">
          <div>
            <h2 className="font-display text-2xl font-semibold text-[#f4efe6]">
              Capítulos
            </h2>
            <p className="mt-1 text-sm text-[#a69c8f] tabular-nums">
              {work.chapters.length} {work.chapters.length === 1 ? 'entrega' : 'entregas'} disponibles
            </p>
          </div>
          {!isPremiumMember && work.chapters.some((c) => c.isPremium) && (
            <button
              type="button"
              onClick={() => openPremiumModal()}
              className="text-xs sm:text-sm font-medium text-amber-400 hover:text-amber-300 underline underline-offset-4 whitespace-nowrap cursor-pointer"
            >
              Desbloquear con Plus
            </button>
          )}
        </div>

        <ul className="divide-y divide-[#201c18]">
          {work.chapters.map((chapter) => {
            const isLocked = chapter.isPremium && !isPremiumMember;
            const isCurrent = currentChapter?.id === chapter.id;
            const progress = progressMap[chapter.id];
            const pct = progress
              ? Math.min(100, Math.round((progress.positionSec / Math.max(1, progress.durationSec)) * 100))
              : 0;
            const isCompleted = Boolean(progress?.completed || pct >= 99);

            return (
              <li key={chapter.id}>
                <button
                  type="button"
                  onClick={() => handleChapterClick(chapter)}
                  className={`group w-full text-left py-4 px-3 -mx-3 rounded-xl transition-colors cursor-pointer flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between ${
                    isCurrent ? 'bg-[#1a1612]' : 'hover:bg-[#141210]'
                  }`}
                >
                  <div className="flex items-start gap-4 min-w-0 flex-1">
                    {/* Indicador numérico o acción */}
                    <div
                      className={`mt-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-full border transition-colors ${
                        isLocked
                          ? 'border-[#332c25] bg-[#141210] text-[#8f8579]'
                          : isCurrent && isPlaying
                          ? 'border-amber-500 bg-amber-600 text-[#0c0b0a]'
                          : 'border-[#352e27] bg-[#1c1815] text-[#f4efe6] group-hover:border-amber-500 group-hover:text-amber-400'
                      }`}
                    >
                      {isLocked ? (
                        <Lock className="h-4 w-4" aria-hidden="true" />
                      ) : isCurrent && isPlaying ? (
                        <Pause className="h-4 w-4 fill-current" aria-hidden="true" />
                      ) : (
                        <Play className="h-4 w-4 fill-current ml-0.5" aria-hidden="true" />
                      )}
                    </div>

                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5">
                        <span className="text-xs font-medium text-[#8f8579] tabular-nums">
                          {String(chapter.order).padStart(2, '0')}.
                        </span>
                        <span
                          className={`text-sm sm:text-base font-semibold truncate ${
                            isCurrent ? 'text-amber-400' : 'text-[#f4efe6]'
                          }`}
                        >
                          {chapter.title}
                        </span>
                      </div>

                      <p className="mt-1 text-xs sm:text-sm text-[#a69c8f] line-clamp-1">
                        {chapter.summary}
                      </p>

                      {/* Barra de progreso individual */}
                      <div className="mt-2.5 flex items-center gap-3 max-w-md">
                        <div className="h-1 flex-1 overflow-hidden rounded-full bg-[#2a2520]">
                          <div
                            className={`h-full rounded-full transition-all ${
                              isCompleted ? 'bg-amber-400' : 'bg-amber-600'
                            }`}
                            style={{ width: `${pct}%` }}
                          />
                        </div>
                        <span className="text-[11px] text-[#9c9286] tabular-nums whitespace-nowrap shrink-0">
                          {isCompleted ? (
                            <span className="inline-flex items-center gap-1 text-amber-400">
                              <Check className="h-3 w-3" aria-hidden="true" />
                              Completado
                            </span>
                          ) : pct > 0 ? (
                            `${pct}% completado`
                          ) : (
                            'Sin empezar'
                          )}
                        </span>
                      </div>
                    </div>
                  </div>

                  {/* Estado (Gratis / Premium) y duración */}
                  <div className="flex items-center justify-between sm:justify-end gap-4 pl-14 sm:pl-4 shrink-0 text-xs sm:text-sm">
                    <span
                      className={`font-medium whitespace-nowrap ${
                        isLocked
                          ? 'inline-flex items-center gap-1 text-amber-400'
                          : 'text-[#a69c8f]'
                      }`}
                    >
                      {isLocked ? (
                        <>
                          <Lock className="h-3.5 w-3.5" aria-hidden="true" />
                          Premium
                        </>
                      ) : chapter.isPremium ? (
                        'Desbloqueado'
                      ) : (
                        'Gratis'
                      )}
                    </span>

                    <span className="text-[#c9bfb2] tabular-nums whitespace-nowrap min-w-[48px] text-right">
                      {formatDuration(chapter.durationSec)}
                    </span>
                  </div>
                </button>
              </li>
            );
          })}
        </ul>
      </section>
    </div>
  );
};
