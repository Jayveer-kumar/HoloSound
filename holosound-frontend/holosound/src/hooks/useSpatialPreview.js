import { useCallback, useEffect, useRef } from 'react'

const SETTINGS = {
  '3d': { speed: 0.07, depth: 0.5 },
  '8d': { speed: 0.12, depth: 1 },
  '16d': { speed: 0.14, depth: 1 },
}

// Web Audio API se browser me hi effect ka approximate preview (final conversion backend karega)
export default function useSpatialPreview(audioRef, mode, src) {
  const graph = useRef(null)
  const nodes = useRef([])

  const connect = useCallback(() => {
    const g = graph.current
    if (!g) return
    const { ctx, source } = g
    source.disconnect()
    nodes.current.forEach((n) => { n.stop?.(); n.disconnect() })
    nodes.current = []

    const { speed, depth } = SETTINGS[mode]
    const lfo = ctx.createOscillator()
    lfo.frequency.value = speed
    nodes.current.push(lfo)

    const rotate = (input, direction) => {
      const pan = ctx.createStereoPanner()
      const amount = ctx.createGain()
      amount.gain.value = depth * direction
      lfo.connect(amount).connect(pan.pan)
      input.connect(pan).connect(ctx.destination)
      nodes.current.push(pan, amount)
    }

    if (mode === '16d') {
      for (const [type, direction] of [['lowpass', 1], ['highpass', -1]]) {
        const filter = ctx.createBiquadFilter()
        filter.type = type
        filter.frequency.value = 400
        source.connect(filter)
        nodes.current.push(filter)
        rotate(filter, direction)
      }
    } else rotate(source, 1)
    lfo.start()
  }, [mode])

  useEffect(connect, [connect])

  // Naya <audio> element aane par purana graph band karo
  useEffect(() => () => {
    graph.current?.ctx.close()
    graph.current = null
    nodes.current = []
  }, [src])

  // Play button (user gesture) par AudioContext start hota hai
  return () => {
    if (!graph.current) {
      const ctx = new AudioContext()
      graph.current = { ctx, source: ctx.createMediaElementSource(audioRef.current) }
      connect()
    }
    graph.current.ctx.resume()
  }
}
