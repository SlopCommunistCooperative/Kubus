#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Cross-platform helper to download, sign, verify, publish to GitHub Releases & F-Droid."""

from __future__ import annotations

import argparse
import json
import os
import re
import shlex
import shutil
import subprocess
import sys
import time
import zipfile
from pathlib import Path

WORKFLOW_NAME = "Build Signed Release APK"
ARTIFACT_NAME = "unsigned-release"
UNSIGNED_APK_NAME = "app-release-unsigned.apk"
APP_ID = "io.github.slopcommunistcooperative.meowmos"
IS_WINDOWS = os.name == "nt"


class ReleaseError(RuntimeError):
    """Expected operational error reported cleanly without a traceback."""


def log(message: str) -> None:
    print(f"[release-apk] {message}", flush=True)


def run_capture(
    cmd: list[str],
    *,
    cwd: Path | None = None,
    env: dict[str, str] | None = None,
    check: bool = True,
) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        cmd,
        cwd=str(cwd) if cwd else None,
        env=env,
        text=True,
        encoding="utf-8",
        errors="replace",
        capture_output=True,
        check=check,
    )


def run_interactive(
    cmd: list[str],
    *,
    cwd: Path | None = None,
    env: dict[str, str] | None = None,
) -> None:
    if IS_WINDOWS and cmd[0].lower().endswith((".bat", ".cmd")):
        cmd = ["cmd.exe", "/c", *cmd]
    result = subprocess.run(
        cmd,
        cwd=str(cwd) if cwd else None,
        env=env,
        check=False,
    )
    if result.returncode != 0:
        raise ReleaseError(f"Command failed with exit code {result.returncode}: {' '.join(cmd)}")


def find_repo_root() -> Path:
    script_root = Path(__file__).resolve().parent.parent
    try:
        res = run_capture(["git", "rev-parse", "--show-toplevel"], cwd=script_root, check=False)
        if res.returncode == 0 and res.stdout.strip():
            return Path(res.stdout.strip())
    except FileNotFoundError:
        pass
    return script_root


def parse_app_version(repo_root: Path) -> tuple[str, int]:
    gradle_file = repo_root / "app" / "build.gradle"
    if not gradle_file.is_file():
        raise ReleaseError(f"Cannot find {gradle_file} to read version.")
    content = gradle_file.read_text(encoding="utf-8")
    name_match = re.search(r'versionName\s*=?\s*"([^"]+)"', content)
    code_match = re.search(r"versionCode\s*=?\s*(\d+)", content)
    if not name_match or not code_match:
        raise ReleaseError(f"Cannot find versionName / versionCode in {gradle_file}.")
    return name_match.group(1).strip(), int(code_match.group(1))


def normalize_tag(raw_tag: str | None, version_name: str) -> tuple[str, str]:
    if not raw_tag:
        return f"v{version_name}", version_name
    tag = raw_tag.strip()
    version = tag.removeprefix("v")
    return tag, version


def is_valid_java_home(candidate: Path) -> bool:
    java_bin = "java.exe" if IS_WINDOWS else "java"
    return (candidate / "bin" / java_bin).is_file()


def find_java_home() -> Path | None:
    env_java = os.environ.get("JAVA_HOME")
    if env_java:
        p = Path(env_java).expanduser()
        if is_valid_java_home(p):
            return p

    which_java = shutil.which("java")
    if which_java:
        resolved = Path(which_java).resolve()
        candidate = resolved.parent.parent
        if is_valid_java_home(candidate):
            return candidate

    home = Path.home()
    candidates: list[Path] = []
    jdks_dir = home / ".jdks"
    if jdks_dir.is_dir():
        for entry in sorted(jdks_dir.iterdir(), reverse=True):
            candidates.append(entry)
            if entry.is_dir():
                for nested in sorted(entry.iterdir(), reverse=True):
                    candidates.append(nested)
                    if (nested / "Contents" / "Home").is_dir():
                        candidates.append(nested / "Contents" / "Home")

    if IS_WINDOWS:
        program_files = Path(os.environ.get("ProgramFiles", r"C:\Program Files"))
        candidates.append(program_files / "Android" / "Android Studio" / "jbr")
        for base in [program_files / "Eclipse Adoptium", program_files / "Microsoft", program_files / "Java"]:
            if base.is_dir():
                candidates.extend(sorted(base.iterdir(), reverse=True))
    elif sys.platform == "darwin":
        candidates.extend([
            Path("/Applications/Android Studio.app/Contents/jbr/Contents/Home"),
            home / "Applications" / "Android Studio.app" / "Contents" / "jbr" / "Contents" / "Home",
        ])
        jvm_root = Path("/Library/Java/JavaVirtualMachines")
        if jvm_root.is_dir():
            for entry in sorted(jvm_root.iterdir(), reverse=True):
                candidates.append(entry / "Contents" / "Home")
    else:
        candidates.extend([
            Path("/opt/android-studio/jbr"),
            home / "android-studio" / "jbr",
            Path("/usr/lib/jvm/default-java"),
        ])
        jvm_root = Path("/usr/lib/jvm")
        if jvm_root.is_dir():
            candidates.extend(sorted(jvm_root.iterdir(), reverse=True))

    for candidate in candidates:
        if is_valid_java_home(candidate):
            return candidate
    return None


