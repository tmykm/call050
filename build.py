"""Build and verify the APK using Android SDK 35 and a local signing key."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

PROJECT = Path(__file__).resolve().parent
PACKAGE = "jp.local.call050"
BUILD_TOOLS_VERSION = "35.0.1"


def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)


def java_tool(name):
    java_home = os.environ.get("JAVA_HOME")
    executable = name + (".exe" if os.name == "nt" else "")
    if java_home:
        return Path(java_home) / "bin" / executable
    found = shutil.which(executable)
    if not found:
        raise SystemExit(f"{name} が見つかりません。JDK を設定してください。")
    return found


def build(args):
    tools = args.sdk / "build-tools" / BUILD_TOOLS_VERSION
    platform = args.sdk / "platforms" / "android-35" / "android.jar"
    suffix = ".exe" if os.name == "nt" else ""
    aapt2 = tools / ("aapt2" + suffix)
    zipalign = tools / ("zipalign" + suffix)
    d8 = tools / "lib" / "d8.jar"
    apksigner = tools / "lib" / "apksigner.jar"
    for path in (platform, aapt2, zipalign, d8, apksigner):
        if not path.is_file():
            raise SystemExit(f"SDK ファイルが見つかりません。{path}")

    java = java_tool("java")
    compiler = [java, "-m", "jdk.compiler/com.sun.tools.javac.Main",
                "-source", "8", "-target", "8", "-Xlint:-options"]
    app = PROJECT / "app"
    sources = sorted((app / "java").rglob("*.java"))
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.key.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="call050-") as directory:
        work = Path(directory)
        classes = work / "classes"
        classes.mkdir()
        run(*compiler, "-encoding", "UTF-8", "-classpath", platform, "-d", classes, *sources)

        unit_classes = work / "number-rule-test"
        unit_classes.mkdir()
        run(*compiler, "-encoding", "UTF-8", "-d", unit_classes,
            app / "java" / "jp" / "local" / "call050" / "NumberRule.java",
            PROJECT / "tests" / "NumberRuleTest.java")
        run(java, "-cp", unit_classes, PACKAGE + ".NumberRuleTest")
        print("Number rule tests passed.", flush=True)

        dex_files = work / "dex"
        dex_files.mkdir()
        run(java, "-cp", d8, "com.android.tools.r8.D8", "--min-api", "29",
            "--lib", platform, "--release", "--output", dex_files,
            *sorted(classes.rglob("*.class")))

        resources = work / "resources.zip"
        unsigned = work / "unsigned.apk"
        run(aapt2, "compile", "--dir", app / "res", "-o", resources)
        run(aapt2, "link", "-I", platform, "--manifest", app / "AndroidManifest.xml",
            "-o", unsigned, resources)
        with zipfile.ZipFile(unsigned, "a", compression=zipfile.ZIP_DEFLATED) as apk:
            for dex in sorted(dex_files.glob("*.dex")):
                apk.write(dex, dex.name)

        aligned = work / "aligned.apk"
        run(zipalign, "-f", "4", unsigned, aligned)
        if not args.key.exists():
            run(java_tool("keytool"), "-genkeypair", "-keystore", args.key,
                "-storetype", "PKCS12", "-alias", "call050", "-keyalg", "RSA",
                "-keysize", "3072", "-validity", "10000",
                "-dname", "CN=Call050 Local Build",
                "-storepass", "changeit", "-keypass", "changeit", "-noprompt")
            args.key.chmod(0o600)
        run(java, "-jar", apksigner, "sign", "--ks", args.key,
            "--ks-key-alias", "call050", "--ks-pass", "pass:changeit",
            "--v4-signing-enabled", "false", "--out", args.output, aligned)

    run(zipalign, "-c", "4", args.output)
    run(java, "-jar", apksigner, "verify", "--verbose", args.output)
    permissions = subprocess.check_output(
        [str(aapt2), "dump", "permissions", str(args.output)], text=True)
    if permissions.strip().splitlines() != ["package: " + PACKAGE]:
        raise SystemExit("想定外のAPK権限が出力されました。\n" + permissions)
    print(permissions.strip(), "— no requested permissions", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    default_sdk = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
    parser.add_argument("--sdk", type=Path, default=default_sdk, required=not default_sdk)
    parser.add_argument("--output", type=Path, default=PROJECT / "dist" / "call050.apk")
    parser.add_argument("--key", type=Path, default=PROJECT / "dist" / "call050-local.p12")
    build(parser.parse_args())


if __name__ == "__main__":
    main()
