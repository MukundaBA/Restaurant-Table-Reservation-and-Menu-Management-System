import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, Subject } from 'rxjs';

export interface ConfirmDialogOptions {
  title: string;
  message: string;
  confirmLabel?: string;
  cancelLabel?: string;
  variant?: 'danger' | 'warning' | 'primary';
}

export interface ConfirmDialogState extends ConfirmDialogOptions {
  isOpen: boolean;
}

@Injectable({
  providedIn: 'root',
})
export class ConfirmDialogService {
  private readonly stateSubject = new BehaviorSubject<ConfirmDialogState>({
    isOpen: false,
    title: '',
    message: '',
    confirmLabel: 'Confirm',
    cancelLabel: 'Cancel',
    variant: 'danger',
  });

  readonly state$: Observable<ConfirmDialogState> = this.stateSubject.asObservable();
  private responseSubject: Subject<boolean> | null = null;

  confirm(options: ConfirmDialogOptions): Promise<boolean> {
    this.responseSubject?.next(false);
    this.responseSubject?.complete();

    const subject = new Subject<boolean>();
    this.responseSubject = subject;

    this.stateSubject.next({
      isOpen: true,
      title: options.title,
      message: options.message,
      confirmLabel: options.confirmLabel ?? 'Confirm',
      cancelLabel: options.cancelLabel ?? 'Cancel',
      variant: options.variant ?? 'danger',
    });

    return new Promise<boolean>((resolve) => {
      subject.subscribe({
        next: (accepted) => resolve(accepted),
        complete: () => resolve(false),
      });
    });
  }

  accept(): void {
    this.close(true);
  }

  cancel(): void {
    this.close(false);
  }

  private close(result: boolean): void {
    this.stateSubject.next({
      ...this.stateSubject.value,
      isOpen: false,
    });
    if (this.responseSubject) {
      const current = this.responseSubject;
      this.responseSubject = null;
      current.next(result);
      current.complete();
    }
  }
}