def unescape_properties_path(raw: str) -> str:
    return raw.replace(r"\:", ":").replace(r"\\", "\\").strip()


def find_android_sdk(repo_root: Path) -> Path | None:
    candidates: list[Path] = []
    for var in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        val = os.environ.get(var)
        if val:
            candidates.append(Path(val).expanduser())

    local_props = repo_root / "local.properties"
    if local_props.is_file():
        for line in local_props.read_text(encoding="utf-8", errors="replace").splitlines():
            stripped = line.strip()
            if stripped.startswith("sdk.dir="):
                raw_dir = stripped.split("=", 1)[1]
                candidates.append(Path(unescape_properties_path(raw_dir)))

    home = Path.home()
    if IS_WINDOWS:
        local_app = Path(os.environ.get("LOCALAPPDATA", str(home / "AppData" / "Local")))
        candidates.append(local_app / "Android" / "Sdk")
    elif sys.platform == "darwin":
        candidates.append(home / "Library" / "Android" / "sdk")
    else:
        candidates.extend([home / "Android" / "Sdk", Path("/opt/android-sdk")])

    for candidate in candidates:
        if candidate.is_dir() and ((candidate / "build-tools").is_dir() or (candidate / "platform-tools").is_dir()):
            return candidate
    return None


def semver_key(name: str) -> tuple[int, ...]:
    parts = re.findall(r"\d+", name)
    return tuple(int(p) for p in parts) if parts else (0,)


def find_apksigner(sdk_dir: Path | None) -> Path | None:
    exe_name = "apksigner.bat" if IS_WINDOWS else "apksigner"
    if sdk_dir:
        build_tools = sdk_dir / "build-tools"
        if build_tools.is_dir():
            dirs = sorted(
                (d for d in build_tools.iterdir() if d.is_dir()),
                key=lambda d: semver_key(d.name),
                reverse=True,
            )
            for d in dirs:
                candidate = d / exe_name
                if candidate.is_file():
                    return candidate
    on_path = shutil.which("apksigner")
    return Path(on_path) if on_path else None


def find_adb(sdk_dir: Path | None) -> Path | None:
    exe_name = "adb.exe" if IS_WINDOWS else "adb"
    if sdk_dir:
        candidate = sdk_dir / "platform-tools" / exe_name
        if candidate.is_file():
            return candidate
    on_path = shutil.which("adb")
    return Path(on_path) if on_path else None


def find_keystore(explicit: str | None) -> Path:
    if explicit:
        p = Path(explicit).expanduser()
        if not p.is_file():
            raise ReleaseError(f"Keystore not found: {p}")
        return p

    for var in ("KUBUS_KEYSTORE", "ANDROID_SIGNING_STORE_FILE"):
        val = os.environ.get(var)
        if val:
            p = Path(val).expanduser()
            if p.is_file():
                return p

    default_ks = Path.home() / ".local" / "share" / "kubus-signing" / "release.p12"
    if default_ks.is_file():
        return default_ks

    raise ReleaseError(
        "No keystore found. Pass --keystore <path> or set KUBUS_KEYSTORE / ANDROID_SIGNING_STORE_FILE "
        f"(default checked: {default_ks})."
    )


