import { useState } from 'react'

type Provider = { id: string; name: string; focus: string; initials: string; color: string }
type Slot = { provider: string; start: number; duration: number; title: string; detail: string; kind: 'visit' | 'block'; status: string }

const providers: Provider[] = [
  { id: 'morgan', name: 'Dr. Morgan Lee', focus: 'DVM · General practice', initials: 'ML', color: 'teal' },
  { id: 'avery', name: 'Dr. Avery Chen', focus: 'DVM · Surgery', initials: 'AC', color: 'blue' },
  { id: 'sam', name: 'Dr. Sam Rivera', focus: 'DVM · Wellness', initials: 'SR', color: 'purple' },
]
const slots: Slot[] = [
  { provider: 'morgan', start: 510, duration: 60, title: 'Nori', detail: 'New patient exam', kind: 'visit', status: 'Checked in' },
  { provider: 'morgan', start: 630, duration: 30, title: 'Pippin', detail: 'Wellness exam', kind: 'visit', status: 'Scheduled' },
  { provider: 'morgan', start: 720, duration: 60, title: 'Lunch', detail: 'Unavailable', kind: 'block', status: 'Blocked' },
  { provider: 'morgan', start: 810, duration: 60, title: 'Clover', detail: 'Sick visit', kind: 'visit', status: 'Scheduled' },
  { provider: 'morgan', start: 990, duration: 30, title: 'Chart review', detail: 'Administrative time', kind: 'block', status: 'Blocked' },
  { provider: 'avery', start: 480, duration: 120, title: 'Maple', detail: 'Scheduled procedure', kind: 'visit', status: 'Scheduled' },
  { provider: 'avery', start: 660, duration: 60, title: 'Scout', detail: 'Post-procedure follow-up', kind: 'visit', status: 'Scheduled' },
  { provider: 'avery', start: 720, duration: 60, title: 'Lunch', detail: 'Unavailable', kind: 'block', status: 'Blocked' },
  { provider: 'avery', start: 840, duration: 60, title: 'Juniper', detail: 'Consultation', kind: 'visit', status: 'Scheduled' },
  { provider: 'sam', start: 480, duration: 60, title: 'Not working', detail: 'Shift begins at 9 AM', kind: 'block', status: 'Blocked' },
  { provider: 'sam', start: 570, duration: 30, title: 'Teddy', detail: 'Vaccination visit', kind: 'visit', status: 'Scheduled' },
  { provider: 'sam', start: 660, duration: 30, title: 'Fern', detail: 'Routine exam', kind: 'visit', status: 'Scheduled' },
  { provider: 'sam', start: 750, duration: 60, title: 'Lunch', detail: 'Unavailable', kind: 'block', status: 'Blocked' },
  { provider: 'sam', start: 900, duration: 60, title: 'Biscuit', detail: 'Annual wellness', kind: 'visit', status: 'Scheduled' },
]
const minutes = Array.from({ length: 20 }, (_, i) => 480 + i * 30)
function clock(value: number) { const hour = Math.floor(value / 60); return `${hour % 12 || 12}:${String(value % 60).padStart(2, '0')} ${hour < 12 ? 'AM' : 'PM'}` }

export default function ProviderSchedulePreview() {
  const [selected, setSelected] = useState<Slot | null>(null)
  return <div className="provider-preview">
    <div className="provider-banner"><div><strong>Provider scheduling · Preview</strong><p>Fictional roster and visits. Provider assignments are not connected to patient records yet.</p></div><span>DEMO DATA</span></div>
    <div className="provider-grid-scroll"><div className="provider-grid">
      <div className="provider-time-head">TIME</div>
      {providers.map((provider, index) => <div className="provider-head" key={provider.id} style={{ gridColumn: index + 2, gridRow: 1 }}><span className={`provider-avatar ${provider.color}`}>{provider.initials}</span><div><strong>{provider.name}</strong><small>{provider.focus}</small></div></div>)}
      {minutes.map((minute, index) => <div className="provider-time" key={minute} style={{ gridColumn: 1, gridRow: index + 2 }}>{clock(minute)}</div>)}
      {providers.flatMap((provider, index) => minutes.map((minute, row) => <div className={`provider-cell ${row % 2 === 0 ? 'hour-start' : ''}`} key={`${provider.id}-${minute}`} style={{ gridColumn: index + 2, gridRow: row + 2 }} />))}
      {slots.map((slot, index) => { const providerIndex = providers.findIndex(p => p.id === slot.provider); return <button key={index} className={`provider-slot ${slot.kind} ${providers[providerIndex].color} ${slot.duration <= 30 ? 'compact' : ''}`} style={{ gridColumn: providerIndex + 2, gridRow: `${2 + (slot.start - 480) / 30} / span ${slot.duration / 30}` }} onClick={() => setSelected(slot)}><span className="provider-slot-time">{clock(slot.start)} · {slot.duration}m</span><strong>{slot.title}</strong><small>{slot.detail}</small></button> })}
    </div></div>
    {selected && <div className="provider-detail"><div><p className="eyebrow">PREVIEW · {selected.status}</p><h3>{selected.title}</h3><p>{selected.detail} · {clock(selected.start)} to {clock(selected.start + selected.duration)}</p><p>{providers.find(provider => provider.id === selected.provider)?.name}</p></div><button className="secondary" onClick={() => setSelected(null)}>Close details</button></div>}
  </div>
}
