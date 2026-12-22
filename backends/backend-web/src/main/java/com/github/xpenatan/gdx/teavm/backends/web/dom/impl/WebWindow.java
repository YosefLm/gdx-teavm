package com.github.xpenatan.gdx.teavm.backends.web.dom.impl;

import com.github.xpenatan.gdx.teavm.backends.web.dom.HTMLDocumentExt;
import java.util.ArrayDeque;
import org.teavm.jso.browser.AnimationFrameCallback;
import org.teavm.jso.browser.Location;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.EventListener;

/**
 * @author xpenatan
 */
public class WebWindow implements AnimationFrameCallback {

    private static final WebWindow TEA_WINDOW = new WebWindow();
    private final ArrayDeque<Runnable> callbacks = new ArrayDeque<>();
    private Thread worker;

    public static WebWindow get() {
        return TEA_WINDOW;
    }

    private Window window;
    private final ArrayDeque<Runnable> frames = new ArrayDeque<>();

    public WebWindow() {
        this.window = Window.current();
    }

    public HTMLDocumentExt getDocument() {
        return (HTMLDocumentExt)window.getDocument();
    }

    public void requestAnimationFrame(Runnable runnable) {
        frames.addLast(runnable);
        Window.requestAnimationFrame(this);
    }

    public void onAnimationFrame(double arg0) {
        executeOnRenderThread(frames.removeFirst());
    }

    public synchronized void executeOnRenderThread(Runnable runnable) {
        callbacks.addLast(runnable);
        if (worker == null) {
            startWorker();
        } else {
            notify();
        }
    }

    private void startWorker() {
        worker = new Thread(this::runCallbacks, "gdx-web-render");
        worker.setDaemon(true);
        worker.start();
    }

    private synchronized Runnable takeCallback() throws InterruptedException {
        while (callbacks.isEmpty()) {
            wait();
        }
        return callbacks.removeFirst();
    }

    private void runCallbacks() {
        try {
            while (true) {
                // Never hold the queue monitor while a callback is suspended.
                Runnable callback = takeCallback();
                callback.run();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            // Let the thread report uncaught failures, but keep previously queued work alive.
            synchronized (this) {
                worker = null;
                if (!callbacks.isEmpty()) {
                    startWorker();
                }
            }
        }
    }

    public Location getLocation() {
        Location location = window.getLocation();
        return location;
    }

    public int getClientWidth() {
        return window.getInnerWidth();
    }

    public int getClientHeight() {
        return window.getInnerHeight();
    }

    public void addEventListener(String type, EventListener<Event> listener) {
        window.addEventListener(type, listener);
    }
}
