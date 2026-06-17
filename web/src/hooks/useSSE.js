import { useState, useCallback } from 'react';
import { streamSSE } from '../lib/sse';

export const useSSE = () => {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  const startStream = useCallback(async ({ url, method, body, onChunk }) => {
    setLoading(true);
    setError(null);
    setData(null);

    await streamSSE({
      url,
      method,
      body,
      onMessage: (message) => {
        setData(message);
        if (onChunk) onChunk(message);
      },
      onError: (err) => {
        setError(err);
        setLoading(false);
      },
      onComplete: () => {
        setLoading(false);
      },
    });
  }, []);

  return {
    data,
    error,
    loading,
    startStream,
  };
};
