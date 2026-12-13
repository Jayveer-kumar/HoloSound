// Backend: POST /api/jobs (file, effect) -> job { id, status, progress, message, error, downloadUrl }
//          GET  /api/jobs/:id            -> same job object
export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'

async function request(url, options) {
  const res = await fetch(url, options)
  if (!res.ok) {
    // backend sends { error: "..." } with a readable message
    let msg = `Server error (${res.status})`
    try { msg = (await res.json()).error || msg } catch { /* not JSON */ }
    throw new Error(msg)
  }
  return res.json()
}

export async function convertSong(file, mode, { onProgress, signal }) {
  const body = new FormData()
  body.append('file', file)                 // backend expects "file"
  body.append('effect', mode)               // "3D" | "8D" | "16D" (any case works)
  const job = await request(`${API_URL}/api/jobs`, { method: 'POST', body, signal })

  // har 2 second me status check, max 10 minute
  for (let i = 0; i < 300; i++) {
    await new Promise((r) => setTimeout(r, 2000))
    signal.throwIfAborted()
    const j = await request(`${API_URL}/api/jobs/${job.id}`, { signal })
    console.log("Server Response : ",j);
    onProgress(j.progress ?? 0)
    if (j.status === 'SUCCESS') return API_URL + j.downloadUrl
    if (j.status === 'FAILED') throw new Error(j.error || 'Conversion failed. try again.')
  }
  throw new Error('Conversion timed out.')
}