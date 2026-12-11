# Скриншоты проверки ЛР5

Все снимки — web-таргет (wasm) в браузере, потому что он показывает общие
экраны и адаптив; Android проверялся на эмуляторе, но снимки не сохранились
после очистки `/tmp`.

- `web-two-pane-russian.png` — 846 px, две панели, русский, офлайн-каталог и деталь.
- `web-two-pane-dark-en.png` — две панели, английский, тёмная тема.
- `web-single-pane-700.png` — 700 px, одна панель.
- `web-offline-catalog.png` — неверный base URL, каталог из кэша и плашка офлайна.
- `web-offline-catalog-detail.png` — офлайн-каталог + кэшированная деталь в правой панели.
- `web-corrupt-cache-error.png` — битый ключ кэша в localStorage: экран ошибки, не падение.
- `web-cors-detail-error.png` — CORS detail/vendor: экран ошибки с повтором, не uncaught-overlay.

Для PR достаточно 3–5 штук: две панели, одна панель, офлайн и битый кэш.