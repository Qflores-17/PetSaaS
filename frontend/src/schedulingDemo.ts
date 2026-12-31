type Provider = { id: string; name: string; focus: string; initials: string; color: string }
export type Slot = { provider: string; start: number; duration: number; title: string; detail: string; kind: 'visit' | 'block'; status: string }

export const providers: Provider[] = [
  { id: 'morgan', name: 'Dr. Morgan Lee', focus: 'DVM · General practice', initials: 'ML', color: 'teal' },
  { id: 'avery', name: 'Dr. Avery Chen', focus: 'DVM · Surgery', initials: 'AC', color: 'blue' },
  { id: 'sam', name: 'Dr. Sam Rivera', focus: 'DVM · Wellness', initials: 'SR', color: 'purple' },
]
export const slots: Slot[] = [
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
