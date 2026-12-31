import AppointmentFinderPreview from './AppointmentFinderPreview'
import { useCallback, useEffect, useMemo, useState, type FormEvent, type ReactNode } from 'react'
import './App.css'
import { API, request } from './api'
import ExamsPanel from './ExamsPanel'
import ProviderSchedulePreview from './ProviderSchedulePreview'
import TeamInboxPreview from './TeamInboxPreview'
import PatientFlowPreview from './PatientFlowPreview'

export type Customer = { id: number; firstName: string; lastName: string; email: string; phone: string }
export type Pet = { id: number; name: string; species: string; breed: string; dateOfBirth: string; customer: Customer }
type Appointment = { id: number; pet: Pet; service: string; scheduledAt: string; status: string; notes: string }
type MedicalNote = { id: number; pet: Pet; title: string; description: string; recordedAt: string }
type Vaccination = { id: number; pet: Pet; vaccineName: string; administeredDate: string; dueDate: string; status: string }
type Tab = 'customers' | 'pets' | 'appointments' | 'care' | 'exams' | 'inbox' | 'overview' | 'flow'
type CareView = 'notes' | 'vaccinations'

type CustomerDraft = Omit<Customer, 'id'>
type PetDraft = Omit<Pet, 'id' | 'customer'> & { petOwnerId: string }
type AppointmentDraft = Omit<Appointment, 'id' | 'pet'> & { petId: string }
type NoteDraft = Omit<MedicalNote, 'id' | 'pet'> & { petId: string }
type VaccinationDraft = Omit<Vaccination, 'id' | 'pet'> & { petId: string }

const today = () => new Date().toISOString().slice(0, 10)
const emptyCustomer: CustomerDraft = { firstName: '', lastName: '', email: '', phone: '' }
const emptyPet: PetDraft = { name: '', species: '', breed: '', dateOfBirth: '', petOwnerId: '' }
const emptyAppointment: AppointmentDraft = { petId: '', service: '', scheduledAt: '', status: 'SCHEDULED', notes: '' }
const emptyNote: NoteDraft = { petId: '', title: '', description: '', recordedAt: today() }
const emptyVaccination: VaccinationDraft = { petId: '', vaccineName: '', administeredDate: '', dueDate: '', status: 'DUE' }

function formatDate(value: string, includeTime = false) {
  if (!value) return 'Not set'
  const date = new Date(includeTime ? value : `${value}T00:00:00`)
  return date.toLocaleDateString(undefined, includeTime
    ? { month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: '2-digit' }
    : { month: 'short', day: 'numeric', year: 'numeric' })
}

function prettyStatus(value: string) {
  return value.toLowerCase().replaceAll('_', ' ').replace(/^./, (letter) => letter.toUpperCase())
}

const workspaceThemes = [
  { id: 'ocean', label: 'Ocean' },
  { id: 'plum', label: 'Plum' },
  { id: 'forest', label: 'Forest' },
  { id: 'graphite', label: 'Graphite' },
] as const

type WorkspaceTheme = typeof workspaceThemes[number]['id']

function readTheme(): WorkspaceTheme {
  try {
    const saved = localStorage.getItem('petsaas.workspace-theme')
    return workspaceThemes.find(item => item.id === saved)?.id ?? 'ocean'
  } catch { return 'ocean' }
}

