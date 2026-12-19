import { AbstractControl, ValidationErrors } from '@angular/forms';

export function positiveIntegerValidator(control: AbstractControl): ValidationErrors | null {
  const value = Number(control.value);
  return Number.isInteger(value) && value > 0 ? null : { positiveInteger: true };
}
