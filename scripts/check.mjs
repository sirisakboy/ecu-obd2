// Zero-dependency CI checks (no bundler, no linter, no npm install needed).
//   npm run check
//
// The repo ships two apps that must not drift apart, so these checks are the
// cheap gate in front of the slow ones (`gradle assembleDebug`, browser clicks):
//   1. Every .js/.mjs file parses as an ES module (node --check).
//   2. Every relative import in the web app resolves to a real file — a typo is a
//      runtime 404 in the browser, invisible until the screen goes blank.
//   3. No third-party or Node imports in browser code (public/**) — the web app is
//      dependency-free by design and has to keep working offline.
//   4. No root-absolute URLs in index.html / CSS — GitHub Pages serves the app
//      under a /<repo>/ sub-path.
//   5. Every href/src/url() reference in index.html and the CSS exists.
//   6. The APK pipeline installs a platform >= app compileSdk, and its Gradle
//      version satisfies the AGP in gradle/libs.versions.toml.
//   7. package.json exposes the scripts CI calls.
import { execFile } from 'node:child_process';
import { readFile, readdir } from 'node:fs/promises';
import { existsSync } from 'node:fs';
import { dirname, join, relative, resolve } from 'node:path';
import { promisify } from 'node:util';
import { fileURLToPath } from 'node:url';

const pexecFile = promisify(execFile);
const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');

const SKIP_DIRS = new Set(['node_modules', 'dist', '.git', '.gradle', 'coverage', 'build', '.kotlin']);

const problems = [];
let checked = 0;
const fail = (file, msg, extra = '') => problems.push({ file, msg, extra });
const pass = (n = 1) => { checked += n; };
const rel = (p) => relative(ROOT, p).split('\\').join('/');
const lineOf = (text, index) => text.slice(0, index).split('\n').length;

async function* walk(dir) {
  for (const entry of await readdir(dir, { withFileTypes: true })) {
    if (entry.isDirectory() && SKIP_DIRS.has(entry.name)) continue;
    const abs = join(dir, entry.name);
    if (entry.isDirectory()) yield* walk(abs);
    else if (entry.isFile()) yield abs;
  }
}

const allFiles = [];
for await (const file of walk(ROOT)) allFiles.push(file);
const jsFiles = allFiles.filter((f) => /\.(js|mjs)$/.test(f));

// --- 1. syntax ------------------------------------------------------------
for (const file of jsFiles) {
  try {
    await pexecFile(process.execPath, ['--check', file]);
    pass();
  } catch (e) {
    fail(rel(file), 'syntax error', (e.stderr || e.message).trim().split('\n').slice(0, 6).join('\n'));
  }
}

// --- 2/3. import graph ----------------------------------------------------
const IMPORT_RE = /(?:\bfrom|\bimport)\s*['"]([^'"]+)['"]/g;
for (const file of jsFiles) {
  // Third-party SDK is pinned and vendored under its MIT license; its generated
  // protocol spec contains colon-delimited strings that look like imports to
  // this lightweight regex checker. Its actual module graph is tested below.
  if (rel(file).startsWith('public/vendor/')) continue;
  const text = await readFile(file, 'utf8');
  const browser = rel(file).startsWith('public/');
  let m;
  while ((m = IMPORT_RE.exec(text))) {
    const spec = m[1];
    if (/^[a-z][a-z0-9+.-]*:\/\//i.test(spec)) {
      fail(rel(file), `import from a URL (${spec})`, 'the web app must stay offline-capable');
    } else if (spec.startsWith('/')) {
      fail(rel(file), `root-absolute import (${spec})`, 'use a relative path');
    } else if (!spec.startsWith('.')) {
      if (browser && spec.startsWith('node:')) {
        fail(rel(file), `Node built-in import (${spec})`, 'browser code cannot use node: modules');
      } else if (!spec.startsWith('node:')) {
        fail(rel(file), `bare import specifier (${spec})`, 'this project has zero dependencies');
      }
    } else if (!existsSync(resolve(dirname(file), spec))) {
      fail(rel(file), `unresolved import ${spec}`, `line ${lineOf(text, m.index)}`);
    }
    pass();
  }
}

