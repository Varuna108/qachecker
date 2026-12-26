package com.example.qachecker.browser;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.qachecker.browser.PageScanResult.LinkInfo;
import com.example.qachecker.config.AppProperties;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

/**
 * Проверка ссылок без Spring-контекста: фильтры схем/адресов,
 * отрезание #fragment, fallback HEAD→GET и User-Agent.
 */
class LinkCheckerTest {

    private final AppProperties props = new AppProperties();

    @Test
    void nonHttpSchemesAreSkipped() {
        LinkChecker checker = new LinkChecker(props);

        List<LinkInfo> result = checker.check(List.of(new LinkInfo("mailto:qa@example.dev", "mail", null, null)));

        assertEquals(1, result.size());
        assertNull(result.get(0).status(), "скип не должен получать статус");
        assertNotNull(result.get(0).statusText());
    }

    @Test
    void loopbackHostBlockedByDefault() {
        LinkChecker checker = new LinkChecker(props);

        List<LinkInfo> result = checker
                .check(List.of(new LinkInfo("http://127.0.0.1:9/secret", "s", null, null)));

        assertEquals(1, result.size());
        assertNull(result.get(0).status());
        assertTrue(result.get(0).statusText().contains("приватный"));
    }

    @Test
    void anyLocalAddressBlockedByDefault() {
        LinkChecker checker = new LinkChecker(props);

        List<LinkInfo> result = checker
                .check(List.of(new LinkInfo("http://0.0.0.0/any", "a", null, null)));

        assertEquals(1, result.size());
        assertNull(result.get(0).status(), "0.0.0.0 (any-local) должен блокироваться");
        assertTrue(result.get(0).statusText().contains("приватный"));
    }

    @Test
    void queryParametersArePreserved() throws Exception {
        List<String> requests = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/page", exchange -> {
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()
                    + "?" + exchange.getRequestURI().getQuery());
            exchange.sendResponseHeaders(200, 2);
            exchange.getResponseBody().write("ok".getBytes());
            exchange.getResponseBody().close();
        });
        server.start();
        try {
            props.getScan().setAllowPrivateLinkChecks(true);
            LinkChecker checker = new LinkChecker(props);
            int port = server.getAddress().getPort();

            List<LinkInfo> result = checker.check(
                    List.of(new LinkInfo("http://127.0.0.1:" + port + "/page?x=1", "p", null, null)));

            assertEquals(200, result.get(0).status());
            assertTrue(requests.stream().anyMatch(r -> r.contains("/page?x=1")),
                    "query-параметры должны сохраниться, но было: " + requests);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void redirectToDisallowedSchemeIsCutOff() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "file:///etc/passwd");
            exchange.sendResponseHeaders(302, -1);
        });
        server.start();
        try {
            props.getScan().setAllowPrivateLinkChecks(true);
            LinkChecker checker = new LinkChecker(props);

            List<LinkInfo> result = checker.check(
                    List.of(new LinkInfo("http://127.0.0.1:" + port + "/redirect", "r", null, null)));

            assertEquals(1, result.size());
            assertEquals(302, result.get(0).status(), "редирект на file: должен отсекаться, статус 302 сохранён");
            assertNotNull(result.get(0).statusText());
            assertTrue(result.get(0).statusText().contains("отсечён"),
                    "statusText должен объяснять отсечение, но был: " + result.get(0).statusText());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void redirect302ToLoopbackIsFollowed() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://127.0.0.1:" + port + "/final");
            exchange.sendResponseHeaders(302, -1);
        });
        server.createContext("/final", exchange -> {
            exchange.sendResponseHeaders(200, 2);
            exchange.getResponseBody().write("ok".getBytes());
            exchange.getResponseBody().close();
        });
        server.start();
        try {
            props.getScan().setAllowPrivateLinkChecks(true);
            LinkChecker checker = new LinkChecker(props);

            List<LinkInfo> result = checker.check(
                    List.of(new LinkInfo("http://127.0.0.1:" + port + "/redirect", "r", null, null)));

            assertEquals(1, result.size());
            assertEquals(200, result.get(0).status(), "редирект 302 должен отследиться до 200");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fragmentStrippedHeadFallsBackToGetAndUserAgentSent() throws Exception {
        List<String> requests = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/page", exchange -> {
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()
                    + " UA=" + exchange.getRequestHeaders().getFirst("User-Agent"));
            if ("HEAD".equals(exchange.getRequestMethod())) {
                // сервер не любит HEAD — клиент обязан перейти на GET
                exchange.sendResponseHeaders(405, -1);
            } else {
                exchange.sendResponseHeaders(200, 2);
                exchange.getResponseBody().write("ok".getBytes());
                exchange.getResponseBody().close();
            }
        });
        server.start();
        try {
            props.getScan().setAllowPrivateLinkChecks(true);
            LinkChecker checker = new LinkChecker(props);
            int port = server.getAddress().getPort();

            List<LinkInfo> result = checker.check(
                    List.of(new LinkInfo("http://127.0.0.1:" + port + "/page?x=1#section", "p", null, null)));

            assertEquals(1, result.size());
            assertEquals(200, result.get(0).status());
            assertTrue(requests.stream().anyMatch(r -> r.startsWith("HEAD /page")));
            assertTrue(requests.stream().anyMatch(r -> r.startsWith("GET /page")));
            assertTrue(requests.stream().allMatch(r -> r.contains("UA=QaChecker")));
            assertTrue(requests.stream().noneMatch(r -> r.contains("section")),
                    "#fragment не должен уезжать в запросе");
        } finally {
            server.stop(0);
        }
    }
}