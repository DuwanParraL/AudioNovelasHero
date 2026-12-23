// Motor de audio atmosférico sintetizado con Web Audio API.
// Permite que el reproductor persistente suene de verdad sin depender de archivos MP3 externos.

import type { WorkGenre } from './mockApi';

interface GenrePreset {
  baseFreq: number;
  chordRatios: number[];
  noiseCutoff: number;
  noiseGain: number;
  pulseIntervalMs: number;
  pulseFreqs: number[];
  waveform: OscillatorType;
}

const GENRE_PRESETS: Record<WorkGenre, GenrePreset> = {
  terror: {
    baseFreq: 55, // A1 profundo
    chordRatios: [1, 1.059, 1.498], // disonancia oscura + quinta
    noiseCutoff: 420,
    noiseGain: 0.045,
    pulseIntervalMs: 3600,
    pulseFreqs: [110, 116.54, 98],
    waveform: 'sawtooth',
  },
  scifi: {
    baseFreq: 73.42, // D2
    chordRatios: [1, 1.5, 2.25], // armonía orbital
    noiseCutoff: 780,
    noiseGain: 0.025,
    pulseIntervalMs: 2800,
    pulseFreqs: [293.66, 329.63, 440, 392],
    waveform: 'triangle',
  },
  suspenso: {
    baseFreq: 65.41, // C2
    chordRatios: [1, 1.189, 1.498], // menor cinematográfico
    noiseCutoff: 540,
    noiseGain: 0.032,
    pulseIntervalMs: 2200,
    pulseFreqs: [196, 155.56, 130.81],
    waveform: 'triangle',
  },
  fantasia: {
    baseFreq: 82.41, // E2
    chordRatios: [1, 1.25, 1.5], // cálido
    noiseCutoff: 600,
    noiseGain: 0.018,
    pulseIntervalMs: 2600,
    pulseFreqs: [329.63, 392, 493.88, 369.99],
    waveform: 'sine',
  },
  comedia: {
    baseFreq: 98, // G2
    chordRatios: [1, 1.25, 1.5],
    noiseCutoff: 900,
    noiseGain: 0.008,
    pulseIntervalMs: 1700,
    pulseFreqs: [392, 493.88, 587.33, 440],
    waveform: 'sine',
  },
};

class AtmosphericAudioEngine {
  private ctx: AudioContext | null = null;
  private masterGain: GainNode | null = null;
  private droneNodes: OscillatorNode[] = [];
  private noiseSource: AudioBufferSourceNode | null = null;
  private pulseTimer: number | null = null;
  private currentGenre: WorkGenre = 'suspenso';
  private volume = 0.7;
  private muted = false;
  private playbackRate = 1;
  private playing = false;
  private pulseStep = 0;

  private ensureContext(): AudioContext | null {
    if (typeof window === 'undefined') return null;
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return null;

    if (!this.ctx) {
      this.ctx = new AudioCtx();
      this.masterGain = this.ctx.createGain();
      this.masterGain.gain.value = 0;
      this.masterGain.connect(this.ctx.destination);
    }
    return this.ctx;
  }

  private getTargetGain(): number {
    return this.muted ? 0 : this.volume * 0.28;
  }

  private stopLayers() {
    this.droneNodes.forEach((osc) => {
      try {
        osc.stop();
        osc.disconnect();
      } catch {
        // Ignorar si ya fue detenido
      }
    });
    this.droneNodes = [];

    if (this.noiseSource) {
      try {
        this.noiseSource.stop();
        this.noiseSource.disconnect();
      } catch {
        // Ignorar si ya fue detenido
      }
      this.noiseSource = null;
    }

    if (this.pulseTimer !== null) {
      window.clearInterval(this.pulseTimer);
      this.pulseTimer = null;
    }
  }

