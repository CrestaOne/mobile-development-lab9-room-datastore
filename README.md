# Лабораторная работа 9. Кэширование данных. Room. DataStore

Выполнены практическая часть и контрольное задание. В репозитории два
самостоятельных Android-проекта с собственными Gradle-обёртками:

| Проект | Что демонстрирует |
|---|---|
| [Inventory](Inventory/) — **«Инвентарь»** | Практическая часть: товары в Room, `@Entity`, `@Dao`, `@Insert`/`@Update`/`@Delete`/`@Query`, `Flow`, `StateFlow`, репозиторий, ручной DI, продажа с уменьшением остатка, добавление, редактирование и удаление товара, инструментальные тесты Room |
| [Tasks](Tasks/) — **«Задачи»** | Контрольное задание: оригинальный планировщик. Room хранит задачи с названием, временем и описанием на выбранную дату; Preferences DataStore — последнюю выбранную дату и режим сортировки. Реализованы календарь, свайп дат, CRUD, детали, три сортировки и отдельные `ViewModel`/состояния экранов |

Интерфейсы русифицированы. Сборка и запуск проверены на эмуляторе Android 8.0
(API 26) с настоящей файловой базой Room и настоящим файлом DataStore:
данные и настройки сохраняются после остановки процесса и повторного запуска.

## Содержание

