name: Build APK
on:
  push:
    branches: [ main, master ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'
      - name: Build debug and release APK
        run: gradle assembleDebug assembleRelease --no-daemon --stacktrace
      - name: Rename APK
        run: |
          mkdir -p out
          cp app/build/outputs/apk/release/*.apk out/Slova.apk
          cp app/build/outputs/apk/debug/*.apk out/Slova-test.apk
      - name: Upload debug APK
        uses: actions/upload-artifact@v4
        with:
          name: Slova-test
          path: out/Slova-test.apk
      - name: Upload release APK (fast, use this one)
        uses: actions/upload-artifact@v4
        with:
          name: Slova
          path: out/Slova.apk
