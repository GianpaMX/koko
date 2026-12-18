import { useCallback } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';

/**
 * Returns a close/save handler for a form route. Forms remember where they were opened from in
 * location state; if they came from inside the app, going back pops the form entry (so resizing
 * doesn't leave duplicate history entries). A direct link falls back to [fallback].
 */
export function useCloseForm(fallback: string): () => void {
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from;
  return useCallback(() => {
    if (from) {
      navigate(-1);
    } else {
      navigate(fallback, { replace: true });
    }
  }, [from, fallback, navigate]);
}
