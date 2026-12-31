import { useState, type FormEvent } from 'react'

type Priority = 'Routine' | 'High'
type Message = { id: number; folder: 'inbox' | 'sent'; from: string; to: string; subject: string; body: string; patient: string; priority: Priority; time: string; unread: boolean }
const staff = ['Jamie Park · Vet tech', 'Alex Ortiz · Vet tech', 'Robin Brooks · Vet tech', 'Dr. Morgan Lee · Veterinarian']
const initialMessages: Message[] = [
  { id: 1, folder: 'inbox', from: 'Jamie Park · Vet tech', to: 'Front desk', subject: 'Nori is ready for rooming', body: 'The exam room is ready. Please update the visit when the client checks in.', patient: 'Nori', priority: 'Routine', time: '8:12 AM', unread: true },
  { id: 2, folder: 'inbox', from: 'Alex Ortiz · Vet tech', to: 'Front desk', subject: 'Schedule a follow-up', body: 'Please arrange a follow-up visit for the sample patient next week.', patient: 'Clover', priority: 'High', time: '9:04 AM', unread: true },
  { id: 3, folder: 'inbox', from: 'Robin Brooks · Vet tech', to: 'Front desk', subject: 'Room status update', body: 'The sample wellness room is available again.', patient: '', priority: 'Routine', time: '10:25 AM', unread: false },
  { id: 4, folder: 'sent', from: 'Front desk', to: 'Jamie Park · Vet tech', subject: 'Patient has arrived', body: 'The fictional client is checked in and waiting.', patient: 'Pippin', priority: 'Routine', time: '8:30 AM', unread: false },
]

export default function TeamInboxPreview() {
  const [messages, setMessages] = useState(initialMessages)
  const [folder, setFolder] = useState<'inbox' | 'sent'>('inbox')
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [composing, setComposing] = useState(false)
  const [recipient, setRecipient] = useState(staff[0])
  const [subject, setSubject] = useState('')
  const [body, setBody] = useState('')
  const [patient, setPatient] = useState('')
  const [priority, setPriority] = useState<Priority>('Routine')
  const [notice, setNotice] = useState('')
  const selected = messages.find(message => message.id === selectedId)
  const unread = messages.filter(message => message.folder === 'inbox' && message.unread).length
  const visible = messages.filter(message => message.folder === folder)

  function openMessage(id: number) {
    setSelectedId(id); setComposing(false); setNotice('')
    setMessages(previous => previous.map(message => message.id === id ? { ...message, unread: false } : message))
  }
  function switchFolder(next: 'inbox' | 'sent') {
    setFolder(next); setSelectedId(null); setComposing(false); setNotice('')
  }
  function compose() {
    setSubject(''); setBody(''); setPatient(''); setPriority('Routine'); setRecipient(staff[0]); setComposing(true); setNotice('')
  }
  function addDemoMessage(event: FormEvent) {
    event.preventDefault()
    if (!subject.trim() || !body.trim()) return
    const id = Date.now()
    const message: Message = { id, folder: 'sent', from: 'Front desk', to: recipient, subject: subject.trim(), body: body.trim(), patient, priority, time: new Date().toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' }), unread: false }
    setMessages(previous => [message, ...previous]); setFolder('sent'); setSelectedId(id); setComposing(false)
    setNotice('Demo message added. Nothing was sent to real staff.')
  }

  return <section className="team-inbox" aria-label="Team inbox">
    <div className="provider-banner"><div><strong>Clinic messaging · Preview</strong><p>Fictional staff and patients. Messages remain in this browser session; do not enter real clinical information.</p></div><span>DEMO DATA</span></div>
    <div className="inbox-toolbar"><div className="workspace-subnav" role="group" aria-label="Message folders"><button aria-pressed={folder === 'inbox'} className={folder === 'inbox' ? 'active' : ''} onClick={() => switchFolder('inbox')}>Inbox ({unread})</button><button aria-pressed={folder === 'sent'} className={folder === 'sent' ? 'active' : ''} onClick={() => switchFolder('sent')}>Sent</button></div><button className="primary" onClick={compose}>＋ New message</button></div>
    {notice && <p className="inbox-notice" role="status">{notice}</p>}
    <div className="inbox-grid">
      <div className="message-list" aria-label="Messages">
        {visible.map(message => <button key={message.id} className={`message-row ${message.unread ? 'unread' : ''} ${selectedId === message.id && !composing ? 'selected' : ''}`} onClick={() => openMessage(message.id)}><div className="message-row-top"><strong>{folder === 'inbox' ? message.from : message.to}</strong><small>{message.time}</small></div><div className="message-subject">{message.unread && <span className="unread-dot" />}{message.subject}</div><div className="message-row-bottom"><small>{message.patient ? `Patient: ${message.patient}` : 'Clinic operations'}</small>{message.priority === 'High' && <span className="message-priority">High</span>}</div></button>)}
        {!visible.length && <p className="inbox-empty">No messages in this folder.</p>}
      </div>
      <div className="message-pane">
        {composing ? <form onSubmit={addDemoMessage} className="message-compose"><p className="eyebrow">INTERNAL MESSAGE · DEMO</p><h3>New team message</h3><div className="form-grid"><label className="wide">To<select value={recipient} onChange={event => setRecipient(event.target.value)}>{staff.map(person => <option key={person}>{person}</option>)}</select></label><label>Sample patient<select value={patient} onChange={event => setPatient(event.target.value)}><option value="">Clinic operations</option>{['Nori','Pippin','Clover','Maple','Scout','Juniper','Teddy'].map(name => <option key={name}>{name}</option>)}</select></label><label>Priority<select value={priority} onChange={event => setPriority(event.target.value as Priority)}><option>Routine</option><option>High</option></select></label><label className="wide">Subject<input value={subject} onChange={event => setSubject(event.target.value)} required maxLength={120} /></label><label className="wide">Message<textarea value={body} onChange={event => setBody(event.target.value)} placeholder="Enter a fictional message for this preview." rows={6} required maxLength={1500} /></label></div><div className="form-actions"><button type="button" className="secondary" onClick={() => setComposing(false)}>Cancel</button><button className="primary" type="submit">Add demo message</button></div></form> : selected ? <div className="message-detail"><div className="message-detail-header"><div><p className="eyebrow">{selected.folder === 'inbox' ? 'RECEIVED' : 'SENT · DEMO'}</p><h3>{selected.subject}</h3></div>{selected.priority === 'High' && <span className="message-priority">High priority</span>}</div><p><strong>From:</strong> {selected.from}</p><p><strong>To:</strong> {selected.to}</p><p><strong>Patient:</strong> {selected.patient || 'Clinic operations'}</p><p className="message-body">{selected.body}</p></div> : <div className="inbox-empty-pane"><span>✉</span><h3>Select a message</h3><p>Choose a conversation or compose a demo message.</p></div>}
      </div>
    </div>
  </section>
}
