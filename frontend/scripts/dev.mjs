import { spawn } from "node:child_process";
import { readdirSync, readFileSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const projectRoot = path.resolve(fileURLToPath(new URL("../", import.meta.url)));
const lockDirectory = path.join(projectRoot, "node_modules", ".vite", "lock");
const samePath = (left, right) =>
  path.resolve(left).toLowerCase() === path.resolve(right).toLowerCase();
const processIsAlive = (pid) => {
  try {
    process.kill(pid, 0);
    return true;
  } catch (error) {
    return error.code === "EPERM";
  }
};

let existingServer;
try {
  for (const file of readdirSync(lockDirectory)) {
    if (!file.endsWith(".json")) continue;
    try {
      const record = JSON.parse(readFileSync(path.join(lockDirectory, file), "utf8"));
      if (
        record.command === "dev" &&
        samePath(record.root, projectRoot) &&
        processIsAlive(record.pid)
      ) {
        existingServer = record;
        break;
      }
    } catch {
      // Ignore a lock file that Vite is currently replacing or that is malformed.
    }
  }
} catch {
  // No Vite lock directory means there is no existing server to reuse.
}

if (existingServer) {
  const url = existingServer.urls?.local?.[0] ?? "http://localhost:5173/";
  try {
    const response = await fetch(url, { signal: AbortSignal.timeout(3000) });
    if (response.ok) {
      console.log(
        `E-HUB frontend is already running at ${url} (PID ${existingServer.pid}). Reuse it; press Ctrl+C in its original terminal before restarting.`,
      );
      process.exit(0);
    }
  } catch {
    // Report the lock below instead of starting a second server.
  }
  console.error(
    `Vite reports an active E-HUB process (PID ${existingServer.pid}), but ${url} did not respond. Check the original terminal before retrying.`,
  );
  process.exit(1);
}

const viteCli = path.join(projectRoot, "node_modules", "vite", "bin", "vite.js");
const child = spawn(process.execPath, [viteCli, ...process.argv.slice(2)], {
  cwd: projectRoot,
  stdio: "inherit",
  windowsHide: true,
});
child.once("error", (error) => {
  console.error(`Could not start Vite: ${error.message}`);
  process.exitCode = 1;
});
child.once("exit", (code, signal) => {
  process.exitCode = code ?? (signal === "SIGINT" ? 130 : 1);
});
