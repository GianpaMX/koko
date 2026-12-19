import { useCallback, useEffect, useState, type DependencyList } from 'react';
import type { Subscription } from './kmp/bridge';

export type WindowLayout = 'phone' | 'landscape' | 'tablet' | 'wide';

function currentLayout(): WindowLayout {
  const width = window.innerWidth;
  const height = window.innerHeight;
  if (height < 480) return 'landscape';
  if (width >= 840) return 'wide';
  if (width >= 600) return 'tablet';
  return 'phone';
}

export function useWindowLayout(): WindowLayout {
  const [layout, setLayout] = useState<WindowLayout>(currentLayout);
  useEffect(() => {
    const update = () => setLayout(currentLayout());
    window.addEventListener('resize', update);
    return () => window.removeEventListener('resize', update);
  }, []);
  return layout;
}

/** A live query: [value] is undefined until it first answers, or once it has failed. */
export interface Live<T> {
  value: T | undefined;
  failed: boolean;
  /** Starts it again after it failed. */
  retry: () => void;
}

/** Subscribes to a bridge Flow while the component is mounted (and the deps stay the same). */
export function useLive<T>(
  start: (onValue: (value: T) => void, onError: () => void) => Subscription,
  deps: DependencyList,
): Live<T> {
  const [value, setValue] = useState<T | undefined>(undefined);
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);
  useEffect(() => {
    setValue(undefined);
    setFailed(false);
    const sub = start(setValue, () => {
      setValue(undefined);
      setFailed(true);
    });
    return () => sub.cancel();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, attempt]);
  const retry = useCallback(() => setAttempt((current) => current + 1), []);
  return { value, failed, retry };
}
