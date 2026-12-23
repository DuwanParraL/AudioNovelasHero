import React, { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Headphones, Play, Star } from 'lucide-react';
import { FORMAT_LABELS, GENRE_LABELS, type Work } from '../services/mockApi';

interface HeroCarouselProps {
  weekWork?: Work;
  dayWork?: Work;
  onListenFirst: (work: Work) => void;
  onOpenDetail: (work: Work) => void;
}

interface SlideItem {
  label: string;
  work: Work;
}

export const HeroCarousel: React.FC<HeroCarouselProps> = ({
  weekWork,
  dayWork,
  onListenFirst,
  onOpenDetail,
}) => {
  const slides: SlideItem[] = [];
  if (weekWork) slides.push({ label: 'Obra de la semana', work: weekWork });
  if (dayWork) slides.push({ label: 'Obra del día', work: dayWork });

  const [activeIndex, setActiveIndex] = useState(0);
  const [imgErrors, setImgErrors] = useState<Record<string, boolean>>({});

  useEffect(() => {
    if (slides.length <= 1) return;
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % slides.length);
    }, 9000);
    return () => window.clearInterval(timer);
  }, [slides.length]);

  if (slides.length === 0) return null;

  const current = slides[activeIndex % slides.length];
  const { work, label } = current;
  const heroImage = work.heroUrl ?? work.coverUrl;
  const showImage = Boolean(heroImage && !imgErrors[work.id]);

  const goPrev = () => setActiveIndex((prev) => (prev - 1 + slides.length) % slides.length);
  const goNext = () => setActiveIndex((prev) => (prev + 1) % slides.length);

  return (
    <section
      aria-label="Obras destacadas"
      className="relative overflow-hidden border-b border-[#24201c] bg-[#0c0b0a]"
    >
      <div className="relative min-h-[420px] sm:min-h-[480px] lg:min-h-[520px] w-full flex items-end">
        {/* Fondo panorámico con scrim cinematográfico */}
        {showImage ? (
          <img
            src={heroImage}
            alt={`Escena panorámica de ${work.title}`}
            referrerPolicy="no-referrer"
            onError={() => setImgErrors((prev) => ({ ...prev, [work.id]: true }))}
            className="absolute inset-0 h-full w-full object-cover object-center transition-opacity duration-500"
          />
        ) : (
          <div className="absolute inset-0 bg-gradient-to-br from-[#231b12] via-[#14110e] to-[#0c0b0a]" />
        )}

        <div
          aria-hidden="true"
          className="absolute inset-0 bg-gradient-to-t from-[#0c0b0a] via-[#0c0b0a]/65 to-[#0c0b0a]/25"
        />
        <div
          aria-hidden="true"
          className="absolute inset-0 bg-gradient-to-r from-[#0c0b0a]/95 via-[#0c0b0a]/55 to-transparent"
        />

        {/* Contenido editorial */}
        <div className="relative z-10 mx-auto w-full max-w-7xl px-4 sm:px-6 lg:px-8 pb-10 pt-24 sm:pb-14">
          <div className="max-w-2xl">
            {/* Etiqueta limpia sin cápsula */}
            <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs sm:text-sm font-medium text-amber-400">
              <span>{label}</span>
              <span className="text-[#6e655a]" aria-hidden="true">·</span>
              <span className="text-[#d9cfc2]">{FORMAT_LABELS[work.format]}</span>
              <span className="text-[#6e655a]" aria-hidden="true">·</span>
              <span className="text-[#d9cfc2]">{GENRE_LABELS[work.genre]}</span>
              <span className="text-[#6e655a]" aria-hidden="true">·</span>
              <span className="inline-flex items-center gap-1 text-[#f4efe6] tabular-nums">
                <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" aria-hidden="true" />
                {work.rating.toFixed(1)}/5
              </span>
            </div>

            <h1 className="mt-3 font-display text-3xl sm:text-5xl lg:text-[3.5rem] font-semibold tracking-tight text-[#f4efe6] leading-[1.08] [text-wrap:balance]">
              {work.title}
            </h1>

            <p className="mt-3 text-sm sm:text-base text-[#cfc6b9] leading-relaxed max-w-xl">
              {work.shortSynopsis}
            </p>

            <div className="mt-2 text-xs text-[#9c9286]">
              Por <span className="text-[#e3dbd0] font-medium">{work.author.name}</span>
              {work.narrator && (
                <>
                  <span className="mx-2 text-[#5c544b]" aria-hidden="true">·</span>
                  <span>{work.narrator}</span>
                </>
              )}
            </div>

            {/* Acciones */}
            <div className="mt-6 flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={() => onListenFirst(work)}
                className="inline-flex items-center gap-2 rounded-lg bg-amber-600 px-5 py-3 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Play className="h-4 w-4 fill-current" aria-hidden="true" />
                Escuchar Capítulo 1
              </button>

              <button
                type="button"
                onClick={() => onOpenDetail(work)}
                className="inline-flex items-center gap-2 rounded-lg border border-[#3a332c] bg-[#141210]/75 px-5 py-3 text-sm font-medium text-[#f4efe6] hover:border-[#574c41] hover:bg-[#1c1815] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Headphones className="h-4 w-4 text-amber-400" aria-hidden="true" />
                Ver ficha y capítulos
              </button>
            </div>
          </div>

          {/* Controles del carrusel */}
          {slides.length > 1 && (
            <div className="mt-8 sm:mt-0 sm:absolute sm:right-6 lg:right-8 sm:bottom-14 flex items-center gap-4">
              <div className="flex items-center gap-2">
                {slides.map((slide, idx) => (
                  <button
                    key={slide.work.id}
                    type="button"
                    onClick={() => setActiveIndex(idx)}
                    aria-label={`Ver ${slide.label}: ${slide.work.title}`}
                    className={`h-1.5 rounded-full transition-all cursor-pointer ${
                      idx === activeIndex
                        ? 'w-8 bg-amber-500'
                        : 'w-2.5 bg-[#5c5349] hover:bg-[#8c8174]'
                    }`}
                  />
                ))}
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={goPrev}
                  aria-label="Obra destacada anterior"
                  className="flex h-10 w-10 items-center justify-center rounded-full border border-[#352e27] bg-[#141210]/80 text-[#f4efe6] hover:border-amber-500/60 hover:text-amber-400 transition-colors cursor-pointer"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={goNext}
                  aria-label="Siguiente obra destacada"
                  className="flex h-10 w-10 items-center justify-center rounded-full border border-[#352e27] bg-[#141210]/80 text-[#f4efe6] hover:border-amber-500/60 hover:text-amber-400 transition-colors cursor-pointer"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </section>
  );
};
