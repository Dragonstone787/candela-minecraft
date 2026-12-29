package com.candela.minecraft.core;

import com.candela.minecraft.core.LinkFile.Link;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;

/**
 * Sends the game's state to Candela on a thread of its own, so the game never
 * waits for it. Only the newest document waits to be sent: one offered while
 * another is on its way replaces any older one still waiting, and nothing queues
 * up when Candela is slow.
 *
 * <p>Candela's address and token come from its {@link LinkFile}. While there is
 * none, or Candela doesn't answer, documents are dropped and Candela is tried
 * again after a while (1 second, then twice as long each time, at most 10
 * seconds), and at once when the file changes; a refused push (the token changed,
 * or the data source was turned off) reads the file again. Each change of state is
 * logged once, never every try.
 */
public final class Pusher implements AutoCloseable {
    /** How often the link file is looked at while waiting to try again, in milliseconds. */
    static final long CHECK_MS = 1000;
    /** Longest wait for Candela to accept a connection, in milliseconds. */
    static final int CONNECT_TIMEOUT_MS = 1000;
    /** Longest wait for Candela's answer, in milliseconds. */
    static final int READ_TIMEOUT_MS = 2000;

    /** Sends one document and gives the HTTP status of the answer. */
    public interface Transport {
        int post(Link link, String body) throws IOException;
    }

    /** Where the link comes from. */
    public interface Links {
        /** The link, or {@code null} while there is no file. Throws when the file can't be used. */
        Link read() throws IOException;

        /** Something that changes whenever the file does ({@code null} while there is none). */
        Object stamp();

        /** The file, for the log. */
        String describe();
    }

    /** A clock that only goes forward, in milliseconds. */
    public interface Clock {
        long now();
    }

    /** Where the messages for the player go. */
    public interface Log {
        void info(String message);
    }

    private enum State { STARTING, CONNECTED, NO_FILE, BAD_FILE, UNREACHABLE, REFUSED }

    private final Transport transport;
    private final Links links;
    private final Clock clock;
    private final Log log;
    private final Object lock = new Object();
    private String next;
    private boolean closed;
    private Thread thread;

    // The sending thread's own.
    private final Backoff backoff = new Backoff(1000, 10_000);
    private Link link;
    private Object linkStamp;
    private boolean stamped;
    private State state = State.STARTING;
    private volatile long sent;

    /** A pusher with the given parts; {@link #start} starts its thread. */
    public Pusher(Transport transport, Links links, Clock clock, Log log) {
        this.transport = transport;
        this.links = links;
        this.clock = clock;
        this.log = log;
    }

    /** The pusher of the game: Candela's file for this account, over HTTP, on its own thread. */
    public static Pusher forGame(Log log) {
        Path file = LinkFile.locate();
        Pusher p = new Pusher(new Http(), file == null ? noFile() : fileLinks(file), new SystemClock(), log);
        p.start();
        return p;
    }

    /** Starts the sending thread (a daemon: it never keeps the game from closing). */
    public void start() {
        synchronized (lock) {
            if (thread == null && !closed) {
                thread = new Thread("Candela push") {
                    @Override
                    public void run() {
                        Pusher.this.run();
                    }
                };
                thread.setDaemon(true);
                thread.setPriority(Thread.NORM_PRIORITY - 1);
                thread.start();
            }
        }
    }

    /** Hands a document over to be sent; returns at once. */
    public void offer(String document) {
        synchronized (lock) {
            if (!closed) {
                next = document;
                lock.notifyAll();
            }
        }
    }

    /** Stops the thread; documents still waiting are dropped. */
    @Override
    public void close() {
        Thread t;
        synchronized (lock) {
            closed = true;
            next = null;
            lock.notifyAll();
            t = thread;
        }
        if (t != null) {
            t.interrupt();
        }
    }

    /** Documents Candela accepted so far. */
    public long sent() {
        return sent;
    }

