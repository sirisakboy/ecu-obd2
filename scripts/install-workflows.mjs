// Activate / verify the GitHub Actions pipelines.
//
// GitHub refuses to let a GitHub App without the `workflows` permission create or
// update anything under .github/workflows/ — so the workflow sources are versioned
// in this repo at ci/workflows/*.yml and copied into place by this script.
//
//   node scripts/install-workflows.mjs           copy ci/workflows → .github/workflows
//   node scripts/install-workflows.mjs --check    exit 1 if not activated or drifted
//   npm run ci:install                            same as above
import { cpSync, existsSync, mkdirSync, readFileSync, readdirSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const SRC = join(ROOT, 'ci', 'workflows');
const DEST = join(ROOT, '.github', 'workflows');
const check = process.argv.includes('--check');

const files = existsSync(SRC)
  ? readdirSync(SRC).filter((f) => /\.ya?ml$/.test(f)).sort()
  : [];
if (!files.length) {
  console.error(`✗ no workflow sources found in ${SRC.replace(ROOT + '/', '')}`);
  process.exit(1);
}

let drift = 0;
const report = [];
for (const name of files) {
  const want = readFileSync(join(SRC, name));
  const target = join(DEST, name);
  const have = existsSync(target) ? readFileSync(target) : null;
  if (have && have.equals(want)) {
    report.push(`  ok      ${name} — already in place and identical`);
    continue;
  }
  drift++;
  const verb = have ? 'out of sync' : 'missing';
  if (check) {
    report.push(`  DRIFT   ${name} — ${verb} in .github/workflows/`);
    continue;
  }
  mkdirSync(DEST, { recursive: true });
  cpSync(join(SRC, name), target);
  report.push(`  ${have ? 'updated ' : 'created  '} ${name} → .github/workflows/${name}`);
}

console.log(report.join('\n'));

if (check) {
  if (drift) {
    console.error(`\n✗ ${drift} workflow(s) not active/consistent.`);
    console.error('  run:  npm run ci:install   then commit .github/workflows/');
    process.exit(1);
  }
  console.log(`\n✓ ${files.length} workflow(s) active in .github/workflows/`);
  process.exit(0);
}

if (!drift) {
  console.log(`\n✓ nothing to do — ${files.length} workflow(s) already identical in .github/workflows/`);
  process.exit(0);
}

const list = files.map((f) => `.github/workflows/${f}`).join(' ');
console.log(`
Next (needs a user/actor allowed to write .github/workflows — repo owner):

  git add ${list}
  git commit -m "ci: activate GitHub Actions workflows"
  git push

GitHub starts running them on the first push that contains .github/workflows/:
every push/PR to main gets the CI pipeline, and pushes to main publish the APK.
To skip the manual step entirely, grant the pushing GitHub App the
"Workflows: Read and write" repository permission (Settings → Third-party
Access → the App → Edit → Repository permissions → Workflows).
`);
