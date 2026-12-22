package es.ugr.dss.mitienda.testutil;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Ejecutor que corre cada tarea en el hilo que la envía.
 *
 * Usado como dispatcher de OkHttp en los tests, hace que {@code Call.enqueue()} sea
 * síncrono: cuando vuelve la llamada, el callback ya se ha ejecutado y la interfaz
 * ya está actualizada, sin esperas ni hilos.
 */
public class DirectExecutorService extends AbstractExecutorService {

    private volatile boolean shutdown;

    @Override
    public void execute(Runnable command) {
        command.run();
    }

    @Override
    public void shutdown() {
        shutdown = true;
    }

    @Override
    public List<Runnable> shutdownNow() {
        shutdown = true;
        return Collections.emptyList();
    }

    @Override
    public boolean isShutdown() {
        return shutdown;
    }

    @Override
    public boolean isTerminated() {
        return shutdown;
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) {
        return true;
    }
}
