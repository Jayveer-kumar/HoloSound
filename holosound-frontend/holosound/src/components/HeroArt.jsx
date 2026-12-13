// Original SVG artwork. Apni product photo lagani ho to is component ko <img> se replace kar do.
const RIDGE_BACK = 'M0 520 L60 470 L100 490 L170 400 L215 450 L260 430 L330 520 L420 500 L500 540 L590 450 L640 470 L700 360 L735 400 L765 380 L800 420 V700 H0Z'
const RIDGE_FRONT = 'M0 600 L80 560 L130 590 L210 530 L260 575 L340 555 L400 610 L480 570 L540 595 L630 520 L680 555 L730 530 L800 565 V700 H0Z'
const BAND = 'M250 365 C215 80 590 60 575 285'

export default function HeroArt() {
  return (
    <svg viewBox="0 0 800 700" preserveAspectRatio="xMidYMid slice" className="h-full w-full" role="img" aria-label="Headphones in front of a golden eclipse and mountains">
      <defs>
        <radialGradient id="glow" cx="45%" cy="55%" r="55%">
          <stop offset="0" stopColor="#c98a4b" stopOpacity=".75" />
          <stop offset=".5" stopColor="#5a3820" stopOpacity=".4" />
          <stop offset="1" stopColor="#0a0908" stopOpacity="0" />
        </radialGradient>
        <linearGradient id="rim" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#ffe3b0" /><stop offset=".6" stopColor="#b9773f" stopOpacity=".25" /><stop offset="1" stopColor="#000" stopOpacity="0" />
        </linearGradient>
        <linearGradient id="metal" gradientUnits="userSpaceOnUse" x1="200" y1="120" x2="620" y2="600">
          <stop offset="0" stopColor="#5a5148" /><stop offset=".45" stopColor="#25221f" /><stop offset="1" stopColor="#0b0a09" />
        </linearGradient>
        <linearGradient id="rock" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#5b3d27" /><stop offset=".55" stopColor="#17110d" /><stop offset="1" stopColor="#0a0908" />
        </linearGradient>
      </defs>
      <rect width="800" height="700" fill="url(#glow)" />
      <circle cx="400" cy="340" r="310" fill="none" stroke="url(#rim)" strokeWidth="3" />
      <path d={RIDGE_BACK} fill="url(#rock)" opacity=".8" />
      <g className="float">
        <path d={BAND} fill="none" stroke="url(#metal)" strokeWidth="44" strokeLinecap="round" />
        <path d={BAND} fill="none" stroke="#e3c590" strokeOpacity=".6" strokeWidth="2" transform="translate(-2 -21)" />
        <path d="M250 335 L262 395 M575 270 L548 345" stroke="#8d7456" strokeWidth="20" strokeLinecap="round" />
        <ellipse cx="278" cy="448" rx="78" ry="122" transform="rotate(-12 278 448)" fill="url(#metal)" stroke="#8d6a45" strokeWidth="2" />
        <ellipse cx="308" cy="446" rx="48" ry="94" transform="rotate(-12 308 446)" fill="#0d0c0b" stroke="#3a342e" strokeWidth="14" />
        <ellipse cx="502" cy="420" rx="124" ry="156" transform="rotate(20 502 420)" fill="#11100f" stroke="#2b2724" strokeWidth="8" />
        <ellipse cx="526" cy="423" rx="106" ry="138" transform="rotate(20 526 423)" fill="url(#metal)" stroke="url(#rim)" strokeWidth="4" />
        <g stroke="#e3c590" strokeWidth="7" strokeLinecap="round">
          <path d="M490 415v18M508 395v58M526 377v94M544 400v48M562 415v18" />
        </g>
      </g>
      <path d={RIDGE_FRONT} fill="url(#rock)" />
    </svg>
  )
}
