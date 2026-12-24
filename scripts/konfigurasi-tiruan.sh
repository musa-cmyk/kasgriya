#!/usr/bin/env bash
# Konfigurasi Firebase palsu untuk build cabang dan emulator. Tidak terhubung ke proyek sungguhan.
set -eu
cat > "$(cd "$(dirname "$0")/.." && pwd)/android/app/google-services.json" <<'J'
{
  "project_info": { "project_number": "100000000000", "project_id": "demo-kas", "storage_bucket": "demo-kas.appspot.com" },
  "client": [{
    "client_info": { "mobilesdk_app_id": "1:100000000000:android:aaaaaaaaaaaaaaaa", "android_client_info": { "package_name": "com.musacmyk.kasgriya" } },
    "oauth_client": [], "api_key": [{ "current_key": "kunci-tiruan" }],
    "services": { "appinvite_service": { "other_platform_oauth_client": [] } }
  }],
  "configuration_version": "1"
}
J
