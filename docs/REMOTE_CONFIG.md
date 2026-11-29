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
4. The Android app fetches at startup and falls back to its last valid cached configuration if the request fails.

## Important limitation

Remote configuration currently affects only presentation options already implemented in the APK. It cannot deliver new code/features, change market-data parsers, or instantly push to a running app; it is read at startup.