def find_fdroid_repo(repo_root: Path, explicit: str | None) -> Path:
    candidates: list[Path] = []
    if explicit:
        candidates.append(Path(explicit).expanduser())
    if os.environ.get("KUBUS_FDROID_REPO"):
        candidates.append(Path(os.environ["KUBUS_FDROID_REPO"]).expanduser())
    candidates.append(repo_root.parent / "Kubus-Android-Release")

    for candidate in candidates:
        if (candidate / "docs" / "fdroid" / "repo").is_dir() and (candidate / "metadata").is_dir():
            return candidate.resolve()
    raise ReleaseError(
        "Could not locate Kubus-Android-Release F-Droid repo. Pass --fdroid-repo <path> or set KUBUS_FDROID_REPO."
    )


def find_fdroid_state(explicit: str | None) -> Path:
    candidates: list[Path] = []
    if explicit:
        candidates.append(Path(explicit).expanduser())
    if os.environ.get("KUBUS_FDROID_STATE"):
        candidates.append(Path(os.environ["KUBUS_FDROID_STATE"]).expanduser())
    home = Path.home()
    candidates.extend([
        home / ".local" / "share" / "kubus-fdroid",
        home / ".local" / "share" / "meowmos-fdroid",
    ])
    for candidate in candidates:
        if (candidate / "index" / "config.yml").is_file() and (candidate / "index" / "repo-key.p12").is_file():
            return candidate.resolve()
    raise ReleaseError(
        "Could not locate F-Droid signing workspace (index/config.yml + index/repo-key.p12). "
        "Pass --fdroid-state <path> or set KUBUS_FDROID_STATE."
    )


def detect_fdroid_runner(fdroid_state: Path, explicit_distro: str | None) -> tuple[str, str]:
    """Returns (mode, target), where mode is 'native' or 'wsl'."""
    if not IS_WINDOWS:
        bundled = fdroid_state / "tools" / "bin" / "fdroid"
        if bundled.is_file():
            return ("native", str(bundled))
        on_path = shutil.which("fdroid")
        if on_path:
            return ("native", on_path)
        raise ReleaseError("Could not locate `fdroid` binary in tools/bin or PATH.")

    on_path = shutil.which("fdroid")
    if on_path:
        return ("native", on_path)

    wsl_bin = shutil.which("wsl")
    if not wsl_bin:
        raise ReleaseError("Neither `fdroid` nor `wsl` found on Windows.")

    if explicit_distro:
        distros = [explicit_distro]
    else:
        res = run_capture([wsl_bin, "-l", "-q"], check=False)
        listed = [line.replace("\x00", "").strip() for line in res.stdout.splitlines() if line.replace("\x00", "").strip()]
        distros = []
        if "Debian" in listed:
            distros.append("Debian")
        distros.extend(d for d in listed if d != "Debian")

    for distro in distros:
        check = run_capture([wsl_bin, "-d", distro, "-e", "bash", "-lc", "command -v fdroid"], check=False)
        if check.returncode == 0 and check.stdout.strip():
            return ("wsl", distro)

    raise ReleaseError("Could not find `fdroid` inside WSL. Install `fdroidserver` in WSL (e.g. Debian) or pass --wsl-distro.")


def to_wsl_path(path: Path) -> str:
    resolved = path.resolve()
    drive = resolved.drive
    if not drive:
        return resolved.as_posix()
    letter = drive[0].lower()
    tail = resolved.as_posix()[len(drive):]
    return f"/mnt/{letter}{tail}"


def ensure_gh_authenticated() -> str:
    gh_bin = shutil.which("gh")
    if not gh_bin:
        raise ReleaseError("GitHub CLI (`gh`) not found in PATH.")
    res = run_capture([gh_bin, "auth", "status"], check=False)
    if res.returncode != 0:
        raise ReleaseError(f"GitHub CLI is not authenticated. Run `gh auth login` first.\n{res.stderr.strip()}")
    return gh_bin


def resolve_tag_sha(repo_root: Path, tag: str) -> str | None:
    res = run_capture(["git", "rev-parse", f"{tag}^{{commit}}"], cwd=repo_root, check=False)
    if res.returncode == 0 and res.stdout.strip():
        return res.stdout.strip()
    head = run_capture(["git", "rev-parse", "HEAD"], cwd=repo_root, check=False)
    return head.stdout.strip() if head.returncode == 0 and head.stdout.strip() else None


