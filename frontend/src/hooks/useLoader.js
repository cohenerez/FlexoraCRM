// src/hooks/useLoader.js
import { useCallback, useRef, useState } from 'react';


export default function useLoader() {
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const loadedOnce = useRef(false);

  const run = useCallback(async (task) => {
    if (loadedOnce.current) {
      setRefreshing(true);
    } else {
      setLoading(true);
    }
    try {
      return await task();
    } finally {
      loadedOnce.current = true;
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  return { loading, refreshing, run };
}
