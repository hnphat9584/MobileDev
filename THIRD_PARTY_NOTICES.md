# Third-party notices

This app bundles or depends on the following third-party software and assets. No Apple fonts (SF Pro) or Apple icons (SF Symbols) are used.

## Libraries (Gradle dependencies, not vendored)

| Component | Version | License |
|---|---|---|
| Material Components for Android (`com.google.android.material:material`) | 1.14.0 | Apache License 2.0 |
| AndroidX Activity, AppCompat, Lifecycle, CustomView, DynamicAnimation | see `app/build.gradle.kts` | Apache License 2.0 |

Test-only dependencies (JUnit, AndroidX Test, Espresso, Robolectric, Roborazzi) are not shipped in the APK. Their licenses are Eclipse Public License 1.0 (JUnit 4) and Apache License 2.0 (the others).

Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0

## Font: Geist

- Files: `app/src/main/res/font/geist_regular.ttf`, `geist_medium.ttf`, `geist_semibold.ttf`
- Source: https://github.com/vercel/geist-font, release v1.9.2
- License: SIL Open Font License, Version 1.1
- Full license text: `app/src/main/assets/licenses/Geist-OFL.txt`

Copyright 2024 The Geist Project Authors (https://github.com/vercel/geist-font)

## Icons: Lucide

- Files:
  - `app/src/main/res/drawable/ic_lucide_*.xml`, converted from SVG to VectorDrawable with stroke width 1.5.
  - Path data in `app/src/main/java/com/example/cinemamap/ui/LucidePaths.kt` (check, x, lock, crown).
- Source: https://github.com/lucide-icons/lucide (https://lucide.dev)
- License: ISC License. Some icons derive from Feather and are also covered by the MIT License. The icons used here that come from Feather are check, chevron-left, circle-minus (Feather "minus-circle"), info, lock, minus, plus and x.

```text
ISC License

Copyright (c) 2026 Lucide Icons and Contributors

Permission to use, copy, modify, and/or distribute this software for any
purpose with or without fee is hereby granted, provided that the above
copyright notice and this permission notice appear in all copies.

THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES
WITH REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF
MERCHANTABILITY AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR
ANY SPECIAL, DIRECT, INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES
WHATSOEVER RESULTING FROM LOSS OF USE, DATA OR PROFITS, WHETHER IN AN
ACTION OF CONTRACT, NEGLIGENCE OR OTHER TORTIOUS ACTION, ARISING OUT OF
OR IN CONNECTION WITH THE USE OR PERFORMANCE OF THIS SOFTWARE.
```

```text
The MIT License (MIT) (for the icons derived from Feather)

Copyright (c) 2013-present Cole Bemis

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
