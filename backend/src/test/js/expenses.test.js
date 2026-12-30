// Run from backend/ with:  node --test src/test/js/expenses.test.js
import test from 'node:test';
import assert from 'node:assert/strict';
import {
  addDays, axisTicks, categoriesIn, filterExpenses, parseAmount, periodRange,
  sortExpenses, spendingOverTime, STANDARD_CATEGORIES, sumCents, toCsv, totalsByCategory,
} from '../../main/resources/static/expenses.js';

let nextId = 1;
const expense = (title, amount, category, date, description = null) =>
  ({ id: nextId++, title, amount, category, date, description });

test('parses dot and comma decimals, refuses invalid or ambiguous amounts', () => {
  assert.equal(parseAmount(' 12.5 '), '12.5');
  assert.equal(parseAmount('12,50'), '12.50');
  for (const bad of ['', '0', '0.00', '-5', 'abc', 'NaN', '1e3', '1.005', '1,250', '1,250.00', '12345678901']) {
    assert.equal(parseAmount(bad), null, bad);
  }
});

test('sums money exactly', () => {
  assert.equal(sumCents([expense('a', 0.1, 'Food', '2026-01-01'), expense('b', 0.2, 'Food', '2026-01-01')]), 30);
  assert.equal(sumCents([expense('c', 1.15, 'Food', '2026-01-01')]), 115);
});

test('adds days across month ends and leap days', () => {
  assert.equal(addDays('2028-02-28', 1), '2028-02-29');
  assert.equal(addDays('2026-01-01', -1), '2025-12-31');
});

test('preset periods, including across a year boundary', () => {
  const today = '2026-01-31';
  assert.deepEqual(periodRange('this-month', today), { from: '2026-01-01', to: '2026-01-31' });
  assert.deepEqual(periodRange('last-month', today), { from: '2025-12-01', to: '2025-12-31' });
  assert.deepEqual(periodRange('last-12-months', today), { from: '2025-02-01', to: '2026-01-31' });
  assert.deepEqual(periodRange('this-year', today), { from: '2026-01-01', to: '2026-12-31' });
  assert.deepEqual(periodRange('last-year', today), { from: '2025-01-01', to: '2025-12-31' });
  assert.deepEqual(periodRange('all', today), { from: '', to: '' });
});

test('filters by inclusive dates, category and every search word', () => {
  const list = [
    expense('Lunch with Sam', 10, 'Food', '2026-03-01', 'pizza'),
    expense('Bus', 2, 'Transport', '2026-03-31'),
    expense('Lunch', 9, 'Food', '2026-04-01'),
  ];
  const titles = (filter) => filterExpenses(list, filter).map((e) => e.title);
  assert.deepEqual(titles({}), ['Lunch with Sam', 'Bus', 'Lunch']);
  assert.deepEqual(titles({ from: '2026-03-01', to: '2026-03-31' }), ['Lunch with Sam', 'Bus']);
  assert.deepEqual(titles({ category: 'Food', from: '2026-04-01' }), ['Lunch']);
  assert.deepEqual(titles({ search: 'PIZZA lunch' }), ['Lunch with Sam']);
  assert.deepEqual(titles({ search: 'transport' }), ['Bus']);
});

test('sorts by each column without changing the original list', () => {
  const list = [
    expense('banana', 10, 'Food', '2026-03-02'),
    expense('Apple', 9, 'Shopping', '2026-03-01'),
    expense('cherry', 100, 'Education', '2026-03-02'),
  ];
  const titles = (key, dir) => sortExpenses(list, key, dir).map((e) => e.title);
  assert.deepEqual(titles('title', 'asc'), ['Apple', 'banana', 'cherry']);
  assert.deepEqual(titles('amount', 'desc'), ['cherry', 'banana', 'Apple']);
  assert.deepEqual(titles('category', 'asc'), ['cherry', 'banana', 'Apple']);
  assert.deepEqual(titles('date', 'desc'), ['cherry', 'banana', 'Apple']);
  assert.equal(list[0].title, 'banana');
});

test('offers standard categories plus any others in use, once each', () => {
  const list = [expense('a', 1, 'Travel', '2026-01-01'), expense('b', 1, 'Food', '2026-01-01'), expense('c', 1, 'Travel', '2026-01-01')];
  assert.deepEqual(categoriesIn(list), [...STANDARD_CATEGORIES, 'Travel']);
});

test('totals per category, biggest first', () => {
  const list = [expense('a', 1.1, 'Food', '2026-01-01'), expense('b', 5, 'Housing', '2026-01-01'), expense('c', 2.2, 'Food', '2026-01-01')];
  assert.deepEqual(totalsByCategory(list), [{ category: 'Housing', cents: 500 }, { category: 'Food', cents: 330 }]);
});

test('groups by day, month or year depending on the range, including empty periods', () => {
  const today = '2026-12-30';
  const list = [expense('a', 1, 'Food', '2026-01-15'), expense('b', 2, 'Food', '2026-03-31')];

  const month = spendingOverTime(list, { from: '2026-01-01', to: '2026-01-31' }, today);
  assert.equal(month.unit, 'day');
  assert.equal(month.buckets.length, 31);

  const quarter = spendingOverTime(list, { from: '2026-01-10', to: '2026-03-31' }, today);
  assert.equal(quarter.unit, 'month');
  assert.deepEqual(quarter.buckets.map((b) => [b.key, b.to, b.cents]), [
    ['2026-01', '2026-01-31', 100], ['2026-02', '2026-02-28', 0], ['2026-03', '2026-03-31', 200],
  ]);

  const years = spendingOverTime(list, { from: '2020-06-01', to: '' }, today);
  assert.equal(years.unit, 'year');
  assert.deepEqual(years.buckets.map((b) => b.key), ['2020', '2021', '2022', '2023', '2024', '2025', '2026']);
});

test('buckets always add up to the total', () => {
  const list = [expense('old', 3.33, 'Food', '2019-05-05'), expense('future', 4.44, 'Food', '2027-02-01')];
  for (const range of [{ from: '', to: '' }, { from: '2019-05-05', to: '' }, { from: '', to: '2027-02-01' }]) {
    const { buckets } = spendingOverTime(list, range, '2026-12-30');
    assert.equal(buckets.reduce((sum, b) => sum + b.cents, 0), 777);
  }
  assert.equal(spendingOverTime([], { from: '', to: '' }, '2026-12-30').buckets.length, 1);
});

test('axis ticks are round and cover the maximum', () => {
  assert.deepEqual(axisTicks(1299.7), [0, 500, 1000, 1500]);
  assert.deepEqual(axisTicks(100), [0, 25, 50, 75, 100]);
  assert.deepEqual(axisTicks(0), [0]);
});

test('CSV quotes commas, quotes and line breaks', () => {
  const csv = toCsv([expense('Dinner, "La Piazza"', 1234.5, 'Food', '2026-03-01', 'two\nlines')]);
  assert.equal(csv, 'Date,Title,Category,Amount,Description\r\n2026-03-01,"Dinner, ""La Piazza""",Food,1234.50,"two\nlines"\r\n');
});
