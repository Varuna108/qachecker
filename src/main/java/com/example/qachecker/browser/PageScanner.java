package com.example.qachecker.browser;

import com.example.qachecker.browser.PageScanResult.ConsoleEntry;
import com.example.qachecker.browser.PageScanResult.FieldInfo;
import com.example.qachecker.browser.PageScanResult.FormInfo;
import com.example.qachecker.browser.PageScanResult.ImageInfo;
import com.example.qachecker.browser.PageScanResult.LinkInfo;
import com.example.qachecker.browser.PageScanResult.NetworkEntry;
import com.example.qachecker.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.ViewportSize;
import com.microsoft.playwright.options.WaitUntilState;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Открывает страницу в свежем контексте и собирает всё, что нужно аудитору:
 * консоль, сеть, изображения, ссылки, формы, поля и компактное ARIA-дерево
 * с рефами. Живость ссылок проверяет {@link LinkChecker}.
 */
@Component
public class PageScanner {

    /**
     * Собирает в одной evalu-ции: images/links/forms/inputs + ARIA-дерево.
     * Интерактивным элементам выдаётся data-qc-ref="rN" (для будущих AI-шагов).
     */
    static final String COLLECT_JS = """
            (() => {
              const SKIP = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'TEMPLATE', 'BASE', 'LINK', 'META', 'HEAD']);
              const INTERACTIVE_ROLES = ['button', 'link', 'textbox', 'checkbox', 'radio', 'switch',
                'menuitem', 'menuitemcheckbox', 'menuitemradio', 'tab', 'option', 'combobox',
                'searchbox', 'slider', 'scrollbar'];
              const collapse = (s) => (s || '').replace(/\\s+/g, ' ').trim();
              const inputTypeOf = (el) => (el.type || '').toLowerCase();
              const roleOf = (el) => {
                const explicit = el.getAttribute('role');
                if (explicit) return explicit;
                const tag = el.tagName;
                if (tag === 'INPUT') {
                  const t = inputTypeOf(el);
                  if (t === 'checkbox') return 'checkbox';
                  if (t === 'radio') return 'radio';
                  if (t === 'submit' || t === 'button' || t === 'reset') return 'button';
                  if (t === 'search') return 'searchbox';
                  if (t === 'hidden' || t === 'image') return null;
                  return 'textbox';
                }
                if (tag === 'SELECT') return el.multiple ? 'listbox' : 'combobox';
                if (tag === 'TEXTAREA') return 'textbox';
                if (tag === 'A') return 'link';
                if (tag === 'BUTTON') return 'button';
                if (/^H[1-6]$/.test(tag)) return 'heading';
                if (tag === 'IMG') return 'img';
                return null;
              };
              const isInteractive = (el) => {
                if (el.tagName === 'INPUT') {
                  const t = inputTypeOf(el);
                  if (t === 'hidden' || t === 'image') return false;
                }
                const role = roleOf(el);
                if (role && INTERACTIVE_ROLES.includes(role)) return true;
                if (el.hasAttribute('onclick')) return true;
                const ti = el.getAttribute('tabindex');
                if (ti !== null && parseInt(ti, 10) >= 0) return true;
                return false;
              };
              const labelledByText = (el) => {
                const ids = el.getAttribute('aria-labelledby');
                if (!ids) return '';
                const parts = ids.split(/\\s+/)
                  .map((i) => document.getElementById(i))
                  .filter(Boolean);
                return collapse(parts.map((p) => p.textContent).join(' '));
              };
              const nameOf = (el) => {
                const al = el.getAttribute('aria-label');
                if (al && al.trim()) return collapse(al).slice(0, 80);
                const lb = labelledByText(el);
                if (lb) return lb.slice(0, 80);
                if (el.labels && el.labels.length) {
                  const lt = collapse(el.labels[0].textContent);
                  if (lt) return lt.slice(0, 80);
                }
                const tag = el.tagName;
                if ((tag === 'INPUT' || tag === 'TEXTAREA')) {
                  const ph = el.getAttribute('placeholder');
                  if (ph && ph.trim()) return collapse(ph).slice(0, 80);
                }
                if (tag === 'INPUT' && el.type === 'submit') {
                  const v = el.getAttribute('value');
                  if (v && v.trim()) return collapse(v).slice(0, 80);
                }
                const ti = el.getAttribute('title');
                if (ti && ti.trim()) return collapse(ti).slice(0, 80);
                if (['BUTTON', 'A', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'SUMMARY'].includes(tag)) {
                  const t = collapse(el.textContent).slice(0, 80);
                  if (t) return t;
                }
                return '';
              };
              let refN = 0;
              let nodeCount = 0;
              const walk = (el, depth) => {
                if (depth > 14 || nodeCount > 6000) return null;
                const tag = el.tagName;
                if (SKIP.has(tag) || tag === 'svg' || tag === 'SVG') return null;
                if (el.hidden) return null;
                if (el.getAttribute('aria-hidden') === 'true') return null;
                nodeCount++;
                const node = { tag: tag.toLowerCase() };
                const role = roleOf(el);
                if (role) node.role = role;
                const name = nameOf(el);
                if (name) node.name = name;
                if (isInteractive(el)) {
                  node.ref = 'r' + (++refN);
                  el.setAttribute('data-qc-ref', node.ref);
                }
                const children = [];
                for (const child of el.children) {
                  const c = walk(child, depth + 1);
                  if (c) children.push(c);
                }
                if (children.length) node.children = children;
                return node;
              };
              const abs = (u) => { try { return new URL(u, document.baseURI).href; } catch (e) { return u; } };
              const images = [];
              const links = [];
              const forms = [];
              const inputs = [];
              for (const img of document.images) {
                const imgRole = (img.getAttribute('role') || '').trim().toLowerCase();
                images.push({
                  src: img.currentSrc || img.src || '',
                  naturalWidth: img.naturalWidth,
                  naturalHeight: img.naturalHeight,
                  complete: img.complete,
                  hasAlt: img.getAttribute('alt') !== null,
                  lazy: (img.getAttribute('loading') || '').toLowerCase() === 'lazy',
                  ariaHidden: img.getAttribute('aria-hidden') === 'true'
                    || imgRole === 'presentation' || imgRole === 'none'
                });
              }
              const seen = new Set();
              for (const a of document.links) {
                const href = a.getAttribute('href') || '';
                if (!href || /^(javascript:|mailto:|tel:|#)/.test(href)) continue;
                const absHref = abs(href);
                const dedupeKey = absHref.split('#')[0];
                if (seen.has(dedupeKey)) continue;
                seen.add(dedupeKey);
                links.push({ href: absHref, text: collapse(a.textContent).slice(0, 80) });
              }
              const labelOf = (el) => {
                if (el.labels && el.labels.length) {
                  const t = collapse(el.labels[0].textContent);
                  if (t) return t;
                }
                const al = el.getAttribute('aria-label');
                if (al && al.trim()) return collapse(al);
                const lb = labelledByText(el);
                if (lb) return lb;
                const ti = el.getAttribute('title');
                if (ti && ti.trim()) return collapse(ti);
                return '';
              };
              const isField = (el) => {
                const t = inputTypeOf(el);
                return !(t === 'hidden' || t === 'submit' || t === 'button' || t === 'reset' || t === 'image');
              };
              const fieldInfo = (el) => ({
                tag: el.tagName.toLowerCase(),
                type: inputTypeOf(el) || el.tagName.toLowerCase(),
                name: el.name || '',
                id: el.id || '',
                required: !!el.required,
                label: labelOf(el),
                placeholder: el.getAttribute('placeholder') || ''
              });
              for (const el of document.querySelectorAll('input, select, textarea')) {
                if (isField(el)) inputs.push(fieldInfo(el));
              }
              for (const f of document.forms) {
                const fields = [];
                for (const el of f.querySelectorAll('input, select, textarea')) {
                  if (isField(el)) fields.push(fieldInfo(el));
                }
                const action = f.getAttribute('action');
                forms.push({
                  name: f.name || f.id || '',
                  method: (f.getAttribute('method') || 'get').toLowerCase(),
                  action: action ? abs(action) : (f.action || ''),
                  fields
                });
              }
              const tree = walk(document.body, 0);
              return JSON.stringify({
                title: document.title,
                images: images,
                links: links,
                forms: forms,
                inputs: inputs,
                tree: tree
              });
            })()
            """;

