# Mirror sources

## Current network observation

Measured on 2026-12-14 from the current development host:

- Public IP region: Taipei, Taiwan (`TW`), ASN `AS401443 WAP.AC LLC`.
- Alpine SHA256 is identical on every tested mirror:
  `d5b86450b26f7c28fd3a9384615e5b7054d1fb16addcabd8444478598dfb7672`
- Observed HEAD latency:
  - Aliyun: 152 ms
  - Nanjing University: 196 ms
  - Huawei Cloud: 201 ms
  - Tencent Cloud: 305 ms
  - Tsinghua TUNA: 304 ms
  - BFSU: 427 ms
  - SUSTech: 4180 ms
- USTC returned 403; Jilin University path returned 404.
- Termux package index path works on Tsinghua, Huawei and Tencent mirrors; the Aliyun path tested 404.

## Default preference

Per user preference, the default order is:

1. Tsinghua TUNA
2. Aliyun
3. Tencent Cloud
4. Huawei Cloud
5. Regional fallback
6. Official upstream

Latency may favor Aliyun on the current host, but the product default keeps Tsinghua first.

## Regional recommendations

| Region | Alpine / generic OSS | Termux packages | Notes |
|---|---|---|---|
| Mainland China | Tsinghua, Aliyun, Tencent, Huawei, Nanjing University, BFSU | Tsinghua, Tencent, Huawei | USTC may block automated HEAD or directory listing |
| Taiwan / Hong Kong / Macau | Tsinghua, Aliyun, Tencent, official upstream | Tsinghua, Tencent, official Termux | Current host belongs here |
| Japan / Korea / Southeast Asia | Official upstream, Tsinghua, Aliyun | Official Termux, Tsinghua | Choose by measured latency |
| North America | Official upstream, Cloudflare-fronted mirrors if available | Official Termux | Avoid China-mainland mirrors unless latency test wins |
| Europe | Official upstream, regional university mirrors | Official Termux | Avoid hard-coded China mirrors |
| Unknown region | Tsinghua, Aliyun, official upstream | Tsinghua, official Termux | Always verify SHA256 |

## Integrity rules

- Every mirror is untrusted until the artifact hash matches a pinned value.
- Alpine minirootfs `3.25.0-aarch64` pinned SHA256:
  `d5b86450b26f7c28fd3a9384615e5b7054d1fb16addcabd8444478598dfb7672`
- PRoot source and talloc source must be pinned by git commit or SHA256 before vendoring.
- Mirrors are sources, not trust anchors.

## Runtime selection policy

1. Use the user-selected source if it is valid.
2. Otherwise use the region-recommended order.
3. Probe candidates in parallel with short timeouts.
4. Verify hash before accepting a response.
5. Cache only verified artifacts.
6. On failure, rotate to the next source without changing the pinned hash.
