import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API_URL } from '../../const/variables';
import { UserService } from './user.service';

describe('UserService', () => {
  let service: UserService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(UserService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('sets and retrieves the current user and local storage values', () => {
    const user = { id: 'user-1', name: 'Ahmed' } as any;

    service.SetCurrentUser(user);
    service.setlocalStorage('user', user);
    service.setlocalStorage('token', 'jwt');

    expect(service.currentUser()).toBe(user);
    expect(service.getlocalStorage('user')).toBe(JSON.stringify(user));
    expect(service.getlocalStorage('token')).toBe('jwt');

    service.setlocalStorage('token', null);
    expect(service.getlocalStorage('token')).toBeNull();
  });

  it('loads the profile and stores the authenticated user', () => {
    const user = { id: 'user-1', name: 'Ahmed' } as any;
    let result: unknown;

    service.isLogged().subscribe((value) => result = value);
    const request = httpTesting.expectOne(`${API_URL}/profile/me`);
    expect(request.request.method).toBe('GET');
    request.flush(user);

    expect(result).toEqual(user);
    expect(service.currentUser()).toEqual(user);
  });

  it('returns null and clears the current user when profile loading fails', () => {
    let result: unknown;
    service.isLogged().subscribe((value) => result = value);

    httpTesting.expectOne(`${API_URL}/profile/me`).flush('Unauthorized', {
      status: 401,
      statusText: 'Unauthorized',
    });

    expect(result).toBeNull();
    expect(service.currentUser()).toBeNull();
  });
});
