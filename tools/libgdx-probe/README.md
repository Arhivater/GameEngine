# Проба libGDX для «Переправы»

Изолированный стенд, не меняет `build.py`, CI, код игры или Windows ZIP. Зафиксированы [libGDX 1.14.2](https://libgdx.com/news/2026/05/gdx-1-14-1) и её штатный desktop backend LWJGL 3.3.3. Maven и Gradle устанавливать не нужно: нужны Python 3 и, для запуска стенда, JDK 21.

Из корня репозитория подготовить библиотеки для Windows x64, в том числе из Linux:

```sh
python3 tools/libgdx-probe/prepare.py --target windows-x64
```

Команда сохраняет 18 JAR из Maven Central в `tools/libgdx-probe/build/windows-x64/lib/`. Проверяет размер и SHA-256 по `dependencies.json`; исправный кэш повторно не скачивает. `--offline` запрещает загрузку и только проверяет кэш. В Git бинарников нет. Не копируйте весь кэш в игровой ZIP: набор и лицензии упакованных зависимостей нужно проверить при интеграции.

На Windows x64 команда ниже дополнительно запускает GLFW/OpenGL, рисует один кадр из самостоятельно созданного атласа через `SpriteBatch` и завершает процесс. Звук отключён. На Linux x64 используйте `--target linux-x64` и запустите в графической сессии.

```sh
python3 tools/libgdx-probe/prepare.py --target windows-x64 --smoke
```

Для среды без дисплея: `python3 tools/libgdx-probe/prepare.py --target linux-x64 --smoke-headless`. Проверяет загрузку нативной части libGDX, но не OpenGL и не скорость рендера. При подготовке стенда комплект Windows и Linux прошёл сверку SHA-256, загрузка нативной части подтверждена на Linux. Графический запуск на Windows ещё не проверен.

Если визуальный прототип нужен после проверки стычки, сохраняйте Swing/Java2D как запасной рендер и сравнивайте одну сцену на двух вариантах. Для распространяемой сборки соблюдайте [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0.html#redistribution), сохраняйте уведомления и лицензионные файлы всех реально упакованных компонентов.
