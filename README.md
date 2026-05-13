# AI Code Studio

A clean Android + backend starter for a Cursor-style coding assistant.

## What this repo includes
- Android app in Kotlin + Jetpack Compose
- SAF workspace picker so the app only works inside the selected folder
- Backend API in Node.js for Groq and MongoDB
- GitHub Actions workflow for APK build
- Workspace-friendly structure for creating, editing, and deleting code files

## Important
Do not put API keys in the app source code. Put them in the backend `.env` file.

## Backend
```bash
cd backend
cp .env.example .env
npm install
npm run dev
```

## Android
Open the root project in Android Studio, or build in GitHub Actions.

Set the backend URL in `app/build.gradle.kts` if your backend is not running on `http://10.0.2.2:3000`.

## Project flow
1. User selects a workspace folder.
2. App sends a prompt to the backend.
3. Backend returns structured files as JSON.
4. App writes the files inside the selected workspace.
5. App can preview or open the generated project.

## Current backend contract
`POST /api/generate`
```json
{
  "prompt": "create a landing page",
  "projectName": "landing-page",
  "stack": "web"
}
```

Response:
```json
{
  "projectName": "landing-page",
  "summary": "Short explanation",
  "files": {
    "index.html": "...",
    "style.css": "...",
    "app.js": "..."
  }
}
```
