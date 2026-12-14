# Drynks

## Report

See [REPORT.md](REPORT.md) for the application purpose, features, system architecture, MVVM diagrams, database models, mobile constraints, failure handling, and critical discussion.

## Run the Android app

1. Open this project in Android Studio and let Gradle sync finish.
2. Start an Android emulator (API 29 or newer) or connect a device.
3. Select the `app` run configuration and click **Run**.

The app connects to its backend at `10.0.2.2` on ports `8081`–`8083`, so use an emulator when running the backend locally.

## Run the backend

Install Docker Desktop and start it. In PowerShell, from the project root:

```powershell
Copy-Item .env.example .env
```

Edit `.env` and replace the example credentials/secrets with local values, then start the services:

```powershell
docker compose up --build
```

The backend services are available on ports `8081` (users), `8082` (drinks), and `8083` (interactions). Leave Docker Compose running while using the app. Stop the services with `Ctrl+C` or run `docker compose down` in another terminal.


## Test the endpoint

You can use swagger to test the endpoint as long as the backend is running 

http://localhost:8081/swagger-ui/index.html