function App() {
  const [theme, setTheme] = useState<WorkspaceTheme>(readTheme)
  function changeTheme(next: WorkspaceTheme) {
    setTheme(next)
    try { localStorage.setItem('petsaas.workspace-theme', next) } catch { /* continue without persistence */ }
  }
  const [tab, setTab] = useState<Tab>('overview')
  const [careView, setCareView] = useState<CareView>('vaccinations')
  const [customers, setCustomers] = useState<Customer[]>([])
  const [pets, setPets] = useState<Pet[]>([])
  const [appointments, setAppointments] = useState<Appointment[]>([])
  const [medicalNotes, setMedicalNotes] = useState<MedicalNote[]>([])
  const [vaccinations, setVaccinations] = useState<Vaccination[]>([])
  const [loading, setLoading] = useState(true)
  const [dataStatus, setDataStatus] = useState<'checking' | 'ready' | 'unavailable'>('checking')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [search, setSearch] = useState('')
  const [clientFilterId, setClientFilterId] = useState<number | null>(null)
  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [customerForm, setCustomerForm] = useState<CustomerDraft>(emptyCustomer)
  const [petForm, setPetForm] = useState<PetDraft>(emptyPet)
  const [appointmentForm, setAppointmentForm] = useState<AppointmentDraft>(emptyAppointment)
  const [noteForm, setNoteForm] = useState<NoteDraft>(emptyNote)
  const [vaccinationForm, setVaccinationForm] = useState<VaccinationDraft>(emptyVaccination)

  const applyData = useCallback((data: [Customer[], Pet[], Appointment[], MedicalNote[], Vaccination[]]) => {
    setCustomers(data[0]); setPets(data[1]); setAppointments(data[2]); setMedicalNotes(data[3]); setVaccinations(data[4]); setDataStatus('ready')
  }, [])

  const fetchAll = useCallback(() => Promise.all([
    request<Customer[]>(`${API}/customers`), request<Pet[]>(`${API}/pets`),
    request<Appointment[]>(`${API}/appointments`), request<MedicalNote[]>(`${API}/medical-notes`),
    request<Vaccination[]>(`${API}/vaccinations`),
  ]), [])

  const loadData = useCallback(async () => {
    try { setLoading(true); setDataStatus('checking'); setError(''); applyData(await fetchAll()) }
    catch (err) { setDataStatus('unavailable'); setError(err instanceof Error ? err.message : 'Could not load your data') }
    finally { setLoading(false) }
  }, [applyData, fetchAll])

  useEffect(() => {
    fetchAll().then(applyData).catch((err: unknown) => { setDataStatus('unavailable'); setError(err instanceof Error ? err.message : 'Could not load your data') }).finally(() => setLoading(false))
  }, [applyData, fetchAll])

  function flash(message: string) {
    setNotice(message)
    window.setTimeout(() => setNotice(''), 2600)
  }

  function switchTab(next: Tab) {
    setTab(next); setShowForm(false); setEditingId(null); setSearch(''); setError(''); setClientFilterId(null)
  }

  function openClientPatients(client: Customer) {
    switchTab('pets'); setClientFilterId(client.id)
  }
  function openPatientOwner(client: Customer) {
    switchTab('customers'); setClientFilterId(client.id)
  }

  function openNew() {
    const firstPet = pets[0]?.id.toString() || ''
    setEditingId(null); setShowForm(true); setError('')
    setCustomerForm(emptyCustomer)
    setPetForm({ ...emptyPet, petOwnerId: clientFilterId?.toString() || customers[0]?.id.toString() || '' })
    setAppointmentForm({ ...emptyAppointment, petId: firstPet })
    setNoteForm({ ...emptyNote, recordedAt: today(), petId: firstPet })
    setVaccinationForm({ ...emptyVaccination, petId: firstPet })
  }

  function editCustomer(item: Customer) {
    setEditingId(item.id); setCustomerForm({ firstName: item.firstName, lastName: item.lastName, email: item.email, phone: item.phone }); setShowForm(true)
  }
  function editPet(item: Pet) {
    setEditingId(item.id); setPetForm({ name: item.name, species: item.species, breed: item.breed, dateOfBirth: item.dateOfBirth, petOwnerId: item.customer.id.toString() }); setShowForm(true)
  }
  function editAppointment(item: Appointment) {
    setEditingId(item.id); setAppointmentForm({ petId: item.pet.id.toString(), service: item.service, scheduledAt: item.scheduledAt.slice(0, 16), status: item.status, notes: item.notes || '' }); setShowForm(true)
  }
  function editNote(item: MedicalNote) {
    setEditingId(item.id); setNoteForm({ petId: item.pet.id.toString(), title: item.title, description: item.description, recordedAt: item.recordedAt }); setShowForm(true)
  }
  function editVaccination(item: Vaccination) {
    setEditingId(item.id); setVaccinationForm({ petId: item.pet.id.toString(), vaccineName: item.vaccineName, administeredDate: item.administeredDate || '', dueDate: item.dueDate, status: item.status }); setShowForm(true)
  }

  async function save<T>(path: string, body: object, message: string) {
    try {
      setError('')
      await request<T>(`${API}/${path}${editingId ? `/${editingId}` : ''}`, { method: editingId ? 'PUT' : 'POST', body: JSON.stringify(body) })
      setShowForm(false); setEditingId(null); flash(message); await loadData()
    } catch (err) { setError(err instanceof Error ? err.message : 'Could not save this record') }
  }

  async function remove(path: string, id: number, name: string) {
    if (!window.confirm(`Delete ${name}? This cannot be undone.`)) return
    try { await request<void>(`${API}/${path}/${id}`, { method: 'DELETE' }); flash('Record deleted'); await loadData() }
    catch (err) { setError(err instanceof Error ? err.message : 'Could not delete this record') }
  }

  const query = search.trim().toLowerCase()
  const matches = (...values: Array<string | undefined | null>) => !query || values.some((value) => value?.toLowerCase().includes(query))
  const selectedClient = customers.find(item => item.id === clientFilterId)
  const filteredCustomers = customers.filter((item) => (clientFilterId === null || item.id === clientFilterId) && matches(item.firstName, item.lastName, `${item.firstName} ${item.lastName}`, item.email, item.phone))
  const filteredPets = pets.filter((item) => (clientFilterId === null || item.customer.id === clientFilterId) && matches(item.name, item.species, item.breed, item.customer.firstName, item.customer.lastName))
  const filteredAppointments = appointments.filter((item) => matches(item.service, item.status, item.pet.name, item.pet.customer.firstName, item.pet.customer.lastName))
    .sort((a, b) => a.scheduledAt.localeCompare(b.scheduledAt))
  const filteredNotes = medicalNotes.filter((item) => matches(item.title, item.description, item.pet.name)).sort((a, b) => b.recordedAt.localeCompare(a.recordedAt))
  const filteredVaccinations = vaccinations.filter((item) => matches(item.vaccineName, item.status, item.pet.name)).sort((a, b) => a.dueDate.localeCompare(b.dueDate))

  const upcomingCount = useMemo(() => appointments.filter((item) => item.status === 'SCHEDULED' && new Date(item.scheduledAt) >= new Date()).length, [appointments])
  const reminderCount = useMemo(() => {
    const horizon = new Date(); horizon.setDate(horizon.getDate() + 30)
    return vaccinations.filter((item) => item.status !== 'COMPLETED' && item.status !== 'CURRENT' && new Date(`${item.dueDate}T23:59:59`) <= horizon).length
  }, [vaccinations])
  const petCount = (customerId: number) => pets.filter((pet) => pet.customer.id === customerId).length

  const addLabel = tab === 'customers' ? 'customer' : tab === 'pets' ? 'pet' : tab === 'appointments' ? 'appointment' : careView === 'notes' ? 'note' : 'vaccination'
  const page = {
    overview: { title: 'Practice overview', subtitle: 'Your clinic activity and quick access to daily workflows.', section: 'Work queue' },
    flow: { title: 'Patient flow', subtitle: 'Track check-in, exam room occupancy, waiting patients and checkout.', section: 'Clinic tracking board' },
    customers: { title: 'Client directory', subtitle: 'Manage client contact details and connected patients.', section: 'All clients' },
    pets: { title: 'Patient directory', subtitle: 'Find patient profiles, species, breeds and linked owners.', section: 'All patients' },
    appointments: { title: 'Appointment schedule', subtitle: 'Coordinate visits and track appointment status.', section: 'Scheduled visits' },
    care: { title: 'Clinical care', subtitle: 'Review vaccination history, reminders and medical notes.', section: 'Care records' },
    exams: { title: 'Exam documentation', subtitle: 'Complete structured examination templates for your patients.', section: 'Patient exam workspace' },
    inbox: { title: 'Team inbox', subtitle: 'Coordinate care and communicate with your clinic team.', section: 'Internal clinic messages' },
  }[tab]
  const searchLabel = `Search ${tab === 'care' ? careView : tab}`

  return (
    <div className="app-shell" data-theme={theme}>
      <aside className="sidebar">
        <a className="brand" href="#top" aria-label="PetSaaS home" onClick={() => switchTab('overview')}><span className="brand-mark">P</span><span>PetSaaS<small>Veterinary EMR</small></span></a>
        <div className="sidebar-context"><span className="context-mark">+</span><div><strong>Practice workspace</strong><small>Clinical records</small></div></div>
        <nav className="tabs" aria-label="Practice workspace">
          <TabButton active={tab === 'overview'} label="Overview" onClick={() => switchTab('overview')} />
          <p className="nav-group-label">FRONT DESK</p>
          <TabButton active={tab === 'appointments'} label="Schedule" count={appointments.length} onClick={() => switchTab('appointments')} />
          <TabButton active={tab === 'flow'} label="Patient flow" onClick={() => switchTab('flow')} />
          <TabButton active={tab === 'customers'} label="Clients" count={customers.length} onClick={() => switchTab('customers')} />
          <TabButton active={tab === 'pets'} label="Patients" count={pets.length} onClick={() => switchTab('pets')} />
          <p className="nav-group-label">CLINICAL</p>
          <TabButton active={tab === 'care'} label="Clinical care" count={medicalNotes.length + vaccinations.length} onClick={() => switchTab('care')} />
          <TabButton active={tab === 'exams'} label="Exams" onClick={() => switchTab('exams')} />
          <p className="nav-group-label">TEAM</p>
          <TabButton active={tab === 'inbox'} label="Team inbox" onClick={() => switchTab('inbox')} />
        </nav>
        <label className="theme-picker">
          Workspace theme
          <select aria-label="Workspace theme" value={theme} onChange={event => changeTheme(event.target.value as WorkspaceTheme)}>
            {workspaceThemes.map(item => <option key={item.id} value={item.id}>{item.label}</option>)}
          </select>
        </label>
        <div className="sidebar-bottom"><strong>Practice management</strong><small>Development workspace</small></div>
      </aside>
      <div className="app-content">
        <header className="topbar">
          <div className="breadcrumb">Workspace <span>/</span> <strong>{page.title}</strong></div>
          <div className="topbar-actions"><button className="refresh-button" onClick={() => void loadData()} disabled={loading} title="Refresh records">↻ Refresh</button><div className={`status ${dataStatus}`}><span />{dataStatus === 'ready' ? 'Data connected' : dataStatus === 'checking' ? 'Connecting' : 'Data unavailable'}</div></div>
        </header>
        <main id="top">
          <section className="hero-copy">
            <div className="page-intro"><p className="eyebrow">VETERINARY PRACTICE</p><h1>{page.title}</h1><p className="subtitle">{page.subtitle}</p></div>
            <div className="today-label">{new Date().toLocaleDateString(undefined, { weekday: 'long', month: 'short', day: 'numeric' })}</div>
            {tab === 'overview' && <div className="summary-stack">
              <SummaryStat value={dataStatus === 'ready' ? customers.length : '–'} label="Clients" tone="slate" />
              <SummaryStat value={dataStatus === 'ready' ? pets.length : '–'} label="Patients" tone="green" />
              <SummaryStat value={dataStatus === 'ready' ? upcomingCount : '–'} label="Upcoming visits" tone="sand" />
              <SummaryStat value={dataStatus === 'ready' ? reminderCount : '–'} label="Care due soon" tone="coral" />
            </div>}
          </section>
          <section className="workspace">
            <div className="workspace-head"><div><p className="eyebrow">RECORDS</p><h2>{page.section}</h2></div></div>

          {tab === 'care' && <div className="workspace-subnav care-subnav" role="group" aria-label="Clinical care view"><button aria-pressed={careView === 'vaccinations'} className={careView === 'vaccinations' ? 'active' : ''} onClick={() => { setCareView('vaccinations'); setShowForm(false) }}>Vaccinations <b>{vaccinations.length}</b></button><button aria-pressed={careView === 'notes'} className={careView === 'notes' ? 'active' : ''} onClick={() => { setCareView('notes'); setShowForm(false) }}>Medical notes <b>{medicalNotes.length}</b></button></div>}
          {tab !== 'exams' && tab !== 'inbox' && tab !== 'overview' && tab !== 'flow' && <div className="tool-row">
            <label className="search-box"><span>⌕</span><input aria-label={searchLabel} placeholder={searchLabel} value={search} onChange={(event) => setSearch(event.target.value)} />{search && <button onClick={() => setSearch('')} aria-label="Clear search">×</button>}</label>
            <button className="primary add-button" onClick={openNew}>＋ Add {addLabel}</button>
          </div>}


          {clientFilterId !== null && (tab === 'pets' || tab === 'customers') && <div className="client-filter"><div><p className="eyebrow">LINKED RECORDS</p><strong>{tab === 'pets' ? 'Patients for ' : 'Client: '}{selectedClient ? `${selectedClient.firstName} ${selectedClient.lastName}` : 'Selected client'}</strong></div><button className="secondary" onClick={() => setClientFilterId(null)}>Show all {tab === 'pets' ? 'patients' : 'clients'}</button></div>}
          {error && <div className="alert" role="alert">{error}<button onClick={() => setError('')}>×</button></div>}
          {notice && <div className="notice">✓ {notice}</div>}

          {tab === 'exams' && <ExamsPanel pets={pets} />}
          {tab === 'inbox' && <TeamInboxPreview />}
          {tab === 'flow' && <PatientFlowPreview />}
          {tab === 'overview' && <OverviewPanel appointments={appointments} connected={dataStatus === 'ready'} onNavigate={switchTab} />}

          {tab !== 'exams' && tab !== 'inbox' && tab !== 'overview' && tab !== 'flow' && showForm && <RecordForm title={formTitle(tab, careView, Boolean(editingId))} onClose={() => setShowForm(false)} onSubmit={submitForm}>
            {tab === 'customers' && <CustomerFields value={customerForm} onChange={setCustomerForm} />}
            {tab === 'pets' && <PetFields value={petForm} customers={customers} onChange={setPetForm} />}
            {tab === 'appointments' && <AppointmentFields value={appointmentForm} pets={pets} onChange={setAppointmentForm} />}
            {tab === 'care' && careView === 'notes' && <NoteFields value={noteForm} pets={pets} onChange={setNoteForm} />}
            {tab === 'care' && careView === 'vaccinations' && <VaccinationFields value={vaccinationForm} pets={pets} onChange={setVaccinationForm} />}
            {(tab !== 'customers' && tab !== 'pets' && pets.length === 0) && <p className="form-hint">Add a pet before creating this record.</p>}
            <div className="form-actions"><button type="button" className="secondary" onClick={() => setShowForm(false)}>Cancel</button><button className="primary" disabled={(tab === 'pets' && !customers.length) || (tab !== 'customers' && tab !== 'pets' && !pets.length)}>{editingId ? 'Save changes' : `Add ${addLabel}`}</button></div>
          </RecordForm>}

          {tab !== 'exams' && tab !== 'inbox' && tab !== 'overview' && tab !== 'flow' && (loading ? <LoadingState /> : <div className="results" aria-live="polite">
            {query && <p className="result-count">{resultCount(tab, careView, filteredCustomers, filteredPets, filteredAppointments, filteredNotes, filteredVaccinations)} results for “{search}”</p>}
            {tab === 'customers' && <CustomerGrid items={filteredCustomers} onPatients={openClientPatients} petCount={petCount} onEdit={editCustomer} onDelete={(item) => void remove('customers', item.id, `${item.firstName} ${item.lastName}`)} onAdd={openNew} search={search} />}
            {tab === 'pets' && <PetGrid items={filteredPets} onOwner={openPatientOwner} onEdit={editPet} onDelete={(item) => void remove('pets', item.id, item.name)} onAdd={openNew} search={search} />}
            {tab === 'appointments' && <AppointmentList items={filteredAppointments} onEdit={editAppointment} onDelete={(item) => void remove('appointments', item.id, item.service)} onAdd={openNew} search={search} />}
            {tab === 'care' && careView === 'notes' && <NoteList items={filteredNotes} onEdit={editNote} onDelete={(item) => void remove('medical-notes', item.id, item.title)} onAdd={openNew} search={search} />}
            {tab === 'care' && careView === 'vaccinations' && <VaccinationList items={filteredVaccinations} onEdit={editVaccination} onDelete={(item) => void remove('vaccinations', item.id, item.vaccineName)} onAdd={openNew} search={search} />}
          </div>)}
        </section>
      </main>
        <footer className="page-footer">PetSaaS · Veterinary practice workspace</footer>
      </div>
    </div>
  )

  function submitForm(event: FormEvent) {
    event.preventDefault()
    if (tab === 'customers') void save<Customer>('customers', customerForm, editingId ? 'Customer updated' : 'Customer added')
    if (tab === 'pets') void save<Pet>('pets', { name: petForm.name, species: petForm.species, breed: petForm.breed, dateOfBirth: petForm.dateOfBirth || null, customer: { id: Number(petForm.petOwnerId) } }, editingId ? 'Pet updated' : 'Pet added')
    if (tab === 'appointments') void save<Appointment>('appointments', { ...appointmentForm, pet: { id: Number(appointmentForm.petId) } }, editingId ? 'Appointment updated' : 'Appointment scheduled')
    if (tab === 'care' && careView === 'notes') void save<MedicalNote>('medical-notes', { ...noteForm, pet: { id: Number(noteForm.petId) } }, editingId ? 'Medical note updated' : 'Medical note added')
    if (tab === 'care' && careView === 'vaccinations') void save<Vaccination>('vaccinations', { ...vaccinationForm, administeredDate: vaccinationForm.administeredDate || null, pet: { id: Number(vaccinationForm.petId) } }, editingId ? 'Vaccination updated' : 'Vaccination added')
  }

}

