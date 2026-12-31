import { useEffect, useState, type FormEvent } from 'react'
import { providers } from './schedulingDemo'

type Stage = 'waiting' | 'roomed' | 'exam' | 'checkout' | 'completed'
type Visit = { id: number; patient: string; owner: string; provider: string; reason: string; checkedInAt: number; stage: Stage; room: string | null; source?: 'walk-in'; triage?: 'pending' | 'reviewed'; attention?: boolean }
const rooms = ['Exam 1', 'Exam 2', 'Exam 3', 'Exam 4']
const stages: { id: Stage; label: string; sub: string }[] = [
  { id: 'waiting', label: 'Checked in', sub: 'Waiting for room' },
  { id: 'roomed', label: 'Roomed', sub: 'Waiting for provider' },
  { id: 'exam', label: 'With provider', sub: 'Visit in progress' },
  { id: 'checkout', label: 'Checkout', sub: 'Ready to leave' },
  { id: 'completed', label: 'Completed', sub: 'Visit finished' },
]
const candidates = [
  { id: 5, patient: 'Teddy', owner: 'Jordan K.', provider: 'Dr. Sam Rivera', reason: 'Vaccination visit' },
  { id: 6, patient: 'Fern', owner: 'Casey D.', provider: 'Dr. Sam Rivera', reason: 'Routine exam' },
]
const walkInPatients = [
  { id: 7, patient: 'Olive', owner: 'Reese B.' },
  { id: 8, patient: 'Finn', owner: 'Drew P.' },
]
const createInitial = (): Visit[] => {
  const now = Date.now()
  return [
    { id: 1, patient: 'Pippin', owner: 'Taylor R.', provider: 'Dr. Morgan Lee', reason: 'Wellness exam', checkedInAt: now - 18 * 60000, stage: 'waiting', room: null },
    { id: 2, patient: 'Nori', owner: 'Jordan K.', provider: 'Dr. Morgan Lee', reason: 'New patient exam', checkedInAt: now - 12 * 60000, stage: 'roomed', room: 'Exam 1' },
    { id: 3, patient: 'Maple', owner: 'Avery C.', provider: 'Dr. Avery Chen', reason: 'Scheduled procedure', checkedInAt: now - 25 * 60000, stage: 'exam', room: 'Exam 3' },
    { id: 4, patient: 'Scout', owner: 'Casey D.', provider: 'Dr. Avery Chen', reason: 'Follow-up', checkedInAt: now - 35 * 60000, stage: 'checkout', room: null },
  ]
}

