import { useState } from 'react'

import { providers, slots } from './schedulingDemo'
import type { Slot } from './schedulingDemo'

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