function RecordForm({ title, onClose, onSubmit, children }: { title: [string, string]; onClose: () => void; onSubmit: (event: FormEvent) => void; children: ReactNode }) {
  return <form className="record-form" onSubmit={onSubmit}><div className="form-title"><div><p>{title[0]}</p><h2>{title[1]}</h2></div><button type="button" className="icon-button" onClick={onClose} aria-label="Close form">×</button></div>{children}</form>
}

function TabButton({ active, label, count, onClick }: { active: boolean; label: string; count?: number; onClick: () => void }) {
  return <button className={active ? 'active' : ''} onClick={onClick} aria-current={active ? 'page' : undefined}><span className="nav-icon" aria-hidden="true">{{ Overview: '▦', Clients: '▤', Patients: '♡', Schedule: '▦', 'Clinical care': '✚', Exams: '▧', 'Team inbox': '✉', 'Patient flow': '⇄' }[label] || '•'}</span><span className="nav-label">{label}</span>{count !== undefined && <b>{count}</b>}</button>
}

function SummaryStat({ value, label, tone }: { value: number | string; label: string; tone: string }) {
  return <div className={`summary-stat ${tone}`}><strong>{value}</strong><span>{label}</span></div>
}

function PetSelect({ value, pets, onChange }: { value: string; pets: Pet[]; onChange: (value: string) => void }) {
  return <label>Pet<select required value={value} onChange={(event) => onChange(event.target.value)}><option value="">Choose a pet</option>{pets.map((pet) => <option key={pet.id} value={pet.id}>{pet.name} · {pet.customer.firstName} {pet.customer.lastName}</option>)}</select></label>
}

