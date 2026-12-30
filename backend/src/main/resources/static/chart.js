// Column chart of spending per day, month or year.
import { axisTicks } from './expenses.js';
import { el, formatAxisCents, formatBucket, formatCents } from './format.js';

const HEIGHT = 200;
const TOP = 22;     // room for the label above the tallest column
const BOTTOM = 24;  // room for the period names
const MAX_COLUMN = 24;

const svg = (tag, attributes = {}, ...children) => {
  const node = document.createElementNS('http://www.w3.org/2000/svg', tag);
  for (const [name, value] of Object.entries(attributes)) node.setAttribute(name, value);
  node.append(...children);
  return node;
};

/** Rounded at the top, square on the baseline. */
function columnPath(x, y, width, height) {
  const r = Math.min(4, width / 2, height);
  return `M${x},${y + height}v${r - height}q0,${-r} ${r},${-r}h${width - 2 * r}q${r},0 ${r},${r}v${height - r}z`;
}

/** onSelect is called with a bucket when a month or year is chosen. */
export function drawChart(container, tooltip, { unit, buckets }, onSelect) {
  // Keep the keyboard position on redraw, but don't highlight a column after a mouse click
  const hadFocus = container.contains(document.activeElement) && document.activeElement.matches(':focus-visible');
  container.replaceChildren();
  tooltip.hidden = true;
  const width = container.clientWidth;
  if (!width || !buckets.length) return;

  const names = formatBucket[unit];
  const max = Math.max(...buckets.map((b) => b.cents));
  const ticks = axisTicks(max / 100).map((t) => t * 100);
  const top = ticks.at(-1) || 1;
  const plotHeight = HEIGHT - TOP - BOTTOM;
  const y = (cents) => TOP + plotHeight * (1 - cents / top);

  const root = svg('svg', { height: HEIGHT, viewBox: `0 0 ${width} ${HEIGHT}`, role: 'group', 'aria-label': `Spending per ${unit}` });
  container.append(root);

  // Axis labels first, to measure how much room they need
  const labels = ticks.map((t) => svg('text', { y: y(t) + 4, 'text-anchor': 'end' }, formatAxisCents(t, top)));
  root.append(...labels);
  const left = Math.ceil(Math.max(...labels.map((l) => l.getComputedTextLength()))) + 8;
  labels.forEach((l) => l.setAttribute('x', left - 8));
  ticks.forEach((t) => root.append(svg('line', { x1: left, x2: width, y1: y(t), y2: y(t), class: t ? 'grid' : 'axis' })));

  const slot = (width - left) / buckets.length;
  const columnWidth = Math.max(1, Math.min(MAX_COLUMN, slot * 0.7));
  const labelEvery = Math.ceil((unit === 'day' ? 52 : 40) / slot);
  const tallest = max ? buckets.findIndex((b) => b.cents === max) : -1;
  const drill = unit !== 'day';

  const hits = buckets.map((bucket, i) => {
    const center = left + slot * (i + 0.5);
    const group = svg('g', { class: 'bucket' });
    if (bucket.cents) {
      const height = Math.max(1, (plotHeight * bucket.cents) / top);
      group.append(svg('path', { class: 'column', d: columnPath(center - columnWidth / 2, TOP + plotHeight - height, columnWidth, height) }));
    }
    if (i % labelEvery === 0) {
      const name = svg('text', { y: HEIGHT - 6, 'text-anchor': 'middle' }, names.short(bucket.from));
      root.append(name);
      keepInside(name, center, left, width);
    }
    const hit = svg('rect', {
      class: drill ? 'hit drill' : 'hit', x: left + slot * i, y: TOP, width: slot, height: plotHeight,
      tabindex: -1, role: drill ? 'button' : 'img',
      'aria-label': `${names.full(bucket.from)}: ${formatCents(bucket.cents)}`,
    });
    group.append(hit);
    root.append(group);

    const show = () => {
      tooltip.replaceChildren(el('strong', {}, formatCents(bucket.cents)), names.full(bucket.from));
      tooltip.hidden = false;
      const box = hit.getBoundingClientRect();
      const x = box.left + box.width / 2 - tooltip.offsetWidth / 2;
      const columnTop = box.top + y(bucket.cents) - TOP;
      tooltip.style.left = `${Math.max(8, Math.min(x, document.documentElement.clientWidth - tooltip.offsetWidth - 8))}px`;
      tooltip.style.top = `${Math.max(8, columnTop - tooltip.offsetHeight - 8)}px`;
    };
    const hide = () => { tooltip.hidden = true; };
    hit.addEventListener('pointerenter', show);
    hit.addEventListener('pointerleave', hide);
    hit.addEventListener('focus', show);
    hit.addEventListener('blur', hide);
    if (drill) hit.addEventListener('click', () => onSelect(bucket));
    return hit;
  });

  if (tallest >= 0) {
    const cap = svg('text', { class: 'cap', y: y(max) - 7, 'text-anchor': 'middle' }, formatCents(max));
    root.append(cap);
    keepInside(cap, left + slot * (tallest + 0.5), left, width);
  }

  // One Tab stop for the whole chart; arrow keys move between columns
  let current = Math.max(tallest, 0);
  hits[current].setAttribute('tabindex', 0);
  if (hadFocus) hits[current].focus();
  root.addEventListener('keydown', (event) => {
    if (drill && (event.key === 'Enter' || event.key === ' ')) {
      event.preventDefault();
      onSelect(buckets[current]);
      return;
    }
    const next = { ArrowLeft: current - 1, ArrowRight: current + 1, Home: 0, End: hits.length - 1 }[event.key];
    if (next === undefined || !hits[next]) return;
    event.preventDefault();
    hits[current].setAttribute('tabindex', -1);
    hits[next].setAttribute('tabindex', 0);
    hits[next].focus();
    current = next;
  });
}

function keepInside(text, center, left, right) {
  const half = text.getComputedTextLength() / 2;
  text.setAttribute('x', Math.max(left + half, Math.min(center, right - half)));
}

/** For example "Spending per month, Jan 2026 – Dec 2026". */
export function chartTitle({ unit, buckets }) {
  if (!buckets.length) return `Spending per ${unit}`;
  const { range } = formatBucket[unit];
  const first = range(buckets[0].from);
  const last = range(buckets.at(-1).from);
  return `Spending per ${unit}, ${first === last ? first : `${first} – ${last}`}`;
}

/** The same numbers as the chart, as a table. */
export function chartTable({ unit, buckets }) {
  const names = formatBucket[unit];
  const heading = { day: 'Day', month: 'Month', year: 'Year' }[unit];
  return el('table', {},
    el('thead', {}, el('tr', {}, el('th', {}, heading), el('th', { class: 'num' }, 'Spent'))),
    el('tbody', {}, ...buckets.map((b) =>
      el('tr', {}, el('td', {}, names.full(b.from)), el('td', { class: 'num' }, formatCents(b.cents))))));
}
