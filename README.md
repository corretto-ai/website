# corretto.ai website

The source of [corretto.ai](https://corretto.ai): static pages in English and Italian, written in Java 25 and JX, a way to write React components in Java.

| Command | Result |
|---|---|
| `scripts/build` | Builds `dist/`. A browser renders each page and its content is kept in the HTML, so it reads without JavaScript |
| `scripts/tool Browser` | Serves `dist/` on http://127.0.0.1:4190 |
| `scripts/test` | Checks `dist/` in a browser: widths, links, languages, keyboard, contrast in every theme |
| `scripts/tool Look` | Pictures of the built site in `target/look` |
| `scripts/tool Art` | Redraws the share images, the icon and the GitHub images in `src/art/github` from the built site. Build again afterwards |

**You cannot build it from this repository alone yet.** The JX artifacts are not published. The scripts take them from the Maven cache of the Corretto application, which is private for now. `CORRETTO_CACHE` points to that cache. You also need Corretto 25 and Node 26.

## How it works

Every text is in `English.java` and `Italian.java`. The compiler refuses a missing one. Describe only what Corretto does today.

The screens on the page are not pictures. `Screen.jx` and the `*Screen.jx` files draw them with the colours of the chosen theme. The page calls them a preview with example data. Remove that note when the application looks like them.

The site starts with the `light` theme. `corretto` follows the system. The themes, `Brand.jx`, `Icon.jx` and the first lines of `site.css` come from the application.

Languages: Java, JX, HTML and CSS. The site has no backend, cookies or analytics: contact opens the visitor's email program. It is published on Cloudflare Pages by uploading `dist/`.

## License

No license is granted yet. It will be announced with the application. The themes belong to their authors, whose notices are in [theme-notices.txt](src/main/web/theme-notices.txt).

Questions: [info@corretto.ai](mailto:info@corretto.ai)
