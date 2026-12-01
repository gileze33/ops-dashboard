/*
 * Runs before every test file (package.json "setupFilesAfterEnv").
 *
 * Every test starts from a clean slate: empty localStorage, no data-theme on <html>
 * and no matchMedia stub. Use the helpers in setup/storage.js to arrange state.
 */
const { resetStorageState } = require('./storage');

beforeEach(() => {
  resetStorageState();
});
