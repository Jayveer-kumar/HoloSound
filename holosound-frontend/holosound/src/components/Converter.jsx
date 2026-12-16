import { useEffect, useRef, useState } from 'react'
import { Download, Loader2 } from 'lucide-react'
import UploadBox from './UploadBox'
import ModeSelector from './ModeSelector'
import useSpatialPreview from '../hooks/useSpatialPreview'
import { API_URL, convertSong } from '../services/api'
import BuyMeCoffee from './BuyMeCoffee'

const MAX_SIZE = 25 * 1024 * 1024

export default function Converter({ mode, setMode }) {
  const [file, setFile] = useState(null)
  const [src, setSrc] = useState('')
  const [error, setError] = useState('')
  const [progress, setProgress] = useState(null)
  const [result, setResult] = useState(null)
  const audioRef = useRef(null)
  const abortRef = useRef(null)
  const startPreview = useSpatialPreview(audioRef, mode, src)
  const busy = progress !== null
  // Result sirf usi mode me dikhao jisme convert hua tha
  const output = result?.mode === mode ? result.url : ''

  useEffect(() => {
    if (!file) return setSrc('')
    const url = URL.createObjectURL(file)
    setSrc(url)
    return () => URL.revokeObjectURL(url)
  }, [file])

  useEffect(() => () => abortRef.current?.abort(), [])

  const pick = (f) => {
    if (!f || busy) return
    if (!f.type.startsWith('audio/') && !/\.(mp3|wav|m4a|ogg|flac)$/i.test(f.name)) return setError('Sirf audio file upload karein.')
    if (f.size > MAX_SIZE) return setError('File 25 MB se badi hai.')
    setError('')
    setResult(null)
    setFile(f)
  }

  const clear = () => { setFile(null); setResult(null); setError('') }

  const convert = async () => {
    abortRef.current = new AbortController()
    setError(''); setResult(null); setProgress(0)
    try {
      const url = await convertSong(file, mode, { onProgress: setProgress, signal: abortRef.current.signal })
      setResult({ url, mode })
    } catch (e) {
      if (e.name !== 'AbortError') setError(e.message)
    } finally {
      setProgress(null)
    }
  }

  return (
    <section id="converter" className="wrap py-20 sm:py-28">
      <div className="text-center">
        <p className="eyebrow">Converter</p>
        <h2 className="heading">Transform your song</h2>
      </div>
      <div className="card mx-auto mt-10 max-w-2xl space-y-5 p-4 sm:p-8">
        <UploadBox file={file} onFile={pick} onClear={clear} disabled={busy} />
        <ModeSelector value={mode} onChange={setMode} disabled={busy} />

        {src && (
          <div>
            <p className="mb-2 text-sm text-cream/70">Live {mode.toUpperCase()} preview (Use headphones)</p>
            <audio key={src} ref={audioRef} src={src} controls onPlay={startPreview} className="w-full" />
          </div>
        )}

        <button onClick={convert} disabled={!file || busy || !API_URL} className="btn-light w-full">
          {busy ? <><Loader2 size={18} className="animate-spin" /> Converting… {progress}%</> : `Convert to ${mode.toUpperCase()}`}
        </button>
        {!API_URL && <p className="text-center text-xs text-cream/55">Demo mode: convert aur download ke liye backend connect karein. Preview abhi chalega.</p>}

        {busy && (
          <div className="h-1.5 overflow-hidden rounded-full bg-white/10" role="progressbar" aria-valuenow={progress} aria-valuemin={0} aria-valuemax={100}>
            <div className="h-full bg-gold transition-all" style={{ width: `${progress}%` }} />
          </div>
        )}
        {error && <p role="alert" className="text-center text-sm text-red-400">{error}</p>}
        {output && (
          <div className="space-y-3 border-t border-white/10 pt-5">
            <audio src={output} controls className="w-full" />
            <a href={output} download className="btn-line w-full"><Download size={18} /> Download</a>
            <BuyMeCoffee />
          </div>
        )}
      </div>
    </section>
  )
}
