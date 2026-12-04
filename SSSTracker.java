import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;

/** SSSTracker: Stupid Simple Stock Tracker. Data tersimpan di stok.csv. */
public class SSSTracker extends JFrame {

    static final Color BG = new Color(0xF6F7F9), INK = new Color(0x1E2430), MUTED = new Color(0x8B92A1),
            LINE = new Color(0xE3E6EC), ACCENT = new Color(0x3F5EFB), WARN = new Color(0xB45309);
    static final String FILE = "stok.csv";
    static final int LOW = 5; // stok sebanyak ini atau kurang dianggap hampir habis
    static final NumberFormat RP = NumberFormat.getInstance(Locale.forLanguageTag("id-ID"));
    static final String FAMILY = pickFamily();

    static class Item {
        String nama; int stok; long harga;
        Item(String nama, int stok, long harga) { this.nama = nama; this.stok = stok; this.harga = harga; }
    }

    final List<Item> items = new ArrayList<>(); // semua data
    final List<Item> shown = new ArrayList<>(); // data yang lolos pencarian, urutannya sama dengan tabel
    final DefaultTableModel model = new DefaultTableModel(new String[]{"Nama", "Stok", "Harga"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    final JTable table = new JTable(model);
    final JTextField search = hint("Cari barang", 14), fNama = hint("Nama barang", 14),
            fStok = hint("Stok", 5), fHarga = hint("Harga", 8);
    final JLabel status = new JLabel();

    SSSTracker() {
        super("SSSTracker");
        load();

        // Header
        JLabel title = new JLabel("SSSTracker");
        title.setFont(font(Font.BOLD, 22)); title.setForeground(INK);
        JLabel sub = new JLabel("Stupid Simple Stock Tracker");
        sub.setFont(font(Font.PLAIN, 12)); sub.setForeground(MUTED);
        JPanel names = new JPanel();
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS)); names.setOpaque(false);
        names.add(title); names.add(sub);
        JPanel searchBox = new JPanel(new GridBagLayout());
        searchBox.setOpaque(false); searchBox.add(search);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false); head.add(names, BorderLayout.WEST); head.add(searchBox, BorderLayout.EAST);

