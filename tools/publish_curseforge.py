"""Submit one verified GitHub release; upload and verification adapted from AtomChat."""
import argparse
from hashlib import file_digest
import json
import os
from pathlib import Path
import re
import subprocess
from tempfile import TemporaryDirectory
from urllib.request import Request, urlopen
from urllib.error import HTTPError

from release import MINECRAFT, english, verify

PROJECT = 1896412
REPO = 'NoWordz/Human-Verification-Mod'
REQUIRED_PROJECTS = {"atomlib": 1790947, "fabric-api": 306612}
AUTHOR_API = "https://minecraft.curseforge.com/api"
PUBLIC_SITE = "https://www.curseforge.com"
PUBLIC_API = f"{PUBLIC_SITE}/api/v1/mods"


def version_ids(names, types, versions):
    categories = {item["id"]: item["slug"] for item in types}
    minecraft, _, *environment = names
    minecraft_type = "minecraft-" + "-".join(minecraft.split(".")[:2])
    slugs = [minecraft_type, "modloader", *("environment" for _ in environment)]
    ids = []
    for name, slug in zip(names, slugs, strict=True):
        matches = [item["id"] for item in versions
                   if item["name"] == name and categories.get(item["gameVersionTypeID"]) == slug]
        if len(matches) != 1:
            raise ValueError(f"CurseForge version category {slug!r} has no unique match for {name!r}")
        ids.append(matches[0])
    return ids


def fetch_json(url, token=None, *, user_agent="HumanVerification-CurseForge-Publisher/1.0"):
    request = Request(url, headers={"User-Agent": user_agent})
    if token:
        request.add_unredirected_header("X-Api-Token", token)
    with urlopen(request, timeout=30) as response:
        return json.load(response)


def public_files(project):
    page = 0
    seen = 0
    while True:
        response = fetch_json(f"{PUBLIC_API}/{project}/files?pageIndex={page}&pageSize=50")
        records = response["data"]
        yield from records
        page += 1
        seen += len(records)
        if not records or seen >= response["pagination"]["totalCount"]:
            return


def check_public_file(project, path, digest, payload, record, *, check_bytes):
    if (record["fileName"] != path.name or record["displayName"] != payload["displayName"]
            or record["releaseType"] != 1
            or not set(payload["gameVersionNames"]).issubset(record["gameVersions"])):
        raise ValueError(f"CurseForge file {record['id']} has different metadata for {path.name}")
    relation_url = f"{PUBLIC_API}/{project}/files/{record['id']}/dependencies"
    relations = fetch_json(relation_url)["data"]
    required = {entry["id"] for entry in relations if entry["type"] == "RequiredDependency"}
    expected = {entry["projectID"] for entry in payload["relations"]["projects"]}
    if expected != required:
        raise ValueError(f"CurseForge file {record['id']} has different required dependencies for {path.name}")
    if check_bytes:
        url = f"{PUBLIC_API}/{project}/files/{record['id']}/download"
        with urlopen(url, timeout=60) as response:
            existing_digest = file_digest(response, "sha256").hexdigest()
        if digest != existing_digest:
            raise ValueError(f"CurseForge file {record['id']} has different bytes for {path.name}")


class UploadRejected(ValueError):
    """The server returned a client error before accepting the file."""


def upload(project, path, payload, token):
    # Keep the credential out of process arguments and restrict the POST to the author endpoint.
    curl_config = f"header = {json.dumps('X-Api-Token: ' + token)}\n"
    metadata_file = path.parent / "curseforge-metadata.json"
    metadata_file.write_text(json.dumps(payload, separators=(",", ":")), encoding="utf-8")
    result = subprocess.run([
        "curl", "--silent", "--show-error", "--max-time", "240",
        "--config", "-", "--write-out", "\n%{http_code}",
        "--form", f'metadata=<"{metadata_file}";type=application/json',
        "--form", f'file=@"{path}";type=application/java-archive',
        f"{AUTHOR_API}/projects/{project}/upload-file",
    ], input=curl_config, encoding="utf-8", capture_output=True, check=False)
    if result.returncode:
        raise ValueError(f"Upload result unknown for {path.name}. Check CurseForge before retrying (curl {result.returncode})")
    body, _, status = result.stdout.rpartition("\n")
    try:
        data = json.loads(body)
    except json.JSONDecodeError:
        data = {}
    if status not in {"200", "201"} or not isinstance(data, dict) or not isinstance(data.get("id"), int):
        error = data.get("errorMessage", "") if isinstance(data, dict) else ""
        message = f"CurseForge upload failed for {path.name} (HTTP {status}) {error}"
        if status.isdigit() and 400 <= int(status) < 500:
            raise UploadRejected(message.replace(token, "[redacted]"))
        raise ValueError((message + ". Check the upload status before retrying.").replace(token, "[redacted]"))
    return data["id"]


def report(message):
    print(message, flush=True)
    if summary := os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(summary, "a", encoding="utf-8") as output:
            print(message, file=output)