function CustomerFields({ value, onChange }: { value: CustomerDraft; onChange: (value: CustomerDraft) => void }) {
  return <div className="form-grid"><label>First name<input required value={value.firstName} onChange={(event) => onChange({ ...value, firstName: event.target.value })} /></label><label>Last name<input required value={value.lastName} onChange={(event) => onChange({ ...value, lastName: event.target.value })} /></label><label>Email<input required type="email" value={value.email} onChange={(event) => onChange({ ...value, email: event.target.value })} /></label><label>Phone<input value={value.phone} onChange={(event) => onChange({ ...value, phone: event.target.value })} /></label></div>
}

function PetFields({ value, customers, onChange }: { value: PetDraft; customers: Customer[]; onChange: (value: PetDraft) => void }) {
  return <><div className="form-grid"><label>Name<input required value={value.name} onChange={(event) => onChange({ ...value, name: event.target.value })} /></label><label>Species<input required placeholder="Dog, cat, bird…" value={value.species} onChange={(event) => onChange({ ...value, species: event.target.value })} /></label><label>Breed<input value={value.breed} onChange={(event) => onChange({ ...value, breed: event.target.value })} /></label><label>Date of birth<input type="date" value={value.dateOfBirth} onChange={(event) => onChange({ ...value, dateOfBirth: event.target.value })} /></label><label className="wide">Owner<select required value={value.petOwnerId} onChange={(event) => onChange({ ...value, petOwnerId: event.target.value })}><option value="">Choose a customer</option>{customers.map((item) => <option key={item.id} value={item.id}>{item.firstName} {item.lastName}</option>)}</select></label></div>{!customers.length && <p className="form-hint">Add a customer before creating a pet.</p>}</>
}

