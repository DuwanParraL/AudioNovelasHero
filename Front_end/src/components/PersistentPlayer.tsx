import React, { useEffect, useRef, useState } from 'react';
import {
  Moon,
  Pause,
  Play,
  RotateCcw,
  RotateCw,
  SlidersHorizontal,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { formatDuration, type Work } from '../services/mockApi';
import { type SleepTimerMode, useAudio } from '../context/AudioContext';
import { WorkCover } from './WorkCover';

interface PersistentPlayerProps {
  onOpenWork: (work: Work) => void;
}

const SPEED_OPTIONS = [1, 1.25, 1.5, 2];

const SLEEP_OPTIONS: { value: SleepTimerMode; label: string }[] = [
  { value: null, label: 'Apagado' },
  { value: 5, label: '5 minutos' },
  { value: 15, label: '15 minutos' },
  { value: 30, label: '30 minutos' },
  { value: 60, label: '60 minutos' },
  { value: 'chapter', label: 'Fin del capítulo' },
];

export const PersistentPlayer: React.FC<PersistentPlayerProps> = ({ onOpenWork }) => {
  const {
    currentWork,
    currentChapter,
    isPlaying,
    currentTime,
    duration,
    playbackRate,
    volume,
    isMuted,
    sleepTimerMode,
    sleepRemainingSec,
    togglePlayPause,
    seek,
    skipBy,
    setPlaybackRate,
    setVolume,
    toggleMute,
    setSleepTimer,
    dismissPlayer,
  } = useAudio();

  const [sleepMenuOpen, setSleepMenuOpen] = useState(false);
  const [speedMenuOpen, setSpeedMenuOpen] = useState(false);
  const [mobileControlsOpen, setMobileControlsOpen] = useState(false);

  const sleepRef = useRef<HTMLDivElement>(null);
  const speedRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const onDocClick = (e: MouseEvent) => {
      if (sleepRef.current && !sleepRef.current.contains(e.target as Node)) {
        setSleepMenuOpen(false);
      }
      if (speedRef.current && !speedRef.current.contains(e.target as Node)) {
        setSpeedMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', onDocClick);
    return () => document.removeEventListener('mousedown', onDocClick);
  }, []);

  if (!currentWork || !currentChapter) return null;

  const pct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const volPct = isMuted ? 0 : Math.round(volume * 100);

  const sleepLabel =
    sleepTimerMode === 'chapter'
      ? 'Fin cap.'
      : sleepRemainingSec !== null
      ? formatDuration(sleepRemainingSec)
      : null;

  return (
    <aside
      aria-label="Reproductor de audio persistente"
      className="fixed bottom-0 inset-x-0 z-40 border-t border-[#2d2721] bg-[#12100e]/95 backdrop-blur-xl shadow-[0_-10px_40px_rgba(0,0,0,0.65)]"
    >
      {/* Barra de progreso interactiva superior (muy cómoda en móvil) */}
      <div className="relative h-1 w-full bg-[#26211c] sm:hidden">
        <div
          className="h-full bg-amber-500 transition-all duration-150"
          style={{ width: `${pct}%` }}
        />
      </div>

      {/* Panel desplegable de controles secundarios en móvil */}
      {mobileControlsOpen && (
        <div className="lg:hidden border-b border-[#24201c] bg-[#171411] px-4 py-3 space-y-3">
          {/* Seek móvil */}
          <div className="flex items-center gap-3">
            <span className="text-[11px] text-[#a69c8f] tabular-nums w-10">
              {formatDuration(currentTime)}
            </span>
            <input
              type="range"
              min={0}
              max={duration || 1}
              step={1}
              value={Math.min(currentTime, duration || 1)}
              onChange={(e) => seek(Number(e.target.value))}
              aria-label="Posición de reproducción"
              className="nocturna-range flex-1"
              style={{
                background: `linear-gradient(to right, #f59e0b ${pct}%, #332c25 ${pct}%)`,
                borderRadius: '9999px',
                height: '4px',
              }}
            />
            <span className="text-[11px] text-[#a69c8f] tabular-nums w-10 text-right">
              {formatDuration(duration)}
            </span>
          </div>

          {/* Saltos rápidos -15s / +15s en móvil */}
          <div className="flex items-center justify-center gap-3">
            <button
              type="button"
              onClick={() => skipBy(-15)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-[#2d2721] bg-[#211d19] px-3 py-1.5 text-xs font-medium text-[#e3dbd0] active:scale-95 cursor-pointer"
            >
              <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
              -15 s
            </button>
            <button
              type="button"
              onClick={() => skipBy(15)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-[#2d2721] bg-[#211d19] px-3 py-1.5 text-xs font-medium text-[#e3dbd0] active:scale-95 cursor-pointer"
            >
              <RotateCw className="h-3.5 w-3.5" aria-hidden="true" />
              +15 s
            </button>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3">
            {/* Velocidad móvil */}
            <div className="flex items-center gap-1">
              {SPEED_OPTIONS.map((spd) => (
                <button
                  key={spd}
                  type="button"
                  onClick={() => setPlaybackRate(spd)}
                  className={`px-2.5 py-1 rounded text-xs font-medium tabular-nums cursor-pointer ${
                    playbackRate === spd
                      ? 'bg-amber-600 text-[#0c0b0a] font-semibold'
                      : 'bg-[#211d19] text-[#c9bfb2]'
                  }`}
                >
                  {spd}x
                </button>
              ))}
            </div>

            {/* Volumen móvil */}
            <div className="flex items-center gap-2 min-w-[120px]">
              <button
                type="button"
                onClick={toggleMute}
                aria-label={isMuted ? 'Activar sonido' : 'Silenciar'}
                className="text-[#c9bfb2] hover:text-[#f4efe6] cursor-pointer"
              >
                {isMuted || volume === 0 ? (
                  <VolumeX className="h-4 w-4" />
                ) : (
                  <Volume2 className="h-4 w-4" />
                )}
              </button>
              <input
                type="range"
                min={0}
                max={1}
                step={0.02}
                value={isMuted ? 0 : volume}
                onChange={(e) => setVolume(Number(e.target.value))}
                aria-label="Volumen"
                className="nocturna-range w-24"
                style={{
                  background: `linear-gradient(to right, #f59e0b ${volPct}%, #332c25 ${volPct}%)`,
                  borderRadius: '9999px',
                  height: '4px',
                }}
              />
            </div>

            {/* Temporizador móvil */}
            <div className="flex items-center gap-2 w-full">
              <Moon className="h-3.5 w-3.5 text-amber-400 shrink-0" aria-hidden="true" />
              <select
                value={sleepTimerMode === null ? 'off' : String(sleepTimerMode)}
                onChange={(e) => {
                  const val = e.target.value;
                  if (val === 'off') setSleepTimer(null);
                  else if (val === 'chapter') setSleepTimer('chapter');
                  else setSleepTimer(Number(val) as SleepTimerMode);
                }}
                aria-label="Temporizador de apagado"
                className="flex-1 rounded-md border border-[#2d2721] bg-[#141210] px-2.5 py-1.5 text-xs text-[#f4efe6]"
              >
                {SLEEP_OPTIONS.map((opt) => (
                  <option
                    key={opt.label}
                    value={opt.value === null ? 'off' : String(opt.value)}
                    className="bg-[#141210]"
                  >
                    Temporizador: {opt.label}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </div>
      )}

      {/* Barra principal */}
      <div className="mx-auto max-w-7xl px-3 sm:px-6 lg:px-8 h-[72px] sm:h-[82px] flex items-center justify-between gap-3 lg:gap-6">
        {/* Izquierda: Carátula y título del capítulo actual */}
        <button
          type="button"
          onClick={() => onOpenWork(currentWork)}
          className="flex items-center gap-3 min-w-0 flex-1 sm:flex-none sm:w-[240px] lg:w-[270px] text-left group cursor-pointer"
        >
          <div className="h-11 w-11 sm:h-12 sm:w-12 shrink-0 overflow-hidden rounded-lg border border-[#2a2520] bg-[#181512]">
            <WorkCover work={currentWork} aspect="square" />
          </div>
          <div className="min-w-0">
            <p className="text-xs sm:text-sm font-semibold text-[#f4efe6] truncate group-hover:text-amber-400 transition-colors">
              {currentChapter.title}
            </p>
            <p className="text-[11px] sm:text-xs text-[#a69c8f] truncate">
              {currentWork.title}
            </p>
          </div>
        </button>

        {/* Centro: Controles de reproducción + barra interactiva seek */}
        <div className="flex flex-col items-center justify-center gap-1.5 sm:flex-1 max-w-xl">
          <div className="flex items-center gap-1.5 sm:gap-3">
            <button
              type="button"
              onClick={() => skipBy(-15)}
              aria-label="Retroceder 15 segundos"
              title="Retroceder 15 s"
              className="hidden sm:flex h-9 w-9 items-center justify-center rounded-full text-[#c9bfb2] hover:bg-[#221d19] hover:text-[#f4efe6] transition-colors cursor-pointer relative"
            >
              <RotateCcw className="h-4 w-4" aria-hidden="true" />
              <span className="sr-only">-15s</span>
            </button>

            <button
              type="button"
              onClick={togglePlayPause}
              aria-label={isPlaying ? 'Pausar reproducción' : 'Reanudar reproducción'}
              className="flex h-11 w-11 items-center justify-center rounded-full bg-amber-600 text-[#0c0b0a] hover:bg-amber-500 transition-transform active:scale-95 cursor-pointer shrink-0"
            >
              {isPlaying ? (
                <Pause className="h-5 w-5 fill-current" aria-hidden="true" />
              ) : (
                <Play className="h-5 w-5 fill-current ml-0.5" aria-hidden="true" />
              )}
            </button>

            <button
              type="button"
              onClick={() => skipBy(15)}
              aria-label="Adelantar 15 segundos"
              title="Adelantar 15 s"
              className="hidden sm:flex h-9 w-9 items-center justify-center rounded-full text-[#c9bfb2] hover:bg-[#221d19] hover:text-[#f4efe6] transition-colors cursor-pointer"
            >
              <RotateCw className="h-4 w-4" aria-hidden="true" />
              <span className="sr-only">+15s</span>
            </button>
          </div>

          {/* Barra interactiva de progreso (escritorio y tablet) */}
          <div className="hidden sm:flex w-full items-center gap-2.5">
            <span className="w-10 text-right text-[11px] text-[#a69c8f] tabular-nums">
              {formatDuration(currentTime)}
            </span>
            <input
              type="range"
              min={0}
              max={duration || 1}
              step={1}
              value={Math.min(currentTime, duration || 1)}
              onChange={(e) => seek(Number(e.target.value))}
              aria-label="Barra de progreso de reproducción"
              className="nocturna-range flex-1"
              style={{
                background: `linear-gradient(to right, #f59e0b ${pct}%, #332c25 ${pct}%)`,
                borderRadius: '9999px',
                height: '4px',
              }}
            />
            <span className="w-10 text-[11px] text-[#a69c8f] tabular-nums">
              {formatDuration(duration)}
            </span>
          </div>
        </div>

        {/* Derecha: Velocidad, temporizador de apagado, volumen y cierre */}
        <div className="flex items-center justify-end gap-1.5 sm:gap-2 lg:w-[270px] shrink-0">
          {/* Controles escritorio */}
          <div className="hidden lg:flex items-center gap-2">
            {/* Selector de velocidad */}
            <div ref={speedRef} className="relative">
              <button
                type="button"
                onClick={() => setSpeedMenuOpen((v) => !v)}
                aria-label="Cambiar velocidad de reproducción"
                className="rounded-md border border-[#2e2822] bg-[#181512] px-2.5 py-1.5 text-xs font-semibold text-[#e3dbd0] hover:border-amber-500/60 tabular-nums transition-colors whitespace-nowrap cursor-pointer"
              >
                {playbackRate}x
              </button>

              {speedMenuOpen && (
                <div className="absolute bottom-full right-0 mb-2 w-28 rounded-xl border border-[#2f2923] bg-[#171411] p-1.5 shadow-2xl">
                  {SPEED_OPTIONS.map((spd) => (
                    <button
                      key={spd}
                      type="button"
                      onClick={() => {
                        setPlaybackRate(spd);
                        setSpeedMenuOpen(false);
                      }}
                      className={`w-full rounded-lg px-3 py-1.5 text-left text-xs tabular-nums transition-colors cursor-pointer ${
                        playbackRate === spd
                          ? 'bg-amber-600/20 text-amber-400 font-semibold'
                          : 'text-[#d9cfc2] hover:bg-[#221d19]'
                      }`}
                    >
                      {spd}x
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Temporizador de apagado */}
            <div ref={sleepRef} className="relative">
              <button
                type="button"
                onClick={() => setSleepMenuOpen((v) => !v)}
                aria-label="Configurar temporizador de apagado"
                title="Temporizador de apagado"
                className={`inline-flex items-center gap-1.5 rounded-md border px-2 py-1.5 text-xs font-medium transition-colors whitespace-nowrap cursor-pointer ${
                  sleepTimerMode !== null
                    ? 'border-amber-500/60 bg-amber-500/15 text-amber-300'
                    : 'border-[#2e2822] bg-[#181512] text-[#c9bfb2] hover:text-[#f4efe6]'
                }`}
              >
                <Moon className="h-3.5 w-3.5" aria-hidden="true" />
                {sleepLabel && <span className="tabular-nums">{sleepLabel}</span>}
              </button>

              {sleepMenuOpen && (
                <div className="absolute bottom-full right-0 mb-2 w-44 rounded-xl border border-[#2f2923] bg-[#171411] p-1.5 shadow-2xl">
                  <p className="px-3 py-1.5 text-[11px] font-medium text-[#8f8579]">
                    Temporizador de apagado
                  </p>
                  {SLEEP_OPTIONS.map((opt) => (
                    <button
                      key={opt.label}
                      type="button"
                      onClick={() => {
                        setSleepTimer(opt.value);
                        setSleepMenuOpen(false);
                      }}
                      className={`w-full rounded-lg px-3 py-1.5 text-left text-xs transition-colors cursor-pointer ${
                        sleepTimerMode === opt.value
                          ? 'bg-amber-600/20 text-amber-400 font-semibold'
                          : 'text-[#d9cfc2] hover:bg-[#221d19]'
                      }`}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Volumen */}
            <div className="flex items-center gap-1.5 pl-1">
              <button
                type="button"
                onClick={toggleMute}
                aria-label={isMuted ? 'Activar sonido' : 'Silenciar'}
                className="flex h-8 w-8 items-center justify-center rounded-full text-[#c9bfb2] hover:text-[#f4efe6] transition-colors cursor-pointer"
              >
                {isMuted || volume === 0 ? (
                  <VolumeX className="h-4 w-4" aria-hidden="true" />
                ) : (
                  <Volume2 className="h-4 w-4" aria-hidden="true" />
                )}
              </button>
              <input
                type="range"
                min={0}
                max={1}
                step={0.02}
                value={isMuted ? 0 : volume}
                onChange={(e) => setVolume(Number(e.target.value))}
                aria-label="Control de volumen"
                className="nocturna-range w-20"
                style={{
                  background: `linear-gradient(to right, #f59e0b ${volPct}%, #332c25 ${volPct}%)`,
                  borderRadius: '9999px',
                  height: '4px',
                }}
              />
            </div>
          </div>

          {/* Botón de controles extra en móvil/tablet */}
          <button
            type="button"
            onClick={() => setMobileControlsOpen((v) => !v)}
            aria-label="Más controles de reproducción"
            className={`lg:hidden flex h-9 w-9 items-center justify-center rounded-lg border transition-colors cursor-pointer ${
              mobileControlsOpen || sleepTimerMode !== null
                ? 'border-amber-500/60 bg-amber-500/15 text-amber-300'
                : 'border-[#2e2822] bg-[#181512] text-[#c9bfb2]'
            }`}
          >
            <SlidersHorizontal className="h-4 w-4" aria-hidden="true" />
          </button>

          {/* Cerrar reproductor */}
          <button
            type="button"
            onClick={dismissPlayer}
            aria-label="Cerrar reproductor"
            title="Cerrar reproductor"
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#8f8579] hover:bg-[#221d19] hover:text-[#f4efe6] transition-colors cursor-pointer"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>
      </div>
    </aside>
  );
};
