import Swal from 'sweetalert2';
import { useCallback, useEffect, useState } from 'react';
import { request } from './api/client';

// ---------- Formatting ----------

export function formatDate(value) {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleString(undefined, {
    year: 'numeric', month: 'short', day: '2-digit', hour: '2-digit', minute: '2-digit',
  });
}

// ---------- Alerts ----------

const brand = '#7571f9';

export function alertSuccess(title, text) {
  return Swal.fire({ icon: 'success', title, text, confirmButtonColor: brand, timer: 2500 });
}

export function alertError(title, text) {
  return Swal.fire({ icon: 'error', title, text, confirmButtonColor: brand });
}

export async function confirmDelete(what) {
  const result = await Swal.fire({
    icon: 'warning',
    title: 'Are you sure?',
    text: `${what} will be deleted. This cannot be undone.`,
    showCancelButton: true,
    confirmButtonText: 'Yes, delete it',
    confirmButtonColor: '#dc3545',
    cancelButtonColor: '#6c757d',
  });
  return result.isConfirmed;
}

// ---------- Data loading ----------

/** Loads JSON from url. Returns { data, loading, error, reload }. */
export function useFetch(url, initial = []) {
  const [state, setState] = useState({ data: initial, loading: true, error: null });

  const reload = useCallback(async () => {
    setState((s) => ({ ...s, loading: true, error: null }));
    try {
      const data = await request(url);
      setState({ data: data ?? initial, loading: false, error: null });
    } catch (error) {
      setState((s) => ({ ...s, loading: false, error }));
    }
    // initial is a constant default; leaving it out keeps reload stable
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [url]);

  useEffect(() => { reload(); }, [reload]);
  return { ...state, reload };
}

/** Download a Response body as a file. */
export async function downloadResponse(response, fallbackName) {
  const blob = await response.blob();
  const disposition = response.headers.get('content-disposition') || '';
  const match = disposition.match(/filename="?([^";]+)"?/i);
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = match ? match[1] : fallbackName;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}
