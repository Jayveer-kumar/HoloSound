import { FAQS } from '../data/content'

export default function Faq() {
  return (
    <section id="faq" className="mx-auto max-w-3xl px-5 py-12 sm:px-8">
      <p className="eyebrow">FAQ</p>
      <h2 className="heading">Good to know</h2>
      <div className="mt-8">
        {FAQS.map((f) => (
          <details key={f.q} className="group  border-b border-white/10 py-5">
            <summary className="flex cursor-pointer list-none justify-between gap-4 ">
              {f.q}<span className="text-gold transition group-open:rotate-45">+</span>
            </summary>
            <p className="mt-3 text-sm leading-relaxed text-cream/65">{f.a}</p>
          </details>
        ))}
      </div>
    </section>
  )
}
