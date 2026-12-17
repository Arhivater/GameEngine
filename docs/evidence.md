# Переправа · протокол проверки

[Статус по строкам ТЗ](audit.md) · [Что осталось и как принять](../TASKS.md)

## dd2494e · проекция и Люди Первого Королевства

[Windows x64 ZIP](https://github.com/Arhivater/GameEngine/actions/runs/49980995767/artifacts/17081699080) · [Протокол CI](https://github.com/Arhivater/GameEngine/actions/runs/49980995767) · [Галерея](kingdom/README.md)

SHA-256 архива из GitHub Actions — `6e94136e876a027ce5555b613a63f8491f2d0e486bc1f8066e5b0c5fa82f41ca`. Локальная упаковка имеет собственную сумму `99644c999647a6d3b8a10b246dbf9b4903428337ee4e5b87e66fe1cb70b86e05`.

- KingdomTest.lives проверяет четыре состояния лица, восстановление при возврате здоровья, сохранение яда и корней, свободную клетку и сроки исчезновения останков при загрузке. KingdomTest.finishes сравнивает пять принудительно заданных поз каждого бойца, отключение, сокращение и прерывание ходьбой. Сценарий не оценивает выразительность движения.
- KingdomTest.buildings проверяет четыре поворота казармы с выходом нанятого лучника. KingdomTest.projection проверяет обратное преобразование с погрешностью до единицы мира на центрах клеток и центр мини-карты в двух слоях для 80 и 128.
- InputProbe.match запускает матч 128/1627 через меню. MissionTest проверяет два маршрута кампании. WindowTest проверяет работу двух сеансов со встроенной Java. Вручную партию не проходили.
- Отдельно локально загружены и пересохранены в памяти 32 снимка v5. Повторный запуск HumanScenes из локального game.jar воспроизвёл все три PNG после изменений побайтно. За 350 тактов сцены базы оба объекта прошли через все четыре значения Kingdom.cycle.
- Проверены локальный ZIP и скачанный в CI артефакт. На Windows проверены запуск Tesiliset.exe по пути с кириллицей, доступность окна, закрытие, сохранение и загрузка.

### Замеры FrameProbe на Windows

Размер карты, ширина окна, освещение, слой (0 — поверхность, 1 — подземелье), медиана и 95-й процентиль времени шага с программной отрисовкой в миллисекундах. Для каждой строки 200 замеров при движении камеры. Задержка вывода на монитор не учитывается.

```text
80 1366 day 0 median 20.2 p95 34.6 ms
80 1366 day 1 median 6.4 p95 10.4 ms
80 1366 night 0 median 18.0 p95 21.2 ms
80 1366 night 1 median 5.8 p95 6.1 ms
80 1920 day 0 median 26.6 p95 29.4 ms
80 1920 day 1 median 7.3 p95 7.8 ms
80 1920 night 0 median 26.3 p95 28.0 ms
80 1920 night 1 median 7.3 p95 7.7 ms
128 1366 day 0 median 18.4 p95 24.3 ms
128 1366 day 1 median 5.8 p95 8.7 ms
128 1366 night 0 median 17.6 p95 19.2 ms
128 1366 night 1 median 5.8 p95 6.1 ms
128 1920 day 0 median 25.8 p95 28.5 ms
128 1920 day 1 median 7.4 p95 7.7 ms
128 1920 night 0 median 25.7 p95 28.2 ms
128 1920 night 1 median 7.4 p95 7.8 ms
```

## f695a69 · оборона переходов и применение магии

[Сборка и проверки](https://github.com/Arhivater/GameEngine/actions/runs/49978932321) · [Windows x64 ZIP](https://github.com/Arhivater/GameEngine/actions/runs/49978932321/artifacts/17082091431)

SHA-256 скачиваемого архива — `5f8f4da9f65866d022d930336952cd2b98fd08d75ac2898165a28f87b0e3ec3e`. Локальный build.py создаёт отдельную упаковку с SHA-256 `17a48dfc6a7c951bc3c9aa3938639c424fddb59921ca53f084a1778b0b7dcf0f`.

- TacticsTest.returnTrip на 128×128, коды 1627, 1632 и 1642. Первый спуск и подъём заданы тестом. Башня появляется у входа и снимается сценарием. Далее ИИ сам возвращает охрану и проводит того же рабочего с волокушей за кристаллом. После уничтожения святилища и загрузки он строит новое и устанавливает кристалл ещё раз.
- TacticsTest.assault. При одинаковом старте за 70 тактов страж потерял 13 здоровья без защиты и 8 под защитой. TacticsTest.storm. После сохранения в момент подготовки бури замедлены 3 бойца в плотном строю и 1 при рассредоточении. Это отдельные примеры, не средние значения.
- EliteProbe отдельно на Linux. На карте 1627 каждая из трёх сторон успела нанять элиту. В тесте ускорена следующая атака, пополнены запасы и выставлена цель. Проверены приказ элите, начало применения способности и одинаковое продолжение после загрузки на 32 такта.
- InputProbe.rituals. На обоих разрешениях и для всех трёх сторон проверены пиксели заполнения шкалы на четверти и трёх четвертях подъёма. EditorProbe проверяет настоящий диалог выбора файла Swing с автоматическим подтверждением, отмену и повторный импорт. Физических действий игрока в этих тестах нет.

### Windows · движение камеры при бое

FrameProbe использует встроенную Java, программную отрисовку в BufferedImage и искусственное поддержание здоровья бойцов. На сочетание параметров приходится 8 кадров прогрева и 200 замеров шага с отрисовкой. Это время работы теста без задержки монитора. Первый столбец — размер поля, второй — ширина окна, 0 означает поверхность, 1 — подземелье.

```text
80 1366 day 0 median 13.0 p95 23.2 ms
80 1366 day 1 median 5.3 p95 9.3 ms
80 1366 night 0 median 10.0 p95 16.2 ms
80 1366 night 1 median 4.9 p95 8.3 ms
80 1920 day 0 median 14.9 p95 23.7 ms
80 1920 day 1 median 6.9 p95 10.4 ms
80 1920 night 0 median 14.3 p95 22.3 ms
80 1920 night 1 median 6.8 p95 10.0 ms
128 1366 day 0 median 9.6 p95 17.5 ms
128 1366 day 1 median 5.3 p95 8.3 ms
128 1366 night 0 median 9.1 p95 14.5 ms
128 1366 night 1 median 4.9 p95 8.1 ms
128 1920 day 0 median 13.6 p95 21.4 ms
128 1920 day 1 median 6.4 p95 10.7 ms
128 1920 night 0 median 14.1 p95 20.7 ms
128 1920 night 1 median 6.3 p95 9.4 ms
```

## a8d9343 · стычка за людей против тагров

[Сборка и тесты](https://github.com/Arhivater/GameEngine/actions/runs/49977257012) · [Скачать ZIP](https://github.com/Arhivater/GameEngine/actions/runs/49977257012/artifacts/17080333936)

SHA-256 архива GitHub — `62816f5751daefd1f0ee9fda8b05f287bbe668b51099a99e5dd4fa723ed8f81e`. Локальная упаковка build.py имеет свою сумму `b6dc9846807179a38ac94ea35fc51210d0eedceb7b4013a46546f7ee4fffa455`.

- Все три задания GitHub Actions завершились успешно. Задание verify-download скачало архив, сверило SHA-256 и запустило ReplayMatrix и MissionTest с извлечённым game.jar. Прямое скачивание из локальной среды возвращало 403.
- Windows запустила Tesiliset.exe из пути «Игры с пробелами/Тесилисет». Окно ответило и закрылось штатно. Отдельно WindowTest на встроенной Java проверил запись и восстановление в двух процессах из пути ASCII, а также повреждённое сохранение.
- Отдельный EditorProbe на Linux проверил назначение F10 вторым сочетанием для смены слоя, сброс строки, запись профиля, повторное чтение и удержание клавиши. События синтетические. Для запуска указать временную папку через -Duser.home и флаг -Dtesil.testProfile=true.
- Вход из меню и сохранение проверяет InputProbe.match на 128×128, код 1627, стороны 0 и 2. Для обоих исходов тест подводит бойца к ослабленному зданию. Нанесение урона, переход на экран результата и перезапуск выполняет игра.
- SkirmishTest.recovery моделирует потери рабочего, стража и шахты, сверяет расходы на первый натиск и состояние через 350 тактов после загрузки. SkirmishTest.frontier проверяет возобновление добычи и смену караула в отдельных ситуациях на трёх картах. Стартовый запас в тесте истощения уменьшен до одного рейса.
- RouteMetricsTest проходит 192 маршрута на 32 картах. Максимальная парная разница 54 такта при 20 тактах в секунду. ReplayMatrix записывает 32 старта и во второй JVM сравнивает загруженную партию с новой, перезапуском и продолжением на 110 тактов.
- AcceptanceTest.ceremonies проверяет наём служителя до установки, запрет элиты до последнего такта, загрузку, открытие найма и потерю святилища. На авторской карте AcceptanceTest.escort выполняет игровой перехват и возврат для шести сочетаний сторон.
- Полных ручных партий и ручной проверки Windows не было. Изолированные тесты не устанавливают баланс.

### Замер отрисовки

FrameProbe с локальным game.jar в Linux, Swing под Xvfb. Один такт и отрисовка в BufferedImage, 8 кадров прогрева и 32 замера на вариант. Бой на двух слоях. Сначала размер карты и ширина окна, затем время суток, слой (0 поверхность, 1 шахта), медиана и 95-й процентиль. FrameProbe запускается отдельно от сборки.

```text
80 1366 day 0 median 15.3 p95 37.1 ms
80 1366 day 1 median 5.0 p95 13.1 ms
80 1366 night 0 median 11.5 p95 45.9 ms
80 1366 night 1 median 3.9 p95 4.5 ms
80 1920 day 0 median 14.2 p95 74.5 ms
80 1920 day 1 median 4.5 p95 10.6 ms
80 1920 night 0 median 11.9 p95 15.6 ms
80 1920 night 1 median 3.9 p95 4.3 ms
128 1366 day 0 median 8.6 p95 41.1 ms
128 1366 day 1 median 4.2 p95 11.3 ms
128 1366 night 0 median 7.3 p95 32.6 ms
128 1366 night 1 median 3.6 p95 3.9 ms
128 1920 day 0 median 13.0 p95 38.9 ms
128 1920 day 1 median 4.0 p95 7.1 ms
128 1920 night 0 median 10.0 p95 29.8 ms
128 1920 night 1 median 4.0 p95 5.1 ms
```

## Архив проверок 82d63ca

### Привязка к поставке

- [Архив Windows x64](https://github.com/Arhivater/GameEngine/actions/runs/49880828433/artifacts/17039365329) · [запуск Actions](https://github.com/Arhivater/GameEngine/actions/runs/49880828433) · [задача Windows](https://github.com/Arhivater/GameEngine/actions/runs/49880828433/job/153716149670) · [инструкция и контрольные маршруты](https://github.com/Arhivater/GameEngine/blob/82d63ca863749a85351f17b1489035f7dd8aaaac/docs/checks.md).
- Версия ZIP `82d63ca863749a85351f17b1489035f7dd8aaaac`. SHA-256 файла `5a2d5c24ae3bd9a012f8ecaab2bc615944752886f6a5024bf0d6d6d7ceb03b79`.
- SHA-256 извлечённого game.jar `e80af775d97532100b11db5e5ef19486edda4db6165479f945836d693167798f`. Сверен с байтами той же записи внутри архива.
- Рабочая копия к моменту аудита `4d89a461f9f48eb4db93a6a5b7ccad2a35f8ef78`. Создание карт добавлено в `705852401b352e85eea4e8a3fbf91189cb4218da`. Эти хеши локальные. Тесты рабочей копии не служат подтверждением для ZIP.
- SHA-256 исходного ТЗ `93a00710e103e476f58d2e35495c190c98652ad31c5aacb0f54bf5f2b57bc769`. Исходная нумерация сохранена. Отдельная строка 153.6 учитывает запрос из переписки про стратегический ИИ.
- Снимки сцен и отчёт приёмки относятся к проверяемому выпуску. Для скачивания артефакта GitHub может требовать вход, срок хранения ограничен. По метаданным GitHub на момент проверки артефакт доступен до 16 марта 2027 года (19:09 UTC).

## Воспроизводимые проверки

**На Windows в GitHub Actions.** Запущен Tesiliset.exe из распакованного архива в папке с пробелами и кириллицей. Проверены заголовок, отклик окна и корректное закрытие. Для WindowTest та же папка перемещена на путь без кириллицы. Затем запускались два отдельных процесса встроенной Java. Это важно из-за ограничений штатного java.exe в этом окружении. Двойной клик на чистом пользовательском ПК и физическая смена раскладки не проверены.

**Повторно на Linux с Java 21 и виртуальным экраном.** В пустой каталог извлечён только game.jar из ZIP. К нему скомпилированы тесты исходной версии. В пути классов нет более новых файлов игры. Включены утверждения JVM (`-ea`). Подтверждение победы означает, что сценарий автоматических приказов достигает условия победы. Ручных прохождений нет.

**Исходники тестов.** [MissionTest](https://github.com/Arhivater/GameEngine/blob/82d63ca863749a85351f17b1489035f7dd8aaaac/src/test/java/GamePackage/MissionTest.java) · [ExpeditionTest](https://github.com/Arhivater/GameEngine/blob/82d63ca863749a85351f17b1489035f7dd8aaaac/src/test/java/GamePackage/ExpeditionTest.java) · [WindowTest](https://github.com/Arhivater/GameEngine/blob/82d63ca863749a85351f17b1489035f7dd8aaaac/src/test/java/GamePackage/WindowTest.java) · [RouteTest](https://github.com/Arhivater/GameEngine/blob/82d63ca863749a85351f17b1489035f7dd8aaaac/src/test/java/GamePackage/RouteTest.java) · [ContactSheet](https://github.com/Arhivater/GameEngine/blob/82d63ca863749a85351f17b1489035f7dd8aaaac/src/test/java/GamePackage/ContactSheet.java) · [Scenes](https://github.com/Arhivater/GameEngine/blob/82d63ca863749a85351f17b1489035f7dd8aaaac/src/test/java/GamePackage/Scenes.java). MissionTest.main также запускает RouteTest.check и ExpeditionTest.check.

**История проверяемого кода.** [de658c0](https://github.com/Arhivater/GameEngine/commit/de658c08395845e4d058d33fcf16fbc17729aa13) · [0f4ad98](https://github.com/Arhivater/GameEngine/commit/0f4ad989d37d4f95b0e0bc25d86b0ad8767e9df6) · [e94bed0](https://github.com/Arhivater/GameEngine/commit/e94bed0008d7ddfde3874415c5e7ecdf1bfcdf6a) · [b1498d3](https://github.com/Arhivater/GameEngine/commit/b1498d37416fde98d22ed2bfb5c2b113ada29307) · [9a6cffb](https://github.com/Arhivater/GameEngine/commit/9a6cffbaf4c26daaf2d4b397860d639652286c79) · [ca4b82a](https://github.com/Arhivater/GameEngine/commit/ca4b82a12d5d42e56570f8ca58d9d0a87a695b37) · [db7a119](https://github.com/Arhivater/GameEngine/commit/db7a119b0eda204185d0240204a174b4c1f9c1cb) · [1437d5d](https://github.com/Arhivater/GameEngine/commit/1437d5d246b882256c228a925d650bfd6704c9f8) · [64cc339](https://github.com/Arhivater/GameEngine/commit/64cc339713700a880ed0aa3c7367c56b314c4dbe) · [6ae1481](https://github.com/Arhivater/GameEngine/commit/6ae1481aecf2b91e36bd04374fa0c6eb60a250c4) · [24485ca](https://github.com/Arhivater/GameEngine/commit/24485ca5dc21f662ab4506e40a2a38ee5caeac56) · [82d63ca](https://github.com/Arhivater/GameEngine/commit/82d63ca863749a85351f17b1489035f7dd8aaaac)

Команды для повторной проверки из корня репозитория в оболочке с доступным графическим сеансом и JDK 21. Переменная ZIP_PATH должна содержать абсолютный путь к скачанному архиву.

```bash
set -eu
d=$(mktemp -d)
git archive 82d63ca src/test/java | tar -xf - -C "$d"
cd "$d"
mkdir -p build tests profile
unzip -p "$ZIP_PATH" game.jar > game.jar
sha256sum "$ZIP_PATH" game.jar
javac -encoding UTF-8 -cp game.jar -d tests src/test/java/GamePackage/*.java
java -Xmx384m -ea -cp tests:game.jar GamePackage.MissionTest
java -Xmx384m -ea -cp tests:game.jar GamePackage.ContactSheet
java -Xmx512m -ea -Duser.home="$PWD/profile" -cp tests:game.jar GamePackage.WindowTest write
java -Xmx512m -ea -Duser.home="$PWD/profile" -cp tests:game.jar GamePackage.WindowTest read
```

### Вывод тестов для JAR из ZIP

ContactSheet завершился с кодом 0, создал frames.png и icon.png и не печатал сообщений. Значения времени для 100 тактов относятся к одному запуску симуляции. Они не показывают частоту кадров.

```text
80x80 • 100 ticks 17.2 ms
112x112 • 100 ticks 5.2 ms
Surface victory at 1491 ticks, keep 480
OK • 16 forest seeds, four movement profiles, three reinforced routes from ruins
OK • patrol, air target, bridge, simultaneous combat and construction across layers
Underground victory at 2098 ticks, keep 480
OK • Тележка • loss, recovery, delivery, installation and unique elite after capture
OK • Носилки • loss, recovery, delivery, installation and unique elite after capture
OK • Волокуша • loss, recovery, delivery, installation and unique elite after capture
OK • 360s clock, lamp destroyed, torch, armour, status expiry, 9034/10000 hits
OK • paths, construction, vision, logistics, phase cycle, campaign, profiles and replay
OK: menu, fullscreen, briefing, selection, harvest, raid, pause, help, save
OK: new JVM, windowed, resume, victory, restart, defeat, restart, corrupt slot
```

### Дополнительные проверки выданного JAR

**AuditProbe** показывает проблему в Map.setPath. На искусственной сцене известны исходная и конечная точки. Состояние неизвестной клетки (24,22) менялось без обновления разведки. При неизменных знаниях найденные пути различаются. Это результат проверки алгоритма. Утечка через изображение, курсор или подсказку отдельно не подтверждена. Проверка запрета рытья принудительно выставляет лимит и фундамент. Это не попытка выкопать всю карту обычными приказами.

**Extra** вызывает обработчик автопоиска и проверяет изоляцию поля ввода, распознавание цели по рисунку и режим размещения светильника. Ввод программный. Установка в мире по клику в этом сценарии не завершается.

**MinimapProbe** сравнивает пиксели прямоугольника мини-карты в окне 1920×1080 при одинаковом времени и положении камеры. На каждом слое создан вражеский работник с волокушей и установленным состоянием переноски единственного тесирита. В сцене с живым наблюдателем удаление работника меняет изображение. В неизвестности и после гибели наблюдателя разницы нет. Сравнение для разведанной области повторено после загрузки.

Вспомогательные тесты приведены ниже полностью. Их можно сохранить по имени класса в каталоге временного прогона и скомпилировать там командой `javac -encoding UTF-8 -cp tests:game.jar -d tests AuditProbe.java Extra.java MinimapProbe.java`. Запускать по очереди командой `java -ea -Duser.home="$PWD/profile" -cp tests:game.jar GamePackage.AuditProbe` и так же для GamePackage.Extra и GamePackage.MinimapProbe, выделив каждому пустой профиль.

```text
approach 27,40
hidden water, known surface destination, before [0, 0, 0, 0, 0], after [1, 0, 0, 7, 0]
shield bonus removed, Tagr at night in open and near a Velir light 90
sprite and portrait hashes identical for 8 starting units after reload
dig at cap and under a staged foundation rejected
OK aerial sprite, shadow, occupancy, surface lamp, auto-search context click, key search isolation
OK minimap layer 0 unknown, visible, memory and reload
OK minimap layer 1 unknown, visible, memory and reload
```

#### AuditProbe.java

```java
package GamePackage;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.MissionTest.*;
class AuditProbe {
    public static void main(String[] args) throws Exception {
        Mission a=new Mission();
        Map s=a.GameMap;
        GameEntity w=find(a.TheHuman,Worker);
        int x=w.x,y=w.y;
        System.out.println("approach "+x+","+y);
        Mission z=new Mission(false);
        z.keep=z.add(Keep,8,7);
        z.camp=z.add(Camp,68,65);
        Map zone=z.GameMap;
        var unit=z.add(Guard,22,22);
        zone.observe(0,22,22);zone.observe(0,27,22);
        assert !zone.known(0,24,22);
        var p=zone.setPath(unit,27,22,null,0);
        zone.water[24][22]=true;
        var q=zone.setPath(unit,27,22,null,0);
        assert !zone.known(0,24,22);
        System.out.println("hidden water, known surface destination, before "+p+", after "+q);
        assert !p.equals(q);
        Mission f=new Mission();
        var e=f.add(Guard,36,41);
        var friend=f.add(Guard,37,41);
        int armor=f.battle.armor(friend);
        e.torch=true;assert f.battle.armor(friend)==armor-1;
        e.torch=false;
        f.tick=3700;f.nextWave=5000;
        var side=f.add(Grunt,38,41);assert f.battle.accuracy(side)==90;
        f.faction=1;
        var lamp=f.spawn(Lamp,f.GameMap,f.TheHuman,39,41,0);
        assert f.battle.light(side)==Battle.Lighting.LIT && f.battle.accuracy(side)==90;
        assert f.battle.accuracy(e)==90;
        System.out.println("shield bonus removed, Tagr at night in open and near a Velir light 90");
        Mission g=new Mission();
        g.world.survey();Mission copy=resume(g);
        var art=new Sprites();int n=0;
        for(var orig:g.entities()) if(orig.mobile()){
            var after=copy.entities().stream().filter(i->i.id==orig.id).findFirst().orElseThrow();
            assert Sprites.look(orig)==Sprites.look(after);
            assert ContactSheet.hash(art.portrait(orig,0))==ContactSheet.hash(art.portrait(after,0));
            assert ContactSheet.hash(art.sprite(orig))==ContactSheet.hash(art.sprite(after));
            n++;
        }
        System.out.println("sprite and portrait hashes identical for "+n+" starting units after reload");
        Mission b=new Mission();
        b.select(find(b.TheHuman,Worker));b.order(33,38,null);run(b,100);b.world.switchTo(1);
        b.order(40,38,null);run(b,80);b.order(40,33,null);run(b,70);
        assert b.map().floor[40][32]==Map.SOFT;
        b.logistics.dug=Rules.DIG_LIMIT;
        b.issue(DIG,40,32,null,false);assert b.active().order==null;
        b.logistics.dug=0;
        for(int i=40;i<42;i++)for(int j=32;j<34;j++){b.GameMap.water[i][j]=false;assert b.GameMap.free(i,j);}
        var dummy=b.spawn(Tower,b.GameMap,b.TheHuman,40,32,0);assert dummy.alive();
        b.issue(DIG,40,32,null,false);assert b.active().order==null;
        System.out.println("dig at cap and under a staged foundation rejected");
    }
}
```

#### Extra.java

```java
package GamePackage;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import javax.swing.*;
import static GamePackage.GamePrototype.*;
class Extra {
 static void paint(Game g) {
 BufferedImage i=new BufferedImage(g.view.getWidth(),g.view.getHeight(),1);
 var p=i.createGraphics();g.view.paint(p);p.dispose();
 }
 static JTextField search(Component parent){
 if(parent instanceof JTextField field)return field;
 if(parent instanceof Container c) for(Component child:c.getComponents()) {var f=search(child);if(f!=null)return f;}
 return null;
 }
 public static void main(String[] args)throws Exception{
 EventQueue.invokeAndWait(()->{
 Game g=new Game();g.timer.stop();
 try {
 var m=Trials.start(1,2);g.startMission(m);paint(g);
 var e=m.GameMap.AirLevel[32][39];
 assert e!=null && g.hit(View.x(e),View.y(e)-23)==e;
 assert g.hit(View.x(e),View.y(e)+54)!=e;
 var ground=m.spawn(Guard,m.GameMap,m.TheHuman,32,39,0);
 assert g.hit(View.x(ground),View.y(ground)-23)==ground;
 m.select(m.GameMap.GroundLevel[27][40]);g.key('O');assert g.targeting==Mission.Command.LAMP;
 g.key(KeyEvent.VK_ESCAPE);g.key('B');g.key('J');assert m.logistics.research;
 m.select(m.GameMap.GroundLevel[27][40]);m.order(33,38,null);for(int j=0;j<110;j++)g.tick();g.key('L');paint(g);
 assert g.view.hud.auto(new Point(1500,875)) && m.active().auto;
 g.key(KeyEvent.VK_ESCAPE);assert g.screen==Game.Screen.PAUSE;
 var order=m.active().order;
 boolean[] ok={false};
 EventQueue.invokeLater(()->{
 for(Window win:Window.getWindows())if(win instanceof KeyEditor editor){
 var text=search(editor);
 if(text!=null){text.setText("Раскладка К");text.dispatchEvent(new KeyEvent(text,KeyEvent.KEY_PRESSED,123,0,KeyEvent.VK_K,'k'));ok[0]=true;}
 editor.dispose();}
 });
 new KeyEditor(g);
 assert ok[0] && g.screen==Game.Screen.PAUSE && !g.buildingMenu && m.active().order==order;
 System.out.println("OK aerial sprite, shadow, occupancy, surface lamp, auto-search context click, key search isolation");
 } finally {g.dispose();}
 });
 }
}
```

#### MinimapProbe.java

```java
package GamePackage;
import static GamePackage.GamePrototype.*;
import java.util.Arrays;
import java.awt.EventQueue;
import java.awt.image.BufferedImage;
class MinimapProbe {
    static int[] pixels(Game g) {
        var b=new BufferedImage(1920,1080,BufferedImage.TYPE_INT_RGB);
        var graphics=b.createGraphics();
        g.view.paint(graphics);
        graphics.dispose();
        var r=Hud.mini;
        return b.getRGB(r.x,r.y,r.width,r.height,null,0,r.width);
    }
    static void sameWithout(Game g, Mission m, GameEntity w) {
        assert w==m.logistics.carrier && !m.world.visible(w);
        var loaded=pixels(g);
        m.enemy.PlayerEntity.remove(w);
        w.location.GroundLevel[w.x][w.y]=null;
        m.logistics.carrier=null;
        assert Arrays.equals(loaded,pixels(g));
        m.enemy.PlayerEntity.add(w);
        w.location.GroundLevel[w.x][w.y]=w;
        m.logistics.carrier=w;
    }
    static void check(Game g, int layer)throws Exception {
        Mission m=new Mission();
        g.startMission(m);
        m.world.switchTo(layer);
        int x=layer==0?59:40,y=layer==0?61:38;
        var map=m.map();
        var w=m.spawn(Worker,map,m.enemy,x,y,0);
        w.transport=3;
        m.logistics.carrier=w;
        m.world.survey();
        assert !map.known(0,x,y);
        sameWithout(g,m,w);
        var scout=m.spawn(Guard,map,m.TheHuman,x-1,y,0);
        m.world.survey();
        assert m.world.visible(w);
        int[] seen=pixels(g);
        m.enemy.PlayerEntity.remove(w);
        assert !Arrays.equals(seen,pixels(g));
        m.enemy.PlayerEntity.add(w);
        scout.inflictDamage(1000);
        m.world.survey();
        assert map.known(0,x,y);
        sameWithout(g,m,w);
        var copy=MissionTest.resume(m);
        g.startMission(copy);
        sameWithout(g,copy,copy.logistics.carrier);
        System.out.println("OK minimap layer "+layer+" unknown, visible, memory and reload");
    }
    public static void main(String[] args)throws Exception {
        EventQueue.invokeAndWait(()->{
            Game g=new Game();
            g.timer.stop();
            g.view.setSize(1920,1080);
            try {check(g,0);check(g,1);}
            catch(Exception e){throw new RuntimeException(e);}
            finally {g.dispose();}
        });
    }
}
```

## Рабочая копия 4d89a46

Скомпилированы основные классы и тесты. Запускался MissionTest с включёнными утверждениями, включая SkirmishTest. Для сверки формата два отдельных файла, полученных из game.jar версии 82d63ca для кампании и испытания велиров против тагров на такте 223, прочитаны через SaveGame.decode рабочей версии. Оба вернули такт 223. Полный цикл миграции с повторной записью из нового Windows ZIP остаётся открытым.

Результаты clashes показывают, сколько раз у стороны осталось больше участников после 350 тактов. В каждой встрече у каждой стороны только два бойца. Порядок чисел — люди, лесные велиры, тагры. Галерея находится внутри шахты. Баланс полных партий по этому опыту не оценивался.

```text
80x80 • 100 ticks 35.8 ms
112x112 • 100 ticks 4.8 ms
Surface victory at 1491 ticks, keep 480
OK • 16 forest seeds, four movement profiles, three reinforced routes from ruins
OK • patrol, air target, bridge, simultaneous combat and construction across layers
Underground victory at 2098 ticks, keep 480
OK • Тележка • loss, recovery, delivery, installation and unique elite after capture
OK • Носилки • loss, recovery, delivery, installation and unique elite after capture
OK • Волокуша • loss, recovery, delivery, installation and unique elite after capture
OK • 360s clock, lamp destroyed, torch, armour, status expiry, 9034/10000 hits
OK • 32 generated layouts, repeatable restarts, actual mining, blocked maps rejected
OK • 128/1627 • Тележка • AI intercept and captured installation
OK • 128/1627 • Носилки • AI intercept and captured installation
OK • 128/1627 • Волокуша • AI intercept and captured installation
bridge • 6 trials, survivor leads [3, 3, 0]
field • 6 trials, survivor leads [3, 3, 0]
gallery • 6 trials, survivor leads [0, 3, 3]
OK • paths, construction, vision, logistics, phase cycle, campaign, profiles and replay
```

### Код теста рабочих карт

Снимок теста из локального коммита 4d89a46 для оценки границ его доказательств. Для запуска нужен код этой версии. В ZIP из 82d63ca классов Skirmish и Expedition нет.

```java
package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.MissionTest.*;
import java.util.Arrays;

class SkirmishTest {
    static void check() throws Exception
    {
        for(int size:new int[]{112,128})
        {
            for(int i=0;i<16;i++)
            {
                Mission m=Skirmish.start(size,1627+i,i%3,(i+1)%3);
                Skirmish a=m.layout;
                assert a!=null && a.seed==1627+i;
                assert Arrays.equals(SaveGame.encode(m),SaveGame.encode(m.restart()));
                assert m.world.gates.size()==3 && !m.world.cave.known(0,a.left,a.landing);
                assert m.GameMap.remembersGate(0,a.left,a.landing) && !m.GameMap.known(0,a.right,a.landing);
                assert m.sites.deposits.get(0).known==1 && m.sites.deposits.get(1).known==2;
                assert Math.abs(a.approach[0]-a.approach[1])<=35;
                m.select(find(m.TheHuman,Worker));m.order(a.west-5,a.row-3,null);
                run(m,175);
                assert m.TheHuman.Gold>350 && find(m.TheHuman,Shaft).alive();
                if(i==0)
                {
                    Mission invalid=new Mission(new Skirmish(size,1627));
                    invalid.layout.populate(invalid,0,1);
                    for(int j=0;j<size;j++) invalid.GameMap.water[invalid.layout.mid][j]=true;
                    assert !invalid.layout.routes(invalid);
                }
            }
        }
        System.out.println("OK • 32 generated layouts, repeatable restarts, actual mining, blocked maps rejected");
        for(int i=0;i<6;i++)
        {
            Mission m=Skirmish.start(i<3 ? 112:128,1627+i,(i+1)%3,i%3);
            run(m,610);
            Mission copy=resume(m);
            run(m,690);run(copy,690);
            assert Arrays.equals(SaveGame.encode(m),SaveGame.encode(copy)) : "generated replay "+i;
            assert m.logistics.altar!=null && m.logistics.altar.owner==m.enemy;
            assert m.enemy.Gold>0 && m.sites.deposits.get(1).gold<2400;
        }
        for(int side=0;side<3;side++) intercept(side);
        clashes();
    }

    // Only player orders and advancing time, including the loss of the convoy.
    static void intercept(int side)
    {
        Mission m=Skirmish.start(128,1627,side,(side+1)%3);
        var a=m.layout;
        var worker=find(m.TheHuman,Worker);
        m.select(worker);m.logistics.equip(worker);m.order(a.left,a.landing,null);
        run(m,155);m.world.switchTo(1);
        assert worker.location==m.map() && worker.transport==side+1;
        m.order(a.turn,a.landing,null);run(m,92);
        m.order(a.turn,a.hall,null);run(m,128);
        m.order(a.mid,a.hall,null);run(m,153);
        m.order(a.mid,a.ruins+3,null);run(m,65);
        m.issue(DIG,a.mid,a.ruins+2,null,false);run(m,45);
        m.issue(SHORE,a.mid,a.ruins+2,null,false);run(m,20);
        m.order(a.mid,a.ruins,null);run(m,55);
        assert m.logistics.carrier==worker;
        m.order(a.right,a.landing,null);run(m,420);
        assert m.world.cave.remembersGate(0,a.right,a.landing);
        m.order(a.right,a.landing,null);run(m,580);
        assert worker.location==m.GameMap && !worker.alive() && m.logistics.altar!=null;
        assert m.logistics.altar.owner==m.enemy && m.logistics.carrier==null;
        System.out.println("OK • 128/1627 • "+Rules.transport[side+1]+" • AI intercept and captured installation");
    }

    // Controlled encounters, not full games. Identical squad sizes in each direction.
    private static void clashes()
    {
        for(int arena=0;arena<3;arena++)
        {
            int[] wins=new int[3];
            for(int side=0;side<3;side++) for(int rival=0;rival<3;rival++)
            {
                if(side==rival) continue;
                Mission m=new Mission(false);
                m.keep=m.add(Keep,8,7);m.camp=m.add(Camp,68,65);
                m.faction=side;m.rival=rival;
                Map map=arena==2 ? m.world.cave:m.GameMap;
                int x=arena==0 ? 39:arena==1 ? 26:37,y=arena==1 ? 42:arena==0 ? 41:38;
                for(int sign:new int[]{-1,1})
                {
                    Player owner=sign<0 ? m.TheHuman:m.enemy;
                    m.spawn(Guard,map,owner,x+sign,y,0);
                    m.spawn(Archer,map,owner,x+2*sign,y,0);
                }
                m.world.survey();run(m,350);
                assert m.battle.rolls>0;
                int ours=m.TheHuman.PlayerEntity.size()-1,theirs=m.enemy.PlayerEntity.size()-1;
                if(ours>theirs) wins[side]++;
                if(theirs>ours) wins[rival]++;
            }
            System.out.println(new String[]{"bridge","field","gallery"}[arena]+" • 6 trials, survivor leads "+Arrays.toString(wins));
        }
    }
}
```

## Повторная компиляция контрольных точек

Для каждой версии исходники из `git archive <commit> src` скомпилированы в отдельном каталоге через `javac --release 21 -encoding UTF-8 -d classes` со всеми файлами Java, включая тесты. Этот опыт подтверждает возможность сборки на момент аудита. Исторический порядок запусков игры из него восстановить нельзя.

```text
0f4ad98 OK
e94bed0 OK
b1498d3 OK
9a6cffb OK
ca4b82a OK
db7a119 OK
1437d5d OK
64cc339 OK
6ae1481 OK
24485ca OK
82d63ca OK
7058524 OK
4d89a46 OK
```
