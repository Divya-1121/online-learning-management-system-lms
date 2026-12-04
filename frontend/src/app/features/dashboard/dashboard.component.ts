import { Component, ElementRef, HostListener, OnInit, ViewChild, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import {
  ActivityItem,
  Analytics,
  Assignment,
  Course,
  Enrollment,
  Lesson,
  LessonCompletionResult,
  LmsUser,
  NewAssignmentForm,
  NewCourseForm,
  PlatformSettings,
  Submission,
  Quiz,
  QuizAttempt,
  QuizQuestion,
  UserForm,
  UserRole,
} from '../../core/models';

/**
 * Role-aware workspace shown after sign-in.
 *
 * One component renders the pages for all three roles (admin, instructor, student); each page is
 * toggled by {@link DashboardComponent.active} and guarded by the role getters below. All server
 * access goes through {@link ApiService}, which attaches the JWT bearer token.
 */
@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './dashboard-workspace.component.html',
  styleUrls: ['./dashboard.component.css', './dashboard-workspace.component.css', './lesson-progress.css'],
})
export class DashboardComponent implements OnInit {
  readonly api = inject(ApiService);
  @ViewChild('courseSearch') private courseSearch?: ElementRef<HTMLInputElement>;

  // ---- Navigation and layout state ----
  active = 'Overview';
  /** Whether the off-canvas navigation drawer is open (phones only). */
  menuOpen = false;
  showNotifications = false;
  showHelp = false;

  // ---- Data loaded from the API ----
  courses: Course[] = [];
  users: LmsUser[] = [];
  enrollments: Enrollment[] = [];
  activity: ActivityItem[] = [];
  analytics: Analytics = {};
  settings: PlatformSettings = { platformName: 'GU_LMS', timezone: 'Asia/Calcutta', allowSelfEnrollment: true };
  assignments: Assignment[] = [];
  submissions: Submission[] = [];
  learningLessons: Lesson[] = [];
  studentSubmissions: Submission[] = [];
  quizzes: Quiz[] = [];
  selectedQuiz: Quiz | null = null;
  quizQuestions: QuizQuestion[] = [];
  quizAttempts: QuizAttempt[] = [];
  quizAnswers: Record<number, number | null> = {};
  quizTitle = '';
  quizDescription = '';
  newQuestion = { prompt: '', optionsText: '', correctOption: 0 };

  // ---- Selection state ----
  selectedCourse: Course | null = null;
  selectedAssignment: Assignment | null = null;
  selectedLearningEnrollment: Enrollment | null = null;

  // ---- Search, feedback messages ----
  search = '';
  userSearch = '';
  toast = '';
  error = '';
  loading = false;

  // ---- Form state ----
  showUserForm = false;
  showCourseForm = false;
  showAssignmentForm = false;
  editingUser: LmsUser | null = null;
  profileForm = { name: '', email: '' };
  newUser: UserForm = this.emptyUserForm();
  newCourse: NewCourseForm = { title: '', description: '', syllabus: '', category: 'Development', level: 'Beginner' };
  newAssignment: NewAssignmentForm = { title: '', description: '', points: 100 };
  editingAssignment: Assignment | null = null;
  submissionText = '';
  grade = 0;
  feedback = '';

  /** Shared error handler for every subscription. */
  private readonly onError = (error: unknown): void => this.fail(error);

  // ---- Role helpers ----
  get currentUser(): LmsUser {
    return this.api.user()!;
  }
  get role(): UserRole {
    return this.currentUser.role;
  }
  get isAdmin(): boolean {
    return this.role === 'ADMIN';
  }
  get isInstructor(): boolean {
    return this.role === 'INSTRUCTOR';
  }
  get isStudent(): boolean {
    return this.role === 'STUDENT';
  }

