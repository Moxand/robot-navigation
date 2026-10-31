package com.robotnav.gui;

import com.robotnav.benchmark.BenchmarkRow;
import com.robotnav.benchmark.BenchmarkRunner;
import java.util.List;
import javax.swing.SwingWorker;

/** Exécute le benchmark hors du thread graphique et publie sa progression. */
public final class BenchmarkWorker extends SwingWorker<List<BenchmarkRow>, Object[]> {

    /** Réception des événements du benchmark, toujours appelée sur le thread graphique. */
    public interface Callback {
        void progress(int done, int total, String message);

        void finished(List<BenchmarkRow> rows, boolean cancelled, Throwable error);
    }

    private final BenchmarkRunner.Config config;
    private final Callback callback;

    public BenchmarkWorker(BenchmarkRunner.Config config, Callback callback) {
        this.config = config;
        this.callback = callback;
    }

    @Override
    protected List<BenchmarkRow> doInBackground() {
        return BenchmarkRunner.run(config,
                (done, total, msg) -> publish(new Object[]{done, total, msg}), this::isCancelled);
    }

    @Override
    protected void process(List<Object[]> chunks) {
        Object[] last = chunks.get(chunks.size() - 1);
        callback.progress((Integer) last[0], (Integer) last[1], (String) last[2]);
    }

    @Override
    protected void done() {
        if (isCancelled()) {
            callback.finished(List.of(), true, null);
            return;
        }
        try {
            callback.finished(get(), false, null);
        } catch (Exception e) {
            callback.finished(List.of(), false, e.getCause() != null ? e.getCause() : e);
        }
    }
}
