export type Role = 'STUDENT' | 'TEACHER' | 'ADMIN'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type Visibility = 'PUBLIC' | 'ANONYMOUS' | 'HIDDEN'

export type Me = { id: string; name: string; email: string; role: Role }

export type SubjectSummary = {
  id: string
  name: string
  description: string
  color: string
  published: boolean
  canEdit: boolean
  lessonCount: number
  completedLessons: number
}

export type LessonSummary = { id: string; title: string; position: number; questionCount: number; bestPercent: number | null }
export type ModuleView = { id: string; title: string; position: number; lessons: LessonSummary[] }
export type SubjectDetail = Omit<SubjectSummary, 'lessonCount' | 'completedLessons'> & { modules: ModuleView[] }

export type LessonDetail = {
  id: string
  moduleId: string
  subjectId: string
  subjectName: string
  subjectColor: string
  title: string
  content: string
  position: number
  questionCount: number
  bestPercent: number | null
  canEdit: boolean
}

export type QuestionView = {
  id: string
  statement: string
  difficulty: Difficulty
  explanation: string
  options: { id: string; text: string; correct: boolean }[]
  kind: QuestionKind
  hint: string
}

export type QuestionKind = 'CHOICE' | 'TEXT'
export type PublicOption = { id: string; text: string }
/** lessonId null = quiz de revisão espaçada (questões de várias aulas) */
export type AttemptView = {
  attemptId: string
  lessonId: string | null
  lessonTitle: string
  /** lacuna (TEXT) vem sem opções; hasHint diz se há dica, sem o texto */
  questions: {
    id: string
    statement: string
    difficulty: Difficulty
    options: PublicOption[]
    kind: QuestionKind
    hasHint: boolean
  }[]
  practice: boolean
}

export type Feedback = {
  questionId: string
  statement: string
  difficulty: Difficulty
  chosenOptionId: string | null
  /** texto que o aluno viu ao responder; null em respostas antigas */
  chosenText: string | null
  correctOptionId: string
  correct: boolean
  explanation: string
  xp: number
  /** na lacuna: as respostas aceitas */
  options: PublicOption[]
  kind: QuestionKind
  hintUsed: boolean
}

export type QuizResult = {
  attemptId: string
  lessonId: string | null
  lessonTitle: string
  correct: number
  total: number
  percent: number
  passed: boolean
  xpQuestions: number
  xpPerfectBonus: number
  xpRewards: number
  levelBefore: number
  levelAfter: number
  totalXp: number
  achievements: { code: string; title: string; icon: string; xp: number }[]
  challengeCompleted: boolean
  feedback: Feedback[]
  practice: boolean
}

export type Review = {
  attemptId: string
  lessonId: string | null
  lessonTitle: string
  correct: number
  total: number
  percent: number
  xp: number
  submittedAt: string
  feedback: Feedback[]
  practice: boolean
}

export type HistoryItem = {
  attemptId: string
  lessonId: string | null
  lessonTitle: string
  subjectName: string
  correct: number
  total: number
  percent: number
  xp: number
  submittedAt: string
  practice: boolean
}

export type Achievement = {
  code: string
  title: string
  description: string
  icon: string
  rewardXp: number
  unlockedAt: string | null
}

export type Progress = {
  xp: number
  level: number
  levelStartXp: number
  nextLevelXp: number
  streak: number
  /** escudos guardados: cada um salva a sequência num dia sem estudo (1 a cada 7 dias, máx. 2) */
  streakShields: number
  weekXp: number
  weeklyGoal: number
  quizzesThisWeek: number
  challenge: { key: string; title: string; target: number; progress: number; completed: boolean; rewardXp: number }
  achievements: Achievement[]
}

export type RankingEntry = { position: number; name: string; xp: number; level: number; me: boolean; hidden: boolean }
export type Ranking = { period: 'week' | 'all'; top: RankingEntry[]; me: RankingEntry | null }

export type StudentDashboard = {
  xpByDay: { day: string; xp: number }[]
  subjects: { subjectId: string; name: string; color: string; attempts: number; accuracy: number }[]
  toReview: { lessonId: string; title: string; subjectName: string; subjectColor: string; bestPercent: number }[]
  next: { lessonId: string; title: string; subjectName: string; subjectColor: string }[]
  missed: { questionId: string; statement: string; lessonId: string; lessonTitle: string; misses: number }[]
  /** questões da revisão espaçada vencidas hoje */
  reviewDue: number
}

/** code só vem para quem gerencia a turma (professor dono ou admin) */
export type ClassView = {
  id: string
  name: string
  teacherName: string
  code: string | null
  members: number
  canManage: boolean
}
export type ClassMember = { id: string; name: string; email: string; joinedAt: string }

/** Tarefa vista pelo professor: quantos fizeram e quem falta */
export type ClassAssignment = {
  id: string
  lessonId: string
  lessonTitle: string
  dueOn: string
  done: number
  members: number
  pending: string[]
}

export type AssignmentStatus = 'DONE' | 'PENDING' | 'LATE'
export type MyAssignment = {
  id: string
  lessonId: string
  lessonTitle: string
  subjectName: string
  subjectColor: string
  className: string
  dueOn: string
  status: AssignmentStatus
}

export type AuditEntry = { id: number; actorName: string; action: string; targetName: string | null; details: string; at: string }

/** Sugestão da IA: mesmo formato do cadastro de questão */
export type QuestionDraft = {
  statement: string
  difficulty: Difficulty
  explanation: string
  options: { text: string; correct: boolean }[]
}

export type Features = { aiQuestions: boolean }

export type DuelOutcome = 'WAITING_ME' | 'WAITING_THEM' | 'WON' | 'LOST' | 'DRAW' | 'EXPIRED'
/** theirPercent só vem quando os dois terminaram */
export type Duel = {
  id: string
  lessonId: string
  lessonTitle: string
  opponentName: string
  challengedByMe: boolean
  myPercent: number | null
  theirPercent: number | null
  outcome: DuelOutcome
  expiresAt: string
}

export type LeagueTier = 'BRONZE' | 'PRATA' | 'OURO' | 'DIAMANTE'
export type League = {
  tier: LeagueTier
  weekStart: string
  daysLeft: number
  promote: number
  demote: number
  standings: { position: number; name: string; xp: number; me: boolean; zone: 'UP' | 'STAY' | 'DOWN' }[]
}

export type SubjectDashboard = {
  subjectId: string
  name: string
  activeStudents: number
  attempts: number
  accuracy: number | null
  lessons: { lessonId: string; title: string; attempts: number; accuracy: number | null }[]
  hardest: { questionId: string; statement: string; lessonTitle: string; answers: number; errorRate: number }[]
}

export type AdminUser = { id: string; name: string; email: string; role: Role; active: boolean; createdAt: string }
export type Preferences = { rankingVisibility: Visibility; weeklyGoal: number }
