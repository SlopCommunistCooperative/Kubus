#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Cross-platform helper to download, sign, verify, and publish Kubus release APKs."""

from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import time
import zipfile
from pathlib import Path

WORKFLOW_NAME = "Build Signed Release APK"
ARTIFACT_NAME = "unsigned-release"
UNSIGNED_APK_NAME = "app-release-unsigned.apk"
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


def parse_version_name(repo_root: Path) -> str:
    gradle_file = repo_root / "app" / "build.gradle"
    if not gradle_file.is_file():
        raise ReleaseError(f"Cannot find {gradle_file} to read versionName.")
    content = gradle_file.read_text(encoding="utf-8")
    match = re.search(r'versionName\s*=?\s*"([^"]+)"', content)
    if not match:
        raise ReleaseError(f"Cannot find versionName in {gradle_file}.")
    return match.group(1).strip()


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
        candidates.extend([
            program_files / "Android" / "Android Studio" / "jbr",
            program_files / "Eclipse Adoptium",
            program_files / "Microsoft",
        ])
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
) -> None:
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
        verify_apk(apksigner, tool_env, tmp_apk)
        os.replace(tmp_apk, signed_apk)
    finally:
        if tmp_apk.exists():
            tmp_apk.unlink(missing_ok=True)
    log(f"Signed and verified: {signed_apk} ({signed_apk.stat().st_size:,} bytes).")


def verify_apk(apksigner: Path, tool_env: dict[str, str], apk_path: Path) -> None:
    if not apk_path.is_file():
        raise ReleaseError(f"APK not found for verification: {apk_path}")
    log(f"Verifying signature on {apk_path.name}...")
    run_interactive([str(apksigner), "verify", "--print-certs", str(apk_path)], env=tool_env)


def publish_release(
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
        log(f"Release {tag} already exists; uploading {signed_apk.name} with --clobber...")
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
        description="Download unsigned CI APK, sign locally, verify, and publish GitHub Release."
    )
    parser.add_argument("--tag", help="Release tag (default: v<versionName> from app/build.gradle)")
    parser.add_argument("--run-id", help="GitHub Actions run ID (default: auto-detect from tag/main)")
    parser.add_argument("--keystore", help="Path to signing keystore (.p12 / .jks)")
    parser.add_argument("--alias", default=os.environ.get("ANDROID_SIGNING_KEY_ALIAS"), help="Keystore key alias")
    parser.add_argument("--notes", help="Release notes string")
    parser.add_argument("--notes-file", type=Path, help="Path to release notes markdown file")
    parser.add_argument("--retries", type=int, default=3, help="Download retry count (default: 3)")
    parser.add_argument("--no-wait", action="store_true", help="Fail instead of waiting if CI build is running")
    parser.add_argument("--skip-download", action="store_true", help="Reuse build/ci-release/app-release-unsigned.apk")
    parser.add_argument("--skip-sign", action="store_true", help="Reuse kubus-v<version>.apk (still verifies signature)")
    parser.add_argument("--skip-upload", action="store_true", help="Do not create/upload GitHub Release")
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
    version_name = parse_version_name(repo_root)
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

    if args.install and not adb_path:
        raise ReleaseError("Could not locate adb for --install.")

    run_id: str | None = None
    if not args.skip_download:
        assert gh_bin is not None
        run_id = resolve_run_id(gh_bin, repo_root, tag, args.run_id)

    if args.dry_run:
        log("=== DRY RUN ===")
        log(f"Repo root   : {repo_root}")
        log(f"Tag/Version : {tag} (app/build.gradle versionName={version_name})")
        log(f"JAVA_HOME   : {java_home}")
        log(f"Android SDK : {sdk_dir}")
        log(f"apksigner   : {apksigner}")
        log(f"adb         : {adb_path or '(not found)'}")
        log(f"gh          : {gh_bin or '(not required)'}")
        log(f"CI run ID   : {run_id or '(skipped)'}")
        log(f"Keystore    : {keystore or '(skipped)'}")
        log(f"Unsigned APK: {unsigned_apk}")
        log(f"Signed APK  : {signed_apk}")
        return 0

    if not args.skip_download:
        assert gh_bin is not None and run_id is not None
        wait_for_build_job(gh_bin, repo_root, run_id, args.no_wait)
        download_unsigned_apk(gh_bin, repo_root, run_id, out_dir, args.retries)
    elif not args.skip_sign and not unsigned_apk.is_file():
        raise ReleaseError(f"--skip-download set, but {unsigned_apk} does not exist.")

    if not args.skip_sign:
        assert keystore is not None
        sign_and_verify_apk(apksigner, tool_env, unsigned_apk, signed_apk, keystore, args.alias)
    else:
        verify_apk(apksigner, tool_env, signed_apk)

    if not args.skip_upload:
        assert gh_bin is not None
        publish_release(gh_bin, repo_root, tag, tag_version, signed_apk, args.notes, args.notes_file)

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