def resolve_run_id(gh_bin: str, repo_root: Path, tag: str, explicit_run_id: str | None) -> str:
    if explicit_run_id:
        return explicit_run_id.strip()

    target_sha = resolve_tag_sha(repo_root, tag)
    res = run_capture(
        [
            gh_bin,
            "run",
            "list",
            "--workflow",
            WORKFLOW_NAME,
            "--branch",
            "main",
            "--limit",
            "15",
            "--json",
            "databaseId,headSha,status,conclusion,displayTitle",
        ],
        cwd=repo_root,
    )
    runs = json.loads(res.stdout or "[]")
    if not runs:
        raise ReleaseError(f"No workflow runs found for '{WORKFLOW_NAME}' on branch main.")

    if target_sha:
        for r in runs:
            if r.get("headSha") == target_sha and r.get("conclusion") != "cancelled":
                return str(r["databaseId"])

    for r in runs:
        if r.get("conclusion") != "cancelled":
            return str(r["databaseId"])

    return str(runs[0]["databaseId"])


def wait_for_build_job(gh_bin: str, repo_root: Path, run_id: str, no_wait: bool) -> None:
    while True:
        res = run_capture([gh_bin, "run", "view", run_id, "--json", "jobs,status,conclusion"], cwd=repo_root)
        data = json.loads(res.stdout)
        jobs = data.get("jobs", [])
        build_job = next((j for j in jobs if j.get("name") == "build"), None)
        if build_job is None:
            status = data.get("status", "unknown")
            if no_wait:
                raise ReleaseError(f"CI run {run_id} has not started the 'build' job yet (status={status}).")
            log(f"CI run {run_id} status={status}; waiting 15s for 'build' job...")
            time.sleep(15)
            continue

        job_status = build_job.get("status", "")
        conclusion = build_job.get("conclusion", "")
        if job_status == "completed":
            if conclusion == "success":
                log(f"CI run {run_id} 'build' job succeeded.")
                return
            raise ReleaseError(f"CI run {run_id} 'build' job finished with conclusion={conclusion!r}.")

        if no_wait:
            raise ReleaseError(f"CI run {run_id} 'build' job is still {job_status} (--no-wait set).")
        log(f"CI run {run_id} 'build' job is {job_status}; polling again in 15s...")
        time.sleep(15)


def download_unsigned_apk(
    gh_bin: str,
    repo_root: Path,
    run_id: str,
    out_dir: Path,
    retries: int,
) -> Path:
    unsigned_apk = out_dir / UNSIGNED_APK_NAME
    last_error = ""
    for attempt in range(1, retries + 1):
        if out_dir.exists():
            shutil.rmtree(out_dir, ignore_errors=True)
        out_dir.mkdir(parents=True, exist_ok=True)
        log(f"Downloading '{ARTIFACT_NAME}' from run {run_id} (attempt {attempt}/{retries})...")
        res = run_capture(
            [gh_bin, "run", "download", run_id, "-n", ARTIFACT_NAME, "-D", str(out_dir)],
            cwd=repo_root,
            check=False,
        )
        if res.returncode == 0 and unsigned_apk.is_file() and unsigned_apk.stat().st_size > 0:
            if zipfile.is_zipfile(unsigned_apk):
                log(f"Downloaded {unsigned_apk} ({unsigned_apk.stat().st_size:,} bytes).")
                return unsigned_apk
            last_error = "Downloaded file is not a valid ZIP/APK archive."
        else:
            last_error = res.stderr.strip() or res.stdout.strip() or f"exit code {res.returncode}"
        log(f"Download attempt {attempt} failed: {last_error}")
        if attempt < retries:
            time.sleep(min(5 * attempt, 15))
    raise ReleaseError(f"Failed to download '{ARTIFACT_NAME}' after {retries} attempts: {last_error}")


