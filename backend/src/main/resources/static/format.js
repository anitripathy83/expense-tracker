import { toUtcDate } from './expenses.js';

const money = new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD', currencyDisplay: 'narrowSymbol' });
const axisMoney = (compact) => new Intl.NumberFormat(undefined, {
  style: 'currency', currency: 'USD', currencyDisplay: 'narrowSymbol',
  minimumFractionDigits: 0, maximumFractionDigits: 2, notation: compact ? 'compact' : 'standard',
});

const dateFormat = (options) => {
  const format = new Intl.DateTimeFormat(undefined, { ...options, timeZone: 'UTC' });
  return (date) => format.format(toUtcDate(date));
};

export const formatCents = (cents) => money.format(cents / 100);
export const formatAxisCents = (cents, maxCents) => axisMoney(maxCents >= 1_000_000).format(cents / 100);
export const formatDate = dateFormat({ day: 'numeric', month: 'short', year: 'numeric' });

/** Names for a day, month or year: in full, on the chart's axis, and in its title. */
export const formatBucket = {
  day: { full: formatDate, short: dateFormat({ day: 'numeric', month: 'short' }), range: formatDate },
  month: { full: dateFormat({ month: 'long', year: 'numeric' }), short: dateFormat({ month: 'short' }), range: dateFormat({ month: 'short', year: 'numeric' }) },
  year: { full: dateFormat({ year: 'numeric' }), short: dateFormat({ year: 'numeric' }), range: dateFormat({ year: 'numeric' }) },
};

/** Creates an element. Text always goes in as text, never as HTML. */
export function el(tag, attributes = {}, ...children) {
  const node = document.createElement(tag);
  for (const [name, value] of Object.entries(attributes)) node.setAttribute(name, value);
  node.append(...children);
  return node;
}
