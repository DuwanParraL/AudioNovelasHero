import React, { useEffect, useState } from 'react';
import { ArrowLeft, ChevronLeft, ChevronRight, Headphones, Lock, Minus, Plus } from 'lucide-react';
import { type Chapter, type Work } from '../services/mockApi';
import { useAudio } from '../context/AudioContext';
import { useLibrary } from '../context/LibraryContext';

interface NovelReaderProps {
  work: Work;
  chapter: Chapter;
  onBackToDetail: () => void;
  onSelectChapter: (chapter: Chapter) => void;
}

export const NovelReader: React.FC<NovelReaderProps> = ({
  work,
  chapter,
  onBackToDetail,
  onSelectChapter,
}) => {
  const { playChapter, updateExternalProgress, currentChapter, isPlaying } = useAudio();
  const { isPremiumMember, openPremiumModal } = useLibrary();

  const [fontSize, setFontSize] = useState<number>(18);
  const [readProgress, setReadProgress] = useState<number>(0);

  const paragraphs = chapter.novelParagraphs?.length
    ? chapter.novelParagraphs
    : [chapter.summary, work.fullSynopsis];

  const currentIndex = work.chapters.findIndex((c) => c.id === chapter.id);
  const prevChapter = currentIndex > 0 ? work.chapters[currentIndex - 1] : null;
  const nextChapter =
    currentIndex >= 0 && currentIndex < work.chapters.length - 1
      ? work.chapters[currentIndex + 1]
      : null;

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'smooth' });
    setReadProgress(25);
  }, [chapter.id]);

  // Actualizar progreso de lectura al desplazarse
  useEffect(() => {
    const onScroll = () => {
      const scrollable = document.documentElement.scrollHeight - window.innerHeight;
      if (scrollable <= 0) {
        setReadProgress(100);
        return;
      }
      const pct = Math.min(100, Math.max(10, Math.round((window.scrollY / scrollable) * 100)));
      setReadProgress(pct);
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  const markProgressAndNavigate = (target: Chapter | 'back') => {
    const completed = readProgress >= 85 || target !== 'back';
    updateExternalProgress(
      {
        workId: work.id,
        chapterId: chapter.id,
        positionSec: completed
          ? chapter.durationSec
          : Math.round((readProgress / 100) * chapter.durationSec),
        durationSec: chapter.durationSec,
        updatedAt: new Date().toISOString(),
        completed,
      },
      completed ? 'complete' : 'reading'
    );

    if (target === 'back') {
      onBackToDetail();
      return;
    }

    if (target.isPremium && !isPremiumMember) {
      openPremiumModal({ work, chapter: target });
      return;
    }
    onSelectChapter(target);
  };

  const ambientActive = currentChapter?.id === chapter.id && isPlaying;

  return (
    <article className="mx-auto max-w-4xl px-4 sm:px-6 lg:px-8 py-8 sm:py-12">
      {/* Barra de control superior del lector */}
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#24201c] pb-4">
        <button
          type="button"
          onClick={() => markProgressAndNavigate('back')}
          className="inline-flex items-center gap-2 text-sm font-medium text-[#a69c8f] hover:text-[#f4efe6] transition-colors cursor-pointer"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Volver a {work.title}
        </button>

        <div className="flex items-center gap-3">
          {/* Audio ambiental opcional en reproductor persistente */}
          <button
            type="button"
            onClick={() => playChapter(work, chapter)}
            className={`inline-flex items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap cursor-pointer ${
              ambientActive
                ? 'border-amber-500/60 bg-amber-500/15 text-amber-300'
                : 'border-[#2e2822] bg-[#141210] text-[#c9bfb2] hover:text-[#f4efe6]'
            }`}
          >
            <Headphones className="h-3.5 w-3.5" aria-hidden="true" />
            {ambientActive ? 'Ambiente activo' : 'Escuchar ambiente'}
          </button>

          {/* Tamaño de tipografía */}
          <div className="inline-flex items-center rounded-lg border border-[#2a2520] bg-[#141210]">
            <button
              type="button"
              onClick={() => setFontSize((s) => Math.max(15, s - 1))}
              aria-label="Reducir tamaño de letra"
              className="flex h-8 w-8 items-center justify-center text-[#c9bfb2] hover:text-[#f4efe6] cursor-pointer"
            >
              <Minus className="h-3.5 w-3.5" />
            </button>
            <span className="px-2 text-xs text-[#9c9286] tabular-nums">{fontSize}px</span>
            <button
              type="button"
              onClick={() => setFontSize((s) => Math.min(24, s + 1))}
              aria-label="Aumentar tamaño de letra"
              className="flex h-8 w-8 items-center justify-center text-[#c9bfb2] hover:text-[#f4efe6] cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* Progreso de lectura */}
      <div className="h-0.5 w-full bg-[#24201c]">
        <div
          className="h-full bg-amber-500 transition-all duration-200"
          style={{ width: `${readProgress}%` }}
        />
      </div>

      {/* Columna editorial */}
      <div className="mx-auto max-w-[66ch] py-10 sm:py-14">
        <p className="text-xs font-medium text-amber-400">
          Capítulo {chapter.order} · {work.title}
        </p>
        <h1 className="mt-2 font-display text-3xl sm:text-4xl font-semibold text-[#f4efe6] leading-tight [text-wrap:balance]">
          {chapter.title}
        </h1>
        <p className="mt-2 text-sm text-[#a69c8f]">Por {work.author.name}</p>

        <div
          className="mt-10 space-y-6 text-[#e4ddd2] leading-[1.85]"
          style={{ fontSize: `${fontSize}px` }}
        >
          {paragraphs.map((paragraph, idx) => (
            <p key={idx} className={idx === 0 ? 'first-letter:font-display first-letter:text-5xl first-letter:float-left first-letter:mr-3 first-letter:leading-none first-letter:text-amber-400' : ''}>
              {paragraph}
            </p>
          ))}
        </div>

        {/* Navegación entre capítulos */}
        <div className="mt-14 pt-8 border-t border-[#24201c] flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3">
          {prevChapter ? (
            <button
              type="button"
              onClick={() => markProgressAndNavigate(prevChapter)}
              className="inline-flex items-center justify-center gap-2 rounded-lg border border-[#2e2822] bg-[#141210] px-4 py-2.5 text-sm font-medium text-[#e3dbd0] hover:border-amber-500/50 hover:text-amber-300 transition-colors cursor-pointer"
            >
              <ChevronLeft className="h-4 w-4" aria-hidden="true" />
              Anterior: {prevChapter.title}
            </button>
          ) : (
            <div />
          )}

          {nextChapter ? (
            <button
              type="button"
              onClick={() => markProgressAndNavigate(nextChapter)}
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-amber-600 px-5 py-2.5 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
            >
              {nextChapter.isPremium && !isPremiumMember && (
                <Lock className="h-4 w-4" aria-hidden="true" />
              )}
              Siguiente: {nextChapter.title}
              <ChevronRight className="h-4 w-4" aria-hidden="true" />
            </button>
          ) : (
            <button
              type="button"
              onClick={() => markProgressAndNavigate('back')}
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-amber-600 px-5 py-2.5 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
            >
              Finalizar y volver
            </button>
          )}
        </div>
      </div>
    </article>
  );
};