def save_receipt(receipt, submitted):
    if receipt:
        update = receipt.with_suffix(".tmp")
        update.write_text(json.dumps(submitted, indent=2) + "\n", encoding="utf-8")
        update.replace(receipt)


def plan(tag, directory, minecraft):
    if not re.fullmatch(r'v[0-9]+\.[0-9]+\.[0-9]+', tag):
        raise ValueError('CurseForge requires a stable release tag')
    release = json.loads(subprocess.check_output([
        'gh', 'release', 'view', tag, '-R', REPO, '--json', 'assets,body,isDraft,isPrerelease,tagName']))
    if release['isDraft'] or release['isPrerelease'] or release['tagName'] != tag:
        raise ValueError('Expected a published stable GitHub release')
    name = f'Human-Verification-Fabric-{minecraft}-{tag}.jar'
    asset, = [a for a in release['assets'] if a['name'] == name]
    subprocess.run(['gh', 'release', 'download', tag, '-R', REPO, '-p', name, '-D', str(directory)], check=True)
    path = directory / name
    with path.open('rb') as stream:
        digest = file_digest(stream, 'sha256').hexdigest()
    if asset['digest'] != 'sha256:' + digest:
        raise ValueError('GitHub Release digest mismatch')
    verify(path, tag[1:], minecraft)
    payload = {'displayName': 'Fabric-' + tag, 'releaseType': 'release',
               'gameVersionNames': [minecraft, 'Fabric', 'Client'], 'changelogType': 'markdown',
               'changelog': english(release['body']), 'relations': {'projects': [
                   {'slug': slug, 'projectID': pid, 'type': 'requiredDependency'}
                   for slug, pid in REQUIRED_PROJECTS.items()]}}
    report(f'{PROJECT} / {name} / {digest}')
    print(json.dumps(payload, indent=2))
    return path, digest, payload


def prepare(path, digest, receipt, pending):
    previous = json.loads(receipt.read_text('utf8')) if receipt.exists() else {}
    key = f'{PROJECT}/{path.name}'
    if previous and previous[key]['sha256'] != digest:
        raise ValueError('GitHub release changed since the previous attempt')
    pending.parent.mkdir(exist_ok=True)
    save_receipt(pending, previous or {key: {'id': None, 'sha256': digest}})


def publish(path, digest, payload, receipt):
    token = os.environ.get('CURSEFORGE_UPLOAD_TOKEN')
    if not token:
        raise ValueError('Missing CURSEFORGE_UPLOAD_TOKEN')
    key = f'{PROJECT}/{path.name}'
    previous = json.loads(receipt.read_text('utf8')) if receipt.exists() else {}
    record = next((r for r in public_files(PROJECT) if r['fileName'] == path.name), None)
    if record:
        check_public_file(PROJECT, path, digest, payload, record, check_bytes=True)
        save_receipt(receipt, {key: {'id': record['id'], 'sha256': digest}})
        report(f"Public and verified: {record['id']}")
        return
    if previous:
        entry = previous[key]
        if entry['sha256'] != digest or not entry['id']:
            raise ValueError('Changed asset or unknown upload outcome. Check the author dashboard before retrying.')
        file_id = entry['id']
    else:
        body = payload.copy()
        body['gameVersions'] = version_ids(body.pop('gameVersionNames'),
                                          fetch_json(f'{AUTHOR_API}/game/version-types', token),
                                          fetch_json(f'{AUTHOR_API}/game/versions', token))
        entry = {'id': None, 'sha256': digest}
        save_receipt(receipt, {key: entry})
        try:
            file_id = upload(PROJECT, path, body, token)
        except UploadRejected:
            save_receipt(receipt, {})
            raise
        entry['id'] = file_id
        save_receipt(receipt, {key: entry})
    report(f'Submitted: {file_id}')
    try:
        record = fetch_json(f'{PUBLIC_API}/{PROJECT}/files/{file_id}')['data']
    except HTTPError as error:
        if error.code != 404:
            raise
        record = None
    if record:
        check_public_file(PROJECT, path, digest, payload, record, check_bytes=True)
        report(f'Public and verified: {file_id}')
    else:
        report(f'Awaiting public visibility: {file_id}')


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument('tag')
    parser.add_argument('--minecraft', choices=MINECRAFT, required=True)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument('--publish', action='store_true')
    mode.add_argument('--prepare', action='store_true')
    args = parser.parse_args(argv)
    receipt = Path('receipt.json')
    # A failed preflight is retryable. A runner interruption leaves the remote pending record.
    if args.publish and not receipt.exists():
        save_receipt(receipt, {})
    with TemporaryDirectory() as tmp:
        submission = plan(args.tag, Path(tmp), args.minecraft)
        pending = Path('pending/receipt.json')
        path, digest, _ = submission
        if args.prepare:
            prepare(path, digest, receipt, pending)
        if args.publish:
            if json.loads(pending.read_text('utf8'))[f'{PROJECT}/{path.name}']['sha256'] != digest:
                raise ValueError('GitHub asset changed after preparation')
            publish(*submission, receipt)


if __name__ == '__main__':
    main()