def sign_and_verify_apk(
    apksigner: Path,
    tool_env: dict[str, str],
    unsigned_apk: Path,
    signed_apk: Path,
    keystore: Path,
    alias: str | None,
) -> str:
    tmp_apk = signed_apk.with_suffix(".apk.tmp")
    if tmp_apk.exists():
        tmp_apk.unlink()

    sign_cmd = [
        str(apksigner),
        "sign",
        "--ks",
        str(keystore),
        "--v4-signing-enabled",
        "false",
        "--out",
        str(tmp_apk),
    ]
    if alias:
        sign_cmd.extend(["--ks-key-alias", alias])
    if os.environ.get("ANDROID_SIGNING_STORE_PASSWORD"):
        sign_cmd.extend(["--ks-pass", "env:ANDROID_SIGNING_STORE_PASSWORD"])
    if os.environ.get("ANDROID_SIGNING_KEY_PASSWORD"):
        sign_cmd.extend(["--key-pass", "env:ANDROID_SIGNING_KEY_PASSWORD"])
    sign_cmd.append(str(unsigned_apk))

    log(f"Signing {unsigned_apk.name} -> {signed_apk.name} using {keystore}...")
    try:
        run_interactive(sign_cmd, env=tool_env)
        cert_sha256 = verify_apk(apksigner, tool_env, tmp_apk)
        os.replace(tmp_apk, signed_apk)
    finally:
        if tmp_apk.exists():
            tmp_apk.unlink(missing_ok=True)
    log(f"Signed and verified: {signed_apk} ({signed_apk.stat().st_size:,} bytes).")
    return cert_sha256


def verify_apk(apksigner: Path, tool_env: dict[str, str], apk_path: Path) -> str:
    if not apk_path.is_file():
        raise ReleaseError(f"APK not found for verification: {apk_path}")
    log(f"Verifying signature on {apk_path.name}...")
    cmd = [str(apksigner), "verify", "--print-certs", str(apk_path)]
    if IS_WINDOWS and cmd[0].lower().endswith((".bat", ".cmd")):
        cmd = ["cmd.exe", "/c", *cmd]
    res = run_capture(cmd, env=tool_env, check=False)
    if res.stdout:
        print(res.stdout, end="")
    if res.returncode != 0:
        raise ReleaseError(f"apksigner verify failed:\n{res.stderr.strip()}")
    match = re.search(r"Signer #1 certificate SHA-256 digest:\s*([0-9a-fA-F]{64})", res.stdout)
    if not match:
        raise ReleaseError("Could not parse Signer #1 SHA-256 digest from apksigner verify output.")
    return match.group(1).lower()


def publish_github_release(
    gh_bin: str,
    repo_root: Path,
    tag: str,
    version_name: str,
    signed_apk: Path,
    notes: str | None,
    notes_file: Path | None,
) -> None:
    view = run_capture([gh_bin, "release", "view", tag], cwd=repo_root, check=False)
    if view.returncode == 0:
        log(f"GitHub Release {tag} already exists; uploading {signed_apk.name} with --clobber...")
        run_interactive([gh_bin, "release", "upload", tag, str(signed_apk), "--clobber"], cwd=repo_root)
        return

    cmd = [gh_bin, "release", "create", tag, str(signed_apk), "--title", f"Kubus {version_name}"]
    if "-" in tag:
        cmd.append("--prerelease")
    if notes_file:
        cmd.extend(["--notes-file", str(notes_file)])
    elif notes:
        cmd.extend(["--notes", notes])
    else:
        cmd.append("--generate-notes")

    log(f"Creating GitHub Release {tag}...")
    run_interactive(cmd, cwd=repo_root)


def check_allowed_signing_key(fdroid_repo: Path, cert_sha256: str) -> None:
    meta_file = fdroid_repo / "metadata" / f"{APP_ID}.yml"
    if not meta_file.is_file():
        raise ReleaseError(f"Missing F-Droid metadata file: {meta_file}")
    match = re.search(r"AllowedAPKSigningKeys:\s*([0-9a-fA-F,\s]+)", meta_file.read_text(encoding="utf-8"))
    if not match:
        raise ReleaseError(f"Missing AllowedAPKSigningKeys in {meta_file}")
    allowed = {k.strip().lower() for k in match.group(1).split(",") if k.strip()}
    if cert_sha256.lower() not in allowed:
        raise ReleaseError(
            f"APK signing cert SHA-256 {cert_sha256} does not match AllowedAPKSigningKeys ({', '.join(sorted(allowed))})."
        )


