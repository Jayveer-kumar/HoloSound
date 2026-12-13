import Logo from './Logo'
import { NAV_LINKS } from '../data/content'

export default function Footer() {
  return (
    <footer className="mt-16 border-t border-white/10 py-10">
      <div className="wrap flex flex-col items-center gap-6 text-center md:flex-row md:justify-between">
        <Logo />
        <nav className="flex flex-wrap justify-center gap-6 text-sm text-cream/70">
          {NAV_LINKS.map((l) => <a key={l.href} href={l.href} className="hover:text-gold">{l.label}</a>)}
        </nav>
        <p className="text-xs text-cream/50">© {new Date().getFullYear()} HoloSound</p>
      </div>
    </footer>
  )
}
