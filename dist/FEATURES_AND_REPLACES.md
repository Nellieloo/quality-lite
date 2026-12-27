# Quality Lite: функции и какие моды он заменяет

Quality Lite — один лёгкий мод вместо большой пачки мелких. Все механики написаны с нуля по мотивам оригиналов (кода закрытых лицензий нет; текстуры Fancy Toasts, Screenshot Viewer и World Play Time взяты по лицензии MIT, тексты лицензий лежат внутри jar). Всё включается и настраивается в одном файле `config/qualitylite.toml`, у каждой механики есть свой выключатель.

Версии: **Forge 1.20.1** и **NeoForge 1.21.1**. Различия: «My Server Is Compatible» есть только на 1.20.1; в 1.21.1 зачарования «Провокация» и «Приманка» являются данными, их выключатели гасят действие, но не прячут зачарования.

Колонка «Где нужен» — где мод должен стоять: **К** — только клиент, **С** — сервер (одиночная игра тоже), **К+С** — и там и там.

## 1. Геймплей и мир

| Функция (раздел конфига) | Что делает | Где | Заменяет / идея |
|---|---|---|---|
| Bigger Stacks (`bigger_stacks`) | свои размеры стаков для блоков, предметов, книг, зелий, еды и отдельных предметов. **По умолчанию выключено** | К+С | Bigger Stacks |
| Beds Don't Explode (`beds_dont_explode`) | кровать в Незере и Крае не взрывается, пишет «нельзя спать» | С | Beds Don't Explode |
| Break My Fall (`break_my_fall`) | урон от падения в воду, ломающиеся при падении блоки, сено | С | Break My Fall |
| Comfortable Campfires (`comfortable_campfires`) | костёр даёт эффекты (по умолчанию регенерацию) игрокам рядом | С | Comfortable Campfires |
| Harder Monster Boats (`harder_monster_boats`) | монстры не садятся в лодки, получив урон выпрыгивают | С | Harder Monster Boats / Finer Boat Control |
| Tree Chop (`tree_chop`) | валка деревьев ударами, листва облетает, режим переключается клавишей | С (+клавиша на К) | HT's TreeChop |
| Thorny Bush Protection (`thorny_bush_protection`) | штаны защищают от ягодных кустов | С | Thorny Bush Protection |
| Sitting / Lying (`sitting`, `lying`) | сесть (Z) и лечь (X) где угодно | К+С | Personality (только сидение и лежание) |
| Зацеп за уступ (`ledge_climb`) | в прыжке перед уступом удерживать ЛКМ: персонаж повисает, `A`/`D` двигают вдоль края, пробел подтягивает | К+С | Ledge Climb |
| Universal Bone Meal (`universal_bone_meal`) | костная мука растит кактус, тростник, незерский нарост, хорус | С | Universal Bone Meal |
| NoRaidTotems (`no_raid_totems`) | с рейдеров не выпадают тотемы бессмертия | С | NoRaidTotems |
| Harder Spawners (`harder_spawners`) | спавнер дольше ломается, мстит, выходит из строя | С | Harder Spawners |
| Aggro Fix (`aggro_fix`) | моб идёт на того, кто нанёс больше урона; зачарования «Провокация» и «Приманка» | С | Aggro Fix |
| NetherPortalFix (`nether_portal_fix`) | возвращаешься через тот же портал, из которого вошёл | С | NetherPortalFix |
| Falling Snow (`falling_snow`) | слой снега падает без опоры и копится | С | Falling Snow |
| Пчёлы (`realistic_bees`, `bee_fix`) | пчёлы мельче, больше в улье, исправления багов | К+С | Realistic Bees, Bee Fix |
| Beenfo (`bee_info`) | в подсказке улья: пчёлы и мёд | К | Beenfo / More Bee Info |
| Easy Anvils (`easy_anvils`) | предметы остаются в наковальне и лежат на ней; ремонт не дорожает | К+С | Easy Anvils |
| Easy Magic (`easy_magic`) | предмет и лазурит остаются в столе зачарований и парят над ним; кнопка переброса | К+С | Easy Magic |
| No Lava Dripping (`no_lava_dripping`) | котёл не наполняется лавой из капающего камня. Включено | С | No Lava Dripping |
| «Зомби-апдейт» (`zombie_update`) | зомби-малыши: нет совсем / бегуны; без зомби-жителей и их малышей; без фантомов; нельзя проспать ночь; плавный сон; длина дня и ночи; скорость роста растений. Всё выключено по умолчанию | С | No Baby Zombies и подобные настройки |
| No Experimental Warning (`no_experimental_warning`) | не показывает предупреждение об экспериментальных настройках при создании мира. Включено | К | Yeetus Experimentus |
| My Server Is Compatible (`my_server_is_compatible`, только 1.20.1) | в списке серверов нет «Incompatible FML modded server» | К | My Server Is Compatible |

## 2. Интерфейс и управление

