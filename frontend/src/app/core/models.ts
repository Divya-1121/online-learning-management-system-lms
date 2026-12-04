/**
 * Typed shapes of the JSON exchanged with the Spring Boot API.
 * They mirror the entities in backend/src/main/java/com/lms/Domain.java.
 */

export type UserRole = 'STUDENT' | 'INSTRUCTOR' | 'ADMIN';

export interface LmsUser {
  id: number;
  name: string;
  email: string;
  role: UserRole;
  active: boolean;
}

export interface Course {
  id: number;
  title: string;
  description: string;
  syllabus: string;
  category: string;
  level: string;
  published: boolean;
  instructorId: number;
  instructorName: string;
}

export type EnrollmentStatus = 'IN_PROGRESS' | 'COMPLETED';

export interface Enrollment {
  id: number;
  studentId: number;
  courseId: number;
  courseTitle: string;
  /** Percentage 0-100, calculated by the server from completed lessons. */
  progress: number;
  status: EnrollmentStatus;
}

export interface Lesson {
  id: number;
  courseId: number;
  title: string;
  description: string;
  lessonOrder: number;
  completed: boolean;
}

/** Response of POST /lessons/{id}/complete. */
export interface LessonCompletionResult {
  lessonId: number;
  completed: boolean;
  progress: number;
  status: EnrollmentStatus;
}

export interface Assignment {
  id: number;
  courseId: number;
  title: string;
  description: string;
  dueDate?: string | null;
  points: number;
}

export interface Submission {
  id: number;
  assignmentId: number;
  studentId: number;
  studentName: string;
  content: string;
  grade: number | null;
  feedback: string | null;
}

export interface ActivityItem {
  type: string;
  message: string;
  /** ISO-8601 local date-time, e.g. 2026-11-25T10:12:00. */
  time: string;
}

export interface MonthlyEnrollment {
  month: string;
  count: number;
}

/** Response of GET /analytics/overview (all fields are optional until the first load completes). */
export interface Analytics {
  users?: number;
  students?: number;
  courses?: number;
  enrollments?: number;
  submissions?: number;
  completionRate?: number;
  monthlyEnrollments?: MonthlyEnrollment[];
}

export interface PlatformSettings {
  platformName: string;
  timezone: string;
  allowSelfEnrollment: boolean;
  maintenanceMode?: boolean;
}

/** Form model used by the "Add user" / "Edit user" dialog. */
export interface UserForm {
  name: string;
  email: string;
  password: string;
  role: UserRole;
}

export interface NewCourseForm {
  title: string;
  description: string;
  syllabus: string;
  category: string;
  level: string;
}

export interface NewAssignmentForm {
  title: string;
  description: string;
  points: number;
  dueDate?: string;
}

export interface Quiz {
  id: number;
  courseId: number;
  title: string;
  description: string;
}

export interface QuizQuestion {
  id: number;
  quizId?: number;
  prompt: string;
  options: string[];
  correctOption?: number;
}

export interface QuizAttempt {
  id: number;
  quizId: number;
  studentId: number;
  score: number;
  totalQuestions: number;
  attemptedAt: string;
}
