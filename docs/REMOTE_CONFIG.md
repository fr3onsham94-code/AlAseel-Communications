# AlAseel Remote Settings (Supabase)

Project: `dthlgsygegtuisnnfhpa` (separate from ShamFlix)

## Read-only client integration

Android reads the single `main` row from `public.app_remote_config` via REST. The app contains only the publishable key. The database grants anonymous read access to this row; anonymous clients cannot insert, update, or delete settings.

## Supported configuration

Publish JSON to the `config` field of the `main` row. Omit fields to leave the app's local setting unchanged.

```json
{
  "branding": {
    "background_image_url": "https://your-host.example/image.png",
    "background_opacity": 22
  },
  "ticker": {
    "duration_seconds": 24,
    "height_dp": 46,
    "font_size_sp": 13,
    "direction": "من اليسار لليمين",
    "layout": "العلم ثم السعرين"
  },
  "appearance": {
    "background_opacity": 22,
    "card_border_width_dp": 1.5,
    "currency_card_height_dp": 60
  }
}
```

## Bounds and valid options in Android

- Ticker duration: 8–40 seconds.
- Ticker height: 36–70 dp.
- Ticker font size: 10–20 sp.
- Direction: `من اليسار لليمين` or `من اليمين لليسار`.
- Layout: `العلم ثم السعرين`, `السعرين ثم العلم`, or `سعر ثم العلم ثم سعر`.
- Background opacity: 0–100.
- Card border width: 0.5–4 dp.
- Currency card height: 30–90 dp.
- Background URL: HTTPS only (maximum 2048 chars).

## Publishing and security

1. Edit the JSON configuration for the `main` row in Supabase Dashboard > Table Editor > `app_remote_config`.
2. Increment `version` and update `updated_at` when publishing.
3. Never put a service-role or secret key in the Android app or this file. Publish through the Supabase dashboard using an authenticated administrator.
4. The Android app fetches at startup and every five minutes while open, and falls back to its last valid cached configuration if the request fails.

## Secure publishing endpoint

A protected Edge Function named `publish-app-config` is deployed at:

`https://dthlgsygegtuisnnfhpa.supabase.co/functions/v1/publish-app-config`

It requires a valid Supabase Auth user JWT and checks the trusted `app_metadata.role = "admin"` claim. It then updates the `main` row and increments the version automatically. The server-side service key is read only from the Supabase Edge Function environment; it is never included in Android or GitHub source code.

To authorize the administrator, create the admin account in Supabase Authentication, then set its trusted **App Metadata** to:

```json
{ "role": "admin" }
```

Do not put this role in User Metadata; users can edit that themselves. Do not enable public writes to the table.

The Android client now checks for new settings at startup and every five minutes while it remains open. An already-running app therefore picks up published supported settings without reinstalling. This is polling, not an instant push, and a closed app fetches the latest settings when next opened.

The publishing endpoint is deployed and protected, but the in-app admin screen has not yet been connected to Supabase Auth or this endpoint. Until that UI integration is completed, publish using the Supabase dashboard or an authenticated client that calls this endpoint.


## First administrator setup

The project currently has no Supabase Auth users, so the first administrator must be provisioned once:

1. Open Supabase Dashboard > Authentication > Users.
2. Choose **Add user**, enter the administrator's email and a strong password, and confirm the user.
3. In SQL Editor, replace the email below with that exact account email and run:

```sql
update auth.users
set raw_app_meta_data =
  coalesce(raw_app_meta_data, '{}'::jsonb) || '{"role":"admin"}'::jsonb
where email = 'ADMIN_EMAIL'
returning id, email;
```

4. Confirm the query returns exactly one user. Sign in from the Android Admin page with that email and password.
5. Use **نشر التحديثات الآن**. A successful response includes the new config version.

The role is stored in trusted app metadata, not user-editable user metadata. Never grant the admin role to an account you do not control. The app does not store the password; the access token is kept only in memory for the current app session.

## Important limitation

Remote configuration currently affects only presentation options already implemented in the APK. It cannot deliver new code/features, change market-data parsers, or instantly push to a running app; it is read at startup.

## Admin publishing location

Open the dedicated project's Table Editor:
https://supabase.com/dashboard/project/dthlgsygegtuisnnfhpa/editor

Select `public.app_remote_config`, then edit the row whose `id` is `main`:

- Replace the `config` cell with the JSON object above (or a partial object).
- Increase `version` by 1 for every publication.
- Set `updated_at` to the current timestamp.
- Save the row. The Android client reads the new values the next time it starts.

The in-app Admin screen saves supported presentation controls locally and can publish those controls after secure administrator sign-in. Product and repair records remain local and are not included in remote config. Do not enter database passwords, service-role keys, or secret API keys into the Android app.

## Current database state (2026-11-29)

The `main` row exists with `version = 1` and an empty `config = {}`. This is intentional: no remote presentation override is active yet, so existing device preferences remain unchanged.
