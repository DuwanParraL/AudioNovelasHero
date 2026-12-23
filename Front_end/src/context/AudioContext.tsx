import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import {
  type Chapter,
  type PlaybackProgress,
  type Work,
  getInitialProgressMap,
  savePlaybackProgress,
} from '../services/mockApi';
import { audioEngine } from '../services/audioEngine';

export type SleepTimerMode = null | 5 | 15 | 30 | 60 | 'chapter';

interface AudioContextValue {
  currentWork: Work | null;
  currentChapter: Chapter | null;
  isPlaying: boolean;
  currentTime: number;
  duration: number;
  playbackRate: number;
  volume: number;
  isMuted: boolean;
  sleepTimerMode: SleepTimerMode;
  sleepRemainingSec: number | null;
  progressMap: Record<string, PlaybackProgress>;
  playChapter: (work: Work, chapter: Chapter, startAtSec?: number) => void;
  togglePlayPause: () => void;
  pausePlayback: () => void;
  seek: (seconds: number) => void;
  skipBy: (deltaSec: number) => void;
  setPlaybackRate: (rate: number) => void;
  setVolume: (vol: number) => void;
  toggleMute: () => void;
  setSleepTimer: (mode: SleepTimerMode) => void;
  updateExternalProgress: (progress: PlaybackProgress, reason: 'reading' | 'complete') => void;
  dismissPlayer: () => void;
}

const AudioContext = createContext<AudioContextValue | undefined>(undefined);

