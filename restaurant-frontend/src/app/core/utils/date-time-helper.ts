export function toIsoDateString(date: Date = new Date()): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function normalizeTimeForInput(time: string | null | undefined): string {
  if (!time) {
    return '';
  }
  const parts = time.split(':');
  if (parts.length >= 2) {
    return `${parts[0].padStart(2, '0')}:${parts[1].padStart(2, '0')}`;
  }
  return time;
}

export function formatTime12Hour(time: string | null | undefined): string {
  if (!time) {
    return '';
  }
  const parts = time.split(':');
  if (parts.length < 2) {
    return time;
  }
  const hour24 = Number(parts[0]);
  const minutes = parts[1].padStart(2, '0');
  if (Number.isNaN(hour24)) {
    return time;
  }
  const period = hour24 >= 12 ? 'PM' : 'AM';
  const hour12 = hour24 % 12 === 0 ? 12 : hour24 % 12;
  return `${hour12}:${minutes} ${period}`;
}

export function parseLocalDateTime(dateStr: string, timeStr: string): Date {
  const [year, month, day] = dateStr.split('-').map(Number);
  const timeParts = timeStr.split(':').map(Number);
  const hours = timeParts[0] ?? 0;
  const minutes = timeParts[1] ?? 0;
  const seconds = timeParts[2] ?? 0;
  return new Date(year, (month ?? 1) - 1, day ?? 1, hours, minutes, seconds);
}

export function isSlotInPast(dateStr: string, startTime: string, now: Date = new Date()): boolean {
  if (!dateStr || !startTime) {
    return false;
  }
  return parseLocalDateTime(dateStr, startTime).getTime() < now.getTime();
}

export function isSlotActiveNow(
  dateStr: string,
  startTime: string,
  endTime: string,
  now: Date = new Date(),
): boolean {
  if (!dateStr || !startTime || !endTime) {
    return false;
  }
  const start = parseLocalDateTime(dateStr, startTime).getTime();
  const end = parseLocalDateTime(dateStr, endTime).getTime();
  const current = now.getTime();
  return current >= start && current < end;
}