  // ---- Derived values used by the templates ----
  get filteredCourses(): Course[] {
    const query = this.search.trim().toLocaleLowerCase();
    const visible = this.isInstructor
      ? this.courses.filter((course) => course.instructorId === this.currentUser.id)
      : this.courses;
    return visible.filter((course) =>
      `${course.title} ${course.category || ''} ${course.level || ''}`.toLocaleLowerCase().includes(query),
    );
  }

  get filteredUsers(): LmsUser[] {
    const query = this.userSearch.trim().toLocaleLowerCase();
    return this.users.filter((user) => `${user.name} ${user.email} ${user.role}`.toLocaleLowerCase().includes(query));
  }

  get quizCourses(): Course[] {
    const visible = this.filteredCourses;
    return this.isStudent
      ? visible.filter((course) => this.enrollments.some((enrollment) => enrollment.courseId === course.id))
      : visible;
  }

  get monthlyEnrollmentMaximum(): number {
    return Math.max(0, ...(this.analytics.monthlyEnrollments || []).map((month) => month.count));
  }

  /** Bar height (percent) for the enrollment chart; at least 3% so empty months stay visible. */
  enrollmentBarHeight(count: number): number {
    return this.monthlyEnrollmentMaximum ? Math.max(3, (count / this.monthlyEnrollmentMaximum) * 100) : 0;
  }

  /** Number of the student's own enrollments that are completed. */
  get completedCourses(): number {
    return this.enrollments.filter((enrollment) => enrollment.status === 'COMPLETED').length;
  }

  /** The student's own completion rate (percent of enrolled courses completed). */
  get studentCompletionRate(): number {
    return this.enrollments.length ? Math.round((this.completedCourses / this.enrollments.length) * 100) : 0;
  }

  ngOnInit(): void {
    this.load();
  }

  /** Closes the mobile navigation drawer when Escape is pressed. */
  @HostListener('document:keydown.escape')
  closeMenu(): void {
    this.menuOpen = false;
  }

  toggleMenu(): void {
    this.menuOpen = !this.menuOpen;
  }

  // ---- Loading ----

  /** Loads everything the current role needs for the workspace. */
  load(): void {
    this.loading = true;
    this.error = '';
    this.api.get<Course[]>('/courses').subscribe({
      next: (value) => {
        this.courses = value;
        this.loading = false;
      },
      error: this.onError,
    });

    if (!this.isStudent) {
      const analyticsPath = this.isInstructor
        ? `/analytics/overview?instructorId=${this.currentUser.id}`
        : '/analytics/overview';
      this.api
        .get<Analytics>(analyticsPath)
        .subscribe({ next: (value) => (this.analytics = value), error: this.onError });
    }

    this.loadActivity();

    if (this.isAdmin) {
      this.api.get<LmsUser[]>('/users').subscribe({ next: (value) => (this.users = value), error: this.onError });
      this.api
        .get<PlatformSettings>('/settings')
        .subscribe({ next: (value) => (this.settings = value), error: this.onError });
    }

    if (this.isStudent) {
      this.api
        .get<Enrollment[]>(`/students/${this.currentUser.id}/enrollments`)
        .subscribe({ next: (value) => (this.enrollments = value), error: this.onError });
      this.api
        .get<Submission[]>(`/students/${this.currentUser.id}/submissions`)
        .subscribe({ next: (value) => (this.studentSubmissions = value), error: this.onError });
    } else {
      this.enrollments = [];
    }
  }

  private loadActivity(): void {
    this.api
      .get<ActivityItem[]>('/activity')
      .subscribe({ next: (value) => (this.activity = value), error: this.onError });
  }

  // ---- Navigation ----

  navigate(page: string): void {
    this.active = page;
    this.menuOpen = false;
    if (page === 'Assignments' && !this.selectedCourse && this.courses.length) this.selectCourse(this.courses[0]);
  }

  focusCourseSearch(): void {
    this.active = 'Courses';
    setTimeout(() => this.courseSearch?.nativeElement.focus());
  }

