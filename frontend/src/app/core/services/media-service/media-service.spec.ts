import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { API_URL } from '../../const/variables';
import { MediaService } from './media.service';

describe('MediaService', () => {
  let service: MediaService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(MediaService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('adds local previews and stops after five files', () => {
    const createObjectURL = vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:preview');

    for (let index = 0; index < 5; index++) {
      expect(service.serveMediaLocaly(new File([`${index}`], `${index}.png`))).toBe('blob:preview');
    }

    expect(service.mediaItems().length).toBe(5);
    expect(service.serveMediaLocaly(new File(['extra'], 'extra.png'))).toBeNull();
    expect(createObjectURL).toHaveBeenCalledTimes(5);
  });

  it('clears selected files', () => {
    service.serveMediaLocaly(new File(['image'], 'image.png'));
    service.removeFiles();

    expect(service.mediaItems()).toEqual([]);
  });

  it('uploads profile media with a PUT request', () => {
    const formData = new FormData();
    formData.append('file', new File(['image'], 'avatar.png'));

    service.UploadMedia(formData).subscribe();

    const request = httpTesting.expectOne(`${API_URL}/profile/me`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toBe(formData);
    request.flush({ MediaId: 'media-1' });
  });
});
