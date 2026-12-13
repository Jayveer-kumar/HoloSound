import { ArrowRight } from 'lucide-react'
import { MODES } from '../data/content'

export default function Modes({ onSelect }) {
  return (
    <section id="modes" className="wrap py-12">
      <p className="eyebrow">Modes</p>
      <h2 className="heading">Choose your dimension</h2>
      <div className="mt-10 grid gap-4 md:grid-cols-3">
        {MODES.map((m) => (
          <article key={m.id} className="flex flex-col rounded-2xl border border-white/10 bg-gradient-to-b from-ember/20 to-panel p-7">
            <p className="text-6xl font-bold text-gold">{m.id.toUpperCase()}</p>
            <h3 className="mt-5 text-xl">{m.name}</h3>
            <p className="mt-2 flex-1 text-sm leading-relaxed text-cream/65">{m.text}</p>
            <a href="#converter" onClick={() => onSelect(m.id)} className="mt-6 inline-flex items-center gap-2 text-sm hover:text-gold">
              Try {m.id.toUpperCase()} <ArrowRight size={16} />
            </a>
          </article>
        ))}
      </div>
    </section>
  )
}
