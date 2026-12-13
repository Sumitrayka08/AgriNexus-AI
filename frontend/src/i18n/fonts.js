const loadedScripts = new Set();

export const FONT_FAMILY_BY_LANG = {
  en: "'Inter', system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif",
  hi: "'Noto Sans Devanagari', 'Inter', system-ui, sans-serif",
  te: "'Noto Sans Telugu', 'Inter', system-ui, sans-serif",
};

export async function loadFontsForLanguage(lang = 'en') {
  const normalized = lang === 'hi' || lang === 'te' ? lang : 'en';

  if (typeof document !== 'undefined') {
    document.documentElement.lang = normalized;
    document.documentElement.dataset.lang = normalized;
    document.documentElement.style.setProperty(
      '--app-font-family',
      FONT_FAMILY_BY_LANG[normalized]
    );
  }

  if (loadedScripts.has(normalized)) {
    return;
  }
  loadedScripts.add(normalized);

  try {
    if (!loadedScripts.has('en-base')) {
      loadedScripts.add('en-base');
      await Promise.all([
        import('@fontsource/inter/400.css'),
        import('@fontsource/inter/600.css'),
        import('@fontsource/inter/700.css'),
      ]);
    }
    if (normalized === 'hi') {
      await Promise.all([
        import('@fontsource/noto-sans-devanagari/400.css'),
        import('@fontsource/noto-sans-devanagari/600.css'),
        import('@fontsource/noto-sans-devanagari/700.css'),
      ]);
    } else if (normalized === 'te') {
      await Promise.all([
        import('@fontsource/noto-sans-telugu/400.css'),
        import('@fontsource/noto-sans-telugu/600.css'),
        import('@fontsource/noto-sans-telugu/700.css'),
      ]);
    }
  } catch {
    // Non-browser test environments ignore CSS font chunk imports safely
  }
}
