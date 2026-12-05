import { readFile, readdir, stat } from "node:fs/promises";
import { dirname, extname, join, relative, resolve, sep } from "node:path";
const root = resolve("src");
async function files(directory) {
  const entries = await readdir(directory, { withFileTypes: true });
  const nested = await Promise.all(
    entries.map((entry) =>
      entry.isDirectory() ? files(join(directory, entry.name)) : [join(directory, entry.name)],
    ),
  );
  return nested.flat();
}
const sourceFiles = (await files(root)).filter((file) =>
  [".js", ".jsx", ".css"].includes(extname(file)),
);
const normalized = (file) => relative(root, file).split(sep).join("/");
async function importedFile(file, specifier) {
  if (!specifier.startsWith(".") && !specifier.startsWith("@/")) return null;
  const base = specifier.startsWith("@/")
    ? resolve(root, specifier.slice(2))
    : resolve(dirname(file), specifier);
  for (const candidate of [
    base,
    ...[".js", ".jsx", ".css", ".json"].map((extension) => base + extension),
  ]) {
    try {
      if ((await stat(candidate)).isFile()) return candidate;
    } catch {
      /* try the next extension */
    }
  }
  throw new Error(`${normalized(file)}: unresolved import ${specifier}`);
}
const violations = [];
for (const file of sourceFiles) {
  const from = normalized(file);
  const source = await readFile(file, "utf8");
  for (const match of source.matchAll(/(?:from\s*|import\s*\(\s*|import\s*)["']([^"']+)["']/g)) {
    try {
      const target = await importedFile(file, match[1]);
      if (!target) continue;
      const to = normalized(target);
      if (/^(features|components|hooks)\//.test(from) && to.startsWith("mocks/"))
        violations.push(`${from}: fixtures must be accessed through services.`);
      if (/^(features|components|hooks|lib)\//.test(from) && to.startsWith("app/"))
        violations.push(`${from}: reusable layers must not depend on app orchestration.`);
      if (from.startsWith("components/") && to.startsWith("features/"))
        violations.push(`${from}: shared components must not depend on a feature.`);
      if (from.startsWith("lib/") && /^(features|services|components|mocks)\//.test(to))
        violations.push(`${from}: lib must remain independent of product layers.`);
      if (from.startsWith("services/") && /^(features|components|app)\//.test(to))
        violations.push(`${from}: services must not depend on UI or app layers.`);
      const a = from.match(/^features\/([^/]+)\//)?.[1];
      const b = to.match(/^features\/([^/]+)\/(pages|styles)\//)?.[1];
      if (a && b && a !== b)
        violations.push(`${from}: do not import another feature's pages/styles (${to}).`);
    } catch (error) {
      violations.push(error.message);
    }
  }
}
if (violations.length) {
  console.error(violations.join("\n"));
  process.exitCode = 1;
} else
  console.log(
    `Architecture check passed: ${sourceFiles.length} files, resolved local imports and layer boundaries.`,
  );
