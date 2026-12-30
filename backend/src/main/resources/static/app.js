import { createExpense, deleteExpense, listExpenses, updateExpense } from './api.js';
import { chartTable, chartTitle, drawChart } from './chart.js';
import {
  categoriesIn, filterExpenses, localDate, parseAmount, periodRange, sortExpenses,
  spendingOverTime, sumCents, toCents, toCsv, totalsByCategory,
} from './expenses.js';
import { el, formatCents, formatDate } from './format.js';

const $ = (id) => document.getElementById(id);
const PAGE_SIZE = 100;
const NEW_CATEGORY = 'new'; // marks the "New category" option, see fillCategorySelect

let expenses = [];
let loaded = false;
let sort = { key: 'date', direction: 'desc' };
let limit = PAGE_SIZE;
let view = null; // what is on screen now: { rows, trend }

// ── Loading ─────────────────────────────────────────────────────────────────

async function load() {
  $('main').classList.add('loading');
  try {
    expenses = await listExpenses();
    loaded = true;
    $('load-error').hidden = true;
  } catch (error) {
    $('load-error-text').textContent = error.message;
    $('load-error').hidden = false;
  }
  $('main').classList.remove('loading');
  render();
}

// ── Filters ─────────────────────────────────────────────────────────────────

function currentFilter() {
  const period = $('period').value;
  const range = period === 'custom'
    ? { from: $('from').value, to: $('to').value }
    : periodRange(period, localDate());
  return { ...range, category: $('category').value, search: $('search').value };
}

function showAll() {
  $('filters').reset();
  $('period').value = 'all';
  filtersChanged();
}

function filtersChanged() {
  limit = PAGE_SIZE;
  render();
}

/** Zooms in on one month or year of the chart. */
function selectRange({ from, to }) {
  $('period').value = 'custom';
  $('from').value = from;
  $('to').value = to;
  filtersChanged();
}

// ── Rendering ───────────────────────────────────────────────────────────────

function render() {
  fillCategoryFilter();
  const filter = currentFilter();
  const inPeriod = filterExpenses(expenses, { ...filter, category: '' });
  const shown = filterExpenses(inPeriod, { category: filter.category });
  view = {
    rows: sortExpenses(shown, sort.key, sort.direction),
    trend: spendingOverTime(shown, filter, localDate()),
  };

  $('custom-dates').hidden = $('period').value !== 'custom';
  $('clear').hidden = $('period').value === 'last-12-months' && !filter.category && !filter.search;
  const reversed = filter.from && filter.to && filter.from > filter.to;
  $('range-error').hidden = !reversed;
  $('range-error').textContent = reversed ? 'The "From" date is after the "To" date.' : '';

  renderTotal(shown);
  renderTrend();
  renderCategories(totalsByCategory(inPeriod), filter.category);
  renderTable();
}

function renderTotal(shown) {
  $('total').textContent = loaded ? formatCents(sumCents(shown)) : '–';
  const largest = shown.reduce((max, e) => (!max || e.amount > max.amount ? e : max), null);
  const count = `${shown.length} ${shown.length === 1 ? 'expense' : 'expenses'}`;
  $('total-note').textContent = !loaded ? ''
    : largest && shown.length > 1 ? `${count}, largest: ${largest.title} (${formatCents(toCents(largest.amount))})` : count;
}

function renderTrend() {
  $('chart-title').textContent = chartTitle(view.trend);
  drawChart($('chart'), $('tooltip'), view.trend, selectRange);
  $('chart-table').replaceChildren(chartTable(view.trend));
}

function renderCategories(totals, selected) {
  const max = totals[0]?.cents;
  const focused = $('categories').contains(document.activeElement) ? document.activeElement.dataset.category : null;
  $('categories').classList.toggle('filtered', Boolean(selected));
  $('categories').replaceChildren(...totals.map(({ category, cents }) => {
    const bar = el('span', { class: 'bar' });
    bar.style.width = `${(cents / max) * 100}%`;
    const button = el('button', { type: 'button', 'aria-pressed': category === selected },
      el('span', { class: 'name' }, category), el('span', { class: 'amount' }, formatCents(cents)), bar);
    button.dataset.category = category;
    button.addEventListener('click', () => {
      $('category').value = category === selected ? '' : category;
      filtersChanged();
    });
    return el('li', {}, button);
  }));
  if (!totals.length) $('categories').append(el('li', { class: 'muted empty' }, 'Nothing to show yet.'));
  if (focused) [...$('categories').querySelectorAll('button')].find((b) => b.dataset.category === focused)?.focus();
}