export const AudioProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [currentWork, setCurrentWork] = useState<Work | null>(null);
  const [currentChapter, setCurrentChapter] = useState<Chapter | null>(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [playbackRate, setPlaybackRateState] = useState(1);
  const [volume, setVolumeState] = useState(0.72);
  const [isMuted, setIsMuted] = useState(false);
  const [sleepTimerMode, setSleepTimerMode] = useState<SleepTimerMode>(null);
  const [sleepRemainingSec, setSleepRemainingSec] = useState<number | null>(null);
  const [progressMap, setProgressMap] = useState<Record<string, PlaybackProgress>>(() =>
    getInitialProgressMap()
  );

  // Refs para evitar cierres obsoletos en intervalos y asegurar guardado cada 30s exactos
  const currentWorkRef = useRef<Work | null>(null);
  const currentChapterRef = useRef<Chapter | null>(null);
  const currentTimeRef = useRef(0);
  const playbackRateRef = useRef(1);
  const isPlayingRef = useRef(false);
  const sleepModeRef = useRef<SleepTimerMode>(null);
  const playedSecondsSinceSaveRef = useRef(0);

  useEffect(() => {
    currentWorkRef.current = currentWork;
  }, [currentWork]);

  useEffect(() => {
    currentChapterRef.current = currentChapter;
  }, [currentChapter]);

  useEffect(() => {
    currentTimeRef.current = currentTime;
  }, [currentTime]);

  useEffect(() => {
    playbackRateRef.current = playbackRate;
  }, [playbackRate]);

  useEffect(() => {
    isPlayingRef.current = isPlaying;
  }, [isPlaying]);

  useEffect(() => {
    sleepModeRef.current = sleepTimerMode;
  }, [sleepTimerMode]);

  const persistProgress = useCallback(
    (
      reason: 'interval-30s' | 'pause' | 'chapter-change' | 'complete',
      explicitTime?: number,
      explicitCompleted?: boolean
    ) => {
      const work = currentWorkRef.current;
      const chapter = currentChapterRef.current;
      if (!work || !chapter) return;

      const pos = Math.min(chapter.durationSec, Math.max(0, explicitTime ?? currentTimeRef.current));
      const completed = explicitCompleted ?? pos >= chapter.durationSec - 1;

      const record: PlaybackProgress = {
        workId: work.id,
        chapterId: chapter.id,
        positionSec: pos,
        durationSec: chapter.durationSec,
        updatedAt: new Date().toISOString(),
        completed,
      };

      setProgressMap((prev) => ({
        ...prev,
        [chapter.id]: record,
      }));

      // Llamada simulada al backend (registra "Guardando progreso en servidor..." en consola)
      void savePlaybackProgress(record, reason);
    },
    []
  );

  const pausePlayback = useCallback(() => {
    if (!isPlayingRef.current) return;
    isPlayingRef.current = false;
    setIsPlaying(false);
    audioEngine.pause();
    playedSecondsSinceSaveRef.current = 0;
    persistProgress('pause');
  }, [persistProgress]);

  const playChapter = useCallback(
    (work: Work, chapter: Chapter, startAtSec?: number) => {
      const prevChapter = currentChapterRef.current;
      if (prevChapter && prevChapter.id !== chapter.id && currentTimeRef.current > 0) {
        persistProgress('chapter-change');
      }

      const existing = progressMap[chapter.id];
      const initialPos =
        typeof startAtSec === 'number'
          ? startAtSec
          : existing && !existing.completed
          ? existing.positionSec
          : 0;

      currentWorkRef.current = work;
      currentChapterRef.current = chapter;
      currentTimeRef.current = initialPos;
      playedSecondsSinceSaveRef.current = 0;

      setCurrentWork(work);
      setCurrentChapter(chapter);
      setCurrentTime(initialPos);
      setIsPlaying(true);
      isPlayingRef.current = true;

      audioEngine.setVolume(volume);
      audioEngine.setMuted(isMuted);
      audioEngine.setPlaybackRate(playbackRateRef.current);
      audioEngine.start(chapter.audioProfile ?? work.genre);
    },
    [isMuted, persistProgress, progressMap, volume]
  );

  const togglePlayPause = useCallback(() => {
    const work = currentWorkRef.current;
    const chapter = currentChapterRef.current;
    if (!work || !chapter) return;

    if (isPlayingRef.current) {
      pausePlayback();
    } else {
      const restartPos =
        currentTimeRef.current >= chapter.durationSec - 1 ? 0 : currentTimeRef.current;
      if (restartPos === 0) {
        setCurrentTime(0);
        currentTimeRef.current = 0;
      }
      isPlayingRef.current = true;
      setIsPlaying(true);
      audioEngine.setPlaybackRate(playbackRateRef.current);
      audioEngine.start(chapter.audioProfile ?? work.genre);
    }
  }, [pausePlayback]);

  const seek = useCallback((seconds: number) => {
    const chapter = currentChapterRef.current;
    if (!chapter) return;
    const clamped = Math.min(chapter.durationSec, Math.max(0, seconds));
    currentTimeRef.current = clamped;
    setCurrentTime(clamped);
    // Actualizar visualmente la barra de progreso en la ficha sin saturar el guardado
    setProgressMap((prev) => ({
      ...prev,
      [chapter.id]: {
        workId: chapter.workId,
        chapterId: chapter.id,
        positionSec: clamped,
        durationSec: chapter.durationSec,
        updatedAt: new Date().toISOString(),
        completed: clamped >= chapter.durationSec - 1,
      },
    }));
  }, []);

  const skipBy = useCallback(
    (deltaSec: number) => {
      seek(currentTimeRef.current + deltaSec);
    },
    [seek]
  );

  const setPlaybackRate = useCallback((rate: number) => {
    setPlaybackRateState(rate);
    playbackRateRef.current = rate;
    audioEngine.setPlaybackRate(rate);
  }, []);

  const setVolume = useCallback((vol: number) => {
    const clamped = Math.min(1, Math.max(0, vol));
    setVolumeState(clamped);
    audioEngine.setVolume(clamped);
    if (clamped > 0 && isMuted) {
      setIsMuted(false);
      audioEngine.setMuted(false);
    }
  }, [isMuted]);

  const toggleMute = useCallback(() => {
    setIsMuted((prev) => {
      const next = !prev;
      audioEngine.setMuted(next);
      return next;
    });
  }, []);

  const setSleepTimer = useCallback((mode: SleepTimerMode) => {
    setSleepTimerMode(mode);
    sleepModeRef.current = mode;
    if (mode === null || mode === 'chapter') {
      setSleepRemainingSec(null);
    } else {
      setSleepRemainingSec(mode * 60);
    }
  }, []);

  const updateExternalProgress = useCallback(
    (progress: PlaybackProgress, reason: 'reading' | 'complete') => {
      setProgressMap((prev) => ({
        ...prev,
        [progress.chapterId]: progress,
      }));
      void savePlaybackProgress(progress, reason);
    },
    []
  );

  const dismissPlayer = useCallback(() => {
    if (isPlayingRef.current) {
      pausePlayback();
    }
    setCurrentWork(null);
    setCurrentChapter(null);
    setCurrentTime(0);
    currentWorkRef.current = null;
    currentChapterRef.current = null;
    currentTimeRef.current = 0;
  }, [pausePlayback]);

  // Reloj maestro de reproducción persistente + guardado cada 30 segundos + temporizador de apagado
  useEffect(() => {
    if (!isPlaying) return;

    const tickMs = 250;
    const interval = window.setInterval(() => {
      const chapter = currentChapterRef.current;
      if (!chapter || !isPlayingRef.current) return;

      const advance = (tickMs / 1000) * playbackRateRef.current;
      const nextTime = currentTimeRef.current + advance;

      // Acumulador real de segundos reproduciendo para guardar exactamente cada 30s
      playedSecondsSinceSaveRef.current += tickMs / 1000;
      if (playedSecondsSinceSaveRef.current >= 30) {
        playedSecondsSinceSaveRef.current = 0;
        persistProgress('interval-30s', Math.min(chapter.durationSec, nextTime));
      }

      // Fin del capítulo
      if (nextTime >= chapter.durationSec) {
        currentTimeRef.current = chapter.durationSec;
        setCurrentTime(chapter.durationSec);
        isPlayingRef.current = false;
        setIsPlaying(false);
        audioEngine.pause();
        playedSecondsSinceSaveRef.current = 0;
        persistProgress('complete', chapter.durationSec, true);

        if (sleepModeRef.current === 'chapter') {
          setSleepTimerMode(null);
          sleepModeRef.current = null;
          setSleepRemainingSec(null);
        }
        return;
      }

      currentTimeRef.current = nextTime;
      setCurrentTime(nextTime);

      // Cuenta regresiva del temporizador de apagado (minutos)
      if (typeof sleepModeRef.current === 'number') {
        setSleepRemainingSec((prev) => {
          if (prev === null) return null;
          const nextRemaining = prev - tickMs / 1000;
          if (nextRemaining <= 0) {
            window.setTimeout(() => {
              pausePlayback();
              setSleepTimerMode(null);
              sleepModeRef.current = null;
            }, 0);
            return null;
          }
          return nextRemaining;
        });
      }
    }, tickMs);

    return () => window.clearInterval(interval);
  }, [isPlaying, pausePlayback, persistProgress]);

  return (
    <AudioContext.Provider
      value={{
        currentWork,
        currentChapter,
        isPlaying,
        currentTime,
        duration: currentChapter?.durationSec ?? 0,
        playbackRate,
        volume,
        isMuted,
        sleepTimerMode,
        sleepRemainingSec,
        progressMap,
        playChapter,
        togglePlayPause,
        pausePlayback,
        seek,
        skipBy,
        setPlaybackRate,
        setVolume,
        toggleMute,
        setSleepTimer,
        updateExternalProgress,
        dismissPlayer,
      }}
    >
      {children}
    </AudioContext.Provider>
  );
};

export function useAudio(): AudioContextValue {
  const ctx = useContext(AudioContext);
  if (!ctx) throw new Error('useAudio debe usarse dentro de AudioProvider');
  return ctx;
}
