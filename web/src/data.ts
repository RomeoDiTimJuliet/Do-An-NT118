export const navigation = [
  ['overview', 'Overview'],
  ['sessions', 'Sessions'],
  ['flashcards', 'Flashcards'],
  ['groups', 'Circles'],
  ['schedule', 'Schedule'],
  ['insights', 'Insights'],
] as const

export type Page = (typeof navigation)[number][0]

export const groups = [
  { name: 'Frontend Guild', people: 8, status: '3 studying now', initials: 'FG', tone: 'blue' },
  { name: 'English Sprint', people: 5, status: 'Last active 12m ago', initials: 'ES', tone: 'amber' },
  { name: 'NT118 Project', people: 4, status: '2 messages unread', initials: 'NP', tone: 'mint' },
]

export const sets = [
  { title: 'TypeScript essentials', detail: '42 cards · 68% mastered', progress: 68, tone: 'blue' },
  { title: 'English academic words', detail: '120 cards · 41% mastered', progress: 41, tone: 'amber' },
  { title: 'System design basics', detail: '36 cards · 24% mastered', progress: 24, tone: 'mint' },
]

export const cards = [
  {
    front: 'What does a TypeScript interface describe?',
    back: 'A contract that defines the shape of an object: its properties, methods, and their types.',
  },
  {
    front: 'What is the purpose of a React key?',
    back: 'It gives list items a stable identity so React can update the right elements efficiently.',
  },
  {
    front: 'What is REST?',
    back: 'An architectural style for networked systems that uses stateless resources and standard HTTP methods.',
  },
]

export const week = [72, 46, 88, 62, 100, 28, 54]
