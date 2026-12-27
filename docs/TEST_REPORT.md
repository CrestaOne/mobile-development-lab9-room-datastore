# Отчёт о тестировании лабораторной работы 9

Дата проверки: 27.12.2026.

## Окружение

- эмулятор Android 8.0 (API 26), `sdk_phone_x86_64`, 1080 × 1920 пикселей,
  420 dpi; системная локаль эмулятора английская — это специально позволило
  проверить, что русский интерфейс не зависит от неё;
- JDK 17, Gradle 9.6.0, Android Gradle Plugin 9.5.3, Kotlin/Compose plugin
  2.5.0, Compose BOM 2026.09.00;
- Room 2.7.1 (`room-runtime`, `room-ktx`, `room-compiler`), KSP 2.3.16;
- Preferences DataStore 1.1.6;
- Lifecycle/ViewModel 2.8.7, Navigation Compose 2.8.5;
- JUnit 4.13.2, AndroidX Test JUnit 1.2.1, Espresso 3.6.1,
  `kotlinx-coroutines-test` 1.10.1;
- `compileSdk = 37`, `buildToolsVersion = 36.0.0`, `minSdk = 24`,
  `targetSdk = 34`;
- объявления разрешений на интернет нет: оба приложения полностью локальные.

Команды проверки:

