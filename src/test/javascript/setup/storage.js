/*
 * Storage and theme state for the frontend tests.
 *
 * This is the one place tests touch localStorage, the <html data-theme> attribute or
 * the OS colour-scheme stub. jest.setup.js calls resetStorageState() before every test,
 * so each test starts with empty storage, no theme attribute and no matchMedia stub.
 * Arrange state with the seed/stub helpers, then call loadApp().
 */
const path = require('path');

const { THEME_KEY } = require(path.resolve(__dirname, '../../../main/resources/static/app.js'));

let matchMediaStubbed = false;

/** Wipe everything a previous test may have left behind. Runs before every test. */
function resetStorageState() {
  window.localStorage.clear();
  document.documentElement.removeAttribute('data-theme');
  if (matchMediaStubbed) {
    delete window.matchMedia;
    matchMediaStubbed = false;
  }
}

/** Store a theme as if the user had picked it on an earlier visit. */
function seedTheme(theme) {
  window.localStorage.setItem(THEME_KEY, theme);
}

/** Store any raw value under the theme key, for invalid or legacy values. */
function seedRawThemeValue(value) {
  window.localStorage.setItem(THEME_KEY, value);
}

/** The theme the app saved, or null when nothing is saved. */
function storedTheme() {
  return window.localStorage.getItem(THEME_KEY);
}

/** The theme currently applied to the page. */
function currentTheme() {
  return document.documentElement.getAttribute('data-theme');
}

/** Pretend the OS prefers the given colour scheme. Removed again by resetStorageState(). */
function stubOsColourScheme(scheme) {
  window.matchMedia = jest.fn((query) => ({
    matches: query.includes('prefers-color-scheme: ' + scheme),
    media: query,
    onchange: null,
    addListener() {},
    removeListener() {},
    addEventListener() {},
    removeEventListener() {},
    dispatchEvent() { return false; }
  }));
  matchMediaStubbed = true;
}

/** A storage that refuses every call, like a private window or blocked site data. */
function throwingStorage() {
  const refuse = () => { throw new Error('storage is blocked'); };
  return {
    getItem: jest.fn(refuse),
    setItem: jest.fn(refuse),
    removeItem: jest.fn(refuse),
    clear: jest.fn(refuse)
  };
}

module.exports = {
  THEME_KEY,
  resetStorageState,
  seedTheme,
  seedRawThemeValue,
  storedTheme,
  currentTheme,
  stubOsColourScheme,
  throwingStorage
};
