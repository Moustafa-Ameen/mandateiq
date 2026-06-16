# Deploying MandateIQ For A LinkedIn Demo

This project runs a Spring Boot app and PostgreSQL database, so it needs a real backend host. Do not use Netlify or GitHub Pages for the live app because those are mainly for static frontend sites.

## Best Beginner Option: Railway

Railway is a good fit because it can deploy the Dockerfile and add PostgreSQL in the same project.

### 1. Put The Project On GitHub

1. Create a GitHub account if you do not already have one.
2. Create a new repository named `mandateiq`.
3. Upload this whole project folder to that repository.
4. Do not upload real passwords or secrets.

### 2. Create The Railway Project

1. Go to `https://railway.app`.
2. Sign in with GitHub.
3. Click **New Project**.
4. Choose **Deploy from GitHub repo**.
5. Select `mandateiq`.
6. Railway should detect the Dockerfile.

### 3. Add PostgreSQL

1. Inside the Railway project, click **New**.
2. Choose **Database**.
3. Choose **PostgreSQL**.

### 4. Set App Variables

In the Spring Boot app service, add these variables:

```text
DB_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
DB_USERNAME=${{Postgres.PGUSER}}
DB_PASSWORD=${{Postgres.PGPASSWORD}}
JWT_SECRET=replace-with-a-long-random-secret-for-the-demo
JWT_EXPIRATION_MINUTES=120
```

The app already supports Railway's `PORT` variable.

### 5. Generate The Public Link

1. Open the app service in Railway.
2. Go to **Settings**.
3. Under networking/domain settings, generate a public domain.
4. Open:

```text
https://your-railway-url/dashboard/
```

Also useful:

```text
https://your-railway-url/swagger-ui.html
```

### 6. LinkedIn Safety Note

This is a portfolio demo, not a production financial system. Do not enter real client data. Use mock clients only.

## Backup Options

- Render: also works for Dockerized Spring Boot plus managed PostgreSQL.
- Fly.io: good for Docker apps, but less beginner-friendly.
- AWS/GCP/Azure: powerful, but more setup than this project needs for a LinkedIn demo.