  toggleNotifications(): void {
    this.showNotifications = !this.showNotifications;
    if (this.showNotifications) this.loadActivity();
  }

  viewAllActivity(): void {
    this.showNotifications = false;
    this.navigate('Activity');
  }

  // ---- Profile and session ----

  openProfile(): void {
    this.profileForm = { name: this.currentUser.name, email: this.currentUser.email };
    this.navigate('Profile');
  }

  saveProfile(): void {
    this.api.updateProfile(this.currentUser.id, this.profileForm).subscribe({
      next: (user) => {
        this.api.user.set(user);
        this.notice('Profile updated');
      },
      error: this.onError,
    });
  }

  logout(): void {
    this.api.logout();
    window.location.assign('/auth');
  }

  // ---- Courses ----

  /** Enrolls the signed-in student. The server takes the student id from the token, not from this body. */
  enroll(course: Course): void {
    this.api.post('/enrollments', { courseId: course.id }).subscribe({
      next: () => {
        this.notice('Successfully enrolled');
        this.load();
      },
      error: this.onError,
    });
  }

  selectCourse(course: Course | null): void {
    this.selectedCourse = course;
    this.selectedAssignment = null;
    this.selectedQuiz = null;
    this.quizQuestions = [];
    this.quizAttempts = [];
    this.quizAnswers = {};
    this.assignments = [];
    if (course) {
      this.api
        .get<Assignment[]>(`/courses/${course.id}/assignments`)
        .subscribe({ next: (value) => (this.assignments = value), error: this.onError });
      this.api
        .get<Quiz[]>(`/courses/${course.id}/quizzes`)
        .subscribe({ next: (value) => (this.quizzes = value), error: this.onError });
    }
  }

  createCourse(): void {
    const body = { ...this.newCourse, instructorId: this.currentUser.id, instructorName: this.currentUser.name };
    this.api.post('/courses', body).subscribe({
      next: () => {
        this.notice('Course created successfully');
        this.showCourseForm = false;
        this.load();
      },
      error: this.onError,
    });
  }

  updateCourse(course: Course): void {
    this.api.put(`/courses/${course.id}`, course).subscribe({
      next: () => this.notice('Course updated'),
      error: this.onError,
    });
  }

  deleteCourse(course: Course): void {
    if (!confirm(`Delete ${course.title}?`)) return;
    this.api.delete(`/courses/${course.id}`).subscribe({
      next: () => {
        this.notice('Course deleted');
        this.load();
      },
      error: this.onError,
    });
  }

  // ---- Users (admin) ----

  saveUser(): void {
    const request = this.editingUser
      ? this.api.put(`/users/${this.editingUser.id}`, this.newUser)
      : this.api.post('/users', this.newUser);
    request.subscribe({
      next: () => {
        this.notice(this.editingUser ? 'User updated' : 'User created');
        this.closeUserForm();
        this.load();
      },
      error: this.onError,
    });
  }

  editUser(user: LmsUser): void {
    this.editingUser = user;
    this.newUser = { name: user.name, email: user.email, role: user.role, password: '' };
    this.showUserForm = true;
  }

  closeUserForm(): void {
    this.showUserForm = false;
    this.editingUser = null;
    this.newUser = this.emptyUserForm();
  }

  removeUser(id: number): void {
    if (!confirm('Delete this user?')) return;
    this.api.delete(`/users/${id}`).subscribe({
      next: () => {
        this.notice('User deleted');
        this.load();
      },
      error: this.onError,
    });
  }

  /** A blank form. The password is deliberately empty: the admin must choose one (min. 8 characters). */
  private emptyUserForm(): UserForm {
    return { name: '', email: '', password: '', role: 'STUDENT' };
  }

  // ---- Assignments and grading ----

