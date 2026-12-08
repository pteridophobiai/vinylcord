import './style.css'

type Track = {
  id: string
  title: string | null
  artist: string | null
  album: string | null
  fileName: string
  sizeBytes: number
  artworkUrl: string
  audioUrl: string
}

const app = document.querySelector<HTMLDivElement>('#app')!
app.innerHTML = `
  <header>
    <div>
      <p class="eyebrow">Private library</p>
      <h1>Music</h1>
    </div>
  </header>

  <section class="player" aria-label="Audio player">
    <div class="now-playing">
      <div id="cover" class="cover" aria-hidden="true"></div>
      <div>
        <p class="label">Now playing</p>
        <h2 id="current-title">Select a song</h2>
        <p id="current-details"></p>
      </div>
    </div>
    <div class="player-controls">
      <audio id="audio" controls preload="metadata"></audio>
      <button id="autoplay-toggle" class="autoplay-toggle" type="button" aria-pressed="false">
        Autoplay Off
      </button>
    </div>
  </section>

  <section>
    <div class="section-heading">
      <h2>Tracks</h2>
      <span id="track-count">0 songs</span>
    </div>
    <div id="tracks" class="track-list" aria-live="polite">
      <p>Loading tracks...</p>
    </div>
  </section>
`

const audio = document.querySelector<HTMLAudioElement>('#audio')!
const trackList = document.querySelector<HTMLDivElement>('#tracks')!
const trackCount = document.querySelector<HTMLSpanElement>('#track-count')!
const currentTitle = document.querySelector<HTMLHeadingElement>('#current-title')!
const currentDetails = document.querySelector<HTMLParagraphElement>('#current-details')!
const cover = document.querySelector<HTMLDivElement>('#cover')!
const autoplayToggle = document.querySelector<HTMLButtonElement>('#autoplay-toggle')!

let tracks: Track[] = []
let currentTrackIndex = -1
let autoplayEnabled = false

function formatSize(bytes: number): string {
  if (bytes < 1_000_000) return `${Math.round(bytes / 1_000)} KB`
  return `${(bytes / 1_000_000).toFixed(1)} MB`
}

function playTrack(track: Track, index: number): void {
  currentTrackIndex = index
  currentTitle.textContent = track.title || track.fileName
  currentDetails.textContent = [track.artist, track.album].filter(Boolean).join(' · ') || 'No additional details'
  cover.style.backgroundImage = `url("${track.artworkUrl}")`
  cover.classList.toggle('has-artwork', true)
  audio.src = track.audioUrl
  audio.play().catch(() => {
    // The browser may require an explicit play action for some autoplay policies.
  })
}

autoplayToggle.addEventListener('click', () => {
  autoplayEnabled = !autoplayEnabled
  autoplayToggle.setAttribute('aria-pressed', String(autoplayEnabled))
  autoplayToggle.textContent = `Autoplay ${autoplayEnabled ? 'On' : 'Off'}`
})

audio.addEventListener('ended', () => {
  const nextTrackIndex = currentTrackIndex + 1
  if (!autoplayEnabled || nextTrackIndex >= tracks.length) return

  playTrack(tracks[nextTrackIndex], nextTrackIndex)
})

async function loadTracks(): Promise<void> {
  try {
    const response = await fetch('/api/tracks')
    if (!response.ok) throw new Error(`Server returned ${response.status}`)

    tracks = await response.json() as Track[]
    trackCount.textContent = `${tracks.length} ${tracks.length === 1 ? 'song' : 'songs'}`

    if (tracks.length === 0) {
      trackList.innerHTML = '<p class="empty">No MP3 files were found in the configured library folder.</p>'
      return
    }

    trackList.replaceChildren()
    tracks.forEach((track, index) => {
      const row = document.createElement('button')
      row.type = 'button'
      row.className = 'track-row'

      const smallCover = document.createElement('span')
      smallCover.className = 'small-cover'
      smallCover.style.backgroundImage = `url("${track.artworkUrl}")`

      const main = document.createElement('span')
      main.className = 'track-main'
      const title = document.createElement('strong')
      title.textContent = track.title || ''
      const fileName = document.createElement('span')
      fileName.className = 'file-name'
      fileName.textContent = track.title ? track.fileName : ''
      main.append(title, fileName)

      const artist = document.createElement('span')
      artist.textContent = track.artist || ''

      const album = document.createElement('span')
      album.textContent = track.album || ''

      const size = document.createElement('span')
      size.className = 'size'
      size.textContent = formatSize(track.sizeBytes)

      row.append(smallCover, main, artist, album, size)
      row.addEventListener('click', () => playTrack(track, index))
      trackList.append(row)
    })
  } catch (error) {
    console.error('Could not load tracks', error)
    trackList.innerHTML = '<p class="error">The music library could not be loaded.</p>'
  }
}

loadTracks()
