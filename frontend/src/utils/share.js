/**
 * Share via Web Share API when supported, or copy link/text to clipboard as fallback.
 * Never includes user emails, phone numbers, or sensitive identifiers.
 */
export async function shareOrCopy({ title, text, url }) {
  const payloadText = [title, text, url].filter(Boolean).join('\n').trim();
  if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
    try {
      await navigator.share({ title, text, url });
      return { status: 'shared' };
    } catch (err) {
      if (err && err.name === 'AbortError') {
        return { status: 'cancelled' };
      }
      // Fall through to clipboard fallback on Web Share runtime error
    }
  }

  if (typeof navigator !== 'undefined' && navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
    try {
      await navigator.clipboard.writeText(url || payloadText);
      return { status: 'copied' };
    } catch {
      return { status: 'unsupported', fallbackText: url || payloadText };
    }
  }

  return { status: 'unsupported', fallbackText: url || payloadText };
}
