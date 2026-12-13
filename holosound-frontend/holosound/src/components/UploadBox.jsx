import { useState } from 'react'
import { UploadCloud, Music, X } from 'lucide-react'

export default function UploadBox({ file, onFile, onClear, disabled }) {
  const [drag, setDrag] = useState(false)

  if (file) {
    return (
      <div className="flex items-center gap-3 rounded-xl border border-white/10 p-4">
        <Music className="shrink-0 text-gold" />
        <div className="min-w-0 flex-1">
          <p className="truncate">{file.name}</p>
          <p className="text-xs text-cream/55">{(file.size / 1024 / 1024).toFixed(2)} MB</p>
        </div>
        <button onClick={onClear} disabled={disabled} aria-label="Remove file" className="cursor-pointer p-2 hover:text-gold disabled:opacity-30">
          <X size={18} />
        </button>
      </div>
    )
  }

  return (
    <label
      onDragOver={(e) => { e.preventDefault(); setDrag(true) }}
      onDragLeave={() => setDrag(false)}
      onDrop={(e) => { e.preventDefault(); setDrag(false); onFile(e.dataTransfer.files[0]) }}
      className={`flex cursor-pointer flex-col items-center rounded-xl border border-dashed px-4 py-12 text-center transition focus-within:border-gold ${drag ? 'border-gold bg-gold/10' : 'border-white/25 hover:border-gold/70'}`}
    >
      <UploadCloud size={40} strokeWidth={1.3} className="text-gold" />
      <span className="mt-4 text-lg">Tap to choose or drop your song</span>
      <span className="mt-1 text-sm text-cream/55">MP3, WAV, M4A, OGG, FLAC · max 25 MB</span>
      <input type="file" accept="audio/*,.mp3,.wav,.m4a,.ogg,.flac" className="sr-only"
        onChange={(e) => { onFile(e.target.files[0]); e.target.value = '' }} />
    </label>
  )
}
