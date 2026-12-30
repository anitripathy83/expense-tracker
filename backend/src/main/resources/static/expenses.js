// Pure calculations on expenses: no DOM and no network, so they can be tested with Node.
//
// Dates are "yyyy-MM-dd" strings throughout. They sort and compare correctly as text and
// never shift by a day because of time zones. Money is summed in whole cents.

export const STANDARD_CATEGORIES = [
  'Food', 'Transport', 'Housing', 'Entertainment', 'Health',
  'Shopping', 'Education', 'Utilities', 'Other',
];

// ── Money ───────────────────────────────────────────────────────────────────

export const toCents = (amount) => Math.round(amount * 100);

export const sumCents = (expenses) => expenses.reduce((sum, e) => sum + toCents(e.amount), 0);

/**
 * Parses "12", "12.5" or "12,50" to a string the API accepts, or null if it isn't a
 * positive amount. "1,250" is refused: it could mean 1250 or 1.25.
 */
export function parseAmount(text) {
  const trimmed = text.trim();
  if (!/^\d{1,10}([.,]\d{1,2})?$/.test(trimmed)) return null;
  const amount = trimmed.replace(',', '.');
  return Number(amount) > 0 ? amount : null;
}

// ── Dates ───────────────────────────────────────────────────────────────────

const pad = (n, width = 2) => String(n).padStart(width, '0');
const iso = (y, m, d) => `${pad(y, 4)}-${pad(m)}-${pad(d)}`;
const split = (date) => date.split('-').map(Number);

export const localDate = (now = new Date()) => iso(now.getFullYear(), now.getMonth() + 1, now.getDate());

/** Date.UTC treats years 0-99 as 1900-1999, so set the year separately. */
export function toUtcDate(date) {
  const [y, m, d] = split(date);
  const result = new Date(Date.UTC(2000, m - 1, d));
  result.setUTCFullYear(y, m - 1, d);
  return result;
}

const fromUtcDate = (d) => iso(d.getUTCFullYear(), d.getUTCMonth() + 1, d.getUTCDate());

export function addDays(date, days) {
  const d = toUtcDate(date);
  d.setUTCDate(d.getUTCDate() + days);
  return fromUtcDate(d);
}

/** First day of the month that is `months` away from the given date's month. */
function monthStart(date, months = 0) {
  const [y, m] = split(date);
  const index = y * 12 + (m - 1) + months;
  return iso(Math.floor(index / 12), (index % 12) + 1, 1);
}

const monthEnd = (date) => addDays(monthStart(date, 1), -1);
const yearStart = (date) => `${date.slice(0, 4)}-01-01`;
const yearEnd = (date) => `${date.slice(0, 4)}-12-31`;

/** The date range of a preset period. A missing end means "no limit on that side". */
export function periodRange(period, today) {
  switch (period) {
    case 'this-month': return { from: monthStart(today), to: monthEnd(today) };
    case 'last-month': return { from: monthStart(today, -1), to: monthEnd(monthStart(today, -1)) };
    case 'last-12-months': return { from: monthStart(today, -11), to: monthEnd(today) };
    case 'this-year': return { from: yearStart(today), to: yearEnd(today) };
    case 'last-year': {
      const lastYear = monthStart(today, -12);
      return { from: yearStart(lastYear), to: yearEnd(lastYear) };
    }
    default: return { from: '', to: '' };
  }
}

// ── Filtering and sorting ───────────────────────────────────────────────────

export function filterExpenses(expenses, { from = '', to = '', category = '', search = '' }) {
  const words = search.toLocaleLowerCase().split(/\s+/).filter(Boolean);
  return expenses.filter((e) => {
    if (from && e.date < from) return false;
    if (to && e.date > to) return false;
    if (category && e.category !== category) return false;
    const text = `${e.title} ${e.category} ${e.description ?? ''}`.toLocaleLowerCase();
    return words.every((word) => text.includes(word));
  });
}