function AppointmentFields({ value, pets, onChange }: { value: AppointmentDraft; pets: Pet[]; onChange: (value: AppointmentDraft) => void }) {
  return <div className="form-grid"><PetSelect value={value.petId} pets={pets} onChange={(petId) => onChange({ ...value, petId })} /><label>Service<input required placeholder="Wellness exam, grooming…" value={value.service} onChange={(event) => onChange({ ...value, service: event.target.value })} /></label><label>Date and time<input required type="datetime-local" value={value.scheduledAt} onChange={(event) => onChange({ ...value, scheduledAt: event.target.value })} /></label><label>Status<select value={value.status} onChange={(event) => onChange({ ...value, status: event.target.value })}><option value="SCHEDULED">Scheduled</option><option value="CHECKED_IN">Checked in</option><option value="NO_SHOW">No show</option><option value="COMPLETED">Completed</option><option value="CANCELLED">Cancelled</option></select></label><label className="wide">Visit notes<textarea rows={3} placeholder="Anything the team should know…" value={value.notes} onChange={(event) => onChange({ ...value, notes: event.target.value })} /></label></div>
}

function NoteFields({ value, pets, onChange }: { value: NoteDraft; pets: Pet[]; onChange: (value: NoteDraft) => void }) {
  return <div className="form-grid"><PetSelect value={value.petId} pets={pets} onChange={(petId) => onChange({ ...value, petId })} /><label>Recorded on<input required type="date" value={value.recordedAt} onChange={(event) => onChange({ ...value, recordedAt: event.target.value })} /></label><label className="wide">Title<input required placeholder="Allergy, wellness observation…" value={value.title} onChange={(event) => onChange({ ...value, title: event.target.value })} /></label><label className="wide">Details<textarea required rows={4} placeholder="Record symptoms, observations, or care instructions…" value={value.description} onChange={(event) => onChange({ ...value, description: event.target.value })} /></label></div>
}

