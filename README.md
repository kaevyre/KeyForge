# KeyForge — магазин кастомних комп'ютерних аксесуарів

Лабораторна робота №4. Kotlin Multiplatform + Compose Multiplatform: Android, iOS, Desktop (JVM), Web (Wasm / JS).

Дизайн «Retro Keycap»: кремовий фон, іржаво-помаранчевий, гірчичний і бірюзовий акценти, товсті контури та «кейкапні» тіні під кнопками.

## Що зроблено за завданням

| # | Вимога | Де в проєкті |
|---|--------|--------------|
| 1 | Новий KMP-проєкт | цей репозиторій (`androidApp`, `iosApp`, `desktopApp`, `webApp`, `shared`) |
| 2 | Дизайн за допомогою ШІ | макети двох варіантів (Dark Gaming та Retro Keycap), обрано Retro |
| 3 | Кастомна тема (кольори, шрифти) | [`presentation/theme`](shared/src/commonMain/kotlin/ua/chnu/kmp/presentation/theme) — `KeyForgeTheme`, світла й темна палітри, шрифти Rubik / Rubik Mono One / IBM Plex Mono у [`composeResources/font`](shared/src/commonMain/composeResources/font) |
| 4 | Kermit + multiplatform-settings | логування з тегами (`Preferences`, `Cart`, `Catalog`, `Navigation`, `Ktor`…), налаштування в [`AppPreferencesRepository`](shared/src/commonMain/kotlin/ua/chnu/kmp/data/settings/AppPreferencesRepository.kt): мова, тема, сповіщення, чи пройдено онбординг |
| 5 | Онбординг на `Pager` (3–5 слайдів) | [`OnboardingScreen`](shared/src/commonMain/kotlin/ua/chnu/kmp/presentation/onboarding/OnboardingScreen.kt) — `HorizontalPager` на 4 слайди з індикатором, «Далі / Назад / Пропустити» |
| 6 | Локалізація UA / EN | [`values/strings.xml`](shared/src/commonMain/composeResources/values/strings.xml) і [`values-uk/strings.xml`](shared/src/commonMain/composeResources/values-uk/strings.xml); мову можна змінити прямо в застосунку ([`LocalAppLocale`](shared/src/commonMain/kotlin/ua/chnu/kmp/presentation/localization/AppLocale.kt), expect/actual для кожної платформи) |

## Екрани

- **Онбординг** — 4 слайди, перемикач UA/EN; показується лише при першому запуску.
- **Каталог** — пошук, фільтр за категоріями, банер конструктора, картки товарів.
- **Конструктор** — колорвей, світчі, профіль кейкапів, гравіювання, живе прев'ю клавіатури та ціна.
- **Кошик** — список, видалення, сума, оформлення замовлення.
- **Налаштування** — мова, тема (темна / світла / системна), сповіщення, «показати ознайомлення знову».

Каталог поки локальний (`LocalProductRepository`), ціни — приклади. Мережевий шар (Ktor, dummyjson) з попередньої лабораторної залишено для наступних робіт.

## Запуск

- Android: `./gradlew :androidApp:assembleDebug`
- Desktop: `./gradlew :desktopApp:run`
- Web (Wasm): `./gradlew :webApp:wasmJsBrowserDevelopmentRun`
- Web (JS): `./gradlew :webApp:jsBrowserDevelopmentRun`
- iOS: відкрити [`/iosApp`](./iosApp) у Xcode

Тести: `./gradlew :shared:jvmTest`

Шрифти — Google Fonts, ліцензія SIL Open Font License.

Фото товарів надав автор проєкту (архів `pictures.rar`), обрізані під картку каталогу 640×500 і лежать у [`composeResources/drawable`](shared/src/commonMain/composeResources/drawable) як `product_*.jpg`.

## Лабораторна робота №8 — домашня сторінка з пагінацією (Paging 3)

Після входу відкривається вкладка **Головна** (`MainTab.HOME`, колишній «Каталог») — список товарів із реального API проєкту `net` (Catalog через `Platform.ApiGateway`).

| # | Вимога | Де в проєкті |
|---|--------|--------------|
| 1 | Залежності `androidx.paging:paging-common` / `paging-compose` | [`libs.versions.toml`](gradle/libs.versions.toml), [`shared/build.gradle.kts`](shared/build.gradle.kts) (`commonMain`) |
| 2 | API-сервіс з методом однієї сторінки | [`ProductsApi.getItems(page, size)`](shared/src/commonMain/kotlin/ua/chnu/kmp/data/products/ProductsApi.kt) → `GET /api/products?page=&pageSize=`; у відповіді `items`, `totalCount`, `hasNext` |
| 3 | Репозиторій — `suspend`-функція з обгорткою результату | [`ProductsRepository.getProductsPage`](shared/src/commonMain/kotlin/ua/chnu/kmp/domain/products/ProductsRepository.kt) повертає `Result<ProductsPage>`; типів Paging у data/domain немає |
| 4 | Use case + DI | [`GetProductsPageUseCase`](shared/src/commonMain/kotlin/ua/chnu/kmp/domain/products/GetProductsPageUseCase.kt), реєстрація в [`AppModule`](shared/src/commonMain/kotlin/ua/chnu/kmp/di/AppModule.kt) |
| 5 | `PagingSource` | [`ProductsPagingSource`](shared/src/commonMain/kotlin/ua/chnu/kmp/presentation/products/ProductsPagingSource.kt): `params.key ?: 1`, `nextKey = null` коли `hasNext == false`, помилки → `LoadResult.Error`, `getRefreshKey = null` |
| 6 | ViewModel | [`ProductsViewModel`](shared/src/commonMain/kotlin/ua/chnu/kmp/presentation/products/ProductsViewModel.kt): `Pager(PagingConfig(pageSize = 20, initialLoadSize = 20, enablePlaceholders = false))`, `flow.cachedIn(viewModelScope)` |
| 7 | UI | [`ProductsScreen`](shared/src/commonMain/kotlin/ua/chnu/kmp/presentation/products/ProductsScreen.kt): `collectAsLazyPagingItems()`, `LazyColumn` з `itemKey { it.id }`, індикатори refresh/append, помилка з кнопкою «Повторити» (`retry()`), кнопка «Оновити» (`refresh()`) |
| 9 | Список-деталі | ширина ≥ medium (планшет, desktop, web) — дві панелі; телефон — список → деталі з кнопкою «Назад» |

Логін тепер іде на `POST /auth/login` (Auth Service), access-токен зберігається в пам'яті (`SessionStorage`) і додається до запитів каталогу.

### Запуск разом із бекендом

1. Запустити `net` (Aspire AppHost або окремо Gateway + Auth + Catalog); Gateway слухає `http://localhost:5100`.
2. Увійти: `admin` / `Admin123!` (seed Auth Service).
3. Адреса Gateway задається в `platformApiBaseUrl()` ([`data/common`](shared/src/commonMain/kotlin/ua/chnu/kmp/data/common/ApiConfig.kt)): Android-емулятор — `10.0.2.2:5100`, решта — `localhost:5100`. Для фізичного пристрою вкажіть IP комп'ютера.

Зміни в `net` для цієї лабораторної: у JWT Auth Service додано claim `scope = products.read` (інакше Catalog відповідає 403), у Gateway увімкнено CORS (для web-клієнта).
