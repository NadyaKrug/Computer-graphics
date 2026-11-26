import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;


public class Main {

    static class Seg {
        double x1, y1, x2, y2;
        Seg(double x1, double y1, double x2, double y2) {
            this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2;
        }
    }

    //  Алгоритм Лианга-Барски 
    static double[] liangBarsky(Seg s, double xmin, double ymin, double xmax, double ymax) {
        double dx = s.x2 - s.x1;
        double dy = s.y2 - s.y1;

        double[] S = {-dy, -dx, dy, dx};                       
        double[] Q = {s.y1 - ymin, s.x1 - xmin, ymax - s.y1, xmax - s.x1}; 

        double tIn = 0, tOut = 1;
        for (int i = 0; i < 4; i++) {
            if (S[i] == 0) {
                if (Q[i] < 0) return null;     
            } else {
                double t = Q[i] / S[i];
                if (S[i] < 0) tIn = Math.max(tIn, t);   // входит через эту точку
                else          tOut = Math.min(tOut, t); // выходит через эту точку
            }
        }
        if (tIn > tOut) return null;
        return new double[]{
                s.x1 + tIn * dx, s.y1 + tIn * dy,
                s.x1 + tOut * dx, s.y1 + tOut * dy};
    }

    // Алгоритм Кируса-Бека 
    //  против часовой стрелки
    static double[] cyrusBeck(Seg s, List<double[]> poly) {
        double dx = s.x2 - s.x1;
        double dy = s.y2 - s.y1;
        double tIn = 0, tOut = 1;
        int n = poly.size();

        for (int i = 0; i < n; i++) {
            double[] a = poly.get(i);
            double[] b = poly.get((i + 1) % n);
            // внутренняя нормаль ребра 
            double nx = -(b[1] - a[1]);
            double ny = b[0] - a[0];

            double denom = nx * dx + ny * dy;                       // N · (P2-P1)
            double num = nx * (s.x1 - a[0]) + ny * (s.y1 - a[1]);   // N · (P1-Ei)

            if (denom == 0) {
                if (num < 0) return null;       // параллелен ребру  снаружи
            } else {
                double t = -num / denom;
                if (denom > 0) tIn = Math.max(tIn, t);   // входит 
                else           tOut = Math.min(tOut, t); // выходит 
            }
        }
        if (tIn > tOut) return null;
        return new double[]{
                s.x1 + tIn * dx, s.y1 + tIn * dy,
                s.x1 + tOut * dx, s.y1 + tOut * dy};
    }

    static double signedArea(List<double[]> p) {
        double a = 0;
        for (int i = 0; i < p.size(); i++) {
            double[] u = p.get(i), v = p.get((i + 1) % p.size());
            a += u[0] * v[1] - v[0] * u[1];
        }
        return a / 2;
    }

    static class DrawPanel extends JPanel {
        List<Seg> segs = new ArrayList<>();
        List<double[]> window = new ArrayList<>(); 
        List<double[]> results = new ArrayList<>(); 
        boolean ready = false;

