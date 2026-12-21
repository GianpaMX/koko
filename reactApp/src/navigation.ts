import { useCallback, useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { getLastOpenedGroup, isGroupListed, setLastOpenedGroup } from './kmp/bridge';
import { useWindowLayout } from './hooks';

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

/**
 * Opening the app on the group list reopens the group that was open when it was last left: beside
 * the list on wide windows (in place of "/"), over it on narrow ones (pushed, so back shows the
 * list). It's opened at once, and taken off again if this device no longer lists it (no "me"
 * there, e.g. left from elsewhere). A link to anything else opens that instead.
 */
export function ReopenLastGroup() {
  const navigate = useNavigate();
  const location = useLocation();
  const wide = useWindowLayout() === 'wide';
  // Read while rendering, before the open group (none, on "/") is saved over it.
  const [lastGroupId] = useState(() => (location.pathname === '/' ? getLastOpenedGroup() : null));
  const tried = useRef(false);
  useEffect(() => {
    if (tried.current || !lastGroupId) return;
    tried.current = true;
    const path = `/groups/${lastGroupId}`;
    navigate(path, { replace: wide });
    void isGroupListed(lastGroupId).then((listed) => {
      if (listed || window.location.pathname !== path) return;
      if (wide) navigate('/', { replace: true });
      else navigate(-1);
    });
  }, [lastGroupId, wide, navigate]);
  return null;
}

/** Remembers [groupId] as the open group (null: none is), for the next launch to reopen. */
export function useRememberOpenGroup(groupId: string | null) {
  useEffect(() => {
    void setLastOpenedGroup(groupId);
  }, [groupId]);
}