    private final AppProperties props;
    private final BrowserService browserService;
    private final LinkChecker linkChecker;
    private final ObjectMapper objectMapper;

    public PageScanner(AppProperties props, BrowserService browserService,
            LinkChecker linkChecker, ObjectMapper objectMapper) {
        this.props = props;
        this.browserService = browserService;
        this.linkChecker = linkChecker;
        this.objectMapper = objectMapper;
    }

    public PageScanResult scan(String url, Path screenshotsDir) throws IOException {
        long start = System.nanoTime();
        Browser browser = browserService.browser();
        List<ConsoleEntry> console = new CopyOnWriteArrayList<>();
        List<NetworkEntry> network = new CopyOnWriteArrayList<>();

        String title;
        String finalUrl;
        String treeJson;
        List<ImageInfo> images;
        List<LinkInfo> links;
        List<FormInfo> forms;
        List<FieldInfo> inputs;
        Path desktop;
        Path mobile;

        try (BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                .setViewportSize(new ViewportSize(props.getBrowser().getViewportWidth(),
                        props.getBrowser().getViewportHeight())))) {
            Page page = context.newPage();
            page.onConsoleMessage(msg -> console.add(new ConsoleEntry(String.valueOf(msg.type()), msg.text(), null)));
            page.onPageError(err -> console.add(new ConsoleEntry("pageerror", err, null)));
            page.onRequestFailed(req -> network.add(new NetworkEntry(req.url(), req.method(),
                    String.valueOf(req.resourceType()), -1, req.failure())));
            page.onResponse(res -> {
                if (res.status() >= 400) {
                    network.add(new NetworkEntry(res.url(), res.request().method(),
                            String.valueOf(res.request().resourceType()), res.status(), null));
                }
            });

            page.navigate(url, new Page.NavigateOptions()
                    .setTimeout(props.getScan().getNavigationTimeoutMs())
                    .setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
            try {
                page.waitForLoadState(LoadState.NETWORKIDLE, new Page.WaitForLoadStateOptions()
                        .setTimeout(props.getScan().getSettleTimeoutMs()));
            } catch (Exception ignored) {
                // страница не успокоилась за settle-budget — это не ошибка, а данные для аудита
            }

            title = page.title();
            finalUrl = page.url();

            JsonNode collected = objectMapper.readTree((String) page.evaluate(COLLECT_JS));
            images = parseImages(collected.path("images"));
            links = parseLinks(collected.path("links"));
            forms = parseForms(collected.path("forms"));
            inputs = parseFields(collected.path("inputs"));
            treeJson = collected.hasNonNull("tree") ? collected.get("tree").toString() : null;

            long ts = System.currentTimeMillis();
            desktop = screenshotsDir.resolve("scan-" + ts + "-desktop.png");
            page.screenshot(new Page.ScreenshotOptions().setPath(desktop));

            mobile = screenshotsDir.resolve("scan-" + ts + "-mobile.png");
            try (BrowserContext mobileCtx = browser.newContext(new Browser.NewContextOptions()
                    .setViewportSize(new ViewportSize(props.getBrowser().getMobileViewportWidth(),
                            props.getBrowser().getMobileViewportHeight())))) {
                Page mobilePage = mobileCtx.newPage();
                mobilePage.navigate(url, new Page.NavigateOptions()
                        .setTimeout(props.getScan().getNavigationTimeoutMs())
                        .setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
                try {
                    mobilePage.waitForLoadState(LoadState.NETWORKIDLE, new Page.WaitForLoadStateOptions()
                            .setTimeout(props.getScan().getSettleTimeoutMs()));
                } catch (Exception ignored) {
                    // мобильный контекст не успокоился — не ошибка
                }
                mobilePage.screenshot(new Page.ScreenshotOptions().setPath(mobile));
            }
        }

        // контекст уже закрыт — живость ссылок проверяем на чистом Playwright
        List<LinkInfo> checkedLinks = linkChecker.check(links);
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        return new PageScanResult(url, finalUrl, title, durationMs, console, network, images, checkedLinks,
                forms, inputs, treeJson, desktop.toString(), mobile.toString());
    }

    private static List<ImageInfo> parseImages(JsonNode array) {
        List<ImageInfo> out = new ArrayList<>();
        for (JsonNode n : array) {
            out.add(new ImageInfo(
                    n.path("src").asText(""),
                    n.path("naturalWidth").asInt(0),
                    n.path("naturalHeight").asInt(0),
                    n.path("complete").asBoolean(false),
                    n.path("hasAlt").asBoolean(false),
                    n.path("lazy").asBoolean(false),
                    n.path("ariaHidden").asBoolean(false)));
        }
        return out;
    }

    private static List<LinkInfo> parseLinks(JsonNode array) {
        List<LinkInfo> out = new ArrayList<>();
        for (JsonNode n : array) {
            out.add(new LinkInfo(n.path("href").asText(""), n.path("text").asText(""), null, null));
        }
        return out;
    }

    private static List<FormInfo> parseForms(JsonNode array) {
        List<FormInfo> out = new ArrayList<>();
        for (JsonNode n : array) {
            out.add(new FormInfo(
                    n.path("name").asText(""),
                    n.path("method").asText("get"),
                    n.path("action").asText(""),
                    parseFields(n.path("fields"))));
        }
        return out;
    }

    private static List<FieldInfo> parseFields(JsonNode array) {
        List<FieldInfo> out = new ArrayList<>();
        for (JsonNode n : array) {
            out.add(new FieldInfo(
                    n.path("tag").asText(""),
                    n.path("type").asText(""),
                    n.path("name").asText(""),
                    n.path("id").asText(""),
                    n.path("required").asBoolean(false),
                    n.path("label").asText(""),
                    n.path("placeholder").asText("")));
        }
        return out;
    }
}