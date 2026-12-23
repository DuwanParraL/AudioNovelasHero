import React, { useCallback, useEffect, useState } from 'react';
import {
  type Chapter,
  type SortOption,
  type Work,
  type WorkFormat,
  type WorkGenre,
  fetchFeaturedWorks,
  fetchWorkById,
  fetchWorks,
} from './services/mockApi';
import { AudioProvider, useAudio } from './context/AudioContext';
import { LibraryProvider, useLibrary } from './context/LibraryContext';
import { Header } from './components/Header';
import { HeroCarousel } from './components/HeroCarousel';
import { CatalogSection } from './components/CatalogSection';
import { WorkDetailView } from './components/WorkDetailView';
import { NovelReader } from './components/NovelReader';
import { PersistentPlayer } from './components/PersistentPlayer';
import { GlobalModals } from './components/Modals';

type ActiveRoute =
  | { name: 'home' }
  | { name: 'detail'; workId: string }
  | { name: 'novel-reader'; workId: string; chapterId: string };

const AudionovelasHeroApp: React.FC = () => {
  const { playChapter, currentWork } = useAudio();
  const { catalogVersion, pushToast } = useLibrary();

  const [route, setRoute] = useState<ActiveRoute>({ name: 'home' });

  // Filtros del catálogo
  const [searchQuery, setSearchQuery] = useState('');
  const [format, setFormat] = useState<WorkFormat | 'all'>('all');
  const [genre, setGenre] = useState<WorkGenre | 'all'>('all');
  const [sort, setSort] = useState<SortOption>('popular');

  // Datos desde mockApi
  const [featured, setFeatured] = useState<{ week?: Work; day?: Work }>({});
  const [catalogWorks, setCatalogWorks] = useState<Work[]>([]);
  const [allWorksCache, setAllWorksCache] = useState<Work[]>([]);
  const [totalWorks, setTotalWorks] = useState(0);
  const [loadingCatalog, setLoadingCatalog] = useState(true);
  const [selectedWork, setSelectedWork] = useState<Work | null>(null);

  // Cargar obras destacadas y copia completa para perfil
  useEffect(() => {
    let active = true;
    void fetchFeaturedWorks().then((data) => {
      if (active) setFeatured(data);
    });
    void fetchWorks({ page: 1, pageSize: 50 }).then((res) => {
      if (active) setAllWorksCache(res.items);
    });
    return () => {
      active = false;
    };
  }, [catalogVersion]);

  // Consultar catálogo filtrado
  useEffect(() => {
    let active = true;
    setLoadingCatalog(true);
    void fetchWorks({ query: searchQuery, format, genre, sort, page: 1, pageSize: 24 }).then(
      (res) => {
        if (!active) return;
        setCatalogWorks(res.items);
        setTotalWorks(res.total);
        setLoadingCatalog(false);
      }
    );
    return () => {
      active = false;
    };
  }, [searchQuery, format, genre, sort, catalogVersion]);

  // Mantener actualizada la vista de detalle si cambia el seguimiento de autor
  useEffect(() => {
    if (route.name === 'home') return;
    let active = true;
    void fetchWorkById(route.workId).then((work) => {
      if (active && work) setSelectedWork(work);
    });
    return () => {
      active = false;
    };
  }, [route, catalogVersion]);

  const handleGoHome = useCallback(() => {
    setRoute({ name: 'home' });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, []);

  const handleQuickFormat = useCallback((nextFormat: WorkFormat | 'all') => {
    setFormat(nextFormat);
    setRoute({ name: 'home' });
    window.setTimeout(() => {
      const el = document.getElementById('catalogo');
      el?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 60);
  }, []);

  const handleDebouncedSearch = useCallback((query: string) => {
    setSearchQuery(query);
    if (query.trim()) {
      setRoute({ name: 'home' });
    }
  }, []);

  const handleOpenWork = useCallback((work: Work) => {
    setSelectedWork(work);
    setRoute({ name: 'detail', workId: work.id });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, []);

  const handleListenFirst = useCallback(
    (work: Work) => {
      const first = work.chapters[0];
      if (!first) return;
      playChapter(work, first);
      pushToast(`Reproduciendo “${first.title}” — ${work.title}`);
    },
    [playChapter, pushToast]
  );

  const handleOpenChapter = useCallback(
    (work: Work, chapter: Chapter) => {
      if (work.format === 'novel') {
        setSelectedWork(work);
        setRoute({ name: 'novel-reader', workId: work.id, chapterId: chapter.id });
        return;
      }
      playChapter(work, chapter);
    },
    [playChapter]
  );

  const handleUnlockAndPlay = useCallback(
    (work: Work, chapterId: string) => {
      const chapter = work.chapters.find((c) => c.id === chapterId);
      if (!chapter) return;
      handleOpenChapter(work, chapter);
    },
    [handleOpenChapter]
  );

  const activeChapter =
    selectedWork && route.name === 'novel-reader'
      ? selectedWork.chapters.find((c) => c.id === route.chapterId) ?? selectedWork.chapters[0]
      : null;

  return (
    <div className="min-h-screen bg-[#0c0b0a] text-[#f4efe6] flex flex-col">
      <Header
        searchQuery={searchQuery}
        onDebouncedSearch={handleDebouncedSearch}
        activeFormat={format}
        onQuickFormat={handleQuickFormat}
        onGoHome={handleGoHome}
      />

      {/* Espacio inferior dinámico cuando el reproductor persistente está activo */}
      <main className={`flex-1 ${currentWork ? 'pb-28 sm:pb-24' : 'pb-12'}`}>
        {route.name === 'home' && (
          <>
            <HeroCarousel
              weekWork={featured.week}
              dayWork={featured.day}
              onListenFirst={handleListenFirst}
              onOpenDetail={handleOpenWork}
            />
            <CatalogSection
              works={catalogWorks}
              total={totalWorks}
              loading={loadingCatalog}
              searchQuery={searchQuery}
              format={format}
              genre={genre}
              sort={sort}
              onFormatChange={setFormat}
              onGenreChange={setGenre}
              onSortChange={setSort}
              onClearFilters={() => {
                setSearchQuery('');
                setFormat('all');
                setGenre('all');
                setSort('popular');
              }}
              onSelectWork={handleOpenWork}
            />
          </>
        )}

        {route.name === 'detail' && selectedWork && (
          <WorkDetailView
            work={selectedWork}
            onBack={handleGoHome}
            onOpenChapter={handleOpenChapter}
          />
        )}

        {route.name === 'novel-reader' && selectedWork && activeChapter && (
          <NovelReader
            work={selectedWork}
            chapter={activeChapter}
            onBackToDetail={() => handleOpenWork(selectedWork)}
            onSelectChapter={(ch) => handleOpenChapter(selectedWork, ch)}
          />
        )}

      </main>

      {/* Pie de página editorial limpio */}
      <footer
        className={`border-t border-[#201c18] bg-[#0a0908] ${
          currentWork ? 'pb-24' : 'pb-8'
        } pt-8`}
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-[#8f8579]">
          <div className="flex items-center gap-3">
            <span className="font-display text-base font-semibold text-[#e3dbd0]">Audionovelas Hero</span>
            <span aria-hidden="true">·</span>
            <span>Audiolibros dramatizados y novelas independientes</span>
          </div>
          <p>© 2026 Audionovelas Hero. Datos simulados listos para integración con backend.</p>
        </div>
      </footer>

      {/* Reproductor de audio persistente: nunca se desmonta al cambiar de vista */}
      <PersistentPlayer onOpenWork={handleOpenWork} />

      {/* Modales y notificaciones globales */}
      <GlobalModals
        allWorks={allWorksCache}
        onOpenWork={handleOpenWork}
        onUnlockAndPlay={handleUnlockAndPlay}
      />
    </div>
  );
};

export default function App() {
  return (
    <LibraryProvider>
      <AudioProvider>
        <AudionovelasHeroApp />
      </AudioProvider>
    </LibraryProvider>
  );
}
