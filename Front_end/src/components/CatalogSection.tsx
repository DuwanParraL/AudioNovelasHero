import React from 'react';
import { BookOpen, Eye, Headphones, Star } from 'lucide-react';
import {
  FORMAT_LABELS,
  GENRE_LABELS,
  SORT_LABELS,
  type SortOption,
  type Work,
  type WorkFormat,
  type WorkGenre,
  formatViews,
} from '../services/mockApi';
import { useLibrary } from '../context/LibraryContext';
import { WorkCover } from './WorkCover';

interface CatalogSectionProps {
  works: Work[];
  total: number;
  loading: boolean;
  searchQuery: string;
  format: WorkFormat | 'all';
  genre: WorkGenre | 'all';
  sort: SortOption;
  onFormatChange: (format: WorkFormat | 'all') => void;
  onGenreChange: (genre: WorkGenre | 'all') => void;
  onSortChange: (sort: SortOption) => void;
  onClearFilters: () => void;
  onSelectWork: (work: Work) => void;
}

const FORMAT_OPTIONS: { value: WorkFormat | 'all'; label: string }[] = [
  { value: 'all', label: 'Todos' },
  { value: 'audiobook', label: 'Audiolibro' },
  { value: 'novel', label: 'Novela' },
];

const GENRE_OPTIONS: { value: WorkGenre | 'all'; label: string }[] = [
  { value: 'all', label: 'Todos los géneros' },
  { value: 'terror', label: 'Terror' },
  { value: 'scifi', label: 'Sci-Fi' },
  { value: 'suspenso', label: 'Suspenso' },
  { value: 'fantasia', label: 'Fantasía' },
  { value: 'comedia', label: 'Comedia' },
];

const SORT_OPTIONS: SortOption[] = ['popular', 'recent', 'rating'];

function FormatIcon({ format }: { format: WorkFormat }) {
  if (format === 'audiobook') return <Headphones className="h-3.5 w-3.5" aria-hidden="true" />;
  return <BookOpen className="h-3.5 w-3.5" aria-hidden="true" />;
}

