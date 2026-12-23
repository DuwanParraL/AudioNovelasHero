import React, { useState } from 'react';
import { EyeOff } from 'lucide-react';
import type { CoverVariant, Work } from '../services/mockApi';

interface WorkCoverProps {
  work: Work;
  aspect?: 'portrait' | 'square' | 'landscape';
  blurred?: boolean;
  onUnlockClick?: (e: React.MouseEvent) => void;
  className?: string;
}

const EDITORIAL_COVERS: Record<
  CoverVariant,
  { bg: string; accent: string; secondary: string; motif: 'eclipse' | 'tape' | 'door' | 'velvet' | 'waves' }
> = {
  'pension-eclipse': {
    bg: 'from-[#1a1510] via-[#12100d] to-[#0b0a09]',
    accent: '#d97706',
    secondary: '#453526',
    motif: 'eclipse',
  },
  'archivo-susurros': {
    bg: 'from-[#17191c] via-[#111214] to-[#0a0a0b]',
    accent: '#c28f52',
    secondary: '#37414a',
    motif: 'tape',
  },
  'manual-fantasmas': {
    bg: 'from-[#1c1610] via-[#15120e] to-[#0d0b09]',
    accent: '#f59e0b',
    secondary: '#4d3a23',
    motif: 'door',
  },
  'sangre-terciopelo': {
    bg: 'from-[#231113] via-[#160d0e] to-[#0b0809]',
    accent: '#b94a48',
    secondary: '#4a1d20',
    motif: 'velvet',
  },
  'custom-amber': {
    bg: 'from-[#1d160e] via-[#14100b] to-[#0b0907]',
    accent: '#d97706',
    secondary: '#4a3721',
    motif: 'waves',
  },
  'custom-crimson': {
    bg: 'from-[#211213] via-[#140d0e] to-[#0a0808]',
    accent: '#c0564d',
    secondary: '#462222',
    motif: 'eclipse',
  },
  'custom-slate': {
    bg: 'from-[#15191d] via-[#101214] to-[#0a0b0c]',
    accent: '#c89b62',
    secondary: '#2d3741',
    motif: 'tape',
  },
};