  private createNoiseBuffer(ctx: AudioContext): AudioBuffer {
    const bufferSize = ctx.sampleRate * 3;
    const buffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate);
    const data = buffer.getChannelData(0);
    let lastOut = 0;
    for (let i = 0; i < bufferSize; i++) {
      const white = Math.random() * 2 - 1;
      // Ruido marrón suave tipo lluvia/viento distante
      data[i] = (lastOut + 0.02 * white) / 1.02;
      lastOut = data[i];
      data[i] *= 2.8;
    }
    return buffer;
  }

  private triggerPulse() {
    if (!this.ctx || !this.masterGain || !this.playing) return;
    const preset = GENRE_PRESETS[this.currentGenre];
    const now = this.ctx.currentTime;
    const freq = preset.pulseFreqs[this.pulseStep % preset.pulseFreqs.length];
    this.pulseStep += 1;

    const osc = this.ctx.createOscillator();
    const filter = this.ctx.createBiquadFilter();
    const gain = this.ctx.createGain();

    osc.type = this.currentGenre === 'comedia' ? 'triangle' : 'sine';
    osc.frequency.setValueAtTime(freq, now);

    filter.type = 'lowpass';
    filter.frequency.setValueAtTime(this.currentGenre === 'terror' ? 500 : 1200, now);

    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.exponentialRampToValueAtTime(0.16, now + 0.08);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + 1.8 / Math.max(0.8, this.playbackRate));

    osc.connect(filter);
    filter.connect(gain);
    gain.connect(this.masterGain);

    osc.start(now);
    osc.stop(now + 2.1);
  }

  private buildLayers() {
    const ctx = this.ensureContext();
    if (!ctx || !this.masterGain) return;
    this.stopLayers();

    const preset = GENRE_PRESETS[this.currentGenre];

    // Capas de drone armónico filtrado
    preset.chordRatios.forEach((ratio, idx) => {
      const osc = ctx.createOscillator();
      const filter = ctx.createBiquadFilter();
      const g = ctx.createGain();

      osc.type = preset.waveform;
      osc.frequency.value = preset.baseFreq * ratio;

      filter.type = 'lowpass';
      filter.frequency.value = this.currentGenre === 'terror' ? 190 : 320;
      g.gain.value = idx === 0 ? 0.28 : 0.11;

      osc.connect(filter);
      filter.connect(g);
      g.connect(this.masterGain!);
      osc.start();
      this.droneNodes.push(osc);
    });

    // Capa de lluvia/viento distante
    const noise = ctx.createBufferSource();
    noise.buffer = this.createNoiseBuffer(ctx);
    noise.loop = true;

    const noiseFilter = ctx.createBiquadFilter();
    noiseFilter.type = 'lowpass';
    noiseFilter.frequency.value = preset.noiseCutoff;

    const noiseGain = ctx.createGain();
    noiseGain.gain.value = preset.noiseGain;

    noise.connect(noiseFilter);
    noiseFilter.connect(noiseGain);
    noiseGain.connect(this.masterGain);
    noise.start();
    this.noiseSource = noise;

    // Pulso cinematográfico periódico ajustado a la velocidad
    const interval = Math.max(700, Math.round(preset.pulseIntervalMs / this.playbackRate));
    this.triggerPulse();
    this.pulseTimer = window.setInterval(() => this.triggerPulse(), interval);
  }

  public start(genre: WorkGenre) {
    const ctx = this.ensureContext();
    if (!ctx || !this.masterGain) return;

    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {
        // Ignorar bloqueo automático si aún no hubo gesto del usuario
      });
    }

    const genreChanged = this.currentGenre !== genre;
    this.currentGenre = genre;
    this.playing = true;

    if (this.droneNodes.length === 0 || genreChanged) {
      this.buildLayers();
    }

    const now = ctx.currentTime;
    this.masterGain.gain.cancelScheduledValues(now);
    this.masterGain.gain.setTargetAtTime(this.getTargetGain(), now, 0.18);
  }

  public pause() {
    this.playing = false;
    if (!this.ctx || !this.masterGain) return;
    const now = this.ctx.currentTime;
    this.masterGain.gain.cancelScheduledValues(now);
    this.masterGain.gain.setTargetAtTime(0, now, 0.12);
    window.setTimeout(() => {
      if (!this.playing) {
        this.stopLayers();
      }
    }, 350);
  }

  public setVolume(value: number) {
    this.volume = Math.min(1, Math.max(0, value));
    if (this.ctx && this.masterGain && this.playing) {
      this.masterGain.gain.setTargetAtTime(this.getTargetGain(), this.ctx.currentTime, 0.06);
    }
  }

  public setMuted(muted: boolean) {
    this.muted = muted;
    if (this.ctx && this.masterGain && this.playing) {
      this.masterGain.gain.setTargetAtTime(this.getTargetGain(), this.ctx.currentTime, 0.06);
    }
  }

  public setPlaybackRate(rate: number) {
    this.playbackRate = rate;
    if (this.playing) {
      // Reiniciar temporizador de pulso para reflejar el nuevo ritmo
      if (this.pulseTimer !== null) {
        window.clearInterval(this.pulseTimer);
        const preset = GENRE_PRESETS[this.currentGenre];
        const interval = Math.max(700, Math.round(preset.pulseIntervalMs / this.playbackRate));
        this.pulseTimer = window.setInterval(() => this.triggerPulse(), interval);
      }
    }
  }
}

export const audioEngine = new AtmosphericAudioEngine();
