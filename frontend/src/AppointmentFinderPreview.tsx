import { useState } from 'react'
import { providers, slots } from './schedulingDemo'

const visitTypes = [
  { id: 'wellness', label: 'Wellness exam', duration: 30, providers: ['morgan', 'sam'] },
  { id: 'sick', label: 'Sick visit', duration: 45, providers: ['morgan', 'avery'] },
  { id: 'vaccine', label: 'Vaccination visit', duration: 30, providers: ['morgan', 'sam'] },
  { id: 'surgery', label: 'Scheduled procedure', duration: 120, providers: ['avery'] },
  { id: 'recheck', label: 'Follow-up / recheck', duration: 30, providers: ['morgan', 'avery', 'sam'] },
] as const

type AvailableSlot = { providerId: string; start: number; end: number }
function time(minutes: number) {
  const hour = Math.floor(minutes / 60)
  return `${hour % 12 || 12}:${String(minutes % 60).padStart(2, '0')} ${hour < 12 ? 'AM' : 'PM'}`
}

export default function AppointmentFinderPreview({ date }: { date: string }) {
  const [visitId, setVisitId] = useState('wellness')
  const [providerId, setProviderId] = useState('any')
  const [period, setPeriod] = useState('any')
  const [selection, setSelection] = useState<AvailableSlot | null>(null)
  const visitType = visitTypes.find(item => item.id === visitId) ?? visitTypes[0]
  const allowed = providers.filter(provider => (visitType.providers as readonly string[]).includes(provider.id))
  const available = (() => {
    const result: AvailableSlot[] = []
    for (const provider of providers) {
      if (!(visitType.providers as readonly string[]).includes(provider.id)) continue
      if (providerId !== 'any' && provider.id !== providerId) continue
      for (let start = 480; start + visitType.duration <= 1080; start += 15) {
        if (period === 'morning' && start >= 720) continue
        if (period === 'afternoon' && start < 720) continue
        const end = start + visitType.duration
        const overlaps = slots.some(slot => slot.provider === provider.id && start < slot.start + slot.duration && slot.start < end)
        if (!overlaps) result.push({ providerId: provider.id, start, end })
      }
    }
    return result.sort((a, b) => a.start - b.start || a.providerId.localeCompare(b.providerId))
  })()
  const dayLabel = new Date(`${date}T00:00:00`).toLocaleDateString(undefined, { weekday: 'long', month: 'short', day: 'numeric' })
  const providerName = (id: string) => providers.find(provider => provider.id === id)?.name ?? id

  return <section className="appointment-finder" aria-label="Find an appointment preview">
    <div className="provider-banner"><div><strong>Find an appointment · Preview</strong><p>Sample availability calculated from the fictional provider calendar. The demo roster repeats for each selected date. No appointments are booked.</p></div><span>DEMO DATA</span></div>
    <div className="finder-filters">
      <label>Visit type<select value={visitId} onChange={event => { setVisitId(event.target.value); setProviderId('any'); setSelection(null) }}>{visitTypes.map(item => <option key={item.id} value={item.id}>{item.label} · {item.duration} min</option>)}</select></label>
      <label>Provider<select value={providerId} onChange={event => { setProviderId(event.target.value); setSelection(null) }}><option value="any">Any eligible provider</option>{allowed.map(provider => <option key={provider.id} value={provider.id}>{provider.name}</option>)}</select></label>
      <label>Time of day<select value={period} onChange={event => { setPeriod(event.target.value); setSelection(null) }}><option value="any">Any time</option><option value="morning">Morning</option><option value="afternoon">Afternoon</option></select></label>
    </div>
    <div className="finder-summary"><div><p className="eyebrow">AVAILABLE START TIMES</p><h3>{dayLabel} · {visitType.label}</h3><p>{visitType.duration} minutes · {allowed.length} eligible provider(s)</p></div><span>{available.length} options</span></div>
    {available.length ? <div className="finder-results" aria-label="Sample openings">{available.slice(0, 12).map(slot => <button key={`${slot.providerId}-${slot.start}`} aria-pressed={selection?.providerId === slot.providerId && selection.start === slot.start} onClick={() => setSelection(slot)}><strong>{time(slot.start)}</strong><small>to {time(slot.end)}</small><span>{providerName(slot.providerId)}</span></button>)}</div> : <div className="finder-empty">No openings fit the selected criteria. Try another visit type, provider or time of day.</div>}
    {available.length > 12 && <p className="finder-more">Showing the first 12 matching starts.</p>}
    {selection && <div className="finder-selection" role="status"><div><p className="eyebrow">SELECTED DEMO SLOT · NOT BOOKED</p><h3>{visitType.label} · {providerName(selection.providerId)}</h3><p>{dayLabel} · {time(selection.start)}–{time(selection.end)}</p><small>Real booking will require a patient, a server-side availability check and confirmation.</small></div><button className="secondary" onClick={() => setSelection(null)}>Clear selection</button></div>}
  </section>
}
