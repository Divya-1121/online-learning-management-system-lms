import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { ApiService } from './api.service';

describe('ApiService', () => {
  let service: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [ApiService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('exposes no authenticated user for an empty session', () => {
    expect(service.user()).toBeNull();
  });

  it('attaches a bearer token to authenticated requests', () => {
    localStorage.setItem(
      'gu_lms.session',
      JSON.stringify({
        token: 'test-token',
        user: { id: 1, name: 'Test', email: 'test@test.local', role: 'STUDENT', active: true },
      }),
    );
    service.get('/courses').subscribe();
    const request = http.expectOne('http://localhost:8080/api/courses');
    expect(request.request.headers.get('Authorization')).toBe('Bearer test-token');
    request.flush([]);
  });

  it('stores the authenticated session after login', () => {
    service.login({ email: 'student@test.local', password: 'password' }).subscribe((response) => {
      expect(response.user.role).toBe('STUDENT');
      expect(service.user()?.email).toBe('student@test.local');
      expect(JSON.parse(localStorage.getItem('gu_lms.session')!).token).toBe('login-token');
    });
    const request = http.expectOne('http://localhost:8080/api/auth/login');
    expect(request.request.body).toEqual({ email: 'student@test.local', password: 'password' });
    request.flush({
      token: 'login-token',
      user: { id: 2, name: 'Student', email: 'student@test.local', role: 'STUDENT', active: true },
    });
  });

  it('clears the local session when logging out', () => {
    localStorage.setItem(
      'gu_lms.session',
      JSON.stringify({
        token: 'test-token',
        user: { id: 1, name: 'Test', email: 'test@test.local', role: 'STUDENT', active: true },
      }),
    );
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [ApiService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
    service.logout();
    expect(service.user()).toBeNull();
    expect(localStorage.getItem('gu_lms.session')).toBeNull();
    http.expectOne('http://localhost:8080/api/auth/logout').flush({});
  });

  it('migrates a legacy session to the current storage key', () => {
    localStorage.setItem(
      'learnspace.session',
      JSON.stringify({
        token: 'legacy-token',
        user: { id: 3, name: 'Legacy', email: 'legacy@test.local', role: 'INSTRUCTOR', active: true },
      }),
    );
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [ApiService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
    expect(service.user()?.role).toBe('INSTRUCTOR');
    expect(localStorage.getItem('gu_lms.session')).toContain('legacy-token');
    expect(localStorage.getItem('learnspace.session')).toBeNull();
  });
});
