/**
 * Time-zone helpers. All instants are epoch milliseconds (UTC); zones only affect display and
 * the date-time pickers.
 */
export type ZoneKey = 'UTC' | 'EST' | 'IST';

export const ZONES: Record<ZoneKey, {label: string; iana: string}> = {
  UTC: {label: 'UTC', iana: 'UTC'},
  EST: {label: 'EST', iana: 'America/New_York'},
  IST: {label: 'IST', iana: 'Asia/Kolkata'},
};

export const MINUTE = 60_000;
export const HOUR = 60 * MINUTE;

/** Offset of the zone from UTC at instant t, in milliseconds (e.g. IST = +5h30m). */
export function zoneOffset(zone: ZoneKey, t: number): number {
  const minute = Math.floor(t / MINUTE) * MINUTE;
  const parts: Record<string, number> = {};
  new Intl.DateTimeFormat('en-US', {
    timeZone: ZONES[zone].iana,
    hourCycle: 'h23',
    year: 'numeric',
    month: 'numeric',
    day: 'numeric',
    hour: 'numeric',
    minute: 'numeric',
  })
    .formatToParts(minute)
    .forEach((p) => {
      if (p.type !== 'literal') {
        parts[p.type] = Number(p.value);
      }
    });
  const asUtc = Date.UTC(parts.year, parts.month - 1, parts.day, parts.hour % 24, parts.minute);
  return asUtc - minute;
}

/** Value for an `<input type="datetime-local">` showing instant t in the zone. */
export function toLocalInput(zone: ZoneKey, t: number): string {
  return new Date(t + zoneOffset(zone, t)).toISOString().slice(0, 16);
}

/** Instant for a `datetime-local` value interpreted in the zone; NaN if the value is invalid. */
export function fromLocalInput(zone: ZoneKey, value: string): number {
  if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(value)) {
    return NaN;
  }
  const asUtc = Date.parse(`${value}:00Z`);
  return asUtc - zoneOffset(zone, asUtc - zoneOffset(zone, asUtc));
}

/** `HH:mm` in the zone. */
export function formatTime(zone: ZoneKey, t: number): string {
  return new Intl.DateTimeFormat('en-GB', {
    timeZone: ZONES[zone].iana,
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).format(t);
}

/** `Fri 4 Dec` in the zone. */
export function formatDay(zone: ZoneKey, t: number): string {
  return new Intl.DateTimeFormat('en-GB', {
    timeZone: ZONES[zone].iana,
    weekday: 'short',
    day: 'numeric',
    month: 'short',
  })
    .format(t)
    .replace(',', '');
}

/** Start of the zone's local day containing t, as an instant. */
export function startOfLocalDay(zone: ZoneKey, t: number): number {
  return fromLocalInput(zone, toLocalInput(zone, t).slice(0, 10) + 'T00:00');
}
