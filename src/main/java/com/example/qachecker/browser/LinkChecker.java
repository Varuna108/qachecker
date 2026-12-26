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
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Проверка живости ссылок, собранных на странице.
 * <ul>
 *   <li>проверяются только http/https-схемы, #fragment отрезается;</li>
 *   <li>HEAD с fallback на GET при 403/405;</li>
 *   <li>редиректы обрабатываются вручную (HttpClient Redirect.NEVER) до
 *       {@link #MAX_REDIRECTS} хопов, на каждом хопе проверяются схема и
 *       приватность адреса — защита от redirect-SSRF;</li>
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
    private static final Duration LINK_TIMEOUT = Duration.ofSeconds(10);
    private static final int MAX_REDIRECTS = 5;
    private static final Set<Integer> REDIRECT_STATUS = Set.of(301, 302, 303, 307, 308);

    private final AppProperties props;
    private final HttpClient httpClient;

    public LinkChecker(AppProperties props) {
        this.props = props;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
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
                    result.add(future.get(LINK_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("Проверка ссылок прервана — отменяю остальные future");
                    futures.forEach(f -> f.cancel(true));
                    break;
                } catch (ExecutionException e) {
                    log.warn("Проверка ссылки не завершилась: {}", describe(e.getCause()));
                } catch (TimeoutException e) {
                    future.cancel(true);
                    log.warn("Проверка ссылки не завершилась за {} мс — отменена", LINK_TIMEOUT.toMillis());
                }
            }
            return result;
        }
    }

    private LinkInfo checkOne(LinkInfo link) {
        String href = withoutFragment(link.href());
        String blockReason = blockReason(href);
        if (blockReason != null) {
            return skipped(link, blockReason);
        }
        try {
            return probe(link, href);
        } catch (Exception e) {
            return new LinkInfo(link.href(), link.text(), -1, describe(e));
        }
    }

    /**
     * Проходит ссылку, следуя за редиректами вручную (до MAX_REDIRECTS).
     * На каждом хопе валидируются схема и приватность адреса.
     */
    private LinkInfo probe(LinkInfo link, String href) throws Exception {
        String current = href;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpResponse<Void> response = probeOnce(current);
            int status = response.statusCode();
            if (!REDIRECT_STATUS.contains(status)) {
                return new LinkInfo(link.href(), link.text(), status, null);
            }
            String location = response.headers().firstValue("location").orElse(null);
            if (location == null || location.isBlank()) {
                return new LinkInfo(link.href(), link.text(), status, "редирект без Location");
            }
            String next = withoutFragment(URI.create(current).resolve(location).toString());
            String blockReason = blockReason(next);
            if (blockReason != null) {
                return new LinkInfo(link.href(), link.text(), status,
                        "редирект на " + next + " отсечён: " + blockReason);
            }
            current = next;
        }
        return new LinkInfo(link.href(), link.text(), -1, "слишком много редиректов (> " + MAX_REDIRECTS + ")");
    }

    private HttpResponse<Void> probeOnce(String url) throws java.io.IOException, InterruptedException {
        HttpResponse<Void> response = httpClient.send(request(url)
                .method("HEAD", HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.discarding());
        int status = response.statusCode();
        if (status == 403 || status == 405) {
            // сервер не любит HEAD — повторяем обычный GET
            response = httpClient.send(request(url)
                    .method("GET", HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.discarding());
        }
        return response;
    }

    private HttpRequest.Builder request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT);
    }

    /**
     * Причина, по которой адрес не проверяется, либо null если можно проверить.
     */
    private String blockReason(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return "некорректный URI";
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            return "схема \"" + scheme + "\" не проверяется";
        }
        if (uri.getHost() == null) {
            return "host отсутствует";
        }
        if (!props.getScan().isAllowPrivateLinkChecks() && isPrivateAddress(uri.getHost())) {
            return "loopback/приватный адрес заблокирован (app.scan.allow-private-link-checks=false)";
        }
        return null;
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
        if (address.isLoopbackAddress() || address.isAnyLocalAddress()
                || address.isSiteLocalAddress() || address.isLinkLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        // IPv6 unique-local fc00::/7 (fc и fd)
        return address instanceof Inet6Address v6 && (v6.getAddress()[0] & 0xFE) == 0xFC;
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