import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, vi } from 'vitest';
import { ToastService } from './toast.service';

describe('ToastService', () => {
  let service: ToastService;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({});
    service = TestBed.inject(ToastService);
  });

  afterEach(() => vi.useRealTimers());

  it('adds a toast with the default success type and removes it after its duration', () => {
    service.show('Saved', undefined, 1000);

    expect(service.toasts()).toEqual([{ id: 1, message: 'Saved', type: 'success' }]);
    vi.advanceTimersByTime(1000);
    expect(service.toasts()).toEqual([]);
  });

  it('removes only the requested toast', () => {
    service.show('One', 'error', 10000);
    service.show('Two', 'info', 10000);

    service.remove(1);

    expect(service.toasts()).toEqual([{ id: 2, message: 'Two', type: 'info' }]);
  });
});