    private void run() {
        while (true) {
            String doc = take();
            if (doc == null) {
                return;
            }
            long pause = step(doc);
            if (pause > 0) {
                try {
                    Thread.sleep(pause);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }
    }

    private String take() {
        synchronized (lock) {
            while (next == null && !closed) {
                try {
                    lock.wait();
                } catch (InterruptedException e) {
                    return null;
                }
            }
            String doc = next;
            next = null;
            return closed ? null : doc;
        }
    }

    /**
     * Sends {@code doc}, or drops it while waiting to try again. Returns how long
     * to wait before taking the next document (0: at once). Package-private for
     * the tests, which drive it without the thread.
     */
    long step(String doc) {
        long now = clock.now();
        if (!backoff.ready(now)) {
            if (!fileChanged()) {
                return Math.min(backoff.remaining(now), CHECK_MS);
            }
            // Candela wrote the file again (it started, or got a new token): try at once.
            backoff.succeeded();
            link = null;
        }
        if (link == null) {
            linkStamp = links.stamp();
            stamped = true;
            try {
                link = links.read();
            } catch (IOException | RuntimeException e) {
                return fail(now, State.BAD_FILE, "Can't use " + links.describe() + ": " + e.getMessage());
            }
            if (link == null) {
                return fail(now, State.NO_FILE, "Candela isn't running, or its Minecraft data source is off ("
                        + links.describe() + " isn't there); the game's state goes to Candela once it is");
            }
        }
        int status;
        try {
            status = transport.post(link, doc);
        } catch (IOException | RuntimeException e) {
            String url = link.url();
            link = null;
            return fail(now, State.UNREACHABLE, "Candela doesn't answer at " + url + " (" + e
                    + "); trying again quietly");
        }
        if (status >= 200 && status < 300) {
            backoff.succeeded();
            sent++;
            change(State.CONNECTED, "Sending the game's state to Candela at " + link.url());
            return 0;
        }
        // 403: the token changed (Minecraft was removed from Candela and added
        // again); 404: Candela's Minecraft data source is off. The file says more.
        String url = link.url();
        link = null;
        return fail(now, State.REFUSED, "Candela at " + url + " refused the game's state (HTTP " + status
                + "); reading " + links.describe() + " again");
    }

    private boolean fileChanged() {
        return !stamped || !Objects.equals(links.stamp(), linkStamp);
    }

    private long fail(long now, State to, String message) {
        backoff.failed(now);
        change(to, message);
        return Math.min(backoff.remaining(now), CHECK_MS);
    }

    private void change(State to, String message) {
        if (state != to) {
            state = to;
            log.info(message);
        }
    }

    /** Posts {@code body} to the link's address with its token, as JSON. */
    static int post(Link link, String body) throws IOException {
        String token = URLEncoder.encode(link.token(), "UTF-8");
        String url = link.url() + (link.url().indexOf('?') < 0 ? "?" : "&") + "token=" + token;
        HttpURLConnection c;
        try {
            c = (HttpURLConnection) URI.create(url).toURL().openConnection(Proxy.NO_PROXY);
        } catch (IllegalArgumentException e) {
            throw new IOException("bad address " + link.url(), e);
        }
        try {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            c.setConnectTimeout(CONNECT_TIMEOUT_MS);
            c.setReadTimeout(READ_TIMEOUT_MS);
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream out = c.getOutputStream()) {
                out.write(bytes);
            }
            int status = c.getResponseCode();
            // Read the (short) answer so the connection is kept for the next push.
            try (InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream()) {
                if (in != null) {
                    Text.bytes(in, 64 * 1024);
                }
            }
            return status;
        } catch (IOException e) {
            c.disconnect();
            throw e;
        }
    }

    /** The link file at {@code file}. */
    static Links fileLinks(final Path file) {
        return new Links() {
            @Override
            public Link read() throws IOException {
                return LinkFile.read(file);
            }

            @Override
            public Object stamp() {
                try {
                    BasicFileAttributes a = Files.readAttributes(file, BasicFileAttributes.class);
                    return a.lastModifiedTime().toMillis() + ":" + a.size();
                } catch (NoSuchFileException e) {
                    return null;
                } catch (IOException e) {
                    return "unreadable";
                }
            }

            @Override
            public String describe() {
                return file.toString();
            }
        };
    }

    private static Links noFile() {
        return new Links() {
            @Override
            public Link read() throws IOException {
                throw new IOException("no home folder to look in");
            }

            @Override
            public Object stamp() {
                return null;
            }

            @Override
            public String describe() {
                return "Candela's " + LinkFile.NAME;
            }
        };
    }

    private static final class Http implements Transport {
        @Override
        public int post(Link link, String body) throws IOException {
            return Pusher.post(link, body);
        }
    }

    private static final class SystemClock implements Clock {
        @Override
        public long now() {
            return System.nanoTime() / 1_000_000L;
        }
    }
}
