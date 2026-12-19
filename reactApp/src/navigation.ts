import { useCallback } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';

/** What a route remembers about where it was opened from. */
export interface RouteState {
  /** The path it was opened from; unset for a direct link. */
  from?: string;
  /** The group open behind a route whose path doesn't name one. */
  groupId?: string | null;
}

/**
 * Returns a close/save handler for a form route. Forms remember where they were opened from in
 * location state; if they came from inside the app, going back pops the form entry (so resizing
 * doesn't leave duplicate history entries). A direct link falls back to [fallback].
 */
export function useCloseForm(fallback: string): () => void {
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as RouteState | null)?.from;
  return useCallback(() => {
    if (from) {
      navigate(-1);
    } else {
      navigate(fallback, { replace: true });
    }
  }, [from, fallback, navigate]);
}
