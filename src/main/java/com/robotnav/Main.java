package com.robotnav;

import com.robotnav.benchmark.ConsoleBenchmark;
import com.robotnav.gui.MainFrame;
import java.io.IOException;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Point d'entrée.
 * <ul>
 *   <li>sans argument : lance l'application graphique ;</li>
 *   <li>{@code --benchmark} : exécute le benchmark en console et écrit data/results/benchmark.csv.</li>
 * </ul>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && "--benchmark".equals(args[0])) {
            ConsoleBenchmark.run();
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // Look and feel par défaut conservé
            }
            new MainFrame().setVisible(true);
        });
    }
}
