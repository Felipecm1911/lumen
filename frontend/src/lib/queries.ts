import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, ApiError, path, qs } from './api'
import type {
  AdminUser,
  AuditEntry,
  ClassAssignment,
  ClassMember,
  Duel,
  Features,
  League,
  MyAssignment,
  ClassView,
  HistoryItem,
  LessonDetail,
  Me,
  Preferences,
  Progress,
  QuestionView,
  Ranking,
  Review,
  StudentDashboard,
  SubjectDashboard,
  SubjectDetail,
  SubjectSummary,
} from './types'

export const meKey = ['auth', 'me'] as const

/** Usuário logado; null quando não há sessão (401). */
export function useMe() {
  return useQuery({
    queryKey: meKey,
    queryFn: async () => {
      try {
        return await api<Me>('/auth/me')
      } catch (e) {
        if (e instanceof ApiError && e.status === 401) return null
        throw e
      }
    },
    staleTime: 5 * 60_000,
  })
}

export function useAuthMutation(kind: 'login' | 'signup') {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (body: Record<string, string>) => api<Me>(`/auth/${kind}`, { method: 'POST', body }),
    onSuccess: (me) => {
      qc.clear()
      qc.setQueryData(meKey, me)
    },
  })
}

export function useLogout() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: () => api<void>('/auth/logout', { method: 'POST' }),
    onSettled: () => {
      qc.clear()
      qc.setQueryData(meKey, null)
    },
  })
}

export const useSubjects = () => useQuery({ queryKey: ['subjects'], queryFn: () => api<SubjectSummary[]>('/subjects') })

export const useSubject = (id: string | undefined) =>
  useQuery({ queryKey: ['subjects', id], queryFn: () => api<SubjectDetail>(path`/subjects/${id}`), enabled: !!id })

export const useLesson = (id: string | undefined) =>
  useQuery({ queryKey: ['lessons', id], queryFn: () => api<LessonDetail>(path`/lessons/${id}`), enabled: !!id })

export const useQuestions = (lessonId: string | undefined, enabled = true) =>
  useQuery({
    queryKey: ['lessons', lessonId, 'questions'],
    queryFn: () => api<QuestionView[]>(path`/lessons/${lessonId}/questions`),
    enabled: !!lessonId && enabled,
  })

const HISTORY_PAGE = 20

/** Histórico paginado (20 por vez, mais recentes primeiro): fetchNextPage carrega mais. */
export const useHistory = (lessonId?: string) =>
  useInfiniteQuery({
    queryKey: ['attempts', lessonId ?? 'all'],
    queryFn: ({ pageParam }) => api<HistoryItem[]>(`/attempts${qs({ lessonId, page: pageParam })}`),
    initialPageParam: 0,
    getNextPageParam: (last, all) => (last.length === HISTORY_PAGE ? all.length : undefined),
    select: (data) => data.pages.flat(),
  })

export const useMyAssignments = () =>
  useQuery({ queryKey: ['assignments', 'mine'], queryFn: () => api<MyAssignment[]>('/classes/assignments/mine') })

export const useClassAssignments = (classId: string | undefined) =>
  useQuery({
    queryKey: ['assignments', 'class', classId],
    queryFn: () => api<ClassAssignment[]>(path`/classes/${classId}/assignments`),
    enabled: !!classId,
  })

export const useAudit = () => useQuery({ queryKey: ['admin', 'audit'], queryFn: () => api<AuditEntry[]>('/admin/audit') })

export const useDuels = () => useQuery({ queryKey: ['duels'], queryFn: () => api<Duel[]>('/duels') })

export const useOpponents = (enabled: boolean) =>
  useQuery({ queryKey: ['duels', 'opponents'], queryFn: () => api<{ id: string; name: string }[]>('/duels/opponents'), enabled })

export const useLeague = (enabled: boolean) =>
  useQuery({ queryKey: ['ranking', 'league'], queryFn: () => api<League>('/league'), enabled })

export const useFeatures = () =>
  useQuery({ queryKey: ['features'], queryFn: () => api<Features>('/features'), staleTime: Infinity })

export const useReview = (id: string | undefined) =>
  useQuery({ queryKey: ['attempt', id], queryFn: () => api<Review>(path`/attempts/${id}`), enabled: !!id })

export const useProgress = () => useQuery({ queryKey: ['progress'], queryFn: () => api<Progress>('/me/progress') })

export const useRanking = (period: 'week' | 'all', classId?: string) =>
  useQuery({ queryKey: ['ranking', period, classId ?? 'all'], queryFn: () => api<Ranking>(`/ranking${qs({ period, classId })}`) })

export const useClasses = () => useQuery({ queryKey: ['classes'], queryFn: () => api<ClassView[]>('/classes') })

export const useClassMembers = (id: string | undefined) =>
  useQuery({
    queryKey: ['classes', id, 'members'],
    queryFn: () => api<ClassMember[]>(path`/classes/${id}/members`),
    enabled: !!id,
  })

export const useStudentDashboard = () =>
  useQuery({ queryKey: ['dashboard', 'student'], queryFn: () => api<StudentDashboard>('/dashboard/student') })

export const useSubjectDashboard = (id: string | undefined, classId?: string) =>
  useQuery({
    queryKey: ['dashboard', 'subject', id, classId ?? 'all'],
    queryFn: () => api<SubjectDashboard>(path`/dashboard/subjects/${id}` + qs({ classId })),
    enabled: !!id,
  })

export const usePreferences = () => useQuery({ queryKey: ['preferences'], queryFn: () => api<Preferences>('/me/preferences') })

export const useUsers = () => useQuery({ queryKey: ['admin', 'users'], queryFn: () => api<AdminUser[]>('/admin/users') })

/** Mutação genérica que invalida tudo depois: conteúdo, progresso e ranking mudam juntos. */
export function useSave<TBody, TResult = unknown>(fn: (body: TBody) => Promise<TResult>) {
  const qc = useQueryClient()
  return useMutation({ mutationFn: fn, onSuccess: () => qc.invalidateQueries() })
}
