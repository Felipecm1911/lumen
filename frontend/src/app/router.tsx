import { createBrowserRouter } from 'react-router'
import { AppLayout, RequireRole } from './AppLayout'
import { AuthPage } from '@/features/auth/AuthPage'
import { ForgotPasswordPage, ResetPasswordPage } from '@/features/auth/PasswordPages'
import { HomePage } from '@/features/home/HomePage'
import { SubjectsPage } from '@/features/subjects/SubjectsPage'
import { SubjectPage } from '@/features/subjects/SubjectPage'
import { LessonPage } from '@/features/lessons/LessonPage'
import { QuestionBankPage } from '@/features/lessons/QuestionBankPage'
import { QuizPage } from '@/features/quiz/QuizPage'
import { ReviewPage } from '@/features/quiz/ReviewPage'
import { AchievementsPage } from '@/features/progress/AchievementsPage'
import { RankingPage } from '@/features/progress/RankingPage'
import { SettingsPage } from '@/features/progress/SettingsPage'
import { SubjectDashboardPage } from '@/features/subjects/SubjectDashboardPage'
import { UsersPage } from '@/features/admin/UsersPage'
import { ClassesPage } from '@/features/classes/ClassesPage'

const student = (el: React.ReactNode) => <RequireRole roles={['STUDENT']}>{el}</RequireRole>
const staff = (el: React.ReactNode) => <RequireRole roles={['TEACHER', 'ADMIN']}>{el}</RequireRole>

export const router = createBrowserRouter([
  { path: '/entrar', element: <AuthPage mode="login" /> },
  { path: '/cadastro', element: <AuthPage mode="signup" /> },
  { path: '/esqueci-senha', element: <ForgotPasswordPage /> },
  { path: '/redefinir-senha', element: <ResetPasswordPage /> },
  {
    element: <AppLayout />,
    children: [
      { path: '/', element: student(<HomePage />) },
      { path: '/disciplinas', element: <SubjectsPage /> },
      { path: '/disciplinas/:id', element: <SubjectPage /> },
      { path: '/disciplinas/:id/turma', element: staff(<SubjectDashboardPage />) },
      { path: '/aulas/:id', element: <LessonPage /> },
      { path: '/aulas/:id/questoes', element: staff(<QuestionBankPage />) },
      { path: '/aulas/:id/quiz', element: student(<QuizPage />) },
      { path: '/revisao', element: student(<QuizPage review />) },
      { path: '/turmas', element: <ClassesPage /> },
      { path: '/tentativas/:id', element: student(<ReviewPage />) },
      { path: '/conquistas', element: student(<AchievementsPage />) },
      { path: '/ranking', element: <RankingPage /> },
      { path: '/configuracoes', element: student(<SettingsPage />) },
      {
        path: '/usuarios',
        element: (
          <RequireRole roles={['ADMIN']}>
            <UsersPage />
          </RequireRole>
        ),
      },
      { path: '*', element: <p className="py-10 text-ink-soft">Página não encontrada.</p> },
    ],
  },
])
