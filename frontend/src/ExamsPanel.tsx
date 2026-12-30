import { useCallback, useEffect, useMemo, useState } from 'react'
import { API, request } from './api'
import type { Pet } from './App'

type FieldType = 'CHECKBOX' | 'DROPDOWN' | 'TEXT'
type ExamField = { id: number; label: string; fieldType: FieldType; options: string | null; displayOrder: number }
type ExamTemplate = { id: number; name: string; species: string; visitType: string; fields: ExamField[] }
type ExamAnswer = { id: number; field: ExamField; value: string }
type ExamRecord = { id: number; pet: Pet; template: ExamTemplate; recordedAt: string; answers: ExamAnswer[] }

export default function ExamsPanel({ pets }: { pets: Pet[] }) {
  const [templates, setTemplates] = useState<ExamTemplate[]>([])
  const [records, setRecords] = useState<ExamRecord[]>([])
  const [recordsRefresh, setRecordsRefresh] = useState(0)
  const [petId, setPetId] = useState('')
  const [templateId, setTemplateId] = useState('')
  const [answers, setAnswers] = useState<Record<number, string>>({})
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const loadTemplates = useCallback(
    () => request<ExamTemplate[]>(`${API}/exam-templates`).then(setTemplates),
    [],
  )

  useEffect(() => {
    loadTemplates().catch((err: unknown) => setError(err instanceof Error ? err.message : 'Could not load exam templates')).finally(() => setLoading(false))
  }, [loadTemplates])

  useEffect(() => {
    if (!petId) return
    let cancelled = false
    request<ExamRecord[]>(`${API}/exam-records?petId=${petId}`)
      .then(data => { if (!cancelled) setRecords(data) })
      .catch(() => { if (!cancelled) setRecords([]) })
    return () => { cancelled = true }
  }, [petId, recordsRefresh])

  const selectedPet = pets.find((pet) => pet.id.toString() === petId)
  const relevantTemplates = useMemo(
    () => templates.filter((template) => !selectedPet || !template.species || template.species.toLowerCase() === selectedPet.species.toLowerCase()),
    [templates, selectedPet],
  )
  const selectedTemplate = relevantTemplates.find((template) => template.id.toString() === templateId)

  function choosePet(id: string) {
    setPetId(id); setRecords([]); setTemplateId(''); setAnswers({}); setError('')
  }
  function chooseTemplate(id: string) {
    setTemplateId(id); setAnswers({}); setError('')
  }
  function setAnswer(fieldId: number, value: string) {
    setAnswers((prev) => ({ ...prev, [fieldId]: value }))
  }

  async function submitExam() {
    if (!selectedPet || !selectedTemplate) return
    setSaving(true); setError('')
    try {
      await request<ExamRecord>(`${API}/exam-records`, {
        method: 'POST',
        body: JSON.stringify({
          pet: { id: selectedPet.id },
          template: { id: selectedTemplate.id },
          answers: selectedTemplate.fields.map((field) => ({ field: { id: field.id }, value: answers[field.id] ?? '' })),
        }),
      })
      setNotice('Exam saved'); window.setTimeout(() => setNotice(''), 2600)
      setAnswers({}); setTemplateId('')
      setRecordsRefresh(value => value + 1)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save this exam')
    } finally {
      setSaving(false)
    }
  }

  if (loading) return <div className="empty"><div className="spinner" /><h2>Loading exam templates…</h2></div>

  if (!templates.length) {
    return <div className="empty"><div className="empty-icon">✚</div><h2>No exam templates yet</h2><p>Create a template (via the API for now) with fields per species/visit type, and it'll show up here.</p></div>
  }

  return (
    <div>
      {error && <div className="alert" role="alert">{error}<button onClick={() => setError('')}>×</button></div>}
      {notice && <div className="notice">✓ {notice}</div>}

      <div className="record-form">
        <div className="form-title"><div><p>DOCUMENT EXAM</p><h2>Fill out a structured exam</h2></div></div>
        <div className="form-grid">
          <label>Pet
            <select value={petId} onChange={(event) => choosePet(event.target.value)}>
              <option value="">Choose a pet</option>
              {pets.map((pet) => <option key={pet.id} value={pet.id}>{pet.name} · {pet.species}</option>)}
            </select>
          </label>
          <label>Exam template
            <select value={templateId} onChange={(event) => chooseTemplate(event.target.value)} disabled={!petId}>
              <option value="">{petId ? 'Choose a template' : 'Choose a pet first'}</option>
              {relevantTemplates.map((template) => <option key={template.id} value={template.id}>{template.name}{template.visitType ? ` · ${template.visitType}` : ''}</option>)}
            </select>
          </label>
        </div>

        {petId && !relevantTemplates.length && <p className="form-hint">No templates match this pet's species yet.</p>}

        {selectedTemplate && (
          <>
            <div className="form-grid" style={{ marginTop: 18 }}>
              {selectedTemplate.fields.map((field) => <ExamFieldInput key={field.id} field={field} value={answers[field.id] ?? ''} onChange={(value) => setAnswer(field.id, value)} />)}
            </div>
            <div className="form-actions">
              <button type="button" className="secondary" onClick={() => { setTemplateId(''); setAnswers({}) }}>Cancel</button>
              <button className="primary" disabled={saving} onClick={() => void submitExam()}>{saving ? 'Saving…' : 'Save exam'}</button>
            </div>
          </>
        )}
      </div>

      {petId && (
        <div>
          <h2 style={{ margin: '26px 0 14px' }}>Past exams for {selectedPet?.name}</h2>
          {!records.length && <p className="form-hint">No exams recorded yet for this pet.</p>}
          <div className="care-grid">
            {records.map((record) => (
              <article className="care-card note-card" key={record.id}>
                <div className="care-card-head"><span className="care-icon">✚</span></div>
                <p className="meta">{new Date(record.recordedAt).toLocaleString(undefined, { month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: '2-digit' })}</p>
                <h2>{record.template.name}</h2>
                <ul className="exam-answer-list">
                  {record.answers.map((answer) => <li key={answer.id}><b>{answer.field.label}:</b> {answer.field.fieldType === 'CHECKBOX' ? (answer.value === 'true' ? 'Yes' : 'No') : (answer.value || '—')}</li>)}
                </ul>
              </article>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}

function ExamFieldInput({ field, value, onChange }: { field: ExamField; value: string; onChange: (value: string) => void }) {
  if (field.fieldType === 'CHECKBOX') {
    return <label className="checkbox-field"><input type="checkbox" checked={value === 'true'} onChange={(event) => onChange(event.target.checked ? 'true' : 'false')} /> {field.label}</label>
  }
  if (field.fieldType === 'DROPDOWN') {
    const options = (field.options ?? '').split(',').map((option) => option.trim()).filter(Boolean)
    return <label>{field.label}
      <select value={value} onChange={(event) => onChange(event.target.value)}>
        <option value="">Select…</option>
        {options.map((option) => <option key={option} value={option}>{option}</option>)}
      </select>
    </label>
  }
  return <label>{field.label}<input value={value} onChange={(event) => onChange(event.target.value)} /></label>
}