def publish_fdroid_repo(
    fdroid_repo: Path,
    fdroid_state: Path,
    runner: tuple[str, str],
    signed_apk: Path,
    version_name: str,
    version_code: int,
    cert_sha256: str,
) -> None:
    check_allowed_signing_key(fdroid_repo, cert_sha256)

    log("Updating F-Droid repo checkout...")
    pull = run_capture(["git", "-C", str(fdroid_repo), "pull", "--ff-only"], check=False)
    if pull.returncode != 0:
        raise ReleaseError(f"git pull failed in {fdroid_repo}:\n{pull.stderr.strip()}")

    mode, target = runner
    if mode == "wsl":
        wsl_state_index = to_wsl_path(fdroid_state / "index")
        wsl_meta = to_wsl_path(fdroid_repo / "metadata")
        wsl_apk = to_wsl_path(signed_apk)
        wsl_docs_repo = to_wsl_path(fdroid_repo / "docs" / "fdroid" / "repo")
        wsl_state_repo = to_wsl_path(fdroid_state / "index" / "repo")
        bash_script = "\n".join([
            "set -euo pipefail",
            "mkdir -p /home/yeyebbc/Android /home/yeyebbc/.local/share /root/fdroid-work",
            "if [ -d /usr/lib/android-sdk ]; then ln -sfn /usr/lib/android-sdk /home/yeyebbc/Android/Sdk; fi",
            "rm -rf /root/fdroid-work/index",
            f"rsync -a {shlex.quote(wsl_state_index + '/')} /root/fdroid-work/index/",
            "chmod 600 /root/fdroid-work/index/config.yml /root/fdroid-work/index/repo-key.p12",
            "ln -sfn /root/fdroid-work /home/yeyebbc/.local/share/meowmos-fdroid",
            f"cp -R {shlex.quote(wsl_meta + '/.')} /root/fdroid-work/index/metadata/",
            f"rm -f /root/fdroid-work/index/repo/{APP_ID}_{version_code}*.apk /root/fdroid-work/index/repo/{shlex.quote(signed_apk.name)}",
            f"cp {shlex.quote(wsl_apk)} /root/fdroid-work/index/repo/",
            "cd /root/fdroid-work/index",
            "fdroid update --rename-apks",
            f"rsync -a --exclude=/status/ /root/fdroid-work/index/repo/ {shlex.quote(wsl_docs_repo + '/')}",
            f"rsync -a /root/fdroid-work/index/repo/ {shlex.quote(wsl_state_repo + '/')}",
            "rm -rf /root/fdroid-work",
            "echo FDROID_UPDATE_OK",
        ])
        log(f"Running `fdroid update --rename-apks` in WSL ({target})...")
        res = run_capture(["wsl", "-d", target, "-u", "root", "--", "bash", "-lc", bash_script], check=False)
        if "FDROID_UPDATE_OK" not in res.stdout:
            raise ReleaseError(
                f"WSL fdroid update failed (exit={res.returncode}):\n{res.stdout.strip()}\n{res.stderr.strip()}"
            )
    else:
        index_dir = fdroid_state / "index"
        meta_dst = index_dir / "metadata"
        repo_dst = index_dir / "repo"
        shutil.copytree(fdroid_repo / "metadata", meta_dst, dirs_exist_ok=True)
        for old in repo_dst.glob(f"{APP_ID}_{version_code}*.apk"):
            old.unlink()
        shutil.copy2(signed_apk, repo_dst / signed_apk.name)
        for secret in (index_dir / "config.yml", index_dir / "repo-key.p12"):
            if secret.is_file():
                os.chmod(secret, 0o600)
        log(f"Running `{target} update --rename-apks`...")
        run_interactive([target, "update", "--rename-apks"], cwd=index_dir)

        docs_repo = fdroid_repo / "docs" / "fdroid" / "repo"
        for item in repo_dst.iterdir():
            if item.name == "status":
                continue
            dest = docs_repo / item.name
            if item.is_dir():
                shutil.copytree(item, dest, dirs_exist_ok=True)
            else:
                shutil.copy2(item, dest)

    docs_repo_dir = fdroid_repo / "docs" / "fdroid" / "repo"
    expected_apk = docs_repo_dir / f"{APP_ID}_{version_code}.apk"
    if not expected_apk.is_file():
        raise ReleaseError(f"Expected F-Droid APK missing after update: {expected_apk}")

    index_v2 = json.loads((docs_repo_dir / "index-v2.json").read_text(encoding="utf-8"))
    versions = index_v2.get("packages", {}).get(APP_ID, {}).get("versions", {}).values()
    matched = any(
        v.get("manifest", {}).get("versionCode") == version_code
        and v.get("manifest", {}).get("versionName") == version_name
        for v in versions
    )
    if not matched:
        raise ReleaseError(f"index-v2.json does not list {APP_ID} {version_name} ({version_code}).")

    log(f"Verified F-Droid index-v2.json: {version_name} (versionCode {version_code}).")
    status = run_capture(["git", "-C", str(fdroid_repo), "status", "--porcelain", "docs/fdroid/repo"])
    if not status.stdout.strip():
        log("F-Droid repo already up to date; nothing to commit.")
        return

    run_interactive(["git", "-C", str(fdroid_repo), "add", "docs/fdroid/repo"])
    run_interactive([
        "git",
        "-C",
        str(fdroid_repo),
        "commit",
        "-m",
        f"Publish Kubus {version_name} to F-Droid",
        "-m",
        f"Add the signed version {version_code} APK and regenerate the signed indexes.",
    ])
    log("Pushing Kubus-Android-Release to origin/main...")
    run_interactive(["git", "-C", str(fdroid_repo), "push", "origin", "main"])


