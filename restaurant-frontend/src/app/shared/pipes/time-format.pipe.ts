import { Pipe, PipeTransform } from '@angular/core';
import { formatTime12Hour } from '../../core/utils/date-time-helper';

@Pipe({
  name: 'timeFormat',
  standalone: false,
})
export class TimeFormatPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return formatTime12Hour(value);
  }
}