function VaccinationFields({ value, pets, onChange }: { value: VaccinationDraft; pets: Pet[]; onChange: (value: VaccinationDraft) => void }) {
  return <div className="form-grid"><PetSelect value={value.petId} pets={pets} onChange={(petId) => onChange({ ...value, petId })} /><label>Vaccine<input required placeholder="Rabies, DHPP…" value={value.vaccineName} onChange={(event) => onChange({ ...value, vaccineName: event.target.value })} /></label><label>Administered on<input type="date" value={value.administeredDate} onChange={(event) => onChange({ ...value, administeredDate: event.target.value })} /></label><label>Next due date<input required type="date" value={value.dueDate} onChange={(event) => onChange({ ...value, dueDate: event.target.value })} /></label><label className="wide">Status<select value={value.status} onChange={(event) => onChange({ ...value, status: event.target.value })}><option value="DUE">Due</option><option value="CURRENT">Current</option><option value="COMPLETED">Completed</option><option value="OVERDUE">Overdue</option></select></label></div>
}

function CardActions({ editLabel, deleteLabel, onEdit, onDelete }: { editLabel: string; deleteLabel: string; onEdit: () => void; onDelete: () => void }) {
  return <div className="card-actions"><button onClick={onEdit} aria-label={editLabel}>✎</button><button className="danger" onClick={onDelete} aria-label={deleteLabel}>⌫</button></div>
}

function CustomerGrid({ items, onPatients, petCount, onEdit, onDelete, onAdd, search }: { items: Customer[]; onPatients: (item: Customer) => void; petCount: (id: number) => number; onEdit: (item: Customer) => void; onDelete: (item: Customer) => void; onAdd: () => void; search: string }) {
  if (!items.length) return <EmptyState title={search ? 'No customers found' : 'No customers yet'} description={search ? 'Try another name, email, or phone number.' : 'Start by adding the first customer to your workspace.'} onAdd={search ? undefined : onAdd} label="Add a customer" icon="◎" />
  return <div className="card-grid">{items.map((item) => <article className="record-card" key={item.id}><div className="card-top"><div className="avatar">{item.firstName[0]}{item.lastName[0]}</div><CardActions editLabel={`Edit ${item.firstName}`} deleteLabel={`Delete ${item.firstName}`} onEdit={() => onEdit(item)} onDelete={() => onDelete(item)} /></div><h2>{item.firstName} {item.lastName}</h2><a href={`mailto:${item.email}`}>{item.email}</a><p>{item.phone || 'No phone number'}</p><footer><button className="directory-link" onClick={() => onPatients(item)}>♥ {petCount(item.id)} {petCount(item.id) === 1 ? 'patient' : 'patients'} · View ›</button></footer></article>)}</div>
}

function PetGrid({ items, onOwner, onEdit, onDelete, onAdd, search }: { items: Pet[]; onOwner: (item: Customer) => void; onEdit: (item: Pet) => void; onDelete: (item: Pet) => void; onAdd: () => void; search: string }) {
  if (!items.length) return <EmptyState title={search ? 'No pets found' : 'No pets yet'} description={search ? 'Try another pet, breed, species, or owner.' : 'Add your first pet and connect them to their owner.'} onAdd={search ? undefined : onAdd} label="Add a pet" icon="♥" />
  return <div className="card-grid">{items.map((item) => <article className="record-card" key={item.id}><div className="card-top"><div className="avatar pet-avatar">{item.species?.slice(0, 1).toUpperCase() || 'P'}</div><CardActions editLabel={`Edit ${item.name}`} deleteLabel={`Delete ${item.name}`} onEdit={() => onEdit(item)} onDelete={() => onDelete(item)} /></div><div className="pet-heading"><h2>{item.name}</h2><span>{item.species}</span></div><p>{item.breed || 'Breed not specified'}</p><p>{item.dateOfBirth ? `Born ${formatDate(item.dateOfBirth)}` : 'Birth date not specified'}</p><footer><button className="directory-link" onClick={() => onOwner(item.customer)}>● {item.customer.firstName} {item.customer.lastName} · Owner ›</button></footer></article>)}</div>
}

