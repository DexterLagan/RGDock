# Third-party notices

RG Dock is an independent project, not affiliated with Anbernic, Xreal, Shizuku or the listed library authors.

- **LibADB Android 3.1.1**, Muntashir Al-Islam. Used under Apache-2.0 (project is dual GPL-3.0-or-later / Apache-2.0). https://github.com/MuntashirAkon/libadb-android/tree/3.1.1 . License: `third-party/libadb-LICENSE.txt`.
- **SPAKE2 Java / Android 2.2.1**, Muntashir Al-Islam. LGPL-3.0. Exact source archive: `third-party/spake2-java-2.2.1.tar.gz`. Its native submodule `spake2-c` is pinned at `0d15933e5ba3e662cb01245a7ac0dc9fca3eac31`; matching source is `third-party/spake2-c-source.tar.gz`. LGPL and incorporated GPL text are included. To reconstruct the library source, extract both archives and place the native source contents at `android/src/main/cpp/spake2-c` in the Java tree, then follow its Gradle/CMake build. Repository: https://github.com/MuntashirAkon/spake2-java/tree/2.2.1 . Native source retains the notices in that archive, including BoringSSL-derived files where applicable. The library is unmodified in this APK.
- **Conscrypt Android 2.5.3**, The Android Open Source Project. Apache-2.0, plus third-party BoringSSL notices. https://github.com/google/conscrypt/tree/2.5.3 . License and NOTICE are bundled. This APK uses the ARM64 native library supplied by the release artifact.
- **Bouncy Castle 1.81** (`bcprov`, `bcpkix`, `bcutil`, jdk15to18), The Legion of the Bouncy Castle Inc. MIT. https://github.com/bcgit/bc-java/tree/r1rv81 . License HTML is bundled.
- **AndroidX annotations / collection**, The Android Open Source Project. Apache-2.0. Used transitively by LibADB Android; release dependency versions are recorded in the source dependency report.
- **scrcpy**, Genymobile. Apache-2.0. Android 14 display-control loading approach adapted from https://github.com/Genymobile/scrcpy/blob/master/server/src/main/java/com/genymobile/scrcpy/wrappers/DisplayControl.java . Copyright Genymobile; license: Apache-2.0. No scrcpy binary is bundled.

The app can be rebuilt and re-signed with a recipient's key. It does not check its own signing certificate or restrict replacement of the LGPL library. Public source distribution excludes device authorization keys and the original APK distributor's private signing key.