export function sortExpenses(expenses, key, direction) {
  const compareText = new Intl.Collator(undefined, { sensitivity: 'base', numeric: true }).compare;
  const compare = {
    date: (a, b) => (a.date < b.date ? -1 : a.date > b.date ? 1 : 0),
    amount: (a, b) => a.amount - b.amount,
    title: (a, b) => compareText(a.title, b.title),
    category: (a, b) => compareText(a.category, b.category),
  }[key];
  const sign = direction === 'desc' ? -1 : 1;
  // Equal rows: newest entry first, so the order is always the same
  return [...expenses].sort((a, b) => sign * compare(a, b) || b.id - a.id);
}

/** Standard categories first, then any others in use, alphabetically. */
export function categoriesIn(expenses) {
  const others = new Set(expenses.map((e) => e.category));
  STANDARD_CATEGORIES.forEach((c) => others.delete(c));
  return [...STANDARD_CATEGORIES, ...[...others].sort((a, b) => a.localeCompare(b))];
}

// ── Summaries ───────────────────────────────────────────────────────────────

/** [{category, cents}], biggest first. */
export function totalsByCategory(expenses) {
  const totals = new Map();
  for (const e of expenses) totals.set(e.category, (totals.get(e.category) ?? 0) + toCents(e.amount));
  return [...totals]
    .map(([category, cents]) => ({ category, cents }))
    .sort((a, b) => b.cents - a.cents || a.category.localeCompare(b.category));
}

const MAX_DAYS = 62;
const MAX_MONTHS = 36;

/**
 * Totals per day, month or year, depending on how long the range is. Periods without
 * spending are included as zero. Open ends of the range are filled in from the data.
 */
export function spendingOverTime(expenses, { from, to }, today) {
  const dates = expenses.map((e) => e.date).sort();
  const start = from || dates[0] || to || today;
  const last = dates.at(-1) ?? start;
  const end = to || (last > today ? last : today);
  if (start > end) return { unit: 'month', buckets: [] };

  const days = (toUtcDate(end) - toUtcDate(start)) / 86_400_000 + 1;
  const [y1, m1] = split(start);
  const [y2, m2] = split(end);
  const months = (y2 - y1) * 12 + (m2 - m1) + 1;

  const unit = days <= MAX_DAYS ? 'day' : months <= MAX_MONTHS ? 'month' : 'year';
  const keyLength = { day: 10, month: 7, year: 4 }[unit];

  const totals = new Map();
  for (const e of expenses) {
    const key = e.date.slice(0, keyLength);
    totals.set(key, (totals.get(key) ?? 0) + toCents(e.amount));
  }

  const buckets = [];
  let cursor = unit === 'day' ? start : unit === 'month' ? monthStart(start) : yearStart(start);
  while (cursor <= end) {
    const bucketEnd = unit === 'day' ? cursor : unit === 'month' ? monthEnd(cursor) : yearEnd(cursor);
    const key = cursor.slice(0, keyLength);
    buckets.push({ key, from: cursor, to: bucketEnd, cents: totals.get(key) ?? 0 });
    cursor = addDays(bucketEnd, 1);
  }
  return { unit, buckets };
}

/** Evenly spaced round axis values from 0 up to at least max. */
export function axisTicks(max, count = 4) {
  if (max <= 0) return [0];
  const rough = max / count;
  const magnitude = 10 ** Math.floor(Math.log10(rough));
  const step = [1, 2, 2.5, 5, 10].map((n) => n * magnitude).find((n) => n >= rough) ?? 10 * magnitude;
  const ticks = [];
  for (let i = 0; i === 0 || ticks.at(-1) < max; i++) ticks.push(i * step);
  return ticks;
}

// ── Export ──────────────────────────────────────────────────────────────────

export function toCsv(expenses) {
  const quote = (value) => (/[",\r\n]/.test(value) ? `"${value.replaceAll('"', '""')}"` : value);
  const rows = expenses.map((e) => [e.date, e.title, e.category, (toCents(e.amount) / 100).toFixed(2), e.description ?? '']);
  return [['Date', 'Title', 'Category', 'Amount', 'Description'], ...rows]
    .map((row) => row.map(quote).join(',') + '\r\n')
    .join('');
}
