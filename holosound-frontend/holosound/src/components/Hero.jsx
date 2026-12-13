import { ArrowRight, Play, Headphones, AudioLines } from 'lucide-react'
import HeroArt from './HeroArt'

export default function Hero() {
  return (
    <section id="home" className="relative overflow-hidden pt-18">
      <div className="wrap relative grid items-center lg:min-h-[640px] lg:grid-cols-2">
        <div className="relative z-10 pt-12 pb-4 lg:py-16">
          <p className="eyebrow">Sound beyond limits</p>
          <h1 className="mt-5 text-5xl leading-[1.02] font-light tracking-tight sm:text-7xl xl:text-8xl">
            Feel Every
            <span className="block bg-gradient-to-r from-cream via-cream to-[#a8947c] bg-clip-text pb-2 font-bold text-transparent">Dimension</span>
          </h1>
          <p className="mt-5 max-w-md text-base leading-relaxed text-cream/80 sm:text-lg">
            {/* Apne normal song ko immersive 3D, 8D aur 16D audio me badlo. Upload karo, mode chuno, aur music ko apne aas-paas mehsoos karo. */}
            Turn your favorite songs into stunning 3D, 8D, and 16D audio experiences. Feel the music move around you like never before.
            {/* Transform your favorite tracks into immersive 3D, 8D, and 16D audio experiences. Upload your music, choose your preferred mode, and feel every beat come alive around you. */}
          </p>
          <div className="mt-8 flex flex-col gap-3 sm:flex-row">
            <a href="#converter" className="btn-light">Upload Song <ArrowRight size={18} /></a>
            <a href="#how" className="btn-line"><Play size={16} /> How it works</a>
          </div>
          <p className="mt-8 flex items-center gap-3 text-sm text-cream/70">
            <Headphones className="shrink-0 text-gold" /> Headphones recommended for the best audio experience.
          </p>
        </div>
        <div className="relative h-[360px] sm:h-[520px] lg:absolute lg:inset-y-0 lg:right-0 lg:h-full lg:w-[60%]">
          <div className="h-full [mask-image:radial-gradient(ellipse_at_center,black_55%,transparent_76%)]">
            <HeroArt />
          </div>
          <div className="card absolute right-4 bottom-6 flex items-center gap-3 p-3 sm:p-4">
            <span className="rounded-full bg-white/10 p-2.5 text-gold"><AudioLines size={20} /></span>
            <div className="text-sm">
              <p>Spatial Audio Engine</p>
              <p className="text-xs text-cream/60">3D · 8D · 16D</p>
            </div>
          </div>
          <p className="absolute top-20 right-4 hidden text-center text-sm leading-7 tracking-[0.2em] text-cream/80 uppercase xl:block">
            A new<br />dimension<br />of sound
            <span className="mx-auto mt-3 block h-px w-14 bg-gold/60" />
          </p>
        </div>
      </div>
    </section>
  )
}
