# Разработка GameEngine

## Ветки

| Ветка | Для чего здесь нужна |
| --- | --- |
| [`main`](https://github.com/Arhivater/GameEngine/tree/main) | Ветка по умолчанию. На момент реорганизации её дерево содержит студенческую версию и ссылки на тестовые сборки; это не база для пересборки современной «Переправы». |
| [`codex/human-worker-25d`](https://github.com/Arhivater/GameEngine/tree/codex/human-worker-25d) | Рабочая игровая база этого снимка: Рабочий, подключённые Страж и Лучник, правки заставы и камеры. Зафиксированная версия для сравнения: [`453895f`](https://github.com/Arhivater/GameEngine/commit/453895f95800df10053e8c5bea95c7e3b82d39bf). |
| [`codex/mobile-unit-art`](https://github.com/Arhivater/GameEngine/tree/codex/mobile-unit-art) | Ветка работы Астры над мобильными юнитами. Её отчёт и прототипы не заменяют проверку модели, которая действительно рисуется в матче в вашей ветке. |
| [`codex/mobile-unit-art-hall-camera`](https://github.com/Arhivater/GameEngine/tree/codex/mobile-unit-art-hall-camera), [`codex/tesil-border-watch`](https://github.com/Arhivater/GameEngine/tree/codex/tesil-border-watch) | История интеграции заставы и камеры, предыдущие сборки кампании. Не переносить правки из них вслепую. |

Сверяйте `git status --short --branch`, `git log -1 --oneline` и изменения между нужными ветками. Для отдельной задачи создавайте новую ветку или worktree от подходящей игровой версии. Если GitHub открыл `main`, сначала выберите нужную ветку. Локальные изменения владельца и параллельную работу не перезаписывайте.

## Карта кода

В таблице имена Java-файлов относятся к [`src/main/java/GamePackage/`](../src/main/java/GamePackage/). Пакет сохраняет исходное имя `GamePackage`.

| Что меняется | С чего начать | Ближайшая проверка |
| --- | --- | --- |
| Запуск, меню, ввод, HUD | `Game`, `Controls`, `Hud`, `StatusPanel` | `InputProbe`, `CompactHudTest`, `WindowTest` |
| Камера, вид и геометрия рельефа | `Camera`, `View`, `Depth`, `Elevation` | `CameraTest`, `CameraInputProbe`, `ElevationTest` |
| Карта, маршруты, редактор | `Map`, `TerrainLayout`, `InitialMap`, `MapEditor`; [ресурсы](../src/main/resources/) | `TerrainCoreTest`, `GeneratedTerracesTest`, `MapEditorTest` |
| Матч, экономика, бой | `Mission`, `Frontier`, `Logistics`, `Battle`, `Rules`, `Technology`, `Skirmish` | `MissionTest`, `TechnologyTest`, `HumanTierTest` |
| Спрайты и анимации | `Sprites`, `Animation`, профильные `*Visual`, `*Pose` и `*Art`; [стандарт юнитов](unit-art-standard.md) | `CurrentHumanModelsTest`, тест конкретной модели и рендер полного цикла |
| Постройки, цвета, портреты | `TownHall`, `BuildingDamage`, `SideColors`, `TeamLivery`, `FactionLabels` | `TownHallEntranceTest`, `SideColorsTest`, `FactionLabelsTest` |
| Сохранения | `SaveGame` и состояние соответствующей подсистемы | `MissionTest`, `WindowTest` и совместимость затронутого слота |
| Сборка и упаковка | [`build.py`](../build.py), [`packaging/`](../packaging/), [проверка ZIP](../tools/check_windows_zip.py), [GitHub Actions](../.github/workflows/) | Локальная сборка, содержимое архива, отдельно запуск EXE |

Тесты и диагностические сцены находятся в [`src/test/java/GamePackage/`](../src/test/java/GamePackage/). `tools/libgdx-probe/` — изолированный эксперимент, **не зависимость движка**. `tools/footman-t1-review/` воспроизводит утверждённого Стража и остаётся инструментом проверки эталона, а не стандартным способом сборки игры. `archive/student-engine/` не сканируем для поиска текущей реализации.

## Сборка и проверки

- **Базовый прогон:** `python3 build.py` из корня с JDK 21 в PATH. Компилирует `src/main/java`, включает `src/main/resources`, компилирует тесты и прогоняет список из `build.py` с Java assertions. Сгенерированные файлы остаются в `build/`.
- **Интерфейс:** `python3 build.py --ui` в обычной графической сессии или под Xvfb. Запускает Swing-пробы, запись и чтение слота во временных профилях. Без дисплея обычный прогон не проверяет интерактивное окно.
- **Пакет Windows:** `python3 build.py --windows` в Linux с MinGW-w64 и binutils x86_64. Упаковка проверяет заранее зафиксированный архив Java. `python3 tools/check_windows_zip.py build/Tesiliset-Windows-x64.zip --require-class GamePackage.WorkerArt` проверяет состав, но не запускает Windows. Настоящий smoke-тест EXE выполняется отдельной задачей `windows` в [Actions](https://github.com/Arhivater/GameEngine/actions/workflows/worker-windows.yml), которая запускается на своей рабочей ветке.
- **Визуальная проверка:** версия для записи должна совпадать с проверенной. По графике осмотрите реальные игровые кадры, а не только тестовый стенд или портрет. Полный порядок в [стандартах](README.md#стандарты-графики).

Не коммитьте `build/`, IDE-кэш, JAR, ZIP, видео и снимки промежуточного прогона. Утверждённые эталоны и иллюстрации для документации оставляйте по существующим путям. Перед сдачей: `git diff --check`, список затронутых подсистем, SHA, команды и отдельно то, что не проверено. Не выдавайте проверку за ручную приёмку.