- [Технологии](#технологии)
- [1. Inventory: Room и кэширование инвентаря](#1-inventory-room-и-кэширование-инвентаря)
- [2. Контрольное задание: Tasks, Room + DataStore](#2-контрольное-задание-tasks-room--datastore)
- [Сборка и проверка](#сборка-и-проверка)
- [Документация](#документация)

## Технологии

- Kotlin, Jetpack Compose, Material 3, Compose BOM 2026.09.00;
- Room **2.7.1**: `room-runtime`, `room-ktx`, компилятор `room-compiler`
  через **KSP 2.3.16**;
- Preferences DataStore **1.1.6**;
- Lifecycle/ViewModel 2.8.7, Navigation Compose 2.8.5;
- корутины и Flow: `StateFlow`, `stateIn`, `combine`, `flatMapLatest`,
  `SharingStarted`, `viewModelScope`, `rememberCoroutineScope`;
- Gradle 9.6.0, Android Gradle Plugin 9.5.3, Kotlin/Compose plugin 2.5.0,
  JDK 17, `compileSdk = 37`, `minSdk = 24`, `targetSdk = 34`.

## 1. Inventory: Room и кэширование инвентаря

Практическая часть выполнена на основе официального учебного проекта
Google Developer Training
`basic-android-kotlin-compose-training-inventory-app` (ветка `main`):
взята итоговая архитектура Room-приложения, русифицированы все пользовательские
строки, настроена сборка на актуальных Gradle/AGP/KSP, исправлен найденный
при ручном тестировании дефект DAO при удалении и добавлены проверки.

### Сущность и таблица

Файл [`data/Item.kt`](Inventory/app/src/main/java/com/example/inventory/data/Item.kt):

```kotlin
@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val price: Double,
    val quantity: Int
)
```

`items` — таблица SQLite. `id` генерируется Room автоматически, остальные
столбцы хранят название, цену и остаток на складе.

### DAO: запросы, Flow и операции записи

[`data/ItemDao.kt`](Inventory/app/src/main/java/com/example/inventory/data/ItemDao.kt):

- `getAllItems(): Flow<List<Item>>` — `SELECT * FROM items ORDER BY name ASC`;
  Flow автоматически эмитит новый список после любой записи в таблицу;
- `getItem(id): Flow<Item?>` — наблюдение одного товара;
- `insert(item)` — `suspend`, `OnConflictStrategy.IGNORE`;
- `update(item)` и `delete(item)` — `suspend`, аннотации `@Update` и `@Delete`.

Важное исправление. В исходном официальном проекте `getItem(id)` был объявлен
как `Flow<Item>` (непустой). После удаления открытого товара запрос возвращал
пустой результат, и Room выбрасывал `IllegalStateException: The query result
was empty, but expected a single row` — приложение падало при нажатии «Да» в
диалоге удаления. Тип изменён на `Flow<Item?>`, а репозиторий уже возвращал
`Flow<Item?>`. Теперь после удаления поток отдаёт `null`, навигация
возвращает к списку, падения нет. На это добавлен регрессионный тест
`daoGetItem_emitsNullAfterDelete`.

### База данных и репозиторий

[`data/InventoryDatabase.kt`](Inventory/app/src/main/java/com/example/inventory/data/InventoryDatabase.kt) —
`@Database(entities = [Item::class], version = 1, exportSchema = false)`,
наследник `RoomDatabase` с абстрактным `itemDao()`.
Экземпляр создаётся один раз по паттерну Singleton: `@Volatile private var
Instance`, двойная проверка и `synchronized(this)`, база
`Room.databaseBuilder(..., "item_database")` с
`fallbackToDestructiveMigration()`.

Слой данных скрыт за интерфейсом
[`ItemsRepository`](Inventory/app/src/main/java/com/example/inventory/data/ItemsRepository.kt):
`getAllItemsStream()`, `getItemStream(id)`, `insertItem`, `updateItem`,
`deleteItem`. Реализация
[`OfflineItemsRepository`](Inventory/app/src/main/java/com/example/inventory/data/OfflineItemsRepository.kt)
принимает `ItemDao` через конструктор и просто делегирует вызовы DAO.

### Ручное внедрение зависимостей и ViewModel

[`data/AppContainer.kt`](Inventory/app/src/main/java/com/example/inventory/data/AppContainer.kt):
интерфейс `AppContainer` содержит `itemsRepository`; `AppDataContainer`
создаёт `OfflineItemsRepository(InventoryDatabase.getDatabase(context).itemDao())`.
`InventoryApplication` хранит контейнер в `container`. Фабрика
[`ui/AppViewModelProvider.kt`](Inventory/app/src/main/java/com/example/inventory/ui/AppViewModelProvider.kt)
через `viewModelFactory`, `initializer`, `createSavedStateHandle()` и
`APPLICATION_KEY` передаёт репозиторий в четыре ViewModel.

ViewModel работают с базой только через репозиторий и корутины:

| ViewModel | Состояние и поведение |
|---|---|
| `HomeViewModel` | `getAllItemsStream().map { HomeUiState(it) }.stateIn(viewModelScope, WhileSubscribed(5000), HomeUiState())`; `HomeScreen` собирает состояние `collectAsState()` |
| `ItemEntryViewModel` | `itemUiState` с `mutableStateOf`, валидация непустых полей, `suspend saveItem()` вставляет товар; экран запускает `rememberCoroutineScope().launch { saveItem(); navigateBack() }` |
| `ItemEditViewModel` | получает `itemId` из `SavedStateHandle`, читает товар первым значением `getItemStream(id).filterNotNull().first()`, `suspend updateItem()` сохраняет изменения и возвращает назад через `navigateUp()` |
| `ItemDetailsViewModel` | `uiState: StateFlow<ItemDetailsUiState>` из потока товара; `outOfStock = quantity <= 0`; `reduceQuantityByOne()` в `viewModelScope` уменьшает остаток только при `quantity > 0`; `suspend deleteItem()` удаляет товар, затем экран делает `navigateBack()` |

Навигация Compose (`InventoryNavGraph.kt`) связывает `home`, `item_entry`,
`item_details/{itemId}` и `item_edit/{itemId}`. Кнопка «Продать» отключается
при нулевом остатке, «Удалить» открывает диалог подтверждения «Внимание /
Вы уверены, что хотите удалить товар? / Нет / Да».

Строки вынесены в [`res/values/strings.xml`](Inventory/app/src/main/res/values/strings.xml):
«Инвентарь», «Добавить товар», «Изменить товар», «Сведения о товаре»,
«Название товара*», «Цена товара*», «Количество на складе*», «Сохранить»,
«Продать», «Удалить», «На складе: %d», «*обязательные поля» и другие.
Цена форматируется по-русски: `120,50 ₽` (два знака после запятой, запятая,
рубль). Символ рубля задан явно, потому что на старых версиях Android
`Currency.getSymbol()` для `ru-RU` возвращал код `RUB`, а не `₽`.

### Скриншоты Inventory

| Пустой инвентарь | Добавление товара |
|---|---|
| ![Инвентарь: пустой список](docs/screenshots/Inventory_empty.png) | ![Инвентарь: форма нового товара](docs/screenshots/Inventory_add.png) |
| **Список из Room: два товара** | **Продажа: остаток Apples уменьшился с 12 до 10** |
| ![Инвентарь: список товаров](docs/screenshots/Inventory_list.png) | ![Инвентарь: сведения после продажи](docs/screenshots/Inventory_details_sold.png) |
| **Редактирование товара** | **Сведения после сохранения изменений** |
| ![Инвентарь: изменение товара](docs/screenshots/Inventory_edit.png) | ![Инвентарь: обновлённые сведения](docs/screenshots/Inventory_details.png) |
| **Подтверждение удаления** | **Список после удаления (состояние сохранилось после перезапуска)** |
| ![Инвентарь: диалог удаления](docs/screenshots/Inventory_delete_dialog.png) | ![Инвентарь: пустой список после удаления](docs/screenshots/Inventory_after_delete.png) |

### Тесты Inventory

| Вид | Класс | Тестов | Что проверяется |
|---|---|---:|---|
| JVM, `testDebugUnitTest` | `ItemFormattingTest` | 2 | формат цены `120,50 ₽`, `10,00 ₽`, округление дробной части |
| Инструментальные, `connectedDebugAndroidTest` | `ItemDaoTest` | 6 | вставка и авто-`id`; выборка всех товаров; получение по `id`; обновление; удаление нескольких товаров; `getItem` отдаёт `null` после удаления (регрессия) |

Отчёты:
[inventory-formatting-unit-tests.xml](docs/tests/inventory-formatting-unit-tests.xml),
[inventory-room-instrumented-tests.xml](docs/tests/inventory-room-instrumented-tests.xml).

## 2. Контрольное задание: Tasks, Room + DataStore

`Tasks` — оригинальное приложение, написанное для этой лабораторной работы.
Пакет `com.example.tasks`, приложения `TasksApplication` и `MainActivity`.

### Соответствие заданию

| Требование | Реализация |
|---|---|
| задачи с названием, временем и описанием на дату | `TaskItem` / `TaskEntity`: `title`, `description`, `dateEpochDay`, `timeMinutes` |
| создание задач на выбранную дату и время | экран «Новая задача»: дата берётся из выбранного дня, время выбирается в `TimePicker` (по умолчанию 12:00), проверяются название и описание |
| листать даты вперёд от сегодняшней | `HorizontalPager` на 7301 страницу (±3650 дней от сегодня), свайп по карточке даты и стрелки «Предыдущий/Следующий день»; подпись «Сегодня/Завтра/Вчера/день недели» |
| выбор даты через календарь | кнопка «Календарь» открывает Material3 `DatePickerDialog` на русском; выбранный день подтверждается кнопкой «Выбрать» |
| создание, удаление, редактирование задач | редактор с `insertTask`/`updateTask`; удаление из деталей с диалогом подтверждения; после сохранения/удаления навигация назад |
| просмотр деталей | отдельный экран: время крупно, дата и день недели, название, описание, кнопки «Редактировать» и «Удалить» |
| сортировка по дате (убывание/возрастание), по алфавиту | `TaskSortMode.DATE_ASC`, `DATE_DESC`, `TITLE_ASC`; сортировка в `TaskListViewModel` и чистой функции `sortTasks` |
| хранение задач в Room | `TaskEntity`, `TaskDao`, `TasksDatabase` |
| хранение даты и сортировки в DataStore | `UserPreferencesRepository` с ключами `selected_date_epoch_day` и `sort_mode` |
| DataStore передаётся в репозиторий как зависимость | `UserPreferencesRepository(private val dataStore: DataStore<Preferences>)`; экземпляр создан в `AppContainer` и передан в конструктор |

### Room: задачи в таблице `tasks`

[`data/TaskEntity.kt`](Tasks/app/src/main/java/com/example/tasks/data/TaskEntity.kt):

```kotlin
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val timeMinutes: Int
)
```

Дата хранится как `epochDay`, время — как число минут от полуночи
(`0..1439`). Доменная модель `TaskItem` в
[`model/TaskModels.kt`](Tasks/app/src/main/java/com/example/tasks/model/TaskModels.kt)
использует `LocalDate`; преобразование выполняет репозиторий.

[`data/TaskDao.kt`](Tasks/app/src/main/java/com/example/tasks/data/TaskDao.kt):

- `observeTasksForDate(epochDay): Flow<List<TaskEntity>>` —
  `SELECT * FROM tasks WHERE dateEpochDay = :epochDay ORDER BY timeMinutes ASC, id ASC`;
- `observeTask(id): Flow<TaskEntity?>` — детали и наблюдение изменений;
- `getTask(id): TaskEntity?` — разовое чтение для редактора;
- `insert` (`IGNORE`), `update`, `delete` — `suspend`-функции.

[`data/TasksDatabase.kt`](Tasks/app/src/main/java/com/example/tasks/data/TasksDatabase.kt) —
`@Database(entities = [TaskEntity::class], version = 1, exportSchema = false)`,
синглтон `tasks_database`. [`data/TaskRepository.kt`](Tasks/app/src/main/java/com/example/tasks/data/TaskRepository.kt):
интерфейс `TaskRepository` и `OfflineTaskRepository(taskDao)`, который
маппит `TaskEntity ↔ TaskItem`.

### DataStore: последняя дата и сортировка

[`data/AppContainer.kt`](Tasks/app/src/main/java/com/example/tasks/data/AppContainer.kt):
расширение `Context.taskSettingsDataStore by preferencesDataStore(name =
"task_settings")` создаёт единственный экземпляр. `DefaultAppContainer`
получает его в поле `settingsDataStore` и передаёт в
`UserPreferencesRepository(settingsDataStore)`.

[`data/SettingsRepository.kt`](Tasks/app/src/main/java/com/example/tasks/data/SettingsRepository.kt):

```kotlin
class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {
    override val settings = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { preferences ->
            UserSettings(
                selectedDateEpochDay = preferences[selectedDateKey],
                sortMode = TaskSortMode.entries.firstOrNull {
                    it.name == preferences[sortModeKey]
                } ?: TaskSortMode.DATE_ASC
            )
        }

    override suspend fun setSelectedDate(epochDay: Long) { ... }
    override suspend fun setSortMode(mode: TaskSortMode) { ... }
}
```

Ключи — `longPreferencesKey("selected_date_epoch_day")` и
`stringPreferencesKey("sort_mode")`. Неизвестное сохранённое значение режима
безопасно превращается в сортировку по возрастанию даты. Ошибка чтения
файла `IOException` не роняет приложение — поток отдаёт пустые настройки.

### DI и три ViewModel

`TasksApplication` создаёт `DefaultAppContainer(this)`, который лениво
предоставляет `taskRepository` и `settingsRepository`. Фабрики ViewModel
используют `APPLICATION_KEY` и передают зависимости через конструктор.

**`TaskListViewModel`** ([`ui/list/TaskListViewModel.kt`](Tasks/app/src/main/java/com/example/tasks/ui/list/TaskListViewModel.kt))
хранит `selectedDate`, `sortMode`, `isReady`; поток задач выбранного дня
получается через `selectedDate.flatMapLatest { taskRepository.observeTasksForDate(...) }`.
Итоговый `StateFlow<TaskListUiState>` собран через `combine(selectedDate,
sortMode, tasksFlow, isReady)` и `stateIn(viewModelScope, SharingStarted.Eagerly)`.
В `init` ViewModel читает первые настройки из DataStore: восстанавливает дату
(если её нет — сегодня), режим сортировки; дату вне диапазона ограничивает
±3650 дней и исправляет сохранённое значение. `selectDate` и `setSortMode`
сразу обновляют состояние и запускают `settingsRepository.setSelectedDate` /
`setSortMode` в `viewModelScope`. «Сегодня» подставляется через `DateProvider`,
что позволяет тестировать вчера/завтра без привязки к системным часам.

**`TaskDetailViewModel`** ([`ui/detail/TaskDetailViewModel.kt`](Tasks/app/src/main/java/com/example/tasks/ui/detail/TaskDetailViewModel.kt))
имеет собственный `StateFlow<TaskDetailUiState>` с `Loading`, `Success(task)`
и `NotFound`; `deleteTask()` — `suspend`, удаляет текущую задачу через
репозиторий. Экран после успешного удаления вызывает `onBack()`.

**`TaskEditorViewModel`** ([`ui/editor/TaskEditorViewModel.kt`](Tasks/app/src/main/java/com/example/tasks/ui/editor/TaskEditorViewModel.kt))
один для создания и редактирования. Для новой задачи состояние содержит
переданную дату, пустые поля и время 12:00; для редактирования `init` читает
задачу через `getTask(id)` и заполняет форму, а при отсутствии записи ставит
`notFound = true`. `save()` проверяет непустые название и описание, обрезает
пробелы, для новой задачи вызывает `insertTask`, для существующей —
`updateTask`. Ошибка базы перехватывается и показывается текстом «Не удалось
сохранить задачу. Попробуйте ещё раз.», `CancellationException`
пробрасывается. Возврат `true` сообщает экрану, что можно закрываться.

### Экран списка

[`ui/list/TaskListScreen.kt`](Tasks/app/src/main/java/com/example/tasks/ui/list/TaskListScreen.kt):

- верхняя панель «Задачи / Планировщик дел»;
- карточка даты: `HorizontalPager` с русской полной датой, подпись
  «Сегодня/Завтра/Вчера» или день недели; стрелки меняют страницу через
  `animateScrollToPage`, свайп двигает страницу;
- `LaunchedEffect(uiState.selectedDate)` синхронизирует pager с датой из
  DataStore/календаря; `snapshotFlow { pagerState.settledPage }.drop(1)` после
  свайпа вызывает `viewModel.selectDate`, сохраняя новый день;
- кнопки «Сегодня» и «Календарь»; `DatePickerDialog` с `rememberDatePickerState`;
- выпадающий список сортировки с текущим выбором и галочкой;
- счётчик с русским склонением: 0 задач, 1 задача, 2 задачи, 3 задачи, 5 задач;
- пустое состояние «На этот день задач нет» и подсказка;
- карточки задач: цветная плашка времени, название, описание в две строки,
  стрелка; нажатие открывает детали;
- `ExtendedFloatingActionButton` «Новая задача» передаёт выбранную дату в
  маршрут редактора.

Русские формы числа вычисляет `taskCountForm(count)` в
[`ui/common/TaskCountForm.kt`](Tasks/app/src/main/java/com/example/tasks/ui/common/TaskCountForm.kt)
по правилам 1/21/101 → «задача», 2–4/22–24 → «задачи», остальные → «задач».
Это сделано намеренно: системные `plurals` зависят от локали устройства, и
на английской прошивке для 2 и 3 выбиралась форма «other» — получалось
«2 задач». Собственная функция не зависит от локали.

### Остальные экраны и навигация

[`ui/TasksApp.kt`](Tasks/app/src/main/java/com/example/tasks/ui/TasksApp.kt) —
`NavHost` с маршрутами `tasks`, `task/{taskId}`, `new-task/{date}`,
`edit-task/{taskId}`. Каждый экран получает свою ViewModel с фабрикой:
список — `TaskListViewModel.Factory`, детали — `TaskDetailViewModel.factory(id)`,
редактор — `TaskEditorViewModel.factory(taskId?, date)`. После сохранения или
удаления выполняется `popBackStack`; возврат с деталей к списку сохраняет
ViewModel back stack, поэтому дата, сортировка и позиция не сбрасываются.

**Детали** ([`ui/detail/TaskDetailScreen.kt`](Tasks/app/src/main/java/com/example/tasks/ui/detail/TaskDetailScreen.kt)):
синяя карточка «Когда» с временем `ЧЧ:ММ`, датой и подписью дня; крупное
название; блок «Описание»; кнопки «Редактировать» и «Удалить». Удаление
выполняется только после подтверждения в `AlertDialog` «Удалить задачу? /
Задача «…» будет удалена без возможности восстановления. / Отмена / Удалить».

**Редактор** ([`ui/editor/TaskEditorScreen.kt`](Tasks/app/src/main/java/com/example/tasks/ui/editor/TaskEditorScreen.kt)):
карточка даты выполнения, поле «Название», кликабельное поле «Время» с
кнопкой «Изменить», многострочное поле «Описание», ошибки валидации под
полями, сообщение об ошибке сохранения, кнопки «Сохранить» и «Отмена».
Время выбирается в `TimePicker` с 24-часовым циферблатом в собственном
`Dialog`; кнопка «Готово» возвращает `hour * 60 + minute`. На экране
редактирования заголовок меняется на «Редактирование задачи», а поля
заполняются из Room.

### Сортировка

Функция `sortTasks(tasks, mode)` в
[`model/TaskSorting.kt`](Tasks/app/src/main/java/com/example/tasks/model/TaskSorting.kt):

| Режим | Ключи сортировки | Подпись |
|---|---|---|
| `DATE_ASC` | дата ↑, затем время ↑, затем `id` ↑ | «По дате: сначала ранние» |
| `DATE_DESC` | дата ↓, затем время ↓, затем `id` ↓ | «По дате: сначала поздние» |
| `TITLE_ASC` | `title.lowercase(ru-RU)` ↑, затем время ↑, затем `id` ↑ | «По алфавиту: А–Я» |

Экран показывает задачи одного выбранного дня, поэтому при сравнении дат они
равны и режимы по дате фактически упорядочивают по времени: ранние — от
09:30 к 18:15, поздние — от 18:15 к 09:30. Компаратор при этом использует
полную дату и время и готов к списку из нескольких дней. Алфавитный режим
сравнивает русские названия без учёта регистра; при равных названиях
порядок определяется временем и `id`.

Проверено вручную на трёх задачах одного дня:

| Задача | Время |
|---|---|
| Standup | 09:30 |
| Alpha review | 14:00 |
| Buy groceries | 18:15 |

`DATE_ASC`: Standup → Alpha review → Buy groceries.  
`DATE_DESC`: Buy groceries → Alpha review → Standup.  
`TITLE_ASC`: Alpha review → Buy groceries → Standup.

### Русский календарь, даты и числа

Даты форматируются вручную в
[`ui/common/DateFormatters.kt`](Tasks/app/src/main/java/com/example/tasks/ui/common/DateFormatters.kt):
месяцы в родительном падеже («27 декабря 2026»), дни недели
(«Понедельник» … «Воскресенье»), время `%02d:%02d`, относительные подписи
«Сегодня/Завтра/Вчера». Календарь Material3 на английской системе показывал
бы «Select date / December 2026», поэтому `MainActivity` в `attachBaseContext`
создаёт контекст с локалью `ru-RU`. Это переводит и `DatePicker`, и
`TimePicker`, и другие Material-компоненты; интерфейс приложения не зависит
от языка телефона. Пользовательские названия и описания задач — содержимое,
введённое пользователем, и не переводятся.

### Скриншоты Tasks

| Пустой день: «Завтра», 0 задач | Сортировка по дате: сначала ранние |
|---|---|
| ![Задачи: пустое состояние](docs/screenshots/Tasks_empty.png) | ![Задачи: список по возрастанию времени](docs/screenshots/Tasks_list_date_asc.png) |
| **Новая задача: название, время, описание** | **Выбор времени** |
| ![Задачи: заполненная форма](docs/screenshots/Tasks_editor.png) | ![Задачи: диалог выбора времени](docs/screenshots/Tasks_time_picker.png) |
| **Сортировка по дате: сначала поздние** | **Сортировка по алфавиту: А–Я** |
| ![Задачи: список по убыванию времени](docs/screenshots/Tasks_list_date_desc.png) | ![Задачи: список по алфавиту](docs/screenshots/Tasks_list_title_asc.png) |
| **Детали задачи** | **Удаление с подтверждением** |
| ![Задачи: экран деталей](docs/screenshots/Tasks_detail.png) | ![Задачи: диалог удаления](docs/screenshots/Tasks_delete_dialog.png) |
| **Русский календарь** | **Дата, выбранная из календаря** |
| ![Задачи: календарь Material3 на русском](docs/screenshots/Tasks_calendar.png) | ![Задачи: выбран четверг, 31 декабря 2026](docs/screenshots/Tasks_date_calendar.png) |

### Тесты Tasks

**JVM, `testDebugUnitTest` — 28 тестов:**

| Класс | Кол-во | Проверяемая логика |
|---|---:|---|
| `TaskSortingTest` | 4 | сортировка по дате ↑/↓, русский алфавит без учёта регистра, обратимость `pageForDate`/`dateForPage`, ограничение диапазона |
| `DateFormattersTest` | 5 | русские месяцы и дни недели, формат времени, относительные дни, преобразование миллисекунд календаря |
| `TaskCountFormTest` | 2 | формы 1/21/101, 2–4/22–24, исключения 11–14, нули и десятки |
| `TaskListViewModelTest` | 6 | восстановление даты/сортировки, дата по умолчанию, выбор дня и сохранение, смена сортировки и сохранение, реакция на изменения Room, ограничение сохранённой даты |
| `TaskEditorViewModelTest` | 7 | начальные значения, создание с обрезкой пробелов, ошибки пустых полей, загрузка редактируемой задачи, обновление, отсутствующая задача, ошибка БД |
| `TaskDetailViewModelTest` | 4 | `Success`, `NotFound`, удаление и переход в `NotFound`, отражение изменений из потока |

**Инструментальные, `connectedDebugAndroidTest` — 13 тестов:**

- `TaskDaoTest` — **7**: генерация `id` и запись всех полей, отсутствующая
  запись → `null`, фильтрация по дате и сортировка по времени, появление
  строки после вставки, обновление, удаление, наблюдение `observeTask`
  после изменения и удаления.
- `UserPreferencesRepositoryTest` — **6**: значения по умолчанию, сохранение
  даты, сохранение `DATE_DESC` и `TITLE_ASC`, совместное хранение даты и
  режима, чтение новым экземпляром репозитория, неизвестный режим →
  `DATE_ASC`.

Тесты используют in-memory Room (`Room.inMemoryDatabaseBuilder`),
`allowMainThreadQueries()` и `runBlocking`/`first()`; DataStore тестируется
на отдельном временном файле `PreferenceDataStoreFactory.create` с
уникальным именем и собственной областью корутин. Сеть не требуется.

Отчёты:
[formatting](docs/tests/tasks-date-formatters-unit-tests.xml),
[count-form](docs/tests/tasks-count-form-unit-tests.xml),
[sorting](docs/tests/tasks-sorting-unit-tests.xml),
[list-VM](docs/tests/tasks-list-viewmodel-unit-tests.xml),
[editor-VM](docs/tests/tasks-editor-viewmodel-unit-tests.xml),
[detail-VM](docs/tests/tasks-detail-viewmodel-unit-tests.xml),
[Room/DataStore instrumented](docs/tests/tasks-room-datastore-instrumented-tests.xml).

## Сборка и проверка

Требования: JDK 17, Android SDK с платформой API 37 и build-tools 36.0.0.
Путь к SDK задаётся `ANDROID_HOME` или локальным `local.properties`
(он в `.gitignore`).

На Windows из корня проекта:

```powershell
cd Inventory   # или Tasks
.\gradlew.bat assembleDebug testDebugUnitTest
```

Для инструментальных тестов нужен запущенный эмулятор или устройство
(API 26+):

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

`connectedDebugAndroidTest` сам устанавливает debug-APK и тестовый APK.
Если приложение уже установлено вручную, AGP может попытаться переустановить
его без `-r`; перед запуском такого прогона удалите пакет
`com.example.inventory` / `com.example.tasks` и его `.test`-пакет.

Полный отчёт — [docs/TEST_REPORT.md](docs/TEST_REPORT.md).

| Проект | JVM-тесты | Инструментальные тесты | Всего | Результат |
|---|---:|---:|---:|---|
| Inventory | 2 | 6 | 8 | 8 из 8 |
| Tasks | 28 | 13 | 41 | 41 из 41 |
| **Итого** | **30** | **19** | **49** | **49 из 49, 0 ошибок, 0 пропусков** |

Вручную на эмуляторе Android 8.0 (API 26, 1080 × 1920, 420 dpi) проверены:

- **Inventory**: пустой экран; добавление `Apples` (120.50, 12 шт.) и
  `Coffee` (89.90, 5 шт.); отображение цен в рублях; в деталях `Apples`
  двухкратная продажа 12 → 10; редактирование `Apples` → `Apples Green`,
  цена 135.00, остаток 8; сохранение и обновление деталей; диалог удаления;
  после исправления DAO удаление проходит без падения, список пустеет и
  состояние сохраняется после `force-stop` и нового запуска.
- **Tasks**: создание трёх задач через форму и `TimePicker` (09:30, 14:00,
  18:15); сортировки по дате ↑/↓ и по алфавиту дают разные ожидаемые
  порядки; детали `Alpha review`; изменение названия на `Alpha review v2`
  и времени на 15:30; удаление через диалог; переход к следующему дню
  стрелкой, возврат «Сегодня», свайп даты вперёд; выбор 31 декабря 2026
  через русский календарь; после `force-stop` и повторного запуска
  сохраняются задачи Room, выбранная дата (31 декабря) и режим «По алфавиту».

Подробности, имена всех тестов и последовательность ручных действий —
в [docs/TEST_REPORT.md](docs/TEST_REPORT.md).

## Документация

- [docs/TEST_REPORT.md](docs/TEST_REPORT.md) — окружение, все 49 тестов,
  ручные сценарии и найденные при проверке дефекты.
- [docs/tests/](docs/tests/) — 9 машиночитаемых XML-отчётов JUnit.
- [docs/screenshots/](docs/screenshots/) — 18 скриншотов с эмулятора.
- [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) — источник официального
  Inventory, лицензия Apache 2.0, оригинальность Tasks и используемые
  библиотеки.

## Ограничения учебной реализации

- Inventory использует `fallbackToDestructiveMigration()`: при изменении
  схемы без миграции данные будут удалены. Это учебный проект из методички.
- Tasks намеренно ограничивает листание дат диапазоном ±3650 дней от
  сегодняшней; выбранная вне него дата ограничивается краем диапазона.
- Tasks не отправляет уведомлений и не синхронизируется с сервером: это
  локальный планировщик с Room и Preferences DataStore.
- Скриншоты сделаны на эмуляторе с английской системной локалью. Интерфейс,
  календарь, формы числа и даты при этом русские; названия товаров и задач
  введены латиницей как пользовательские данные.