        DrawPanel() { setBackground(Color.WHITE); }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (!ready) return;
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            double minX = 0, maxX = 0, minY = 0, maxY = 0;
            for (Seg s : segs) {
                minX = Math.min(minX, Math.min(s.x1, s.x2)); maxX = Math.max(maxX, Math.max(s.x1, s.x2));
                minY = Math.min(minY, Math.min(s.y1, s.y2)); maxY = Math.max(maxY, Math.max(s.y1, s.y2));
            }
            for (double[] p : window) {
                minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]);
                minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
            }
            double padX = (maxX - minX) * 0.05 + 1, padY = (maxY - minY) * 0.05 + 1;
            minX -= padX; maxX += padX; minY -= padY; maxY += padY;

            int m = 30;
            double scale = Math.min((getWidth() - 2.0 * m) / (maxX - minX),
                                    (getHeight() - 2.0 * m) / (maxY - minY));
            double ox = m, oy = getHeight() - m;

            double step = niceStep((maxX - minX) / 10);
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setStroke(new BasicStroke(1));
            for (double x = Math.ceil(minX / step) * step; x <= maxX; x += step) {
                int px = (int) (ox + (x - minX) * scale);
                g.setColor(new Color(230, 230, 230));
                g.drawLine(px, (int) (oy - (maxY - minY) * scale), px, (int) oy);
                g.setColor(Color.DARK_GRAY);
                g.drawString(fmt(x), px + 2, (int) (oy - (0 - minY) * scale) + 12);
            }
            for (double y = Math.ceil(minY / step) * step; y <= maxY; y += step) {
                int py = (int) (oy - (y - minY) * scale);
                g.setColor(new Color(230, 230, 230));
                g.drawLine((int) ox, py, (int) (ox + (maxX - minX) * scale), py);
                g.setColor(Color.DARK_GRAY);
                g.drawString(fmt(y), (int) (ox + (0 - minX) * scale) + 4, py - 2);
            }

            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(2));
            int ax = (int) (ox + (0 - minX) * scale), ay = (int) (oy - (0 - minY) * scale);
            g.drawLine((int) ox, ay, (int) (ox + (maxX - minX) * scale), ay);
            g.drawLine(ax, (int) oy, ax, (int) (oy - (maxY - minY) * scale));
            g.drawString("x", (int) (ox + (maxX - minX) * scale) - 10, ay - 5);
            g.drawString("y", ax + 6, (int) (oy - (maxY - minY) * scale) + 12);

           
            g.setColor(Color.PINK);
            g.setStroke(new BasicStroke(2));
            for (int i = 0; i < window.size(); i++) {
                double[] a = window.get(i), b = window.get((i + 1) % window.size());
                g.drawLine((int) (ox + (a[0] - minX) * scale), (int) (oy - (a[1] - minY) * scale),
                           (int) (ox + (b[0] - minX) * scale), (int) (oy - (b[1] - minY) * scale));
            }

            g.setColor(new Color(220, 60, 60));
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10, new float[]{6, 4}, 0));
            for (Seg s : segs) {
                g.drawLine((int) (ox + (s.x1 - minX) * scale), (int) (oy - (s.y1 - minY) * scale),
                           (int) (ox + (s.x2 - minX) * scale), (int) (oy - (s.y2 - minY) * scale));
            }

            g.setColor(new Color(0, 160, 0));
            g.setStroke(new BasicStroke(2));
            for (double[] r : results) {
                if (r == null) continue;
                g.drawLine((int) (ox + (r[0] - minX) * scale), (int) (oy - (r[1] - minY) * scale),
                           (int) (ox + (r[2] - minX) * scale), (int) (oy - (r[3] - minY) * scale));
            }
        }

        static double niceStep(double raw) {
            double p = Math.pow(10, Math.floor(Math.log10(raw)));
            double f = raw / p;
            return (f < 1.5 ? 1 : f < 3.5 ? 2 : f < 7.5 ? 5 : 10) * p;
        }

        static String fmt(double v) {
            return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.2f", v);
        }
    }

   
    static void load(File f, boolean part1, DrawPanel panel) throws Exception {
        Scanner sc = new Scanner(f).useLocale(Locale.US);
        int n = sc.nextInt();
        List<Seg> segs = new ArrayList<>();
        for (int i = 0; i < n; i++)
            segs.add(new Seg(sc.nextDouble(), sc.nextDouble(), sc.nextDouble(), sc.nextDouble()));

        List<double[]> window = new ArrayList<>();
        List<double[]> results = new ArrayList<>();

        if (part1) {
            double xmin = sc.nextDouble(), ymin = sc.nextDouble(),
                   xmax = sc.nextDouble(), ymax = sc.nextDouble();
            window.add(new double[]{xmin, ymin});
            window.add(new double[]{xmax, ymin});
            window.add(new double[]{xmax, ymax});
            window.add(new double[]{xmin, ymax});
            for (Seg s : segs) results.add(liangBarsky(s, xmin, ymin, xmax, ymax));
        } else {
            int m = sc.nextInt();
            for (int i = 0; i < m; i++) window.add(new double[]{sc.nextDouble(), sc.nextDouble()});
            if (signedArea(window) < 0) java.util.Collections.reverse(window); 
            for (Seg s : segs) results.add(cyrusBeck(s, window));
        }
        sc.close();

        panel.segs = segs;
        panel.window = window;
        panel.results = results;
        panel.ready = true;
        panel.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Лаб. 4 - вариант 14: отсечение");
            DrawPanel panel = new DrawPanel();

            JComboBox<String> mode = new JComboBox<>(new String[]{
                    "Часть 1: Лианг-Барски (прямоугольное окно)",
                    "Часть 2: Кирус-Бек (выпуклый многоугольник)"});
            JButton open = new JButton("Открыть файл");

            File[] last = {null};
            Runnable reload = () -> {
                if (last[0] == null) return;
                try {
                    load(last[0], mode.getSelectedIndex() == 0, panel);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(frame,
                            "Ошибка чтения файла (проверьте формат для выбранной части):\n" + ex);
                }
            };
            open.addActionListener(e -> {
                JFileChooser fc = new JFileChooser(new File("."));
                if (fc.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                    last[0] = fc.getSelectedFile();
                    reload.run();
                }
            });
            mode.addActionListener(e -> reload.run());

            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
            top.add(mode);
            top.add(open);

            frame.add(top, BorderLayout.NORTH);
            frame.add(panel, BorderLayout.CENTER);
            frame.setSize(900, 700);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}