// Talks to the backend. Every failure is an ApiError whose message can be shown to the user.

const URL_BASE = '/api/expenses';

export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }
}

async function request(path, method = 'GET', body) {
  let response;
  try {
    response = await fetch(URL_BASE + path, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : {},
      body: body && JSON.stringify(body),
    });
  } catch {
    throw new ApiError('Could not reach the backend. Check that it is still running.');
  }
  if (!response.ok) {
    // The backend explains errors in the "detail" field
    const problem = await response.json().catch(() => null);
    throw new ApiError(problem?.detail ?? `The server returned an error (HTTP ${response.status}).`, response.status);
  }
  return response.status === 204 ? null : response.json();
}

export const listExpenses = () => request('');
export const createExpense = (expense) => request('', 'POST', expense);
export const updateExpense = (id, expense) => request(`/${id}`, 'PUT', expense);
export const deleteExpense = (id) => request(`/${id}`, 'DELETE');