  createAssignment(): void {
    if (!this.selectedCourse) return;
    const body = {
      ...this.newAssignment,
      courseId: this.selectedCourse.id,
      dueDate: this.newAssignment.dueDate || null,
    };
    const request = this.editingAssignment
      ? this.api.put(`/assignments/${this.editingAssignment.id}`, body)
      : this.api.post('/assignments', body);
    request.subscribe({
      next: () => {
        this.notice(this.editingAssignment ? 'Assignment updated' : 'Assignment created');
        this.showAssignmentForm = false;
        this.editingAssignment = null;
        this.newAssignment = { title: '', description: '', points: 100 };
        this.selectCourse(this.selectedCourse);
      },
      error: this.onError,
    });
  }

  editAssignment(assignment: Assignment): void {
    this.editingAssignment = assignment;
    this.newAssignment = {
      title: assignment.title,
      description: assignment.description,
      points: assignment.points,
      dueDate: assignment.dueDate ? assignment.dueDate.substring(0, 16) : '',
    };
    this.showAssignmentForm = true;
  }

  deleteAssignment(assignment: Assignment): void {
    if (!confirm(`Delete assignment "${assignment.title}"?`)) return;
    this.api.delete(`/assignments/${assignment.id}`).subscribe({
      next: () => {
        this.notice('Assignment deleted');
        this.selectCourse(this.selectedCourse);
      },
      error: this.onError,
    });
  }

  viewSubmissions(assignment: Assignment): void {
    this.selectedAssignment = assignment;
    this.api
      .get<Submission[]>(`/assignments/${assignment.id}/submissions`)
      .subscribe({ next: (value) => (this.submissions = value), error: this.onError });
  }

  createQuiz(): void {
    if (!this.selectedCourse || !this.quizTitle.trim()) return;
    this.api
      .post<Quiz>(`/courses/${this.selectedCourse.id}/quizzes`, {
        title: this.quizTitle.trim(),
        description: this.quizDescription.trim(),
      })
      .subscribe({
        next: () => {
          this.quizTitle = '';
          this.quizDescription = '';
          this.notice('Quiz created');
          this.selectCourse(this.selectedCourse);
        },
        error: this.onError,
      });
  }

  selectQuiz(quiz: Quiz | null): void {
    this.selectedQuiz = quiz;
    this.quizQuestions = [];
    this.quizAttempts = [];
    this.quizAnswers = {};
    if (!quiz) return;
    if (this.isInstructor) {
      this.api.get<QuizQuestion[]>(`/quizzes/${quiz.id}/questions/manage`).subscribe({
        next: (value) => (this.quizQuestions = value),
        error: this.onError,
      });
      return;
    }
    this.api.get<QuizQuestion[]>(`/quizzes/${quiz.id}/questions`).subscribe({
      next: (value) => {
        this.quizQuestions = value;
        this.quizAnswers = Object.fromEntries(value.map((question) => [question.id, null]));
      },
      error: this.onError,
    });
    this.api.get<QuizAttempt[]>(`/quizzes/${quiz.id}/attempts`).subscribe({
      next: (value) => (this.quizAttempts = value),
      error: this.onError,
    });
  }

  addQuizQuestion(): void {
    if (!this.selectedQuiz || !this.newQuestion.prompt.trim()) return;
    const options = this.newQuestion.optionsText
      .split('\n')
      .map((option) => option.trim())
      .filter(Boolean);
    if (options.length < 2 || options.length > 10) {
      this.fail({ message: 'Add between 2 and 10 answer options, one per line.' });
      return;
    }
    if (this.newQuestion.correctOption < 0 || this.newQuestion.correctOption >= options.length) {
      this.fail({ message: 'The correct answer must match one of the option numbers.' });
      return;
    }
    this.api
      .post<QuizQuestion>(`/quizzes/${this.selectedQuiz.id}/questions`, {
        prompt: this.newQuestion.prompt.trim(),
        options,
        correctOption: this.newQuestion.correctOption,
      })
      .subscribe({
        next: () => {
          this.newQuestion = { prompt: '', optionsText: '', correctOption: 0 };
          this.notice('Question added');
          this.selectQuiz(this.selectedQuiz);
        },
        error: this.onError,
      });
  }

