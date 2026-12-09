import test from 'node:test';
import assert from 'node:assert/strict';

const { openFixture, assertCleanLoad, closeBrowser } = await import(process.env.JWEBMP_BROWSER_HARNESS);
const dir = process.env.PLUGIN_DIR;

test.after(closeBrowser);

/**
 * Runs in the page: for each element whose ::before content is the glyph, draws that character on a canvas with the icon
 * font and with a plain fallback font. A glyph the icon font does not have falls back and therefore draws exactly what the
 * fallback draws; a real glyph draws something else, and something visible.
 */
const GLYPH_PROBE = () => {
  const SIZE = 48;
  const paint = (ch, family) => {
    const c = document.createElement('canvas'); c.width = c.height = SIZE * 2;
    const x = c.getContext('2d', { willReadFrequently: true });
    x.font = `${SIZE}px ${family}`; x.textBaseline = 'top'; x.fillStyle = '#000'; x.fillText(ch, 4, 4);
    const d = x.getImageData(0, 0, c.width, c.height).data;
    let ink = 0; for (let i = 3; i < d.length; i += 4) if (d[i] > 40) ink++;
    let h = 7; for (let i = 3; i < d.length; i += 4) h = (h * 31 + d[i]) >>> 0;
    return { ink, key: String(h) };
  };
  return (els) => els.map((el) => {
    const cs = getComputedStyle(el), before = getComputedStyle(el, '::before');
    const raw = before.content;
    const ch = raw && raw !== 'none' && raw !== 'normal' ? raw.replace(/^["']|["']$/g, '') : '';
    const family = before.fontFamily;
    const rect = el.getBoundingClientRect();
    const real = ch ? paint(ch, family) : { ink: 0, key: '' };
    const fallback = ch ? paint(ch, 'serif') : { ink: 0, key: '' };
    return { name: el.getAttribute('data-icon') ?? el.className, cls: el.className, ch, code: ch ? ch.codePointAt(0).toString(16) : '', family, width: rect.width, height: rect.height,
      ink: real.ink, differsFromFallback: real.key !== fallback.key, transform: cs.transform };
  });
};

test('every WeatherIcon constant renders a glyph from the loaded weathericons font', async () => {
  const f = await openFixture(dir, 'weather-icons-all', { jwScript: false });
  try {
    assertCleanLoad(f);
    await f.page.evaluate(() => document.fonts.load('48px weathericons'));
    const fontLoaded = await f.page.evaluate(() => document.fonts.check('48px weathericons') && [...document.fonts].some((x) => x.family.replace(/["']/g, '') === 'weathericons' && x.status === 'loaded'));
    assert.ok(fontLoaded, 'the weathericons font face did not load');
    assert.ok(f.site.requests.some((r) => /weathericons-regular-webfont\.(woff2|woff|ttf)$/.test(r.path) && r.status === 200), 'no font file was served: ' + JSON.stringify(f.site.requests.map((r) => r.path)));
    const results = await f.page.evaluate(`(${GLYPH_PROBE.toString()})()(Array.from(document.querySelectorAll('#all i')))`);
    assert.ok(results.length >= 250, 'expected every constant on the page, got ' + results.length);
    const bad = results.filter((r) => !r.ch || r.ch.length !== 1 || r.width <= 0 || r.ink === 0 || !r.differsFromFallback || !/weathericons/i.test(r.family))
      .map((r) => `${r.name} (${r.cls}) content=${r.code} width=${r.width} ink=${r.ink} differs=${r.differsFromFallback} family=${r.family}`);
    assert.deepEqual(bad, [], `${bad.length} of ${results.length} icons have no visible glyph:\n` + bad.join('\n'));
    // the stylesheet really maps different constants to different glyphs (not one fallback box everywhere)
    const distinct = new Set(results.map((r) => r.code)).size;
    assert.ok(distinct >= 150, 'suspiciously few distinct glyphs: ' + distinct);
    // the plugin rendered what the browser saw: one <i class="wi ..."> per constant, nothing else
    const count = await f.page.locator('#all > i.wi').count();
    assert.equal(count, results.length);
  } finally { await f.close(); }
});

test('wind direction constants rotate the wind glyph to the bearing they name', async () => {
  const f = await openFixture(dir, 'weather-icons-all', { jwScript: false });
  try {
    assertCleanLoad(f);
    const wind = await f.page.evaluate(() => [...document.querySelectorAll('#all i[data-icon^="towards_"], #all i[data-icon^="from_"]')].map((el) => {
      const m = getComputedStyle(el).transform.match(/matrix\(([^)]+)\)/);
      const [a, b] = m ? m[1].split(',').map(Number) : [NaN, NaN];
      return { name: el.getAttribute('data-icon'), deg: Math.round(((Math.atan2(b, a) * 180 / Math.PI) + 360) % 360), transform: getComputedStyle(el).transform };
    }));
    assert.ok(wind.length >= 48, 'expected the towards_ and from_ constants, got ' + wind.length);
    const compass = { n: 0, nne: 23, ne: 45, ene: 68, e: 90, ese: 113, se: 135, sse: 158, s: 180, ssw: 203, sw: 225, wsw: 248, w: 270, wnw: 293, nw: 313, nnw: 336 };
    const wrong = [];
    for (const w of wind) {
      const [way, rest] = [w.name.split('_')[0], w.name.split('_').slice(1)];
      const bearing = rest[rest.length - 1] === 'deg' ? Number(rest[0]) : compass[rest[0]];
      // towards-N points the arrow at N degrees, from-N points it away from N: the stylesheet rotates "from" by 180
      const expected = way === 'towards' ? bearing : (bearing + 180) % 360;
      const diff = Math.min(Math.abs(w.deg - expected), 360 - Math.abs(w.deg - expected));
      if (!(diff <= 1)) wrong.push(`${w.name}: rotated ${w.deg} expected ${expected} (${w.transform})`);
    }
    assert.deepEqual(wrong, [], wrong.join('\n'));
    // distinct bearings really give distinct rotations
    assert.ok(new Set(wind.map((w) => w.deg)).size >= 16);
  } finally { await f.close(); }
});

test('size, colour, accessibility attributes, fallback and re-selection render as the plugin emitted them', async () => {
  const f = await openFixture(dir, 'weather-icons-variants', { jwScript: false });
  try {
    assertCleanLoad(f);
    await f.page.evaluate(() => document.fonts.load('48px weathericons'));
    const by = (name) => f.page.locator(`[data-case="${name}"]`);
    // size: the glyph box scales with font-size
    const small = await by('plain').evaluate((e) => e.getBoundingClientRect().width);
    const big = await by('big').evaluate((e) => e.getBoundingClientRect().width);
    assert.ok(small > 0 && big > small * 2, `64px icon (${big}) must be much wider than the default (${small})`);
    // colour applies to the glyph
    assert.equal(await by('red').evaluate((e) => getComputedStyle(e).color), 'rgb(255, 0, 0)');
    // decorative: aria-hidden removes the icon from the accessibility tree; a labelled icon is exposed as a named image
    assert.equal(await by('decorative').getAttribute('aria-hidden'), 'true');
    const labelled = f.page.getByRole('img', { name: 'Thunderstorm' });
    assert.equal(await labelled.count(), 1, 'role=img with an aria-label must be exposed as a named image');
    assert.equal(await labelled.getAttribute('title'), 'Thunderstorm');
    const tree = await f.page.locator('#variants, body').first().ariaSnapshot();
    assert.ok(!/snow/i.test(tree), 'the decorative icon leaked into the accessibility tree:\n' + tree);
    // an icon constant that has not been chosen (or was cleared) keeps the base class and draws nothing
    for (const name of ['none', 'cleared']) {
      const r = await by(name).evaluate((e) => ({ cls: e.className, content: getComputedStyle(e, '::before').content, w: e.getBoundingClientRect().width }));
      assert.equal(r.cls, 'wi', name);
      assert.ok(r.content === 'none' || r.content === 'normal' || r.content === '""', `${name} must not draw a glyph: ${r.content}`);
      assert.equal(r.w, 0, `${name} must take no space`);
    }
    // re-selecting an icon replaced the class: only the new glyph is drawn
    const swapped = await by('swapped').evaluate((e) => ({ cls: e.className, content: getComputedStyle(e, '::before').content }));
    assert.equal(swapped.cls, 'wi wi-night-clear');
    assert.notEqual(swapped.content, 'none');
    // the wind constants carry both the glyph class and the rotation class and are visible
    for (const name of ['wind', 'windDeg']) {
      const r = await by(name).evaluate((e) => ({ w: e.getBoundingClientRect().width, t: getComputedStyle(e).transform }));
      assert.ok(r.w > 0 && r.t !== 'none', `${name}: ${JSON.stringify(r)}`);
    }
  } finally { await f.close(); }
});

test('without the font file the icons fall back and the break is detectable (regression guard)', async () => {
  const f = await openFixture(dir, 'weather-icons-all', {
    jwScript: false,
    extraRoutes: Object.fromEntries(['woff2', 'woff', 'ttf', 'eot', 'svg'].map((ext) => [`/node_modules/weathericons/font/weathericons-regular-webfont.${ext}`, (req, res) => { res.writeHead(404); res.end('gone'); return true; }])),
  });
  try {
    assert.ok(f.failedRequests.some((x) => /weathericons-regular-webfont/.test(x)), 'the missing font must be reported as a failed request: ' + JSON.stringify(f.failedRequests));
    const results = await f.page.evaluate(`(${GLYPH_PROBE.toString()})()(Array.from(document.querySelectorAll('#all i')))`);
    const drawn = results.filter((r) => r.differsFromFallback && r.ink > 0);
    assert.equal(drawn.length, 0, 'icons must not have glyphs when the font is withheld, but ' + drawn.length + ' did');
  } finally { await f.close(); }
});

test('without the wind stylesheet the rotation classes do nothing (regression guard)', async () => {
  const f = await openFixture(dir, 'weather-icons-all', {
    jwScript: false,
    extraRoutes: { '/node_modules/weathericons/css/weather-icons-wind.min.css': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.ok(f.failedRequests.some((x) => x.includes('weather-icons-wind.min.css')));
    const t = await f.page.locator('#all i[data-icon="from_45_deg"]').evaluate((e) => getComputedStyle(e).transform);
    assert.equal(t, 'none');
  } finally { await f.close(); }
});
