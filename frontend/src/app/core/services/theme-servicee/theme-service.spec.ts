import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  let service: ThemeService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({});
  });

  it('uses the saved valid theme and applies it to the document', async () => {
    localStorage.setItem('app-theme', 'light');
    service = TestBed.inject(ThemeService);
    await TestBed.flushEffects();

    expect(service.currentTheme()).toBe('light');
    expect(document.documentElement.classList.contains('dark')).toBe(false);
  });

  it('defaults to dark and persists a toggled theme', async () => {
    service = TestBed.inject(ThemeService);
    await TestBed.flushEffects();
    expect(service.currentTheme()).toBe('dark');
    expect(document.documentElement.classList.contains('dark')).toBe(true);

    service.toggleTheme();
    await TestBed.flushEffects();
    expect(service.currentTheme()).toBe('light');
    expect(localStorage.getItem('app-theme')).toBe('light');
    expect(document.documentElement.classList.contains('dark')).toBe(false);
  });
});