def install_on_adb(adb_path: Path, signed_apk: Path, device_filter: str | None) -> None:
    res = run_capture([str(adb_path), "devices", "-l"])
    candidates: list[tuple[str, str]] = []
    for line in res.stdout.splitlines()[1:]:
        stripped = line.strip()
        if not stripped or " device " not in f" {stripped} ":
            continue
        if device_filter and device_filter.lower() not in stripped.lower():
            continue
        match = re.search(r"\btransport_id:(\d+)\b", stripped)
        if match:
            candidates.append((match.group(1), stripped))

    if not candidates:
        raise ReleaseError("No matching connected ADB device found for --install.")
    if len(candidates) > 1 and not device_filter:
        summary = "\n  ".join(desc for _, desc in candidates)
        raise ReleaseError(f"Multiple ADB devices connected; pass --device <filter> to select one:\n  {summary}")

    transport_id, desc = candidates[0]
    log(f"Installing {signed_apk.name} on ADB device ({desc})...")
    run_interactive([str(adb_path), "-t", transport_id, "install", "-r", str(signed_apk)])


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Download unsigned CI APK, sign locally, verify, and publish to GitHub Releases & F-Droid."
    )
    parser.add_argument("--tag", help="Release tag (default: v<versionName> from app/build.gradle)")
    parser.add_argument("--run-id", help="GitHub Actions run ID (default: auto-detect from tag/main)")
    parser.add_argument("--keystore", help="Path to signing keystore (.p12 / .jks)")
    parser.add_argument("--alias", default=os.environ.get("ANDROID_SIGNING_KEY_ALIAS"), help="Keystore key alias")
    parser.add_argument("--notes", help="Release notes string")
    parser.add_argument("--notes-file", type=Path, help="Path to release notes markdown file")
    parser.add_argument("--fdroid-repo", help="Path to Kubus-Android-Release checkout")
    parser.add_argument("--fdroid-state", help="Path to F-Droid signing workspace (index/ + config.yml)")
    parser.add_argument("--wsl-distro", help="WSL distro name containing fdroidserver on Windows")
    parser.add_argument("--retries", type=int, default=3, help="Download retry count (default: 3)")
    parser.add_argument("--no-wait", action="store_true", help="Fail instead of waiting if CI build is running")
    parser.add_argument("--skip-download", action="store_true", help="Reuse build/ci-release/app-release-unsigned.apk")
    parser.add_argument("--skip-sign", action="store_true", help="Reuse kubus-v<version>.apk (still verifies signature)")
    parser.add_argument("--skip-upload", action="store_true", help="Do not create/upload GitHub Release")
    parser.add_argument("--skip-fdroid", action="store_true", help="Do not update/push Kubus-Android-Release F-Droid repo")
    parser.add_argument("--install", action="store_true", help="Install signed APK on a connected ADB device")
    parser.add_argument("--device", help="Filter ADB device by model or serial when --install is set")
    parser.add_argument("--dry-run", action="store_true", help="Print detected environment and plan without mutating")
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    if args.retries < 1:
        raise ReleaseError("--retries must be at least 1.")
    if args.notes and args.notes_file:
        raise ReleaseError("Specify at most one of --notes or --notes-file.")
    if args.notes_file and not args.notes_file.is_file():
        raise ReleaseError(f"Notes file not found: {args.notes_file}")

    repo_root = find_repo_root()
    version_name, version_code = parse_app_version(repo_root)
    tag, tag_version = normalize_tag(args.tag, version_name)
    out_dir = repo_root / "build" / "ci-release"
    unsigned_apk = out_dir / UNSIGNED_APK_NAME
    signed_apk = repo_root / f"kubus-v{tag_version}.apk"

    java_home = find_java_home()
    sdk_dir = find_android_sdk(repo_root)
    apksigner = find_apksigner(sdk_dir)
    adb_path = find_adb(sdk_dir)

    tool_env = os.environ.copy()
    if java_home:
        tool_env["JAVA_HOME"] = str(java_home)
        tool_env["PATH"] = f"{java_home / 'bin'}{os.pathsep}{tool_env.get('PATH', '')}"

    need_gh = (not args.skip_download) or (not args.skip_upload)
    gh_bin = ensure_gh_authenticated() if need_gh else shutil.which("gh")

    if not apksigner:
        raise ReleaseError(
            "Could not locate apksigner. Set ANDROID_HOME / ANDROID_SDK_ROOT or configure sdk.dir in local.properties."
        )
    if not java_home:
        raise ReleaseError("Could not locate Java runtime (JAVA_HOME / java). Set JAVA_HOME or install JDK 17+.")

    keystore: Path | None = None
    if not args.skip_sign:
        keystore = find_keystore(args.keystore)

    fdroid_repo: Path | None = None
    fdroid_state: Path | None = None
    fdroid_runner: tuple[str, str] | None = None
    if not args.skip_fdroid:
        fdroid_repo = find_fdroid_repo(repo_root, args.fdroid_repo)
        fdroid_state = find_fdroid_state(args.fdroid_state)
        fdroid_runner = detect_fdroid_runner(fdroid_state, args.wsl_distro)

    if args.install and not adb_path:
        raise ReleaseError("Could not locate adb for --install.")

    run_id: str | None = None
    if not args.skip_download:
        assert gh_bin is not None
        run_id = resolve_run_id(gh_bin, repo_root, tag, args.run_id)

    if args.dry_run:
        log("=== DRY RUN ===")
        log(f"Repo root    : {repo_root}")
        log(f"Tag/Version  : {tag} (versionName={version_name}, versionCode={version_code})")
        log(f"JAVA_HOME    : {java_home}")
        log(f"Android SDK  : {sdk_dir}")
        log(f"apksigner    : {apksigner}")
        log(f"adb          : {adb_path or '(not found)'}")
        log(f"gh           : {gh_bin or '(not required)'}")
        log(f"CI run ID    : {run_id or '(skipped)'}")
        log(f"Keystore     : {keystore or '(skipped)'}")
        log(f"Unsigned APK : {unsigned_apk}")
        log(f"Signed APK   : {signed_apk}")
        log(f"F-Droid repo : {fdroid_repo or '(skipped)'}")
        log(f"F-Droid state: {fdroid_state or '(skipped)'}")
        log(f"F-Droid tool : {f'{fdroid_runner[0]}:{fdroid_runner[1]}' if fdroid_runner else '(skipped)'}")
        return 0

    if not args.skip_download:
        assert gh_bin is not None and run_id is not None
        wait_for_build_job(gh_bin, repo_root, run_id, args.no_wait)
        download_unsigned_apk(gh_bin, repo_root, run_id, out_dir, args.retries)
    elif not args.skip_sign and not unsigned_apk.is_file():
        raise ReleaseError(f"--skip-download set, but {unsigned_apk} does not exist.")

    if not args.skip_sign:
        assert keystore is not None
        cert_sha256 = sign_and_verify_apk(apksigner, tool_env, unsigned_apk, signed_apk, keystore, args.alias)
    else:
        cert_sha256 = verify_apk(apksigner, tool_env, signed_apk)

    if not args.skip_upload:
        assert gh_bin is not None
        publish_github_release(gh_bin, repo_root, tag, tag_version, signed_apk, args.notes, args.notes_file)

    if not args.skip_fdroid:
        assert fdroid_repo is not None and fdroid_state is not None and fdroid_runner is not None
        publish_fdroid_repo(
            fdroid_repo,
            fdroid_state,
            fdroid_runner,
            signed_apk,
            tag_version,
            version_code,
            cert_sha256,
        )

    if args.install:
        assert adb_path is not None
        install_on_adb(adb_path, signed_apk, args.device)

    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except ReleaseError as exc:
        print(f"[release-apk] ERROR: {exc}", file=sys.stderr)
        raise SystemExit(1)
