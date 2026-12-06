# Amro49

Private wrapper project for the GPL-3 Osintgram web application.

## Layout

- `server/`: upstream Osintgram source.
- `android/`: native Android client. It sends HTTPS JSON requests directly to the Osintgram API; it does not embed or open the web page.
- `.github/workflows/android.yml`: builds a debug APK on GitHub Actions and stores it as a workflow artifact.

## Run the server

```bash
cd server
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn src.web.app:app --host 0.0.0.0 --port 8000
```

Put an HTTPS reverse proxy and authentication in front of it before using it from the Internet. Do not commit API keys or Instagram credentials.

## Build the APK

Open **Actions → Build Android APK → Run workflow**. Download `amro49-debug-apk` from the completed run. On first launch, enter the HTTPS server URL, an optional public username, and an analysis question. The app calls `/api/query` directly.

The Android wrapper and the Osintgram source are distributed under the applicable licenses. See `server/LICENSE`.
