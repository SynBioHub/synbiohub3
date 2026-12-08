/**
 * Returns true if href points to a different HTTP(S) origin than the current app.
 * Relative paths (e.g. /public/..., /user/..., /search/...) return false.
 */
export default function isExternalLink(href) {
  if (!href || typeof href !== 'string') return false;
  const trimmed = href.trim();
  if (!/^https?:\/\//i.test(trimmed)) return false;
  if (typeof window !== 'undefined') {
    try {
      return new URL(trimmed).origin !== window.location.origin;
    } catch {
      return true;
    }
  }
  return true;
}