  deleteQuizQuestion(question: QuizQuestion): void {
    if (!this.selectedQuiz || !confirm('Delete this quiz question?')) return;
    this.api.delete(`/quizzes/${this.selectedQuiz.id}/questions/${question.id}`).subscribe({
      next: () => {
        this.notice('Question deleted');
        this.selectQuiz(this.selectedQuiz);
      },
      error: this.onError,
    });
  }

  submitQuiz(): void {
    if (!this.selectedQuiz || this.quizQuestions.some((question) => this.quizAnswers[question.id] == null)) {
      this.fail({ message: 'Answer every question before submitting.' });
      return;
    }
    const answers = this.quizQuestions.map((question) => this.quizAnswers[question.id] as number);
    this.api.post<QuizAttempt>(`/quizzes/${this.selectedQuiz.id}/attempt`, { answers }).subscribe({
      next: (attempt) => {
        this.quizAttempts = [attempt, ...this.quizAttempts];
        this.notice(`Quiz submitted: ${attempt.score}/${attempt.totalQuestions}`);
      },
      error: this.onError,
    });
  }

  /** Submits work for the signed-in student (identity comes from the token on the server). */
  submitAssignment(): void {
    if (!this.selectedAssignment || !this.submissionText.trim()) return;
    const body = { assignmentId: this.selectedAssignment.id, content: this.submissionText.trim() };
    this.api.post('/submissions', body).subscribe({
      next: () => {
        this.notice('Assignment submitted');
        this.submissionText = '';
        this.load();
      },
      error: this.onError,
    });
  }

  gradeSubmission(submission: Submission): void {
    this.api.patch(`/submissions/${submission.id}/grade`, { grade: this.grade, feedback: this.feedback }).subscribe({
      next: () => {
        this.notice('Grade saved');
        if (this.selectedAssignment) this.viewSubmissions(this.selectedAssignment);
      },
      error: this.onError,
    });
  }

  // ---- Learning (student) ----

  openLearningCourse(enrollment: Enrollment): void {
    this.selectedLearningEnrollment = enrollment;
    this.api
      .get<Lesson[]>(`/students/${this.currentUser.id}/courses/${enrollment.courseId}/lessons`)
      .subscribe({ next: (value) => (this.learningLessons = value), error: this.onError });
  }

  /** Marks a lesson complete; the server recalculates and returns the new course progress. */
  completeLesson(lesson: Lesson): void {
    this.api.post<LessonCompletionResult>(`/lessons/${lesson.id}/complete`, {}).subscribe({
      next: (result) => {
        lesson.completed = true;
        const open = this.selectedLearningEnrollment;
        if (open) {
          open.progress = result.progress;
          open.status = result.status;
        }
        const enrollment = this.enrollments.find((item) => item.id === open?.id);
        if (enrollment) {
          enrollment.progress = result.progress;
          enrollment.status = result.status;
        }
        this.notice('Lesson completed');
      },
      error: this.onError,
    });
  }

  // ---- Settings (admin) ----

  saveSettings(): void {
    this.api.put<PlatformSettings>('/settings', this.settings).subscribe({
      next: (settings) => {
        this.settings = settings;
        this.notice('Settings updated successfully');
      },
      error: this.onError,
    });
  }

  // ---- Feedback messages ----

  notice(message: string): void {
    this.error = '';
    this.toast = message;
    setTimeout(() => (this.toast = ''), 3000);
  }

  fail(error: unknown): void {
    this.loading = false;
    const failure = error as { error?: { detail?: string; message?: string }; message?: string };
    this.error =
      failure?.error?.detail || failure?.error?.message || failure?.message || 'Unable to complete the request';
  }
}