const EditorialSvgArtwork: React.FC<{ work: Work; variant: CoverVariant }> = ({ work, variant }) => {
  const theme = EDITORIAL_COVERS[variant] ?? EDITORIAL_COVERS['custom-amber'];

  return (
    <div
      className={`relative h-full w-full overflow-hidden bg-gradient-to-br ${theme.bg} flex flex-col justify-between p-5`}
    >
      {/* Sutil textura geométrica editorial */}
      <svg
        viewBox="0 0 300 400"
        className="absolute inset-0 h-full w-full opacity-90"
        preserveAspectRatio="xMidYMid slice"
        aria-hidden="true"
      >
        <defs>
          <radialGradient id={`glow-${work.id}`} cx="50%" cy="42%" r="48%">
            <stop offset="0%" stopColor={theme.accent} stopOpacity="0.34" />
            <stop offset="100%" stopColor={theme.accent} stopOpacity="0" />
          </radialGradient>
        </defs>

        <rect width="300" height="400" fill={`url(#glow-${work.id})`} />
        <rect
          x="16"
          y="16"
          width="268"
          height="368"
          fill="none"
          stroke={theme.secondary}
          strokeWidth="1"
          opacity="0.7"
        />

        {theme.motif === 'eclipse' && (
          <>
            <circle cx="150" cy="175" r="78" fill="none" stroke={theme.accent} strokeWidth="1.5" opacity="0.7" />
            <circle cx="150" cy="175" r="62" fill="#0c0b0a" stroke={theme.accent} strokeWidth="2.5" opacity="0.9" />
            <circle cx="164" cy="166" r="56" fill="#0c0b0a" />
            <line x1="40" y1="175" x2="260" y2="175" stroke={theme.secondary} strokeWidth="1" opacity="0.5" />
          </>
        )}

        {theme.motif === 'tape' && (
          <>
            <rect x="52" y="118" width="196" height="122" rx="10" fill="#0f0e0d" stroke={theme.accent} strokeWidth="1.2" opacity="0.85" />
            <circle cx="108" cy="172" r="24" fill="none" stroke={theme.accent} strokeWidth="1.5" />
            <circle cx="108" cy="172" r="6" fill={theme.accent} opacity="0.75" />
            <circle cx="192" cy="172" r="24" fill="none" stroke={theme.accent} strokeWidth="1.5" />
            <circle cx="192" cy="172" r="6" fill={theme.accent} opacity="0.75" />
            <line x1="132" y1="172" x2="168" y2="172" stroke={theme.secondary} strokeWidth="2" />
            <path d="M 76 226 L 224 226" stroke={theme.secondary} strokeWidth="2" strokeDasharray="6 6" />
          </>
        )}

        {theme.motif === 'door' && (
          <>
            <path d="M 96 270 L 96 130 A 54 54 0 0 1 204 130 L 204 270 Z" fill="#0d0b09" stroke={theme.accent} strokeWidth="1.8" opacity="0.9" />
            <path d="M 118 270 L 118 140 A 32 32 0 0 1 182 140 L 182 270" fill="none" stroke={theme.accent} strokeWidth="1" opacity="0.45" />
            <rect x="136" y="176" width="28" height="2" fill={theme.accent} opacity="0.7" />
            <circle cx="182" cy="204" r="4" fill={theme.accent} />
            <line x1="56" y1="270" x2="244" y2="270" stroke={theme.accent} strokeWidth="1.2" opacity="0.6" />
          </>
        )}

        {theme.motif === 'velvet' && (
          <>
            <path d="M 28 32 Q 90 190 54 368" fill="none" stroke={theme.accent} strokeWidth="1.6" opacity="0.65" />
            <path d="M 60 32 Q 112 190 80 368" fill="none" stroke={theme.secondary} strokeWidth="1.2" opacity="0.7" />
            <path d="M 272 32 Q 210 190 246 368" fill="none" stroke={theme.accent} strokeWidth="1.6" opacity="0.65" />
            <path d="M 240 32 Q 188 190 220 368" fill="none" stroke={theme.secondary} strokeWidth="1.2" opacity="0.7" />
            <circle cx="150" cy="186" r="42" fill="none" stroke={theme.accent} strokeWidth="1.4" opacity="0.8" />
            <circle cx="150" cy="186" r="14" fill={theme.accent} opacity="0.22" />
          </>
        )}

        {theme.motif === 'waves' && (
          <>
            {[0, 1, 2, 3, 4].map((idx) => (
              <path
                key={idx}
                d={`M 36 ${145 + idx * 24} Q 150 ${105 + idx * 20} 264 ${145 + idx * 24}`}
                fill="none"
                stroke={theme.accent}
                strokeWidth="1.4"
                opacity={0.75 - idx * 0.11}
              />
            ))}
          </>
        )}
      </svg>

      <div className="relative z-10 text-[11px] font-medium text-[#c9bfb2] tracking-wide">
        Audionovelas Hero · Original
      </div>

      <div className="relative z-10 mt-auto pt-6">
        <p className="font-display text-lg leading-tight text-[#f4efe6] font-semibold line-clamp-3">
          {work.title}
        </p>
        <p className="mt-1.5 text-xs text-[#a69c8f] truncate">{work.author.name}</p>
      </div>
    </div>
  );
};

export const WorkCover: React.FC<WorkCoverProps> = ({
  work,
  aspect = 'portrait',
  blurred = false,
  onUnlockClick,
  className = '',
}) => {
  const [imgError, setImgError] = useState(false);

  const aspectClass =
    aspect === 'portrait'
      ? 'aspect-[3/4]'
      : aspect === 'square'
      ? 'aspect-square'
      : 'aspect-video';

  const showImage = Boolean(work.coverUrl && !imgError);

  return (
    <div
      className={`relative overflow-hidden bg-[#141210] ${aspectClass} ${className}`}
    >
      <div
        className={`h-full w-full transition-transform duration-300 ${
          blurred ? 'blur-xl scale-110 brightness-50' : ''
        }`}
      >
        {showImage ? (
          <img
            src={work.coverUrl}
            alt={`Portada de ${work.title}`}
            referrerPolicy="no-referrer"
            onError={() => setImgError(true)}
            className="h-full w-full object-cover"
          />
        ) : (
          <EditorialSvgArtwork work={work} variant={work.coverVariant ?? 'custom-amber'} />
        )}
      </div>

      {/* Overlay de desenfoque para obras +18 sin confirmar */}
      {blurred && (
        <div className="absolute inset-0 flex flex-col items-center justify-center bg-[#0c0b0a]/55 p-4 text-center">
          <EyeOff className="h-6 w-6 text-amber-400 mb-2" aria-hidden="true" />
          <span className="text-sm font-semibold text-[#f4efe6]">Contenido +18</span>
          <span className="mt-1 text-xs text-[#c9bfb2] max-w-[160px]">
            Confirma tu edad para revelar esta portada
          </span>
          {onUnlockClick && (
            <button
              type="button"
              onClick={onUnlockClick}
              className="mt-3 px-3.5 py-2 rounded-lg bg-amber-600 hover:bg-amber-500 text-xs font-semibold text-[#0c0b0a] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              Confirmar edad
            </button>
          )}
        </div>
      )}
    </div>
  );
};
