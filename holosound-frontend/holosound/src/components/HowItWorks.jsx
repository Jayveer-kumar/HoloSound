import { STEPS } from '../data/content'

export default function HowItWorks() {
  return (
    <section id="how" className="wrap py-20">
      <p className="eyebrow">How it works</p>
      <h2 className="heading">Three simple steps</h2>
      <ol className="mt-10 grid gap-8 md:grid-cols-3">
        {STEPS.map((s, i) => (
          <li key={s.title} className="border-t border-gold/30 pt-5">
            <span className="text-sm text-gold">0{i + 1}</span>
            <h3 className="mt-2 text-xl">{s.title}</h3>
            <p className="mt-2 text-sm leading-relaxed text-cream/65">{s.text}</p>
          </li>
        ))}
      </ol>
    </section>
  )
}