        // Tabel
        table.setRowHeight(38); table.setShowGrid(false); table.setIntercellSpacing(new Dimension(0, 0));
        table.setFont(font(Font.PLAIN, 14)); table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0xE8ECFF)); table.setSelectionForeground(INK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer((t, v, sel, foc, r, c) -> {
            JLabel l = new JLabel(String.valueOf(v));
            l.setFont(font(Font.BOLD, 12)); l.setForeground(MUTED); l.setOpaque(true); l.setBackground(Color.WHITE);
            l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(10, 14, 10, 14)));
            l.setHorizontalAlignment(c == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
            return l;
        });
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, false, r, c);
                setBorder(new EmptyBorder(0, 14, 0, 14));
                setHorizontalAlignment(c == 0 ? LEFT : RIGHT);
                setForeground(c == 1 && shown.get(r).stok <= LOW ? WARN : INK);
                return this;
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> { // klik baris = isi form
            int r = table.getSelectedRow();
            if (e.getValueIsAdjusting() || r < 0) return;
            Item i = shown.get(r);
            fNama.setText(i.nama); fStok.setText("" + i.stok); fHarga.setText("" + i.harga);
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(LINE)); scroll.getViewport().setBackground(Color.WHITE);

        // Form dan tombol
        JButton add = btn("Tambah", ACCENT, Color.WHITE), edit = btn("Ubah", Color.WHITE, INK),
                del = btn("Hapus", Color.WHITE, WARN);
        add.addActionListener(e -> run(() -> items.add(read())));
        edit.addActionListener(e -> run(() -> items.set(items.indexOf(selected()), read())));
        del.addActionListener(e -> run(() -> {
            Item i = selected();
            if (JOptionPane.showConfirmDialog(this, "Hapus " + i.nama + "?", "Hapus barang",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) items.remove(i);
        }));
        search.addKeyListener(new KeyAdapter() { public void keyReleased(KeyEvent e) { refresh(); } });

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        form.setOpaque(false);
        for (Component c : new Component[]{fNama, fStok, fHarga, add, edit, del}) form.add(c);
        status.setFont(font(Font.PLAIN, 12)); status.setForeground(MUTED);
        JPanel foot = new JPanel(new GridLayout(2, 1, 0, 10));
        foot.setOpaque(false); foot.add(form); foot.add(status);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(BG); root.setBorder(new EmptyBorder(24, 28, 20, 28));
        root.add(head, BorderLayout.NORTH); root.add(scroll); root.add(foot, BorderLayout.SOUTH);

        setContentPane(root); setSize(880, 540); setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        refresh();
    }

    // ---- CRUD ----

    /** Menjalankan perubahan data, lalu simpan ke CSV dan segarkan tabel. */
    void run(Runnable change) {
        try {
            change.run();
            store();
            fNama.setText(""); fStok.setText(""); fHarga.setText("");
            refresh();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Periksa lagi", JOptionPane.WARNING_MESSAGE);
        }
    }

    Item selected() {
        int r = table.getSelectedRow();
        if (r < 0) throw new IllegalArgumentException("Klik salah satu barang di tabel dulu.");
        return shown.get(r);
    }

    Item read() {
        String nama = fNama.getText().trim().replace(",", " "); // koma akan merusak format CSV
        if (nama.isEmpty()) throw new IllegalArgumentException("Nama barang belum diisi.");
        try {
            int stok = Integer.parseInt(fStok.getText().trim());
            long harga = Long.parseLong(fHarga.getText().trim());
            if (stok < 0 || harga < 0) throw new IllegalArgumentException("Stok dan harga tidak boleh negatif.");
            return new Item(nama, stok, harga);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Stok dan harga harus angka bulat, contoh: 12 dan 15000.");
        }
    }

    void refresh() {
        String q = search.getText().trim().toLowerCase();
        shown.clear(); model.setRowCount(0);
        long total = 0; int low = 0;
        for (Item i : items) {
            total += i.stok * i.harga;
            if (i.stok <= LOW) low++;
            if (i.nama.toLowerCase().contains(q)) {
                shown.add(i);
                model.addRow(new Object[]{i.nama, i.stok, "Rp " + RP.format(i.harga)});
            }
        }
        if (items.isEmpty()) status.setText("Belum ada barang. Isi form di bawah, lalu klik Tambah.");
        else if (shown.isEmpty()) status.setText("Tidak ada barang yang cocok dengan \"" + q + "\".");
        else status.setText(items.size() + " barang, " + low + " hampir habis, nilai stok Rp " + RP.format(total));
    }

    // ---- File CSV ----

    void load() {
        try (BufferedReader in = new BufferedReader(new FileReader(FILE))) {
            in.readLine(); // lewati header
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split(",");
                try {
                    items.add(new Item(p[0], Integer.parseInt(p[1]), Long.parseLong(p[2])));
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException ex) {
                    // baris rusak dilewati
                }
            }
        } catch (FileNotFoundException ex) {
            // pertama kali dijalankan, stok.csv belum ada
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(null, "stok.csv tidak bisa dibaca: " + ex.getMessage());
        }
    }

    void store() {
        try (BufferedWriter out = new BufferedWriter(new FileWriter(FILE))) {
            out.write("nama,stok,harga"); out.newLine();
            for (Item i : items) { out.write(i.nama + "," + i.stok + "," + i.harga); out.newLine(); }
        } catch (IOException ex) {
            throw new IllegalArgumentException("stok.csv tidak bisa ditulis. Tutup file itu di Excel, lalu coba lagi.");
        }
    }

    // ---- Gaya ----

    static String pickFamily() {
        List<String> have = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String f : new String[]{"Inter", "Segoe UI", "Helvetica Neue"}) if (have.contains(f)) return f;
        return Font.SANS_SERIF;
    }

    static Font font(int style, int size) { return new Font(FAMILY, style, size); }

    static JButton btn(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(font(Font.BOLD, 13)); b.setForeground(fg); b.setBackground(bg);
        b.setFocusPainted(false); b.setContentAreaFilled(false); b.setOpaque(true);
        b.setBorder(new CompoundBorder(new LineBorder(bg == Color.WHITE ? LINE : bg), new EmptyBorder(8, 18, 8, 18)));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Kolom teks dengan placeholder. */
    static JTextField hint(String text, int cols) {
        JTextField f = new JTextField(cols) {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(MUTED); g2.setFont(getFont());
                    FontMetrics m = g2.getFontMetrics();
                    g2.drawString(text, getInsets().left, (getHeight() + m.getAscent() - m.getDescent()) / 2);
                }
            }
        };
        f.setFont(font(Font.PLAIN, 14)); f.setForeground(INK); f.setCaretColor(INK);
        f.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(8, 10, 8, 10)));
        return f;
    }

    public static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        for (String k : new String[]{"ScrollBar.thumb", "ScrollBar.thumbShadow", "ScrollBar.thumbHighlight"})
            UIManager.put(k, LINE);
        UIManager.put("ScrollBar.track", Color.WHITE);
        SwingUtilities.invokeLater(() -> new SSSTracker().setVisible(true));
    }
}