function renderTable() {
  const { rows } = view;
  for (const th of document.querySelectorAll('th[data-sort]')) {
    if (th.dataset.sort === sort.key) th.setAttribute('aria-sort', `${sort.direction}ending`);
    else th.removeAttribute('aria-sort');
  }
  $('rows').replaceChildren(...rows.slice(0, limit).map(tableRow));
  $('table').hidden = !rows.length;
  $('export').disabled = !rows.length;

  const hiddenRows = rows.length - limit;
  $('more').hidden = hiddenRows <= 0;
  $('more').textContent = `Show ${Math.min(PAGE_SIZE, hiddenRows)} more`;

  $('empty').hidden = rows.length > 0 || !loaded;
  $('empty-text').textContent = expenses.length ? 'No expenses match these filters.' : 'No expenses yet.';
  $('empty-action').textContent = expenses.length ? 'Show all expenses' : 'Add your first expense';
}

function tableRow(expense) {
  const edit = el('button', { type: 'button', 'aria-label': `Edit ${expense.title}` }, 'Edit');
  const remove = el('button', { type: 'button', 'aria-label': `Delete ${expense.title}` }, 'Delete');
  edit.addEventListener('click', () => openForm(expense));
  remove.addEventListener('click', () => openDelete(expense));
  const title = el('td', { class: 'title' }, expense.title);
  if (expense.description) title.append(el('div', { class: 'muted' }, expense.description));
  return el('tr', {},
    el('td', { class: 'date meta' }, formatDate(expense.date)),
    title,
    el('td', { class: 'category meta' }, expense.category),
    el('td', { class: 'amount num' }, formatCents(toCents(expense.amount))),
    el('td', { class: 'actions' }, edit, remove));
}

function fillCategoryFilter() {
  const select = $('category');
  const selected = select.value;
  const used = new Set(expenses.map((e) => e.category));
  const options = categoriesIn(expenses).filter((c) => used.has(c));
  select.replaceChildren(el('option', { value: '' }, 'All categories'), ...options.map((c) => el('option', { value: c }, c)));
  select.value = used.has(selected) ? selected : '';
}

function toast(message) {
  $('toast').textContent = message;
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => { $('toast').textContent = ''; }, 5000);
}

// ── Add / edit form ─────────────────────────────────────────────────────────

let editing = null; // the expense being edited, or null when adding

function openForm(expense = null) {
  editing = expense;
  $('expense-form').reset();
  clearFormErrors();
  $('form-title').textContent = expense ? 'Edit expense' : 'Add expense';
  fillCategorySelect(expense?.category ?? 'Food');
  $('f-title').value = expense?.title ?? '';
  $('f-amount').value = expense ? (toCents(expense.amount) / 100).toFixed(2) : '';
  $('f-date').value = expense?.date ?? localDate();
  $('f-description').value = expense?.description ?? '';
  $('form-dialog').showModal();
  $('f-title').focus();
}

function fillCategorySelect(selected) {
  const newOption = el('option', {}, 'New category…');
  newOption.dataset.kind = NEW_CATEGORY; // not the value, which could clash with a real category name
  $('f-category').replaceChildren(...categoriesIn(expenses).map((c) => el('option', { value: c }, c)), newOption);
  $('f-category').value = selected;
  toggleNewCategory();
}

const wantsNewCategory = () => $('f-category').selectedOptions[0]?.dataset.kind === NEW_CATEGORY;

function toggleNewCategory() {
  $('new-category-row').hidden = !wantsNewCategory();
}

/** Reuses an existing category if only the capitals differ, so "food" doesn't sit next to "Food". */
function chosenCategory() {
  if (!wantsNewCategory()) return $('f-category').value;
  const name = $('f-new-category').value.trim();
  return categoriesIn(expenses).find((c) => c.toLowerCase() === name.toLowerCase()) ?? name;
}

function setFieldError(field, message) {
  $(`e-${field}`).textContent = message;
  if (message) $(`f-${field}`).setAttribute('aria-invalid', 'true');
  else $(`f-${field}`).removeAttribute('aria-invalid');
}

function clearFormErrors() {
  ['title', 'amount', 'date', 'new-category'].forEach((field) => setFieldError(field, ''));
  $('form-error').hidden = true;
}

