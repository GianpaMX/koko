import { useEffect, useState, type DependencyList } from 'react';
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

/** Subscribes to a bridge Flow while the component is mounted (and the deps stay the same). */
export function useLive<T>(
  start: ((onValue: (value: T) => void) => Subscription) | null,
  deps: DependencyList,
): T | undefined {
  const [value, setValue] = useState<T | undefined>(undefined);
  useEffect(() => {
    if (!start) {
      setValue(undefined);
      return;
    }
    const sub = start((next) => setValue(next));
    return () => sub.cancel();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
  return value;
}
