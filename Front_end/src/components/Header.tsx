import React, { useEffect, useState } from 'react';
import { LogIn, Plus, Search, Shield, User, X } from 'lucide-react';
import type { WorkFormat } from '../services/mockApi';
import { useLibrary } from '../context/LibraryContext';

interface HeaderProps {
  searchQuery: string;
  onDebouncedSearch: (query: string) => void;
  activeFormat: WorkFormat | 'all';
  onQuickFormat: (format: WorkFormat | 'all') => void;
  onGoHome: () => void;
}

const QUICK_FILTERS: { id: WorkFormat; label: string }[] = [
  { id: 'audiobook', label: 'Audiolibros' },
  { id: 'novel', label: 'Novelas' },
];

export const Header: React.FC<HeaderProps> = ({
  searchQuery,
  onDebouncedSearch,
  activeFormat,
  onQuickFormat,
  onGoHome,
}) => {
  const {
    currentUser,
    isAdmin,
    openUploadModal,
    openProfileDrawer,
    openAuthModal,
    isPremiumMember,
  } = useLibrary();

  const [localQuery, setLocalQuery] = useState(searchQuery);
  const [mobileSearchOpen, setMobileSearchOpen] = useState(false);

  // Sincronizar si el estado externo se limpia
  useEffect(() => {
    setLocalQuery(searchQuery);
  }, [searchQuery]);

  // Debounce de 300ms para evitar consultas en cada tecla
  useEffect(() => {
    const timer = window.setTimeout(() => {
      if (localQuery !== searchQuery) {
        onDebouncedSearch(localQuery);
      }
    }, 300);
    return () => window.clearTimeout(timer);
  }, [localQuery, onDebouncedSearch, searchQuery]);

  return (
    <header className="sticky top-0 z-30 border-b border-[#24201c] bg-[#0c0b0a]/90 backdrop-blur-md">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex h-16 items-center justify-between gap-4 lg:gap-8">
          {/* Marca */}
          <button
            type="button"
            onClick={onGoHome}
            className="font-display text-lg sm:text-xl lg:text-2xl font-semibold tracking-tight text-[#f4efe6] hover:text-amber-400 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            Audionovelas Hero
          </button>

          {/* Filtros rápidos de navegación (escritorio) */}
          <nav
            aria-label="Filtros rápidos de formato"
            className="hidden md:flex items-center gap-6 text-sm font-medium text-[#a69c8f]"
          >
            {QUICK_FILTERS.map((item) => {
              const isActive = activeFormat === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => onQuickFormat(isActive ? 'all' : item.id)}
                  className={`relative py-1 whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                    isActive
                      ? 'text-amber-400'
                      : 'text-[#a69c8f] hover:text-[#f4efe6]'
                  }`}
                >
                  {item.label}
                  {isActive && (
                    <span className="absolute left-0 right-0 -bottom-[21px] h-[2px] bg-amber-500" />
                  )}
                </button>
              );
            })}
          </nav>

          {/* Buscador con debounce (escritorio) */}
          <div className="hidden lg:flex relative flex-1 max-w-xs">
            <Search
              className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-[#8c8276]"
              aria-hidden="true"
            />
            <input
              type="search"
              value={localQuery}
              onChange={(e) => setLocalQuery(e.target.value)}
              placeholder="Buscar título o autor..."
              aria-label="Buscar obras por título o autor"
              className="w-full rounded-lg border border-[#2a2520] bg-[#141210] py-2 pl-9 pr-8 text-sm text-[#f4efe6] placeholder:text-[#786f64] focus:border-amber-600/70 focus:outline-none transition-colors"
            />
            {localQuery && (
              <button
                type="button"
                onClick={() => {
                  setLocalQuery('');
                  onDebouncedSearch('');
                }}
                aria-label="Limpiar búsqueda"
                className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[#8c8276] hover:text-[#f4efe6] cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            )}
          </div>

          {/* Acciones derecha */}
          <div className="flex items-center gap-2 sm:gap-3 shrink-0">
            <button
              type="button"
              onClick={() => setMobileSearchOpen((v) => !v)}
              aria-label={mobileSearchOpen ? 'Cerrar buscador' : 'Abrir buscador'}
              className="lg:hidden flex h-10 w-10 items-center justify-center rounded-lg text-[#c9bfb2] hover:bg-[#1c1815] hover:text-[#f4efe6] transition-colors cursor-pointer"
            >
              {mobileSearchOpen ? <X className="h-5 w-5" /> : <Search className="h-5 w-5" />}
            </button>

            {isAdmin && (
              <button
                type="button"
                onClick={openUploadModal}
                className="flex items-center gap-1.5 rounded-lg bg-amber-600 px-3.5 py-2 text-xs sm:text-sm font-semibold text-[#0c0b0a] hover:bg-amber-500 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Plus className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span className="hidden sm:inline">Subir Obra</span>
                <span className="sm:hidden">Subir</span>
              </button>
            )}

            {!currentUser && (
              <button
                type="button"
                onClick={() => openAuthModal('login')}
                className="hidden sm:inline-flex items-center gap-1.5 rounded-lg border border-[#332c25] bg-[#141210] px-3.5 py-2 text-xs sm:text-sm font-medium text-[#f4efe6] hover:border-amber-500/60 hover:text-amber-300 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <LogIn className="h-4 w-4 shrink-0" aria-hidden="true" />
                Iniciar sesión
              </button>
            )}

            <button
              type="button"
              onClick={openProfileDrawer}
              aria-label="Abrir perfil de usuario"
              title={
                isAdmin
                  ? 'Administrador'
                  : currentUser
                  ? `${currentUser.displayName} · Usuario`
                  : isPremiumMember
                  ? 'Invitado · Plus'
                  : 'Perfil'
              }
              className={`relative flex h-10 w-10 items-center justify-center rounded-full border transition-colors cursor-pointer ${
                isAdmin
                  ? 'border-amber-500 bg-amber-500/20 text-amber-300'
                  : currentUser
                  ? 'border-amber-500/50 bg-[#1a1612] text-[#f4efe6]'
                  : 'border-[#2a2520] bg-[#141210] text-[#c9bfb2] hover:border-[#423a32] hover:text-[#f4efe6]'
              }`}
            >
              {isAdmin ? (
                <Shield className="h-4 w-4" aria-hidden="true" />
              ) : (
                <User className="h-4 w-4" aria-hidden="true" />
              )}
            </button>
          </div>
        </div>

        {/* Buscador y filtros desplegables en móvil/tablet */}
        {mobileSearchOpen && (
          <div className="border-t border-[#24201c] py-3 lg:hidden space-y-3">
            <div className="relative">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-[#8c8276]"
                aria-hidden="true"
              />
              <input
                type="search"
                value={localQuery}
                onChange={(e) => setLocalQuery(e.target.value)}
                placeholder="Buscar título, autor o género..."
                autoFocus
                className="w-full rounded-lg border border-[#2a2520] bg-[#141210] py-2.5 pl-9 pr-8 text-sm text-[#f4efe6] placeholder:text-[#786f64] focus:border-amber-600/70 focus:outline-none"
              />
              {localQuery && (
                <button
                  type="button"
                  onClick={() => {
                    setLocalQuery('');
                    onDebouncedSearch('');
                  }}
                  aria-label="Limpiar búsqueda"
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[#8c8276] hover:text-[#f4efe6]"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>

            <div className="flex items-center gap-4 overflow-x-auto text-xs font-medium md:hidden">
              {QUICK_FILTERS.map((item) => {
                const isActive = activeFormat === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      onQuickFormat(isActive ? 'all' : item.id);
                      setMobileSearchOpen(false);
                    }}
                    className={`py-1 whitespace-nowrap shrink-0 transition-colors ${
                      isActive ? 'text-amber-400 underline underline-offset-4' : 'text-[#a69c8f]'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}

              {!currentUser && (
                <button
                  type="button"
                  onClick={() => {
                    setMobileSearchOpen(false);
                    openAuthModal('login');
                  }}
                  className="ml-auto py-1 text-amber-400 whitespace-nowrap shrink-0"
                >
                  Iniciar sesión
                </button>
              )}
            </div>
          </div>
        )}
      </div>
    </header>
  );
};
