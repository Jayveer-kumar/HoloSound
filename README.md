# HoloSound

Turn any normal song into an immersive **3D**, **8D** or **16D** listening experience. Upload a song, pick an effect, and download the result. Put on headphones.

HoloSound is the faster, cleaner successor to my earlier project **BeatMagic**. The whole audio engine now runs on the Java server, with no external audio tools to install, and a 2:47 song converts in roughly 10 to 15 seconds on a normal laptop.

> **Best heard with headphones.** The effects use binaural (per-ear) cues, which do not work on speakers.

---

## What it does

| Effect | What you hear |
|--------|---------------|
| **3D** | The song is lifted out of your head and placed in a room around you. The stage glides slowly all the way around you (one circle about every 22 s). Comfortable for a whole song. |
| **8D** | The classic effect. The whole song circles your head about every 10 s, with a little in-and-out movement so it feels like a space, not a flat pan. |
| **16D** | Voice and instruments are separated and move independently: voice in the left ear and instruments on the right, then rotating in opposite directions, circling together, chasing each other, swapping sides. Deep bass stays centred so the track keeps its punch. |

All three effects keep the low end (below about 140 Hz) centred and solid, add a natural room reverb, and use a look-ahead limiter, so the result stays clean and does not distort even on loud songs.

---

## How it works

```
Upload  ->  Decode (FFmpeg)  ->  [16D only: split voice / bass / drums / other with Demucs]
        ->  Binaural 3D panner (ITD + ILD + head shadow + front/back cue)
        ->  Reverb  ->  Loudness match + limiter  ->  WAV (16-bit, dithered)
```

- **Binaural engine** (pure Java, no dependencies): a parametric HRTF with interaural time and level differences, head-shadow filtering and a front/back cue places each source anywhere around your head.
- **16D "director"**: a choreography engine picks moves over time (split, opposite spin, spin together, chase, swap, voice-centre) so the motion keeps changing.
- **Stem separation**: Demucs (HTDemucs) through ONNX Runtime. Without the model file, a simple built-in fallback is used (works, but lower quality).
- **Async jobs**: the upload returns a job id immediately; the app polls for progress and downloads the file when it is done.

---

## Tech stack

**Server** (`Server/audio-converter`)
- Java 17, Spring Boot 4 (Web MVC, Data JPA, Security, Actuator)
- MySQL 8
- JavaCV / FFmpeg (decoding), ONNX Runtime (Demucs), pure-Java DSP engine

**Frontend** (`holosound-frontend/holosound`)
- React + Vite

---

## Project structure

```
HoloSound/
├── Server/audio-converter/      Spring Boot server + audio engine
│   ├── src/main/java/com/spatialaudio/converter/
│   │   ├── audio/               engine: effects, binaural panner, DSP, stem separation, codec
│   │   ├── controller/          REST API
│   │   ├── service/             job queue, conversion runner, storage, cleanup
│   │   └── ...                  config, entity, repository, dto, exception
│   ├── src/main/resources/application.properties.example
│   └── tools/                   DecodeCheck, LocalConvert (offline test tools)
├── holosound-frontend/holosound/   React app
├── models/                      (not in git) put htdemucs.onnx here
└── holosound-data/              (not in git) uploads and results, created at runtime
```

---

## Getting started

### Requirements
- Java 17
- MySQL 8 (the database is created automatically if the user has permission)
- Node.js 18+ and npm
- *(Optional, for real 16D quality)* the `htdemucs.onnx` model file

### 1. Server

1. Copy the example settings and fill in your database password:
   ```
   Server/audio-converter/src/main/resources/application.properties.example
   -> Server/audio-converter/src/main/resources/application.properties
   ```
2. **Run the server from the `HoloSound` main folder**, because `models/` and `holosound-data/` are resolved relative to where the app starts (or set `holosound.model-path` and `holosound.storage-dir` to absolute paths).
   - In an IDE: set the working directory of the run configuration to the `HoloSound` folder.
   - Or from a terminal:
     ```bash
     cd Server/audio-converter
     ./mvnw spring-boot:run
     ```
     (then use absolute paths for the two settings above).
3. The server starts on `http://localhost:8080`. Health check: `http://localhost:8080/actuator/health`.

### 2. Frontend

```bash
cd holosound-frontend/holosound
cp .env.example .env      # point it to the server URL (default http://localhost:8080)
npm install
npm run dev
```

Open the URL Vite prints (usually `http://localhost:5173`).

### 3. Optional: enable high-quality 16D

16D works without the model, but voice/instrument separation is then crude. For the real thing:

1. Download an HTDemucs ONNX export (single graph, input `[1, 2, 343980]`, output `[1, 4, 2, 343980]`, stems in the order drums, bass, other, vocals).
2. Save it as `HoloSound/models/htdemucs.onnx`.
3. Restart the server. The "model NOT FOUND" warning disappears from the log.

The model file is large and is **not** stored in this repository.

---

## Using the app

1. Open the web app.
2. Upload a song (mp3, wav, m4a and similar; up to about 40 MB and 8 minutes by default).
3. Choose **3D**, **8D** or **16D**.
4. Wait for the progress bar. Typical time is about 20 seconds for a 3-minute song.
5. Play or download the result, with headphones on.

---

## API

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/jobs` | Multipart form: `file` (the song) and `effect` (`THREE_D`, `EIGHT_D` or `SIXTEEN_D`). Returns `202` with a job id. |
| `GET` | `/api/jobs/{id}` | Job status: `QUEUED`, `PROCESSING`, `SUCCESS` or `FAILED`, plus progress and a message. |
| `GET` | `/api/jobs/{id}/download` | Download the converted audio once the job is `SUCCESS`. |

---

## Configuration

Set in `application.properties` (see the `.example` file for all keys):

| Key | Meaning |
|-----|---------|
| `holosound.storage-dir` | where uploads and results are stored |
| `holosound.model-path` | path to `htdemucs.onnx` |
| `holosound.require-model` | fail at startup if the model is missing |
| `holosound.output-format` | `wav` (default) or `m4a` |
| `holosound.max-duration-minutes` | longest accepted song |
| `holosound.retention-hours` | how long finished files are kept before cleanup |
| `holosound.cors.allowed-origins` | allowed frontend URLs |

---

## Troubleshooting

- **Converted song is silent or only a short thud**: run `tools/DecodeCheck.java` on the song. The server log also prints a per-second loudness profile (`decoded:` and `result:` lines) that shows exactly where the audio goes missing.
- **`models/` or `holosound-data/` created in the wrong place**: start the server from the `HoloSound` folder, or use absolute paths.
- **16D sounds rough**: you are probably running without the Demucs model, see "Optional: enable high-quality 16D".
- **Frontend gets a 403 / network error**: check that the frontend `.env` points to the right server URL and that the origin is listed in `holosound.cors.allowed-origins`.

---

## Notes and limitations

- Tabla, ghungroo and similar instruments are not separate Demucs stems. They end up inside the "drums" or "other" stem, so in 16D they move together with the instrument group, not individually.
- The effects are designed for headphones.
- Please only convert audio you have the right to process.

---

## Roadmap

- Per-effect intensity and rotation speed controls
- More output formats (MP3, FLAC)
- Optional accounts and conversion history
- Docker setup for one-command deployment

---

## Author

Built by **Jayveer Kumar** ([GitHub](https://github.com/Jayveer-kumar)).