function OverviewPanel({ appointments, connected, onNavigate }: { appointments: Appointment[]; connected: boolean; onNavigate: (tab: Tab) => void }) {
  const upcoming = appointments.filter(item => item.status === 'SCHEDULED' && new Date(item.scheduledAt) >= new Date()).sort((a,b) => a.scheduledAt.localeCompare(b.scheduledAt)).slice(0, 4)
  return <div className="overview-grid">
    <section className="overview-panel"><div className="overview-panel-head"><h3>Upcoming visits</h3><button className="secondary" onClick={() => onNavigate('appointments')}>Open schedule</button></div>
      {!connected ? <p>Connect to the data service to see your real appointments.</p> : upcoming.length ? upcoming.map(item => <button className="overview-visit" key={item.id} onClick={() => onNavigate('appointments')}><div><strong>{item.pet.name}</strong><small>{item.service}</small></div><span>{formatDate(item.scheduledAt, true)}</span></button>) : <p>No upcoming visits scheduled.</p>}
    </section>
    <section className="overview-panel"><h3>Quick access</h3><div className="overview-links">
      <button onClick={() => onNavigate('customers')}>Client directory <span>›</span></button>
      <button onClick={() => onNavigate('pets')}>Patient directory <span>›</span></button>
      <button onClick={() => onNavigate('appointments')}>Scheduling desk <span>›</span></button>
      <button onClick={() => onNavigate('flow')}>Patient flow <span>›</span></button>
      <button onClick={() => onNavigate('inbox')}>Team inbox <span>›</span></button>
    </div></section>
  </div>
}

function AppointmentList({ items, onEdit, onDelete, onAdd, search }: { items: Appointment[]; onEdit: (item: Appointment) => void; onDelete: (item: Appointment) => void; onAdd: () => void; search: string }) {
  const [mode, setMode] = useState<'day' | 'week' | 'list' | 'providers' | 'finder'>('day')
  const [selected, setSelected] = useState(() => new Date())
  const dayKey = (date: Date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
  const offsetDay = (date: Date, offset: number) => { const next = new Date(date); next.setDate(next.getDate() + offset); return next }
  const weekStart = offsetDay(selected, -((selected.getDay() + 6) % 7))
  const weekDays = Array.from({ length: 7 }, (_, index) => offsetDay(weekStart, index))
  const appointmentsFor = (date: Date) => items.filter(item => dayKey(new Date(item.scheduledAt)) === dayKey(date))
  const visible = mode === 'list' ? items : appointmentsFor(selected)
  const timeLabel = (item: Appointment) => new Date(item.scheduledAt).toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })
  const ownerLabel = (item: Appointment) => `${item.pet.customer.firstName} ${item.pet.customer.lastName}`
  const rangeLabel = mode === 'week' ? `${weekStart.toLocaleDateString(undefined, { month: 'short', day: 'numeric' })} – ${weekDays[6].toLocaleDateString(undefined, { month: 'short', day: 'numeric' })}` : selected.toLocaleDateString(undefined, { weekday: 'long', month: 'long', day: 'numeric' })

  return <section className="schedule-desk" aria-label="Appointment desk">
        <div className="workspace-subnav schedule-subnav" role="group" aria-label="Schedule view">
          {(['day', 'week', 'list', 'providers', 'finder'] as const).map(view => <button key={view} aria-pressed={mode === view} className={mode === view ? 'active' : ''} onClick={() => setMode(view)}>{view === 'list' ? 'All visits' : view === 'day' ? 'Day' : view === 'week' ? 'Week' : view === 'providers' ? 'Providers' : 'Find appointment'}</button>)}
        </div>
    <div className="schedule-toolbar">
      <div><p className="eyebrow">SCHEDULING DESK</p><h3>{mode === 'list' ? 'All appointments' : mode === 'finder' ? 'Find an appointment' : rangeLabel}</h3></div>
      <div className="schedule-tools">

        {mode !== 'list' && <div className="schedule-date-controls">
          <button onClick={() => setSelected(previous => offsetDay(previous, mode === 'week' ? -7 : -1))} aria-label="Previous period">‹</button>
          <button onClick={() => setSelected(new Date())}>Today</button>
          <button onClick={() => setSelected(previous => offsetDay(previous, mode === 'week' ? 7 : 1))} aria-label="Next period">›</button>
          <input type="date" aria-label="Choose appointment date" value={dayKey(selected)} onChange={event => { if (event.target.value) setSelected(new Date(`${event.target.value}T00:00:00`)) }} />
        </div>}
      </div>
    </div>
    {mode === 'finder' ? <AppointmentFinderPreview key={dayKey(selected)} date={dayKey(selected)} /> : mode === 'providers' ? <ProviderSchedulePreview /> : mode === 'week' ? <div className="schedule-week">
      {weekDays.map(date => <div key={dayKey(date)} className={`week-day ${dayKey(date) === dayKey(new Date()) ? 'current-day' : ''}`}>
        <div className="day-heading"><span>{date.toLocaleDateString(undefined, { weekday: 'short' })}</span><strong>{date.getDate()}</strong></div>
        {appointmentsFor(date).length === 0 && <span className="week-empty">No visits</span>}
        {appointmentsFor(date).map(item => <button key={item.id} className="week-appointment" onClick={() => onEdit(item)}><small>{timeLabel(item)}</small><strong>{item.pet.name}</strong><span>{item.service}</span><span className={`pill ${item.status.toLowerCase()}`}>{prettyStatus(item.status)}</span></button>)}
      </div>)}
    </div> : visible.length ? <div className="schedule-table-wrap"><table className="schedule-table">
      <thead><tr><th>{mode === 'list' ? 'Date / time' : 'Time'}</th><th>Patient</th><th>Client / owner</th><th>Visit type</th><th>Status</th><th>Actions</th></tr></thead>
      <tbody>{visible.map(item => <tr key={item.id}>
        <td><strong>{timeLabel(item)}</strong>{mode === 'list' && <small>{new Date(item.scheduledAt).toLocaleDateString()}</small>}</td>
        <td><strong>{item.pet.name}</strong><small>{item.pet.species}</small></td>
        <td>{ownerLabel(item)}</td><td>{item.service}</td>
        <td><span className={`pill ${item.status.toLowerCase()}`}>{prettyStatus(item.status)}</span></td>
        <td><div className="schedule-row-actions"><button onClick={() => onEdit(item)}>Open</button><button className="danger" aria-label={`Delete ${item.service} for ${item.pet.name}`} onClick={() => onDelete(item)}>×</button></div></td>
      </tr>)}</tbody>
    </table></div> : <EmptyState title={search ? 'No matching visits' : 'No visits in this view'} description={search ? 'Try a different search or date.' : 'Choose another date or schedule a new visit.'} onAdd={search ? undefined : onAdd} label="Schedule appointment" icon="◇" />}
  </section>
}

