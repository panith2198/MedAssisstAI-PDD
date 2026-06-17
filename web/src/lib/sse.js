import { getAccessToken } from './auth';

/**
 * Custom fetch-based Server-Sent Events consumer.
 * Useful because EventSource does not support POST requests or Custom Headers.
 */
export async function streamSSE({ url, method = 'POST', body, onMessage, onError, onComplete }) {
  try {
    const token = getAccessToken();
    const headers = {
      'Content-Type': 'application/json',
      'Accept': 'text/event-stream',
    };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const response = await fetch(url, {
      method,
      headers,
      body: JSON.stringify(body),
    });

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';

    while (true) {
      const { value, done } = await reader.read();
      if (done) {
        break;
      }

      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');

      // Save the last partial line back to buffer
      buffer = lines.pop() || '';

      for (const line of lines) {
        const trimmed = line.trim();
        if (!trimmed) continue;

        if (trimmed.startsWith('data:')) {
          const dataContent = trimmed.slice(5).trim();
          if (dataContent === '[DONE]') {
            if (onComplete) onComplete();
            return;
          }
          try {
            const parsed = JSON.parse(dataContent);
            if (onMessage) onMessage(parsed);
          } catch (e) {
            // If not JSON, pass the raw string
            if (onMessage) onMessage(dataContent);
          }
        }
      }
    }

    if (onComplete) onComplete();
  } catch (error) {
    if (onError) onError(error);
  }
}
