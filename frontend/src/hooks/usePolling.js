import { useEffect, useRef } from 'react';

/**
 * usePolling - repeatedly calls fetchFn every intervalMs.
 * Stops when component unmounts. Starts immediately on mount.
 */
export function usePolling(fetchFn, intervalMs = 5000) {
  const fetchRef = useRef(fetchFn);
  useEffect(() => { fetchRef.current = fetchFn; }, [fetchFn]);

  useEffect(() => {
    fetchRef.current(); // immediate first call
    const id = setInterval(() => fetchRef.current(), intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);
}
