import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth-service';
import { API_URL } from '../../../core/const/variables';

describe('AuthService', () => {
  let service: AuthService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('posts registration data to the registration endpoint', () => {
    const payload = { name: 'Ahmed', email: 'ahmed@example.com', password: 'secret' };

    service.registerRequest(payload).subscribe();

    const request = httpTesting.expectOne(`${API_URL}/auth/register`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush({ id: 'user-1' });
  });

  it('posts login credentials to the login endpoint', () => {
    const payload = { email: 'ahmed@example.com', password: 'secret' };

    service.loginRequest(payload).subscribe();

    const request = httpTesting.expectOne(`${API_URL}/auth/login`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush({ id: 'user-1' });
  });
});
