# Sonora Secret Mixtape (Vercel Backend)

Minimal zero-dependency Vercel backend + web editor for remotely updating Sonora's Secret Mixtape tracks without releasing an app update.

## Setup on Vercel

1. Deploy the `backend/secret-mixtape` folder to Vercel (`vercel --cwd backend/secret-mixtape`, or set **Root Directory** to `backend/secret-mixtape` in Vercel dashboard).
2. In your Vercel project, connect a **Redis / Upstash KV** database from the Marketplace (adds `KV_REST_API_URL` & `KV_REST_API_TOKEN`, or `UPSTASH_REDIS_REST_URL` & `UPSTASH_REDIS_REST_TOKEN`).
3. Add environment variable `ADMIN_SECRET` in **Vercel -> Settings -> Environment Variables** and redeploy.
4. Open `https://<your-project>.vercel.app/` in any browser, paste `ADMIN_SECRET`, add/reorder songs (YouTube Music URLs or 11-character video IDs), and click **Publish mixtape**.

## Wire into Sonora Android

Add your Vercel endpoint to `local.properties` (or pass `SECRET_MIXTAPE_URL` in your environment):

```properties
SECRET_MIXTAPE_URL=https://<your-project>.vercel.app/api/mixtape
```

When `SECRET_MIXTAPE_URL` is blank or unreachable offline, Sonora automatically falls back to its built-in mixtape tracks.