| Функция (раздел конфига) | Что делает | Где | Заменяет / идея |
|---|---|---|---|
| Smooth Swapping (`smooth_swapping`) | плавная анимация перемещения предметов | К | Smooth Swapping |
| Better Advancements (`better_advancements`) | большое окно достижений со вкладками | К | Better Advancements |
| Clickable Advancements (`clickable_advancements`) | достижение в чате открывает окно на нужной вкладке | К | Clickable Advancements |
| Fancy Toasts (`fancy_toasts`) | тосты выезжают сверху по центру, 8 стилей | К | Fancy Toasts (Better Advancements) |
| Effect Insights (`effect_insights`) | подсказка с описанием эффекта при наведении на значок | К | Effect Insights, Just Enough Effect Descriptions, Potion Descriptions |
| Hide Key Binding (`hide_key_binding`) | скрывает клавиши и категории из списка управления | К | Hide Key Binding |
| InvMove (`inv_move`) | ходьба, бег, прыжок и приседание с открытым экраном (в т. ч. поддержка модовых экранов) | К | InvMove, InvMove Compats |
| Mouse Tweaks (`mouse_tweaks`) | перетаскивание предметов зажатой кнопкой, перенос колёсиком | К | Mouse Tweaks |
| Accurate Block Placement (`accurate_block_placement`) | точная постановка блоков при зажатой кнопке | К | Accurate Block Placement Reforked |
| Cut Through (`cut_through`) | удар проходит сквозь траву и цветы | К | Cut Through |
| Realistic Nametag (`realistic_nametag`) | имя над существом не видно сквозь блоки | К | Realistic Nametag |
| Dynamic Crosshair (`dynamic_crosshair`) | прицел виден только когда нужен (скрытие, без остальных функций оригинала) | К | Dynamic Crosshair (частично) |
| Crafting Tweaks (`crafting_tweaks`) | три кнопки у сетки крафта: повернуть, разложить поровну, очистить | К | Crafting Tweaks (только эти кнопки) |
| Overflowing Bars (`overflowing_bars`) | здоровье и броня рядом из десяти значков, избыток слоями цвета | К | Overflowing Bars |
| Mining Speed Info (`mining_speed_info`) | скорость и уровень добычи в подсказке инструмента, в т. ч. в строке Quark | К | Mining Speed Info |
| Анимация чата (`chat_animation`) | новые сообщения плавно поднимают чат, строка ввода выезжает | К | EaseGUI |
| Пинг числом (`better_ping`) | пинг игроков в списке по Tab | К | Better Ping Display |
| Метки новых предметов (`item_highlighter`) | звёздочка на только что полученном | К | Item Highlighter |
| Есть всегда (`always_eat`, выключено) | еда при полной шкале голода | К+С | Always Eat |
| Chat Heads (`chat_heads`) | голова игрока перед сообщением в чате | К | Chat Heads |
| Screenshot Viewer (`screenshot_viewer`) | экран со всеми скриншотами | К | Screenshot Viewer |
| World Play Time (`world_play_time`) | время игры в списке миров | К | World Play Time |
| Dark Window Bar (`dark_window_bar`) | тёмная верхняя полоса окна на Windows | К | Dark Window Bar |
| Clean View (`clean_view`) | не видны частицы своих эффектов от первого лица | К | Clean View |
| Remove Mouseover Highlight (`remove_mouseover_highlight`) | скрывает обводку блока под прицелом | К | Remove Mouseover Highlight |
| Анимации меню (`menu_animation`, `button_hover_zoom`, `menu_blur`) | кнопки выезжают по очереди, растут под курсором, фон размывается плавно | К | EaseGUI, Subtle GUI Tweaks |
| Слоты и предметы (`no_slot_highlight`, `item_hover_zoom`, `item_wiggle`) | предмет под курсором растёт, предмет на курсоре качается | К | Immersive UI, Subtle GUI Tweaks |

## 3. Служебное

| Функция | Что делает | Заменяет / идея |
|---|---|---|
| Конфиги по умолчанию (папка `config/defaultconfigs`, без секции в toml) | копирует настройки (options.txt и другие) в новую сборку при первом запуске | Default Options, Configured Defaults |
| Resource Pack Overrides (`config/resourcepackoverrides.json`) | включает, фиксирует и скрывает ресурспаки, формат как у оригинала | Resource Pack Overrides |

Функции «без тени текста», «без книги рецептов» и Fast Quit перенесены в отдельный мод **[StarWine] Optimization**.

## Что можно удалить из сборки

Если Quality Lite стоит в сборке, эти моды больше не нужны (отдельные пункты см. примечания ниже):
Bigger Stacks, Smooth Swapping, Better Advancements, Beds Don't Explode, Break My Fall, Clean View, Comfortable Campfires, Dark Window Bar, Accurate Block Placement Reforked, Harder Monster Boats, Mouse Tweaks, Remove Mouseover Highlight, TreeChop, My Server Is Compatible, Clickable Advancements, Thorny Bush Protection, World Play Time, Universal Bone Meal, NoRaidTotems, Harder Spawners, Aggro Fix, Chat Heads, Screenshot Viewer, Mining Speed Info, NetherPortalFix, Falling Snow, Realistic Bees, Bee Fix, Beenfo, Cut Through, Realistic Nametag, Fancy Toasts, Effect Insights, Hide Key Binding, InvMove (+ Compats), Easy Anvils, Easy Magic, Overflowing Bars, Resource Pack Overrides, Default Options / Configured Defaults, EaseGUI, Subtle GUI Tweaks, No Lava Dripping, No Baby Zombies, Yeetus Experimentus, Ledge Climb.

Примечания:

* **Personality** заменён только в части сидения и лежания; остальные позы (приветствие, прыжок и другие) в Quality Lite нет.
* **Crafting Tweaks** заменён только тремя кнопками у сетки крафта; если нужны остальные функции мода (кнопки для модовых верстаков, свои настройки), оставьте его: при установленном Crafting Tweaks кнопки Quality Lite отключаются сами.
* **Dynamic Crosshair** повторён только скрытием прицела.
* **Immersive UI** и **Subtle GUI Tweaks** повторены только анимациями слотов, предметов и кнопок.
* **Bigger Stacks**: в Quality Lite раздел по умолчанию выключен; включите `bigger_stacks.enabled = true` (на сервере и всех клиентах одинаково).
* Версия с `zombie_update` нужна на сервере; `no_experimental_warning` работает только на клиенте.