```powershell
cd Inventory   # затем Tasks
.\gradlew.bat assembleDebug testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

Последние сборки и прогоны выполнены после всех исправлений:

- Inventory: `assembleDebug`, `testDebugUnitTest`,
  `assembleDebugAndroidTest`, `connectedDebugAndroidTest` — успешно;
- Tasks: `assembleDebug`, `testDebugUnitTest`,
  `assembleDebugAndroidTest`, `connectedDebugAndroidTest` — успешно;
- в логах эмулятора после финальных проверок нет `FATAL EXCEPTION` для
  `com.example.inventory` и `com.example.tasks`.

## Сводка автоматических тестов

| Проект | JVM-тесты | Инструментальные тесты | Всего | Пройдено | Ошибок | Пропусков |
|---|---:|---:|---:|---:|---:|---:|
| Inventory | 2 | 6 | 8 | 8 | 0 | 0 |
| Tasks | 28 | 13 | 41 | 41 | 0 | 0 |
| **Итого** | **30** | **19** | **49** | **49** | **0** | **0** |

Числа взяты из атрибутов `tests`, `failures`, `errors`, `skipped` XML-отчётов
Gradle/JUnit, скопированных в `docs/tests/`.

## Inventory — JVM-тесты

Команда: `gradlew testDebugUnitTest`.
Класс `com.example.inventory.ItemFormattingTest` — **2 из 2**:

| Тест | Результат |
|---|---|
| `price_isFormattedInRublesWithTwoDigits` | пройден |
| `price_roundsFractionToTwoDigits` | пройден |

Проверяется форматирование `120.50 → «120,50 ₽»`, `10.0 → «10,00 ₽»`,
округление `15.994 → «15,99 ₽»`.
Отчёт: [tests/inventory-formatting-unit-tests.xml](tests/inventory-formatting-unit-tests.xml).

## Inventory — инструментальные тесты Room

Команда: `gradlew connectedDebugAndroidTest`.
Класс `com.example.inventory.ItemDaoTest`, `@RunWith(AndroidJUnit4::class)` —
**6 из 6**:

| Тест | Результат | Что проверяет |
|---|---|---|
| `daoInsert_insertsItemIntoDB` | пройден | вставка и чтение из Room |
| `daoGetAllItems_returnsAllItemsFromDB` | пройден | `getAllItems(): Flow` |
| `daoGetItem_returnsItemFromDB` | пройден | выборка по `id` |
| `daoUpdateItems_updatesItemsInDB` | пройден | `@Update` нескольких строк |
| `daoDeleteItems_deletesAllItemsFromDB` | пройден | `@Delete` |
| `daoGetItem_emitsNullAfterDelete` | пройден | регрессия: после удаления `Flow<Item?>` отдаёт `null`, а не исключение |

База создаётся через
`Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),
InventoryDatabase::class.java).allowMainThreadQueries().build()`, закрывается
в `@After`. Отчёт:
[tests/inventory-room-instrumented-tests.xml](tests/inventory-room-instrumented-tests.xml).

## Tasks — JVM-тесты

Команда: `gradlew testDebugUnitTest`. Всего **28 из 28**.
ViewModel-тесты используют `TestDispatcherRule` с
`UnconfinedTestDispatcher`, подменяют `Dispatchers.Main`, а репозитории —
`FakeTaskRepository` и `FakeSettingsRepository`.

### `com.example.tasks.TaskSortingTest` — 4 теста

- `dateAscending_sortsByDateThenTime`
- `dateDescending_sortsLatestFirst`
- `alphabetical_sortsRussianTitlesIgnoreCase`
- `pageAndDate_roundTripAndClampOutsideRange`

Отчёт: [tests/tasks-sorting-unit-tests.xml](tests/tasks-sorting-unit-tests.xml).

### `com.example.tasks.DateFormattersTest` — 5 тестов

- `formatFullDate_usesRussianMonths`
- `formatTime_padsHoursAndMinutes`
- `formatWeekday_returnsRussianName`
- `relativeDay_detectsTodayTomorrowYesterday`
- `datePickerUtcMillis_roundTrip`

Отчёт: [tests/tasks-date-formatters-unit-tests.xml](tests/tasks-date-formatters-unit-tests.xml).

### `com.example.tasks.TaskCountFormTest` — 2 теста

- `oneForm_usedForOneTwentyOneAndHundredOne` — 1, 21, 101.
- `fewAndManyForms_respectTeensAndLastDigit` — 2–4, 22, 24, 102 → `FEW`;
  0, 5, 10–14, 20, 25, 111 → `MANY`.

Отчёт: [tests/tasks-count-form-unit-tests.xml](tests/tasks-count-form-unit-tests.xml).

### `com.example.tasks.TaskListViewModelTest` — 6 тестов

- `initialState_restoresSavedDateAndSortMode`
- `noSavedDate_defaultsToTodayAndPersistsIt`
- `selectDate_loadsTasksForDayAndPersistsSelection`
- `setSortMode_sortsCurrentTasksAndPersistsMode`
- `databaseUpdates_areReflectedWithoutManualReload`
- `savedDateOutsideRange_isClampedAndCorrectedInSettings`

Проверяется восстановление даты и сортировки из DataStore, запись даты по
умолчанию, переключение дня с загрузкой задач именно этого дня, сохранение
выбора, пересортировка уже загруженного списка, реакция на изменения
`Flow` без ручной перезагрузки и исправление сохранённой даты вне диапазона.
Отчёт: [tests/tasks-list-viewmodel-unit-tests.xml](tests/tasks-list-viewmodel-unit-tests.xml).

### `com.example.tasks.TaskEditorViewModelTest` — 7 тестов

- `newTask_hasSelectedDateAndDefaultTime`
- `saveNewTask_trimsFieldsAndInsertsTask`
- `saveWithBlankFields_showsErrorsAndDoesNotWrite`
- `editTask_loadsExistingValues`
- `editTask_saveUpdatesExistingRow`
- `missingTask_showsNotFound`
- `databaseFailure_showsSaveErrorAndReturnsFalse`

Отчёт: [tests/tasks-editor-viewmodel-unit-tests.xml](tests/tasks-editor-viewmodel-unit-tests.xml).

### `com.example.tasks.TaskDetailViewModelTest` — 4 теста

- `existingTask_emitsSuccessState`
- `missingTask_emitsNotFound`
- `deleteTask_removesTaskAndStateBecomesNotFound`
- `databaseUpdate_isReflectedOnDetailsScreen`

Отчёт: [tests/tasks-detail-viewmodel-unit-tests.xml](tests/tasks-detail-viewmodel-unit-tests.xml).

## Tasks — инструментальные тесты Room и DataStore

Команда: `gradlew connectedDebugAndroidTest`. Всего **13 из 13**.

### `com.example.tasks.TaskDaoTest` — 7 тестов

- `daoInsert_generatesIdAndStoresAllFields`
- `daoGetTask_returnsNullForMissingId`
- `daoObserveTasksForDate_filtersByDayAndSortsByTime`
- `daoObserveTasksForDate_emitsUpdatedListAfterInsert`
- `daoUpdate_changesTaskFields`
- `daoDelete_removesTaskFromDatabase`
- `daoObserveTask_emitsChangesAndThenNullAfterDelete`

Room `in-memory` с `allowMainThreadQueries()`, запросы в `runBlocking`,
наблюдение Flow через `first()`. Отчёт:
[tests/tasks-room-datastore-instrumented-tests.xml](tests/tasks-room-datastore-instrumented-tests.xml).

### `com.example.tasks.UserPreferencesRepositoryTest` — 6 тестов

- `defaults_haveNoSelectedDateAndDateAscendingSort`
- `setSelectedDate_isStoredInDataStore`
- `setSortMode_dateDescendingIsPersisted`
- `setSortMode_titleAscendingIsPersisted`
- `dateAndSortMode_areStoredTogether`
- `unknownStoredSortMode_fallsBackToDateAscending`

Для каждого теста создаётся отдельный временный файл
`task_settings_<UUID>.preferences_pb` через
`PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })`.
Готовый `DataStore<Preferences>` передаётся в
`UserPreferencesRepository(dataStore)`. Тесты читают значения заново через
`settings.first()`, в том числе из нового экземпляра репозитория с тем же
`DataStore`, и проверяют fallback для неизвестного режима. Область и файл
освобождаются в `@After`.

## Ручная проверка Inventory

1. Установлен APK, приложение запущено на чистом хранилище. Показан русский
   пустой экран «Пока ничего нет. В инвентаре нет товаров. Нажмите +, чтобы
   добавить.».
2. FAB «Добавить товар» открыл форму «Добавить товар». Введены `Apples`,
   цена `120.50`, количество `12`; на форме виден префикс `₽`. «Сохранить»
   вернул на список, где появилась карточка `Apples`, `120,50 ₽`,
   «На складе: 12».
3. Добавлен второй товар `Coffee`, цена `89.90`, количество `5`. Список
   Room отсортирован по имени: `Apples`, затем `Coffee`; цены `120,50 ₽` и
   `89,90 ₽`.
4. Открыты сведения `Apples`: «Сведения о товаре», «Товар: Apples»,
   «Количество на складе: 12», «Цена: 120,50 ₽». Два нажатия «Продать»
   уменьшили остаток до 10 (скриншот `Inventory_details_sold`). Это
   подтверждает `reduceQuantityByOne()` и обновление Flow Room.
5. FAB «Изменить товар» открыл заполненную форму с прежними значениями.
   Название изменено на `Apples Green`, цена на `135.00`, количество на `8`.
   После «Сохранить» сведения показывают `Apples Green`, `135,00 ₽`,
   остаток `8`. Скриншоты `Inventory_edit` и `Inventory_details`.
6. Нажатие «Удалить» открыло диалог «Внимание / Вы уверены, что хотите
   удалить товар? / Нет / Да». Первый прогон выявил падение официального
   кода после «Да»: см. раздел «Найденные и исправленные дефекты».
7. После исправления `ItemDao.getItem` на `Flow<Item?>` APK пересобран и
   установлен с сохранением данных. Открыт оставшийся `Coffee`, удалён через
   «Да». Приложение вернулось на список, показало пустой инвентарь, процесс
   `com.example.inventory` остался активностью
   `com.example.inventory/.MainActivity`, в `logcat` нет `FATAL EXCEPTION`.
8. `adb shell am force-stop com.example.inventory` и новый запуск: пустой
   список сохранился, то есть удаление реально применено к SQLite-базе, а не
   только к памяти UI. Скриншот `Inventory_after_delete`.

Скриншоты Inventory: `Inventory_empty`, `Inventory_add`, `Inventory_list`,
`Inventory_details_sold`, `Inventory_edit`, `Inventory_details`,
`Inventory_delete_dialog`, `Inventory_after_delete`.

## Ручная проверка Tasks

1. Первый запуск: верхняя панель «Задачи / Планировщик дел», карточка
   «СЕГОДНЯ / 27 декабря 2026», подсказка «Смахните карточку, чтобы выбрать
   день», кнопки «Сегодня» и «Календарь», сортировка «По дате: сначала
   ранние», счётчик «На выбранный день 0 задач», пустое состояние. Кнопка
   «Сегодня» отключена, потому что уже выбран сегодняшний день.
2. FAB «Новая задача» открыл форму «Новая задача» с датой выполнения
   `27 декабря 2026`, пустыми названием и описанием и временем по умолчанию
   `12:00`. Кнопка «Время» открыла диалог «Выберите время» с 24-часовым
   циферблатом; выбор `09` и `30`, затем «Готово» дал `09:30` на форме.
3. Введены три задачи (текст вводился латиницей через `adb`, так как это
   пользовательские данные):

   | Название | Время | Описание |
   |---|---|---|
   | Standup | 09:30 | Daily team sync |
   | Alpha review | 14:00 | Review new screens |
   | Buy groceries | 18:15 | Milk bread and apples |

   После каждого «Сохранить» приложение возвращалось к списку и показывало
   уже сохранённую задачу. После трёх сохранений счётчик — «3 задачи»,
   порядок «сначала ранние»: Standup 09:30 → Alpha review 14:00 →
   Buy groceries 18:15. Скриншот `Tasks_list_date_asc`, форма —
   `Tasks_editor`, диалог времени — `Tasks_time_picker`.
4. Выпадающий список «Сортировка» содержит три пункта. Выбор «По дате:
   сначала поздние» сразу перестроил список: Buy groceries 18:15 →
   Alpha review 14:00 → Standup 09:30. Выбор «По алфавиту: А–Я» дал
   Alpha review → Buy groceries → Standup. Скриншоты
   `Tasks_list_date_desc`, `Tasks_list_title_asc`.
5. Открыта карточка `Alpha review`: отдельный экран «Задача» с крупным
   временем `14:00`, строкой «Сегодня · 27 декабря 2026», названием,
   описанием и кнопками «Редактировать»/«Удалить». Скриншоты
   `Tasks_detail`, `Tasks_delete_dialog`.
6. «Редактировать» открыло форму «Редактирование задачи» с заполненными
   полями. Название дополнено до `Alpha review v2`, время изменено на
   `15:30`. После «Сохранить» экран деталей показывает новые название и
   время. `TaskDetailViewModel` продолжает наблюдать Room-Flow и получает
   обновление без перезапуска.
7. Возврат к списку, повторное открытие `Alpha review v2`, «Удалить» →
   диалог «Удалить задачу? / Задача «Alpha review v2» будет удалена без
   возможности восстановления. / Отмена / Удалить». После подтверждения
   приложение вернулось к списку: «2 задачи», режим «По алфавиту: А–Я»,
   порядок Buy groceries → Standup. `adb shell am force-stop` и повторный
   запуск сохранили обе задачи и выбранный алфавитный режим.
8. Стрелка «Следующий день» перевела карточку на «ЗАВТРА / 28 декабря
   2026», пустой день, «0 задач». Кнопка «Сегодня» вернула 27 декабря с
   двумя задачами. Горизонтальный свайп по карточке слева направо
   (от правого края к левому) снова выбрал 28 декабря. После `force-stop` и
   нового запуска приложение восстановило из DataStore именно 28 декабря
   («ЗАВТРА») и сортировку «По алфавиту: А–Я». Скриншот `Tasks_empty`.
9. «Календарь» открыл русский Material3 `DatePickerDialog`: «Выберите дату»,
   «28 дек. 2026 г.», «Декабрь 2026 г.», дни недели «Пн Вт Ср Чт Пт Сб Вс»,
   русские названия дат. Выбран день 31, нажата «Выбрать». Заголовок
   списка сменился на «ЧЕТВЕРГ / 31 декабря 2026», «0 задач», сортировка
   осталась алфавитной. После `force-stop` и нового запуска восстановились
   31 декабря и «По алфавиту: А–Я». Скриншоты `Tasks_calendar`,
   `Tasks_date_calendar`.
10. В финальном прогоне `logcat` не содержит `FATAL EXCEPTION` или падения
    `com.example.tasks`; после переходов активность —
    `com.example.tasks/.MainActivity`.

Скриншоты Tasks: `Tasks_empty`, `Tasks_list_date_asc`,
`Tasks_list_date_desc`, `Tasks_list_title_asc`, `Tasks_editor`,
`Tasks_time_picker`, `Tasks_detail`, `Tasks_delete_dialog`,
`Tasks_calendar`, `Tasks_date_calendar`.

## Найденные и исправленные при проверке дефекты

1. **Inventory, падение при удалении.** Официальный `ItemDao.getItem(id)`
   возвращал `Flow<Item>`. После удаления открытого элемента Room не мог
   сконвертировать пустой результат и бросал
   `IllegalStateException: The query result was empty, but expected a single
   row` в `ItemDao_Impl.getItem`. Исправлено на `Flow<Item?>`; добавлен
   инструментальный тест `daoGetItem_emitsNullAfterDelete`; удаление
   повторно проверено вручную, падения нет.
2. **Inventory, валюта.** В форме исходный `Currency.getSymbol()` на API 26
   показывал `RUB`/`$` в зависимости от локали, а список — другой символ.
   Введён единый русский формат `120,50 ₽` и явный символ `₽` в поле ввода.
   Добавлен JVM-тест.
3. **Tasks, склонение.** Системные `plurals` на английской локали выбирали
   «other» для 2 и 3: «2 задач», «3 задач». Заменено собственной функцией
   `taskCountForm`, не зависящей от локали, с JVM-тестами на 0, 1, 2–4,
   5–20, 21, 22, 101, 111.
4. **Tasks, календарь.** Material3 DatePicker показывал английские
   «Select date / December 2026», потому что брал локаль системы. В
   `MainActivity.attachBaseContext` приложение получает контекст с `ru-RU`;
   после пересборки календарь, месяцы, дни недели и заголовок стали
   русскими, а сохранённые дата и настройки продолжили работать.

## Ограничения проверки

- Проверка велась на одном эмуляторе Android 8.0 (API 26) при `minSdk = 24`;
  на других версиях Android и физических устройствах интерфейс не снимался.
- Анимации эмулятора отключены для стабильных скриншотов и тестов; это не
  влияет на логику Room/DataStore.
- Приложение Tasks не проверялось в многопроцессном режиме и при нескольких
  одновременных экземплярах — по методичке это учебный локальный планировщик.
- Тестовые данные на скриншотах вводились с помощью `adb shell input text`,
  который передаёт латиницу; русский текст пользовательских задач можно
  вводить с клавиатуры устройства, ограничений в коде нет.
