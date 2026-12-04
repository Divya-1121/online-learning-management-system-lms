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
    localStorage.setItem('gu_lms.session', JSON.stringify({
      token: 'test-token',
      user: { id: 1, name: 'Test', email: 'test@test.local', role: 'STUDENT', active: true },
    }));
    service.get('/courses').subscribe();
    const request = http.expectOne('http://localhost:8080/api/courses');
    expect(request.request.headers.get('Authorization')).toBe('Bearer test-token');
    request.flush([]);
  });
});
