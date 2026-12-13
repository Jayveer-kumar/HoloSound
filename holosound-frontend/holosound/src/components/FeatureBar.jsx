import { AudioLines, Orbit, Upload, MonitorSmartphone } from 'lucide-react'

const ITEMS = [
  { icon: AudioLines, title: '3 Sound Modes', text: '3D, 8D aur 16D' },
  { icon: Upload, title: 'Easy Upload', text: 'Drag, drop ya tap' },
  { icon: Orbit, title: 'Live Preview', text: 'Listen instant in Browser ' },
  { icon: MonitorSmartphone, title: 'All Devices', text: 'Mobile to desktop ' },
]

export default function FeatureBar() {
  return (
    <div className="wrap relative z-10">
      <ul className="grid grid-cols-2 gap-px overflow-hidden rounded-2xl border border-white/10 bg-white/10 lg:grid-cols-4">
        {ITEMS.map(({ icon: Icon, title, text }) => (
          <li key={title} className="flex flex-col gap-3 bg-panel p-5 sm:flex-row sm:items-center sm:p-7">
            <Icon className="shrink-0 text-cream/90" size={30} strokeWidth={1.4} />
            <div>
              <p className="text-sm sm:text-base">{title}</p>
              <p className="text-xs text-cream/55 sm:text-sm">{text}</p>
            </div>
          </li>
        ))}
      </ul>
    </div>
  )
}
