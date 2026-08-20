async (page) => {
  const { execSync, spawn } = await import('node:child_process');
  const fs = await import('node:fs');
  const results = { steps: [] };

  const tryExec = (label, cmd, timeout = 45000) => {
    try {
      const out = execSync(cmd, {
        encoding: 'utf8',
        timeout,
        windowsHide: true,
        shell: 'cmd.exe',
        env: process.env,
      });
      results.steps.push({ label, ok: true, out: String(out).slice(0, 4000) });
      return out;
    } catch (e) {
      results.steps.push({
        label,
        ok: false,
        status: e.status,
        message: String(e.message || e).slice(0, 1500),
        stdout: e.stdout ? String(e.stdout).slice(0, 2000) : '',
        stderr: e.stderr ? String(e.stderr).slice(0, 2000) : '',
      });
      return null;
    }
  };

  const dockerExe = 'C:\\Program Files\\Docker\\Docker\\resources\\bin\\docker.exe';
  const docker = fs.existsSync(dockerExe) ? `"${dockerExe}"` : 'docker';
  tryExec('where-docker', 'where docker');
  tryExec('docker-info', `${docker} info`);
  tryExec('docker-ps', `${docker} ps -a --format "{{.Names}} {{.Status}}"`);
  tryExec('om-version', 'curl -s -m 5 http://localhost:8585/api/v1/system/version');

  const alreadyUp = (results.steps.find((s) => s.label === 'om-version') || {}).out;
  const engineOk = (results.steps.find((s) => s.label === 'docker-info') || {}).ok;
  if (engineOk && !(alreadyUp && /version/i.test(alreadyUp))) {
    const logPath = 'E:\\OpenMetaData\\docker\\agent-compose.log';
    const ps1 = 'E:\\OpenMetaData\\docker\\start-windows.ps1';
    const out = fs.openSync(logPath, 'a');
    const child = spawn(
      'powershell.exe',
      ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', ps1],
      {
        detached: true,
        stdio: ['ignore', out, out],
        windowsHide: true,
        cwd: 'E:\\OpenMetaData',
      }
    );
    child.unref();
    results.spawned = { pid: child.pid, log: logPath };
  }

  return results;
}
