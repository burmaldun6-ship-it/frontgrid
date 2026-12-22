# Одновременное движение и огонь: Android 7 / эмулятор

Это отдельный сценарий проверки APK, не часть приложения. В выделенном ландшафтном Android Emulator 640×360 выполняет обычный ввод: выбирает AWP из каталога, включает прицел, удерживает перемещение одним пальцем и касается огня вторым. Он не меняет модель разброса и не читает игровую память. Android показывает боезапас и ретикулу на нативных кадрах. Для проверки направления выстрела и попаданий используйте тесты симуляции отдельно.

Понадобятся JDK, SDK platform 35 и build-tools 35, adb и Python Pillow. Последовательность ниже рассчитана **только** на принадлежащий вам отдельный Android 7 / API 24 тестовый эмулятор; не направляйте её на свой основной телефон. Установите нужный APK заранее и заполните SERIAL из списка AVD. Драйвер проверяет версию, тип устройства и SHA-256 установленного пакета до ввода. Проверяйте, что эмулятор свободен для этой игры; параллельный ввод меняет результат.

```sh
SERIAL=emulator-5554
APK=/путь/к/Frontgrid-0.6.0.apk
TMP=$(mktemp -d)
ANDROID="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
BT="$ANDROID_SDK_ROOT/build-tools/35.0.0"
mkdir -p "$TMP/dex"
javac -source 8 -target 8 -cp "$ANDROID" -d "$TMP" tests/emulator-aim/TwoFinger.java
"$BT/d8" --min-api 24 --lib "$ANDROID" --output "$TMP/dex" "$TMP/TwoFinger.class"
(cd "$TMP/dex" && zip -q -0 "$TMP/twofinger.jar" classes.dex)
adb -s "$SERIAL" push "$TMP/twofinger.jar" /data/local/tmp/frontgrid-twofinger.jar
python3 tests/emulator-aim/native_aim.py tests/adb-smoke.py "$APK" --serial "$SERIAL" --out "$TMP/frames"
python3 tests/emulator-aim/reticle_pixels.py "$TMP/frames"
```

Проверьте изображения глазами: в неподвижном ADS риски у центра, при совместном касании после начала движения разошлись, после выпуска и остановки сужаются. Боезапас должен уменьшиться на один. Консольный поиск рисок оценивает контраст пикселей и может ничего не найти на отдельном ракурсе; он не подменяет визуальную проверку. На Android API 24 драйвер нормализует портретный вывод захвата против часовой стрелки. После теста вспомогательный JAR можно убрать командой `adb -s "$SERIAL" shell rm /data/local/tmp/frontgrid-twofinger.jar`. Скрипт не устанавливает APK и не удаляет игру.
