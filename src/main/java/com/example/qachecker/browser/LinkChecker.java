package com.example.qachecker.browser;

import com.example.qachecker.browser.PageScanResult.LinkInfo;
import com.example.qachecker.config.AppProperties;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Проверка живости ссылок, собранных на странице.
 * <ul>
 *   <li>проверяются только http/https-схемы, #fragment отрезается;</li>
 *   <li>HEAD с fallback на GET при 403/405;</li>
 *   <li>loopback/приватные адреса блокируются, пока не включено
 *       app.scan.allow-private-link-checks (в профиле test — включено);</li>
 *   <li>пропущенные ссылки помечаются statusText, а статус остаётся null,
 *       чтобы «скип» не смешивался с «битой ссылкой».</li>
 * </ul>
 */
@Component
public class LinkChecker {

    private static final Logger log = LoggerFactory.getLogger(LinkChecker.class);
    private static final String USER_AGENT = "QaChecker/0.1 link-checker";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(4);

    private final AppProperties props;
    private final HttpClient httpClient;

    public LinkChecker(AppProperties props) {
        this.props = props;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public List<LinkInfo> check(List<LinkInfo> links) {
        int cap = props.getScan().getMaxLinksToCheck();
        List<LinkInfo> subset = links.size() > cap ? links.subList(0, cap) : links;
        if (subset.isEmpty()) {
            return List.of();
        }
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<LinkInfo>> futures = subset.stream()
                    .map(link -> executor.submit(() -> checkOne(link)))
                    .toList();
            List<LinkInfo> result = new ArrayList<>(futures.size());
            for (Future<LinkInfo> future : futures) {
                try {
                    result.add(future.get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("Проверка ссылок прервана: {}", e.getMessage());
                    break;
                } catch (ExecutionException e) {
                    log.warn("Проверка ссылки не завершилась: {}", describe(e.getCause()));
                }
            }
            return result;
        }
    }

    private LinkInfo checkOne(LinkInfo link) {
        String href = withoutFragment(link.href());
        URI uri;
        try {
            uri = URI.create(href);
        } catch (IllegalArgumentException e) {
            return skipped(link, "некорректный URI");
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            return skipped(link, "схема \"" + scheme + "\" не проверяется");
        }
        if (uri.getHost() == null) {
            return skipped(link, "host отсутствует");
        }
        if (!props.getScan().isAllowPrivateLinkChecks() && isPrivateAddress(uri.getHost())) {
            return skipped(link, "loopback/приватный адрес заблокирован "
                    + "(app.scan.allow-private-link-checks=false)");
        }
        try {
            return probe(link, href);
        } catch (Exception e) {
            return new LinkInfo(link.href(), link.text(), -1, describe(e));
        }
    }

    private LinkInfo probe(LinkInfo link, String href) throws Exception {
        HttpResponse<Void> response = httpClient.send(request(href)
                .method("HEAD", HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.discarding());
        int status = response.statusCode();
        if (status == 403 || status == 405) {
            // сервер не любит HEAD — повторяем обычный GET
            status = httpClient.send(request(href)
                    .method("GET", HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode();
        }
        return new LinkInfo(link.href(), link.text(), status, null);
    }

    private HttpRequest.Builder request(String href) {
        return HttpRequest.newBuilder(URI.create(href))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT);
    }

    static String withoutFragment(String href) {
        int hash = href.indexOf('#');
        return hash >= 0 ? href.substring(0, hash) : href;
    }

    private static boolean isPrivateAddress(String host) {
        try {
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (isPrivate(address)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            // имя не резолвится — пусть проверка падает в статус -1 «unreachable»
            return false;
        }
    }

    private static boolean isPrivate(InetAddress address) {
        if (address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress()) {
            return true;
        }
        // IPv6 unique-local fc00::/7
        return address instanceof Inet6Address v6 && (v6.getAddress()[0] & 0xFC) == 0xFC;
    }

    private static String describe(Throwable e) {
        String text = e.getMessage();
        return (e.getClass().getSimpleName() + (text != null ? ": " + text : "")).trim();
    }

    private static LinkInfo skipped(LinkInfo link, String reason) {
        log.debug("Ссылка пропущена: {} — {}", link.href(), reason);
        return new LinkInfo(link.href(), link.text(), null, reason);
    }
}