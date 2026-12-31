import { useEffect, useState } from 'react'

type Stage = 'waiting' | 'roomed' | 'exam' | 'checkout' | 'completed'
type Visit = { id: number; patient: string; owner: string; provider: string; reason: string; checkedInAt: number; stage: Stage; room: string | null }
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

  function advance(id: number) {
    const visit = visits.find(item => item.id === id)
    if (!visit || visit.stage === 'completed') return
    const next = stages[stages.findIndex(stage => stage.id === visit.stage) + 1].id
    const room = visit.stage === 'waiting' ? roomChoices[id] : next === 'checkout' || next === 'completed' ? null : visit.room
    if (visit.stage === 'waiting' && (!room || !available.includes(room))) { setNotice('Choose an available exam room.'); return }
    setVisits(previous => previous.map(item => item.id === id ? { ...item, stage: next, room } : item))
    setNotice(`${visit.patient}: ${stages.find(stage => stage.id === next)?.label} · demo only`)
  }

  return <section className="patient-flow" aria-label="Patient flow board">
    <div className="provider-banner"><div><strong>Live clinic flow · Preview</strong><p>Fictional visits and room assignments. Changes are temporary and are not connected to actual appointments.</p></div><span>DEMO DATA</span></div>
    <div className="flow-toolbar"><div><p className="eyebrow">TODAY'S EXAM ROOMS</p><strong>{available.length} of {rooms.length} rooms available · {waitingCount} waiting</strong></div><div className="flow-checkin"><select aria-label="Choose sample patient to check in" value={candidateId} onChange={event => setCandidateId(event.target.value)}><option value="">Choose sample patient</option>{candidates.filter(candidate => !visits.some(visit => visit.id === candidate.id)).map(candidate => <option key={candidate.id} value={candidate.id}>{candidate.patient} · {candidate.owner}</option>)}</select><button className="primary" disabled={!candidateId} onClick={checkIn}>Check in</button></div></div>
    <div className="flow-legend" aria-label="Patient status colors">
      <span className="available"><i /> Available room</span>
      {stages.map(stage => <span key={stage.id} className={stage.id}><i /> {stage.label}</span>)}
      <span className="overdue"><i /> Waiting 15+ min</span>
    </div>
    <div className="room-grid">{rooms.map(room => { const patient = occupant(room); return <div key={room} className={`room-card ${patient ? patient.stage : 'available'}`}><strong>{room}</strong><span>{patient ? patient.patient : 'Available'}</span><small>{patient ? stages.find(stage => stage.id === patient.stage)?.label : 'Ready for patient'}</small></div> })}</div>
    {notice && <p className="inbox-notice" role="status">{notice}</p>}
    <div className="flow-board">{stages.map(stage => <section key={stage.id} className={`flow-lane ${stage.id}`}><header><div><h3>{stage.label}</h3><small>{stage.sub}</small></div><b>{visits.filter(visit => visit.stage === stage.id).length}</b></header>{visits.filter(visit => visit.stage === stage.id).map(visit => { const elapsed = Math.max(0, Math.floor((now - visit.checkedInAt) / 60000)); return <article className="flow-card" key={visit.id}><div className="flow-card-top"><strong>{visit.patient}</strong><span className={`flow-time ${visit.stage === 'waiting' && elapsed >= 15 ? 'long-wait' : ''}`}>{elapsed}m</span></div><p>{visit.owner} · {visit.reason}</p><p>{visit.provider}</p>{visit.room && <span className="flow-room">{visit.room}</span>}<small className="flow-arrival">Since check-in</small>{visit.stage === 'waiting' && <select aria-label={`Room for ${visit.patient}`} value={roomChoices[visit.id] || ''} onChange={event => setRoomChoices(previous => ({ ...previous, [visit.id]: event.target.value }))}><option value="">Assign available room</option>{available.map(room => <option key={room}>{room}</option>)}</select>}{visit.stage !== 'completed' && <button className="flow-next" disabled={visit.stage === 'waiting' && (!roomChoices[visit.id] || !available.includes(roomChoices[visit.id]))} onClick={() => advance(visit.id)}>{visit.stage === 'waiting' ? 'Room patient' : visit.stage === 'roomed' ? 'Start exam' : visit.stage === 'exam' ? 'Send to checkout' : 'Complete visit'} ›</button>}</article> })}{!visits.some(visit => visit.stage === stage.id) && <p className="flow-empty">No patients</p>}</section>)}</div>
  </section>
}