export default function PatientFlowPreview() {
  const [visits, setVisits] = useState(createInitial)
  const [now, setNow] = useState(() => Date.now())
  const [candidateId, setCandidateId] = useState('')
  const [roomChoices, setRoomChoices] = useState<Record<number, string>>({})
  const [notice, setNotice] = useState('')
  const [walkInOpen, setWalkInOpen] = useState(false)
  const [walkInId, setWalkInId] = useState('')
  const [walkInReason, setWalkInReason] = useState('')
  const [attention, setAttention] = useState(false)
  useEffect(() => { const timer = window.setInterval(() => setNow(Date.now()), 60000); return () => window.clearInterval(timer) }, [])
  const occupant = (room: string) => visits.find(visit => visit.room === room && (visit.stage === 'roomed' || visit.stage === 'exam'))
  const available = rooms.filter(room => !occupant(room))
  const waitingCount = visits.filter(visit => visit.stage === 'waiting').length

  function checkIn() {
    const candidate = candidates.find(item => item.id.toString() === candidateId)
    if (!candidate || visits.some(visit => visit.id === candidate.id)) return
    setVisits(previous => [...previous, { ...candidate, checkedInAt: Date.now(), stage: 'waiting', room: null }])
    setCandidateId(''); setNotice(`${candidate.patient} checked in · demo only`)
  }

  function registerWalkIn(event: FormEvent) {
    event.preventDefault()
    const patient = walkInPatients.find(item => item.id.toString() === walkInId)
    if (!patient || !walkInReason || visits.some(v => v.id === patient.id)) return
    setVisits(previous => [...previous, { ...patient, provider: 'Unassigned', reason: walkInReason,
      checkedInAt: Date.now(), stage: 'waiting', room: null, source: 'walk-in', triage: 'pending', attention }])
    setNotice(attention ? 'Demo walk-in registered — notify the clinical team promptly.' : 'Demo walk-in registered — awaiting triage.')
    setWalkInOpen(false); setWalkInId(''); setWalkInReason(''); setAttention(false)
  }

  function advance(id: number) {
    const visit = visits.find(item => item.id === id)
    if (!visit || visit.stage === 'completed') return
    if (visit.source === 'walk-in' && (visit.triage === 'pending' || visit.provider === 'Unassigned')) { setNotice('Complete demo triage and assign a provider first.'); return }
    const next = stages[stages.findIndex(stage => stage.id === visit.stage) + 1].id
    const room = visit.stage === 'waiting' ? roomChoices[id] : next === 'checkout' || next === 'completed' ? null : visit.room
    if (visit.stage === 'waiting' && (!room || !available.includes(room))) { setNotice('Choose an available exam room.'); return }
    setVisits(previous => previous.map(item => item.id === id ? { ...item, stage: next, room } : item))
    setNotice(`${visit.patient}: ${stages.find(stage => stage.id === next)?.label} · demo only`)
  }

  return <section className="patient-flow" aria-label="Patient flow board">
    <div className="provider-banner"><div><strong>Live clinic flow · Preview</strong><p>Fictional visits and room assignments. Changes are temporary and are not connected to actual appointments.</p></div><span>DEMO DATA</span></div>
    <div className="flow-toolbar"><div><p className="eyebrow">TODAY'S EXAM ROOMS</p><strong>{available.length} of {rooms.length} rooms available · {waitingCount} waiting</strong></div><div className="flow-checkin"><select aria-label="Choose sample patient to check in" value={candidateId} onChange={event => setCandidateId(event.target.value)}><option value="">Choose sample patient</option>{candidates.filter(candidate => !visits.some(visit => visit.id === candidate.id)).map(candidate => <option key={candidate.id} value={candidate.id}>{candidate.patient} · {candidate.owner}</option>)}</select><button className="primary" disabled={!candidateId} onClick={checkIn}>Check in</button><button className="secondary" onClick={() => setWalkInOpen(value => !value)}>＋ Register walk-in</button></div></div>
    {walkInOpen && <form className="walkin-form" onSubmit={registerWalkIn}>
      <div><p className="eyebrow">WALK-IN REGISTRATION · DEMO</p><h3>Register a walk-in</h3><p>Choose a fictional patient. No actual appointment or record is created.</p></div>
      <label>Sample patient<select required value={walkInId} onChange={event => setWalkInId(event.target.value)}><option value="">Choose a patient</option>{walkInPatients.filter(item => !visits.some(v => v.id === item.id)).map(item => <option key={item.id} value={item.id}>{item.patient} · {item.owner}</option>)}</select></label>
      <label>Visit reason<select required value={walkInReason} onChange={event => setWalkInReason(event.target.value)}><option value="">Choose visit reason</option><option>Same-day concern</option><option>Unexpected illness</option><option>Vaccination request</option><option>Other concern</option></select></label>
      <label className="walkin-attention"><input type="checkbox" checked={attention} onChange={event => setAttention(event.target.checked)} /> Needs prompt clinical attention</label>
      <div className="form-actions"><button type="button" className="secondary" onClick={() => setWalkInOpen(false)}>Cancel</button><button className="primary" disabled={!walkInId || !walkInReason}>Register demo walk-in</button></div>
    </form>}
    <div className="flow-legend" aria-label="Patient status colors">
      <span className="available"><i /> Available room</span>
      {stages.map(stage => <span key={stage.id} className={stage.id}><i /> {stage.label}</span>)}
      <span className="overdue"><i /> Waiting 15+ min</span>
    </div>
    <div className="room-grid">{rooms.map(room => { const patient = occupant(room); return <div key={room} className={`room-card ${patient ? patient.stage : 'available'}`}><strong>{room}</strong><span>{patient ? patient.patient : 'Available'}</span><small>{patient ? stages.find(stage => stage.id === patient.stage)?.label : 'Ready for patient'}</small></div> })}</div>
    {notice && <p className="inbox-notice" role="status">{notice}</p>}
    <div className="flow-board">{stages.map(stage => <section key={stage.id} className={`flow-lane ${stage.id}`}><header><div><h3>{stage.label}</h3><small>{stage.sub}</small></div><b>{visits.filter(visit => visit.stage === stage.id).length}</b></header>{visits.filter(visit => visit.stage === stage.id).sort((a,b) => Number(Boolean(b.attention)) - Number(Boolean(a.attention))).map(visit => { const elapsed = Math.max(0, Math.floor((now - visit.checkedInAt) / 60000)); return <article className="flow-card" key={visit.id}><div className="flow-card-top"><strong>{visit.patient}</strong><span className={`flow-time ${visit.stage === 'waiting' && elapsed >= 15 ? 'long-wait' : ''}`}>{elapsed}m</span></div><p>{visit.owner} · {visit.reason}</p><p>{visit.provider}</p>{visit.room && <span className="flow-room">{visit.room}</span>}<small className="flow-arrival">Since check-in</small>{visit.source === 'walk-in' && <div className="walkin-card-meta"><span>Walk-in · {visit.triage === 'pending' ? 'Triage pending' : 'Triage reviewed'}</span>{visit.attention && <strong>Clinical attention requested</strong>}{visit.stage === 'waiting' && <><button className="secondary" disabled={visit.triage === 'reviewed'} onClick={() => setVisits(previous => previous.map(v => v.id === visit.id ? { ...v, triage: 'reviewed' } : v))}>{visit.triage === 'pending' ? 'Demo triage complete' : 'Triage reviewed'}</button><select aria-label={`Provider for ${visit.patient}`} value={visit.provider} onChange={event => setVisits(previous => previous.map(v => v.id === visit.id ? { ...v, provider: event.target.value } : v))}><option value="Unassigned">Assign provider</option>{providers.map(provider => <option key={provider.id}>{provider.name}</option>)}</select></>}</div>}{visit.stage === 'waiting' && <select aria-label={`Room for ${visit.patient}`} value={roomChoices[visit.id] || ''} onChange={event => setRoomChoices(previous => ({ ...previous, [visit.id]: event.target.value }))}><option value="">Assign available room</option>{available.map(room => <option key={room}>{room}</option>)}</select>}{visit.stage !== 'completed' && <button className="flow-next" disabled={visit.stage === 'waiting' && (!roomChoices[visit.id] || !available.includes(roomChoices[visit.id]) || (visit.source === 'walk-in' && (visit.triage === 'pending' || visit.provider === 'Unassigned')))} onClick={() => advance(visit.id)}>{visit.stage === 'waiting' ? 'Room patient' : visit.stage === 'roomed' ? 'Start exam' : visit.stage === 'exam' ? 'Send to checkout' : 'Complete visit'} ›</button>}</article> })}{!visits.some(visit => visit.stage === stage.id) && <p className="flow-empty">No patients</p>}</section>)}</div>
  </section>
}
