package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.candela.minecraft.core.LinkFile.Link;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PusherTest {
    /** A link file that the test changes. */
    static final class FakeLinks implements Pusher.Links {
        Link link;
        int version;
        int reads;

        void write(Link l) {
            link = l;
            version++;
        }

        void remove() {
            link = null;
            version++;
        }

        @Override
        public Link read() {
            reads++;
            return link;
        }

        @Override
        public Object stamp() {
            return link == null ? null : version;
        }

        @Override
        public String describe() {
            return "minecraft.json";
        }
    }

    /** Candela: answers with {@code status}, or isn't there. */
    static final class FakeCandela implements Pusher.Transport {
        final List<String> got = new ArrayList<>();
        int status = 200;
        boolean down;

        @Override
        public int post(Link link, String body) throws IOException {
            if (down) {
                throw new ConnectException("Connection refused");
            }
            got.add(link.token() + " " + body);
            return status;
        }
    }

    final FakeLinks links = new FakeLinks();
    final FakeCandela candela = new FakeCandela();
    final List<String> log = new ArrayList<>();
    long now = 1_000_000;
    final Pusher pusher = new Pusher(candela, links, () -> now, log::add);

    @Test
    void without_candela_nothing_is_sent_and_it_is_said_once() {
        // No file: Candela isn't running.
        assertEquals(1000, pusher.step("a"));
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("isn't running"), log.get(0));
        // Waiting: documents are dropped without reading the file again.
        now += 500;
        assertEquals(500, pusher.step("b"));
        assertEquals(1, links.reads);
        now += 500;
        assertEquals(1000, pusher.step("c")); // the second wait is 2 seconds
        now += 1000;
        assertEquals(1000, pusher.step("d"));
        assertEquals(2, links.reads);
        assertEquals(List.of(), candela.got);
        assertEquals(1, log.size(), "said once: " + log);
    }

    @Test
    void candela_starting_is_seen_at_once() {
        pusher.step("a");
        pusher.step("b");
        assertEquals(1, links.reads);
        // Candela writes its file: the next document goes, wait or not.
        links.write(new Link("http://127.0.0.1:7733/api/adapters/minecraft/push", "t1"));
        assertEquals(0, pusher.step("c"));
        assertEquals(List.of("t1 c"), candela.got);
        assertEquals(1, pusher.sent());
        assertTrue(log.get(log.size() - 1).contains("Sending the game's state to Candela at http://127.0.0.1:7733"), log.toString());
        assertEquals(0, pusher.step("d"));
        assertEquals(List.of("t1 c", "t1 d"), candela.got);
        assertEquals(2, log.size(), "connected once: " + log);
    }

    @Test
    void a_refused_push_reads_the_file_again() {
        links.write(new Link("http://127.0.0.1:7733/x", "old"));
        pusher.step("a");
        // Minecraft was removed from Candela and added again: a new token.
        candela.status = 403;
        links.write(new Link("http://127.0.0.1:7733/x", "new"));
        assertEquals(1000, pusher.step("b"));
        assertTrue(log.get(log.size() - 1).contains("HTTP 403"), log.toString());
        candela.status = 200;
        // The file changed since it was read: no need to wait.
        assertEquals(0, pusher.step("c"));
        assertEquals(List.of("old a", "old b", "new c"), candela.got);
    }

    @Test
    void candela_gone_is_tried_again_quietly() {
        links.write(new Link("http://127.0.0.1:7733/x", "t"));
        pusher.step("a");
        candela.down = true;
        long[] waits = {1000, 2000, 4000, 8000, 10_000, 10_000};
        for (long wait : waits) {
            int before = candela.got.size();
            long left = wait;
            pusher.step("x");
            // Until the wait is over only the file is looked at, once a second at most.
            while (left > 0) {
                long pause = pusher.step("y");
                assertTrue(pause > 0 && pause <= 1000, "pause " + pause);
                now += pause;
                left -= pause;
            }
            assertEquals(before, candela.got.size());
        }
        long unreachable = log.stream().filter(l -> l.contains("doesn't answer")).count();
        assertEquals(1, unreachable, log.toString());
        candela.down = false;
        assertEquals(0, pusher.step("back"));
        assertEquals("t back", candela.got.get(candela.got.size() - 1));
    }

    @Test
    void the_file_going_away_is_candela_stopping() {
        links.write(new Link("http://127.0.0.1:7733/x", "t"));
        pusher.step("a");
        links.remove();
        candela.down = true;
        pusher.step("b");
        now += 1000;
        pusher.step("c");
        assertTrue(log.get(log.size() - 1).contains("isn't running"), log.toString());
    }

    @Test
    void documents_reach_candela_over_http(@TempDir Path dir) throws Exception {
        List<String> got = new CopyOnWriteArrayList<>();
        AtomicReference<String> accepted = new AtomicReference<>("first");
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/adapters/minecraft/push", ex -> {
            String body;
            try (InputStream in = ex.getRequestBody()) {
                body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            String query = ex.getRequestURI().getRawQuery();
            got.add(ex.getRequestMethod() + " " + query + " " + ex.getRequestHeaders().getFirst("Content-Type") + " " + body);
            boolean ok = ("token=" + accepted.get()).equals(query);
            byte[] answer = (ok ? "{\"ok\":true}" : "{\"error\":\"bad token\"}").getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(ok ? 200 : 403, answer.length);
            ex.getResponseBody().write(answer);
            ex.close();
        });
        server.start();
        Path file = dir.resolve("minecraft.json");
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/adapters/minecraft/push";
        Files.writeString(file, "{\"format\":\"candela.minecraft/1\",\"url\":\"" + url + "\",\"token\":\"first\"}");
        List<String> lines = new CopyOnWriteArrayList<>();
        Pusher p = new Pusher(Pusher::post, Pusher.fileLinks(file), System::currentTimeMillis, lines::add);
        try {
            p.start();
            p.offer("{\"n\":1}");
            waitFor(() -> p.sent() == 1);
            assertEquals("POST token=first application/json {\"n\":1}", got.get(0));
            // A new token: refused once, then the file is read again.
            accepted.set("second");
            Files.writeString(file, "{\"format\":\"candela.minecraft/1\",\"url\":\"" + url + "\",\"token\":\"second\"}");
            for (int i = 2; p.sent() < 2; i++) {
                p.offer("{\"n\":" + i + "}");
                Thread.sleep(20);
                assertTrue(i < 500, "never sent with the new token: " + got + " " + lines);
            }
            assertTrue(got.get(got.size() - 1).startsWith("POST token=second "), got.toString());
        } finally {
            p.close();
            server.stop(0);
        }
    }

    private static void waitFor(java.util.function.BooleanSupplier done) throws InterruptedException {
        long end = System.currentTimeMillis() + 10_000;
        while (!done.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < end, "timed out");
            Thread.sleep(10);
        }
    }
}
