import { MODES } from '../data/content'

export default function ModeSelector({ value, onChange, disabled }) {
  return (
    <div className="grid grid-cols-3 gap-2 sm:gap-3">
      {MODES.map((m) => (
        <button key={m.id} onClick={() => onChange(m.id)} disabled={disabled} aria-pressed={value === m.id}
          className={`cursor-pointer rounded-xl border p-3 text-center transition disabled:cursor-not-allowed sm:p-4 ${value === m.id ? 'border-gold bg-gold/10' : 'border-white/10 hover:border-white/30'}`}>
          <span className="block text-2xl font-bold">{m.id.toUpperCase()}</span>
          <span className="mt-1 block text-[11px] text-cream/60 sm:text-xs">{m.short}</span>
        </button>
      ))}
    </div>
  )
}
