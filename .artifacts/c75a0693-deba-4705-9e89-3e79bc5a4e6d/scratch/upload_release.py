import os
import urllib.request
import json
import urllib.parse

token = os.environ.get("GITHUB_TOKEN", "")
repo = "drezvolx/Trackify"
tag = "v1.3.1"
apk_path = "app/build/outputs/apk/release/Trackify-v1.3.1-release.apk"
target_apk_name = "Trackify-v1.3.1-release.apk"

notes_path = "C:/MYSTUDIO/Projects/Trackify/.artifacts/c75a0693-deba-4705-9e89-3e79bc5a4e6d/scratch/release_notes.md"
with open(notes_path, "r", encoding="utf-8") as f:
    release_body = f.read()

print("1. Updating GitHub release notes...")
release_url = f"https://api.github.com/repos/{repo}/releases/tags/{tag}"

get_req = urllib.request.Request(release_url, headers={
    "Authorization": f"Bearer {token}",
    "Accept": "application/vnd.github+json",
    "User-Agent": "Trackify-Release-Script"
})

try:
    with urllib.request.urlopen(get_req) as resp:
        res_data = json.loads(resp.read().decode("utf-8"))
        release_id = res_data["id"]
        upload_url_template = res_data["upload_url"]
        assets = res_data.get("assets", [])
        print(f"Found release ID: {release_id}")

        patch_url = f"https://api.github.com/repos/{repo}/releases/{release_id}"
        patch_data = json.dumps({
            "name": "Trackify v1.3.1",
            "body": release_body,
            "draft": False,
            "prerelease": False
        }).encode("utf-8")
        patch_req = urllib.request.Request(patch_url, data=patch_data, headers={
            "Authorization": f"Bearer {token}",
            "Accept": "application/vnd.github+json",
            "Content-Type": "application/json",
            "User-Agent": "Trackify-Release-Script"
        }, method="PATCH")
        with urllib.request.urlopen(patch_req) as patch_resp:
            print("Release notes updated successfully!")

        for asset in assets:
            asset_id = asset["id"]
            print(f"Deleting asset {asset['name']} (ID {asset_id})...")
            del_req = urllib.request.Request(f"https://api.github.com/repos/{repo}/releases/assets/{asset_id}", headers={
                "Authorization": f"Bearer {token}",
                "Accept": "application/vnd.github+json",
                "User-Agent": "Trackify-Release-Script"
            }, method="DELETE")
            try:
                urllib.request.urlopen(del_req)
                print("Asset deleted.")
            except Exception as de:
                print(f"Could not delete asset: {de}")
except Exception as e:
    print(f"Error updating release: {e}")
    exit(1)

base_upload_url = upload_url_template.split("{")[0]
final_upload_url = f"{base_upload_url}?name={urllib.parse.quote(target_apk_name)}"

print(f"2. Uploading {target_apk_name} to {final_upload_url}...")
file_size = os.path.getsize(apk_path)
with open(apk_path, "rb") as f:
    apk_bytes = f.read()

upload_req = urllib.request.Request(final_upload_url, data=apk_bytes, headers={
    "Authorization": f"Bearer {token}",
    "Accept": "application/vnd.github+json",
    "Content-Type": "application/vnd.android.package-archive",
    "Content-Length": str(file_size),
    "User-Agent": "Trackify-Release-Script"
}, method="POST")

with urllib.request.urlopen(upload_req) as resp:
    upload_res = json.loads(resp.read().decode("utf-8"))
    print(f"APK uploaded successfully as '{target_apk_name}'! Asset URL: {upload_res.get('browser_download_url')}")
