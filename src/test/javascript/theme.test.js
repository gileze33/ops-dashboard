const fs = require('fs');
const path = require('path');
const { loadApp, requireApp, APP_PATH, HTML_PATH } = require('./setup/loadApp');
const {
  seedTheme,
  seedRawThemeValue,
  storedTheme,
  currentTheme,
  stubOsColourScheme,
  throwingStorage
} = require('./setup/storage');

const CSS_PATH = path.join(path.dirname(HTML_PATH), 'style.css');

function toggle(document) {
  return document.getElementById('theme-toggle');
}

describe('theme toggle (TODO-231)', () => {
  test('AC-4: with nothing stored the dashboard starts dark and offers the light theme', async () => {
    const { document } = await loadApp();
    expect(currentTheme()).toBe('dark');
    expect(toggle(document).textContent).toBe('Light theme');
    expect(toggle(document).getAttribute('aria-label')).toBe('Switch to light theme');
  });

  test('AC-4: the OS colour-scheme setting is ignored', async () => {
    stubOsColourScheme('light');
    await loadApp();
    expect(currentTheme()).toBe('dark');
  });

  test('AC-4: index.html ships with data-theme="dark" so the first paint is dark', () => {
    const html = fs.readFileSync(HTML_PATH, 'utf8');
    expect(html).toMatch(/<html[^>]*\sdata-theme="dark"/);
  });

  test('AC-1: clicking switches to light, and clicking again switches back to dark', async () => {
    const { document } = await loadApp();
    toggle(document).click();
    expect(currentTheme()).toBe('light');
    expect(toggle(document).textContent).toBe('Dark theme');
    expect(toggle(document).getAttribute('aria-label')).toBe('Switch to dark theme');

    toggle(document).click();
    expect(currentTheme()).toBe('dark');
    expect(toggle(document).textContent).toBe('Light theme');
  });

  test('AC-1: the toggle is a plain button that does not submit the range form', async () => {
    const { document } = await loadApp();
    expect(toggle(document).getAttribute('type')).toBe('button');
    expect(document.getElementById('range-form').contains(toggle(document))).toBe(false);
  });

  test('AC-3: the choice is saved to localStorage', async () => {
    const { document } = await loadApp();
    expect(storedTheme()).toBeNull();
    toggle(document).click();
    expect(storedTheme()).toBe('light');
    toggle(document).click();
    expect(storedTheme()).toBe('dark');
  });

  test('AC-3: a saved theme is restored on load', async () => {
    seedTheme('light');
    const { document, app } = await loadApp();
    expect(currentTheme()).toBe('light');
    expect(app.state.theme).toBe('light');
    expect(toggle(document).textContent).toBe('Dark theme');
  });

  test('an unknown saved value falls back to dark', async () => {
    seedRawThemeValue('purple');
    await loadApp();
    expect(currentTheme()).toBe('dark');
  });

  test('blocked storage does not break loading or toggling', async () => {
    const storage = throwingStorage();
    const { document, app } = await loadApp({ storage });
    expect(currentTheme()).toBe('dark');
    expect(app.state.error).toBeNull();
    toggle(document).click();
    expect(currentTheme()).toBe('light');
    expect(storage.setItem).toHaveBeenCalled();
  });

  test('the toggle works even when the API is down', async () => {
    const { document } = await loadApp({ failing: ['/api/health'] });
    toggle(document).click();
    expect(currentTheme()).toBe('light');
  });
});

describe('theme helpers', () => {
  const { normaliseTheme, nextTheme, readStoredTheme, storeTheme, THEME_KEY } = requireApp();

  test('normaliseTheme keeps light and dark and defaults everything else to dark', () => {
    expect(normaliseTheme('light')).toBe('light');
    expect(normaliseTheme('dark')).toBe('dark');
    expect(normaliseTheme(null)).toBe('dark');
    expect(normaliseTheme('LIGHT')).toBe('dark');
  });

  test('nextTheme flips between the two themes', () => {
    expect(nextTheme('dark')).toBe('light');
    expect(nextTheme('light')).toBe('dark');
  });

  test('readStoredTheme and storeTheme survive storage that throws or is missing', () => {
    expect(readStoredTheme(throwingStorage())).toBe('dark');
    expect(readStoredTheme(null)).toBe('dark');
    expect(() => storeTheme(throwingStorage(), 'light')).not.toThrow();
    expect(() => storeTheme(null, 'light')).not.toThrow();
  });

  test('storeTheme writes under the shared key', () => {
    storeTheme(window.localStorage, 'light');
    expect(window.localStorage.getItem(THEME_KEY)).toBe('light');
  });
});

describe('storage isolation between tests', () => {
  test('a test that saves a theme...', () => {
    seedTheme('light');
    document.documentElement.setAttribute('data-theme', 'light');
    stubOsColourScheme('light');
    expect(storedTheme()).toBe('light');
  });

  test('...leaves nothing behind for the next test', () => {
    expect(storedTheme()).toBeNull();
    expect(currentTheme()).toBeNull();
    expect(window.matchMedia).toBeUndefined();
  });
});

describe('AC-2: colours live in CSS variables only', () => {
  const css = fs.readFileSync(CSS_PATH, 'utf8').replace(/\/\*[\s\S]*?\*\//g, '');
  const tokenBlocks = css.match(/:root[^{]*\{[^}]*\}/g) || [];
  const HEX = /#[0-9a-fA-F]{3,8}\b/;
  const FUNC = /\b(?:rgba?|hsla?)\(/;

  function tokensIn(block) {
    return (block.match(/--[\w-]+(?=\s*:)/g) || []).sort();
  }

  test('app.js contains no colour values', () => {
    const js = fs.readFileSync(APP_PATH, 'utf8').replace(/\/\*[\s\S]*?\*\//g, '');
    expect(js).not.toMatch(HEX);
    expect(js).not.toMatch(FUNC);
  });

  test('style.css has a light token block and a dark token block defining the same tokens', () => {
    const light = tokenBlocks.find((b) => !b.includes('data-theme="dark"'));
    const dark = tokenBlocks.find((b) => b.includes('data-theme="dark"'));
    expect(light).toBeDefined();
    expect(dark).toBeDefined();
    expect(tokensIn(light).length).toBeGreaterThan(10);
    expect(tokensIn(dark)).toEqual(tokensIn(light));
  });

  test('outside the token blocks, style.css uses no literal colours', () => {
    const rules = tokenBlocks.reduce((rest, block) => rest.replace(block, ''), css);
    expect(rules).not.toMatch(HEX);
    expect(rules).not.toMatch(FUNC);
  });

  test('both charts take bar, label and value colours from variables', () => {
    for (const selector of ['.chart-svg .bar', '.chart-svg .bar.warn', '.chart-svg .bar-label', '.chart-svg .bar-value']) {
      const escaped = selector.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
      const rule = css.match(new RegExp(escaped + '\\s*\\{([^}]*)\\}'));
      expect(rule).not.toBeNull();
      expect(rule[1]).toMatch(/fill:\s*var\(--/);
    }
  });
});