export const CatalogSection: React.FC<CatalogSectionProps> = ({
  works,
  total,
  loading,
  searchQuery,
  format,
  genre,
  sort,
  onFormatChange,
  onGenreChange,
  onSortChange,
  onClearFilters,
  onSelectWork,
}) => {
  const { isAgeVerified, openAgeModal } = useLibrary();

  const handleCardClick = (work: Work) => {
    if (work.isNsfw && !isAgeVerified) {
      openAgeModal(() => onSelectWork(work));
      return;
    }
    onSelectWork(work);
  };

  return (
    <section
      id="catalogo"
      className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-12 sm:py-16"
    >
      {/* Encabezado de sección */}
      <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between border-b border-[#24201c] pb-6">
        <div>
          <h2 className="font-display text-2xl sm:text-3xl font-semibold text-[#f4efe6] tracking-tight">
            Catálogo independiente
          </h2>
          <p className="mt-1.5 text-sm text-[#a69c8f] tabular-nums">
            {loading ? 'Actualizando selección...' : `${total} ${total === 1 ? 'obra disponible' : 'obras disponibles'}`}
            {searchQuery.trim() && (
              <>
                <span className="mx-2 text-[#5c5349]" aria-hidden="true">·</span>
                <span>Búsqueda: “{searchQuery.trim()}”</span>
              </>
            )}
          </p>
        </div>

        {/* Selector de formato (control segmentado funcional) */}
        <div
          role="tablist"
          aria-label="Filtrar por formato"
          className="inline-flex items-center gap-1 rounded-lg bg-[#141210] p-1 border border-[#24201c] overflow-x-auto max-w-full"
        >
          {FORMAT_OPTIONS.map((opt) => {
            const active = format === opt.value;
            return (
              <button
                key={opt.value}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => onFormatChange(opt.value)}
                className={`px-3 py-1.5 rounded-md text-xs font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                  active
                    ? 'bg-amber-600 text-[#0c0b0a] font-semibold'
                    : 'text-[#a69c8f] hover:text-[#f4efe6]'
                }`}
              >
                {opt.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Barra secundaria: Género y Orden */}
      <div className="mt-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-2 overflow-x-auto pb-1 sm:pb-0">
          {GENRE_OPTIONS.map((opt) => {
            const active = genre === opt.value;
            return (
              <button
                key={opt.value}
                type="button"
                onClick={() => onGenreChange(opt.value)}
                className={`px-3 py-1.5 rounded-md text-xs font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer border ${
                  active
                    ? 'border-amber-500/70 bg-amber-500/10 text-amber-300'
                    : 'border-transparent text-[#a69c8f] hover:text-[#f4efe6] hover:bg-[#171411]'
                }`}
              >
                {opt.label}
              </button>
            );
          })}
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <label htmlFor="catalog-sort" className="text-xs text-[#8f8579] whitespace-nowrap">
            Ordenar por
          </label>
          <select
            id="catalog-sort"
            value={sort}
            onChange={(e) => onSortChange(e.target.value as SortOption)}
            className="rounded-lg border border-[#2a2520] bg-[#141210] px-3 py-1.5 text-xs font-medium text-[#f4efe6] focus:border-amber-600/70 focus:outline-none cursor-pointer"
          >
            {SORT_OPTIONS.map((opt) => (
              <option key={opt} value={opt} className="bg-[#141210] text-[#f4efe6]">
                {SORT_LABELS[opt]}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Grid de obras */}
      {loading ? (
        <div className="mt-8 grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-x-5 gap-y-9">
          {Array.from({ length: 8 }).map((_, i) => (
            <div key={i} className="animate-pulse">
              <div className="aspect-[3/4] rounded-xl bg-[#181512]" />
              <div className="mt-3 h-4 w-3/4 rounded bg-[#1c1815]" />
              <div className="mt-2 h-3 w-1/2 rounded bg-[#171411]" />
            </div>
          ))}
        </div>
      ) : works.length === 0 ? (
        <div className="mt-12 rounded-2xl border border-[#24201c] bg-[#141210] px-6 py-16 text-center">
          <p className="font-display text-xl text-[#f4efe6]">
            No encontramos obras con esos filtros
          </p>
          <p className="mt-2 text-sm text-[#a69c8f] max-w-md mx-auto">
            Prueba otra combinación de género, formato o término de búsqueda.
          </p>
          <button
            type="button"
            onClick={onClearFilters}
            className="mt-5 rounded-lg bg-amber-600 px-4 py-2 text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors cursor-pointer"
          >
            Restablecer filtros
          </button>
        </div>
      ) : (
        <div className="mt-8 grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-x-5 gap-y-9">
          {works.map((work) => {
            const isBlurred = work.isNsfw && !isAgeVerified;
            return (
              <article
                key={work.id}
                onClick={() => handleCardClick(work)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    handleCardClick(work);
                  }
                }}
                tabIndex={0}
                role="button"
                aria-label={`Abrir ${work.title} de ${work.author.name}`}
                className="group flex flex-col cursor-pointer focus-visible:outline-amber-500 rounded-xl"
              >
                <div className="relative overflow-hidden rounded-xl border border-[#24201c] bg-[#141210] transition-transform duration-200 group-hover:-translate-y-1">
                  <WorkCover
                    work={work}
                    aspect="portrait"
                    blurred={isBlurred}
                    onUnlockClick={(e) => {
                      e.stopPropagation();
                      openAgeModal();
                    }}
                  />

                  {/* Etiqueta sutil de formato en esquina inferior con scrim */}
                  {!isBlurred && (
                    <div className="pointer-events-none absolute inset-x-0 bottom-0 flex items-center justify-between bg-gradient-to-t from-[#0c0b0a]/90 via-[#0c0b0a]/45 to-transparent px-3 pb-2.5 pt-8 text-[11px] font-medium text-[#f4efe6]">
                      <span className="inline-flex items-center gap-1.5">
                        <FormatIcon format={work.format} />
                        {FORMAT_LABELS[work.format]}
                      </span>
                      {work.isNsfw && (
                        <span className="text-[11px] font-semibold text-amber-400">
                          +18
                        </span>
                      )}
                    </div>
                  )}

                  {/* Marca discreta +18 cuando está desenfocada */}
                  {isBlurred && (
                    <span className="pointer-events-none absolute top-2.5 right-2.5 rounded bg-[#0c0b0a]/85 px-2 py-0.5 text-[11px] font-semibold text-amber-400 border border-amber-500/40">
                      +18
                    </span>
                  )}
                </div>

                {/* Metadatos editoriales limpios sin cápsulas */}
                <div className="mt-3 flex flex-col flex-1">
                  <h3 className="font-display text-base sm:text-[17px] font-semibold text-[#f4efe6] leading-snug group-hover:text-amber-400 transition-colors line-clamp-1">
                    {work.title}
                  </h3>
                  <p className="mt-0.5 text-xs sm:text-sm text-[#a69c8f] truncate">
                    {work.author.name}
                  </p>
                  <div className="mt-1.5 flex items-center gap-2 text-xs text-[#9c9286] tabular-nums">
                    <span>{GENRE_LABELS[work.genre]}</span>
                    <span aria-hidden="true">·</span>
                    <span className="inline-flex items-center gap-1 text-[#e3dbd0]">
                      <Star className="h-3 w-3 fill-amber-400 text-amber-400" aria-hidden="true" />
                      {work.rating.toFixed(1)}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span className="inline-flex items-center gap-1">
                      <Eye className="h-3 w-3" aria-hidden="true" />
                      {formatViews(work.views)}
                    </span>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
};