function NoteList({ items, onEdit, onDelete, onAdd, search }: { items: MedicalNote[]; onEdit: (item: MedicalNote) => void; onDelete: (item: MedicalNote) => void; onAdd: () => void; search: string }) {
  if (!items.length) return <EmptyState title={search ? 'No notes found' : 'No medical notes yet'} description={search ? 'Try another note title, detail, or pet.' : 'Keep observations and care instructions close to each pet.'} onAdd={search ? undefined : onAdd} label="Add a note" icon="✚" />
  return <div className="care-grid">{items.map((item) => <article className="care-card note-card" key={item.id}><div className="care-card-head"><span className="care-icon">✚</span><CardActions editLabel={`Edit ${item.title}`} deleteLabel={`Delete ${item.title}`} onEdit={() => onEdit(item)} onDelete={() => onDelete(item)} /></div><p className="meta">{formatDate(item.recordedAt)} · {item.pet.name}</p><h2>{item.title}</h2><p className="description">{item.description}</p><footer>{item.pet.customer.firstName} {item.pet.customer.lastName}</footer></article>)}</div>
}

function VaccinationList({ items, onEdit, onDelete, onAdd, search }: { items: Vaccination[]; onEdit: (item: Vaccination) => void; onDelete: (item: Vaccination) => void; onAdd: () => void; search: string }) {
  if (!items.length) return <EmptyState title={search ? 'No vaccinations found' : 'No vaccination reminders'} description={search ? 'Try another vaccine, pet, or status.' : 'Add vaccine dates and PetSaaS will keep due dates visible.'} onAdd={search ? undefined : onAdd} label="Add a vaccination" icon="✓" />
  return <div className="care-grid">{items.map((item) => { const overdue = item.status !== 'CURRENT' && item.status !== 'COMPLETED' && item.dueDate < today(); const status = overdue ? 'OVERDUE' : item.status; return <article className={`care-card vaccine-card ${overdue ? 'overdue-card' : ''}`} key={item.id}><div className="care-card-head"><span className="care-icon">✓</span><CardActions editLabel={`Edit ${item.vaccineName}`} deleteLabel={`Delete ${item.vaccineName}`} onEdit={() => onEdit(item)} onDelete={() => onDelete(item)} /></div><span className={`pill ${status.toLowerCase()}`}>{prettyStatus(status)}</span><h2>{item.vaccineName}</h2><p className="description"><b>{item.pet.name}</b> · {item.pet.species}</p><div className="due-row"><span>Next due</span><strong>{formatDate(item.dueDate)}</strong></div>{item.administeredDate && <footer>Last given {formatDate(item.administeredDate)}</footer>}</article> })}</div>
}

function EmptyState({ title, description, onAdd, label, icon }: { title: string; description: string; onAdd?: () => void; label: string; icon: string }) {
  return <div className="empty"><div className="empty-icon">{icon}</div><h2>{title}</h2><p>{description}</p>{onAdd && <button className="primary" onClick={onAdd}>＋ {label}</button>}</div>
}

function LoadingState() { return <div className="empty"><div className="spinner" /><h2>Loading records…</h2></div> }

function formTitle(tab: Tab, careView: CareView, editing: boolean): [string, string] {
  const noun = tab === 'customers' ? 'customer' : tab === 'pets' ? 'pet' : tab === 'appointments' ? 'appointment' : careView === 'notes' ? 'medical note' : 'vaccination'
  const article = noun.startsWith('a') ? 'an' : 'a'
  return [editing ? `EDIT ${noun.toUpperCase()}` : `NEW ${noun.toUpperCase()}`, editing ? `Update ${noun} details` : `Add ${article} ${noun}`]
}

function resultCount(tab: Tab, careView: CareView, customers: Customer[], pets: Pet[], appointments: Appointment[], notes: MedicalNote[], vaccinations: Vaccination[]) {
  return tab === 'customers' ? customers.length : tab === 'pets' ? pets.length : tab === 'appointments' ? appointments.length : careView === 'notes' ? notes.length : vaccinations.length
}

export default App