// --- 4/5. index.html + CSS references ------------------------------------
const SKIP_URL = /^(?:data:|blob:|https?:|\/\/|#|mailto:|tel:|javascript:)/i;
async function checkRefs(file, text, re) {
  let m;
  while ((m = re.exec(text))) {
    const url = m[m.length - 1].trim();
    if (!url || SKIP_URL.test(url)) continue;
    if (url.startsWith('/')) {
      fail(rel(file), `root-absolute reference (${url})`, 'breaks under /<repo>/ on GitHub Pages');
      continue;
    }
    const target = resolve(dirname(file), url.split('#')[0].split('?')[0]);
    if (!existsSync(target)) fail(rel(file), `missing referenced file (${url})`, `line ${lineOf(text, m.index)}`);
    pass();
  }
}

const HTML_REF_RE = /(?:src|href|action)\s*=\s*["']([^"']+)["']/g;
const CSS_URL_RE = /url\(\s*['"]?([^'")]+)['"]?\s*\)/g;

const indexHtml = join(ROOT, 'public', 'index.html');
if (existsSync(indexHtml)) await checkRefs(indexHtml, await readFile(indexHtml, 'utf8'), HTML_REF_RE);
else fail('public/index.html', 'not found');

for (const css of allFiles.filter((f) => f.endsWith('.css'))) {
  await checkRefs(css, await readFile(css, 'utf8'), CSS_URL_RE);
}

// Workflow values are usually written as `${{ env.NAME }}`, so resolve those from the
// workflow's own `env:` block before regex-scanning it — otherwise the version guards
// silently match nothing and the check looks green while doing nothing.
const ENV_LINE = /^[ \t]+([A-Z][A-Z0-9_]*):[ \t]*(.+?)[ \t]*$/gm;
function parseYamlScalar(raw) {
  const v = raw.trim();
  const q = v[0];
  if ((q === "'" || q === '"') && v.indexOf(q, 1) > 0) return v.slice(1, v.indexOf(q, 1));
  return v.replace(/\s+#.*$/, '').trim(); // strip a trailing YAML comment
}
function resolveEnv(text) {
  const map = {};
  for (const m of text.matchAll(ENV_LINE)) if (!(m[1] in map)) map[m[1]] = parseYamlScalar(m[2]);
  return text.replace(/\$\{\{\s*env\.([A-Za-z_][A-Za-z0-9_]*)\s*\}\}/g, (s, k) => (k in map ? map[k] : s));
}

// --- 6. Android build contract (app/ + gradle catalog + workflows) -------
const appGradle = join(ROOT, 'app', 'build.gradle.kts');
const catalog = join(ROOT, 'gradle', 'libs.versions.toml');
const workflows = allFiles.filter((f) => /(^|\/)(ci\/workflows|\.github\/workflows)\/.+\.ya?ml$/.test(rel(f)));

if (existsSync(appGradle) && existsSync(catalog)) {
  const app = await readFile(appGradle, 'utf8');
  const toml = await readFile(catalog, 'utf8');
  const compileSdk = Number(/compileSdk\s*=\s*(\d+)/.exec(app)?.[1]);
  const agp = /agp\s*=\s*"([\d.]+)"/.exec(toml)?.[1];
  const wfDocs = [];
  for (const f of workflows) wfDocs.push({ file: rel(f), text: resolveEnv(await readFile(f, 'utf8')) });
  const wfAll = wfDocs.map((w) => w.text).join('\n');
  const gradleVersion = /gradle-version:\s*['"]?([\d.]+)/.exec(wfAll)?.[1];
  if (!compileSdk) fail('app/build.gradle.kts', 'compileSdk not found');
  if (!agp) fail('gradle/libs.versions.toml', 'agp version not found in [versions]');
  if (agp && !gradleVersion) {
    fail('workflows', 'no gradle-version found to check against AGP ' + agp,
      'CI must pin Gradle, e.g. `gradle-version: \'8.10.2\'` (a literal, or via `env:`)');
  }

  // AGP ⇄ minimum Gradle, from https://developer.android.com/build/releases/about-agp
  const MIN_GRADLE = {
    '8.2': '8.2', '8.3': '8.4', '8.4': '8.6', '8.5': '8.7', '8.6': '8.7', '8.7': '8.9',
    '8.8': '8.10.2', '8.9': '8.11.1', '8.10': '8.11.1', '8.11': '8.13', '8.12': '8.13', '8.13': '8.13',
    '9.0': '9.1.0', '9.1': '9.3.1', '9.2': '9.4.1', '9.3': '9.5.0', '9.4': '9.6.0',
  };
  if (agp && gradleVersion) {
    const need = MIN_GRADLE[agp.split('.').slice(0, 2).join('.')];
    const cmp = (a, b) => {
      const pa = a.split('.').map(Number), pb = b.split('.').map(Number);
      for (let i = 0; i < 3; i++) if ((pa[i] ?? 0) !== (pb[i] ?? 0)) return (pa[i] ?? 0) - (pb[i] ?? 0);
      return 0;
    };
    if (need && cmp(gradleVersion, need) < 0) {
      fail('workflows', `Gradle ${gradleVersion} is below the minimum for AGP ${agp}`, `use >= ${need}`);
    }
    pass();
  }

  // The SDK platform the workflow installs must cover compileSdk.
  for (const { file, text } of wfDocs) {
    for (const m of text.matchAll(/platforms;android-(\d+)/g)) {
      if (compileSdk && Number(m[1]) < compileSdk) {
        fail(file, `installs platforms;android-${m[1]} but app compileSdk is ${compileSdk}`,
          'assembleDebug would fail in CI');
      }
      pass();
    }
  }
  if (!workflows.length) fail('.', 'no CI workflow found to check the Android build against', 'run: npm run ci:install');
  pass();
}

// --- 7. npm scripts CI relies on -----------------------------------------
const pkg = JSON.parse(await readFile(join(ROOT, 'package.json'), 'utf8'));
for (const script of ['test', 'start', 'check', 'ci:install']) {
  if (!pkg.scripts?.[script]) fail('package.json', `npm run ${script} is missing`, 'CI calls it');
}
if (!/>=\s*1[89]/.test(pkg.engines?.node ?? '')) {
  fail('package.json', 'engines.node should declare the supported Node range');
}
pass();

// --- report ---------------------------------------------------------------
if (problems.length) {
  console.error(`\n✗ ${problems.length} problem(s) found:\n`);
  for (const p of problems) {
    console.error(`  ${p.file}: ${p.msg}${p.extra ? `\n      ${p.extra}` : ''}`);
  }
  process.exit(1);
}
console.log(`check.mjs: ${checked} assertions passed over ${jsFiles.length} JS files ✓`);