function readForm() {
  clearFormErrors();
  const values = {
    title: $('f-title').value.trim(),
    amount: parseAmount($('f-amount').value),
    category: chosenCategory(),
    date: $('f-date').value,
    description: $('f-description').value.trim(),
  };
  if (!values.title) setFieldError('title', 'Enter a title.');
  if (!values.amount) setFieldError('amount', 'Enter an amount above 0, like 1250.50.');
  if (!values.date) setFieldError('date', 'Enter a valid date.');
  if (!values.category) setFieldError('new-category', 'Enter a name.');
  const invalid = $('expense-form').querySelector('[aria-invalid]');
  invalid?.focus();
  return invalid ? null : values;
}

async function saveForm(event) {
  event.preventDefault();
  if ($('form-save').disabled) return;
  const values = readForm();
  if (!values) return;

  $('form-save').disabled = true;
  try {
    const saved = editing ? await updateExpense(editing.id, values) : await createExpense(values);
    $('form-dialog').close();
    const message = editing ? 'Expense updated.' : 'Expense added.';
    await load();
    toast(view.rows.some((e) => e.id === saved.id) ? message : `${message} The current filters hide it.`);
  } catch (error) {
    if (error.status === 404) {
      $('form-dialog').close();
      toast('That expense no longer exists.');
      await load();
    } else {
      // Keep the form open so nothing typed is lost
      $('form-error').textContent = error.message;
      $('form-error').hidden = false;
    }
  } finally {
    $('form-save').disabled = false;
  }
}

// ── Delete ──────────────────────────────────────────────────────────────────

let deleting = null;

function openDelete(expense) {
  deleting = expense;
  $('delete-error').hidden = true;
  $('delete-text').textContent = `${expense.title}, ${formatCents(toCents(expense.amount))} on ${formatDate(expense.date)}`;
  $('delete-dialog').showModal();
}

async function confirmDelete() {
  $('delete-confirm').disabled = true;
  try {
    await deleteExpense(deleting.id).catch((error) => {
      if (error.status !== 404) throw error; // already gone is fine
    });
    $('delete-dialog').close();
    toast('Expense deleted.');
    await load();
  } catch (error) {
    $('delete-error').textContent = error.message;
    $('delete-error').hidden = false;
  } finally {
    $('delete-confirm').disabled = false;
  }
}

// ── Export ──────────────────────────────────────────────────────────────────

/** Downloads the rows that match the filters, in the order shown. */
function exportCsv() {
  // The byte order mark makes Excel read accents correctly
  const url = URL.createObjectURL(new Blob(['\ufeff', toCsv(view.rows)], { type: 'text/csv;charset=utf-8' }));
  el('a', { href: url, download: `expenses-${localDate()}.csv` }).click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

// ── Events ──────────────────────────────────────────────────────────────────

$('add').addEventListener('click', () => openForm());
$('retry').addEventListener('click', load);
$('filters').addEventListener('submit', (event) => event.preventDefault());
$('filters').addEventListener('input', filtersChanged);
$('clear').addEventListener('click', () => { $('filters').reset(); filtersChanged(); });
$('empty-action').addEventListener('click', () => (expenses.length ? showAll() : openForm()));
$('more').addEventListener('click', () => { limit += PAGE_SIZE; renderTable(); });
$('export').addEventListener('click', exportCsv);

for (const th of document.querySelectorAll('th[data-sort]')) {
  th.firstElementChild.addEventListener('click', () => {
    const key = th.dataset.sort;
    const firstDirection = key === 'date' || key === 'amount' ? 'desc' : 'asc';
    const direction = sort.key !== key ? firstDirection : sort.direction === 'asc' ? 'desc' : 'asc';
    sort = { key, direction };
    view.rows = sortExpenses(view.rows, key, direction);
    renderTable();
  });
}

$('chart-toggle').addEventListener('click', () => {
  const showTable = $('chart-table').hidden;
  $('chart-table').hidden = !showTable;
  $('chart').hidden = showTable;
  $('chart-toggle').textContent = showTable ? 'Show as chart' : 'Show as table';
  $('chart-toggle').setAttribute('aria-expanded', showTable);
  if (!showTable) renderTrend();
});

$('expense-form').addEventListener('submit', saveForm);
$('f-category').addEventListener('change', () => {
  toggleNewCategory();
  if (wantsNewCategory()) $('f-new-category').focus();
});
$('form-cancel').addEventListener('click', () => $('form-dialog').close());
$('delete-cancel').addEventListener('click', () => $('delete-dialog').close());
$('delete-confirm').addEventListener('click', confirmDelete);

let chartWidth = 0;
new ResizeObserver(([entry]) => {
  const width = Math.round(entry.contentRect.width);
  if (view && width && width !== chartWidth) renderTrend();
  chartWidth = width;
}).observe($('chart'));

load();
