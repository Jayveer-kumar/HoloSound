import { useState } from 'react'
import { Menu, X } from 'lucide-react'
import Logo from './Logo'
import { NAV_LINKS } from '../data/content'

export default function Navbar() {
  const [open, setOpen] = useState(false)
  return (
    <header className="fixed inset-x-0 top-0 z-50 border-b border-white/5 bg-ink/70 backdrop-blur-lg">
      <div className="wrap flex h-18 items-center justify-between">
        <Logo />
        <nav className="hidden gap-10 text-sm lg:flex">
          {NAV_LINKS.map((l) => (
            <a key={l.href} href={l.href} className="transition hover:text-gold">{l.label}</a>
          ))}
        </nav>
        <a href="#converter" className="btn max-lg:hidden border border-gold/60 text-gold hover:bg-gold hover:text-ink">
          Convert Now
        </a>
        <button className="cursor-pointer p-2 lg:hidden" onClick={() => setOpen(!open)} aria-label="Menu" aria-expanded={open}>
          {open ? <X /> : <Menu />}
        </button>
      </div>
      {open && (
        <nav className="wrap flex flex-col pb-4 lg:hidden">
          {NAV_LINKS.map((l) => (
            <a key={l.href} href={l.href} onClick={() => setOpen(false)} className="border-t border-white/10 py-3">{l.label}</a>
          ))}
        </nav>
      )}
    </header>
  )
}
