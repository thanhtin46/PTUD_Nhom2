package UI;

import Entity.ChiTietKho;
import Entity.KhoDuLieu;
import Entity.NhanVien;
import Entity.PhieuKho;
import Entity.PhuTung;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class NhapKho_UI extends JPanel {

    private final boolean xuat;
    private final NhanVien nv;

    private final JTextField txtSoPhieu = new JTextField();
    private final JTextField txtNgay = new JTextField();
    private final JTextField txtGhiChu = new JTextField();
    private final JComboBox<String> cboNcc = new JComboBox<>();
    private final JTextField txtNgayDuKien = new JTextField();
    private final JComboBox<String> cboPhuTung = new JComboBox<>();
    private final JTextField txtSoLuong = new JTextField("1");
    private final JTextField txtDonGia = new JTextField();
    private final JTextField txtTimPhuTung = new JTextField();
    private final JTextField txtChietKhau = new JTextField("0");

    private final JLabel lblTong = new JLabel("TỔNG TIỀN THANH TOÁN: 0 VNĐ");
    private final JLabel lblTongHang = new JLabel("0 VNĐ");
    private final JLabel lblChietKhauTien = new JLabel("(0 VNĐ)");

    private DefaultTableModel modelDong;
    private JTable table;
    private JLabel lblSoMatHang = new JLabel("Số mặt hàng: 0");

    private final ArrayList<ChiTietKho> dongTam = new ArrayList<>();

    private final KhoDuLieu kho = KhoDuLieu.get();

    public NhapKho_UI(NhanVien nv) {
        this(nv, false);
    }

    public NhapKho_UI(NhanVien nv, boolean xuat) {

        this.nv = nv;
        this.xuat = xuat;

        // =========================
        // KHỞI TẠO GIAO DIỆN THEO ẢNH MẪU
        // =========================
        setLayout(new BorderLayout());
        setBackground(new Color(244, 247, 252));

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBackground(new Color(244, 247, 252));
        root.setBorder(new EmptyBorder(8, 8, 8, 8));
        add(root, BorderLayout.CENTER);

        txtDonGia.setEditable(false);
        txtSoPhieu.setEditable(false);
        cboNcc.setEditable(false);

        txtSoPhieu.setText(xuat ? kho.maPhieuXuatMoi() : kho.maPhieuNhapMoi());
        txtNgay.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + " " + java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        txtNgayDuKien.setText(LocalDate.now().plusDays(7)
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        // Thanh tiêu đề và các thao tác góc phải
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(213, 220, 231)),
                new EmptyBorder(10, 12, 10, 10)));

        JLabel lblIcon = new JLabel("⬇");
        lblIcon.setHorizontalAlignment(SwingConstants.CENTER);
        lblIcon.setFont(new Font("Segoe UI Symbol", Font.BOLD, 25));
        lblIcon.setForeground(new Color(35, 91, 145));
        lblIcon.setPreferredSize(new Dimension(38, 38));
        lblIcon.setBorder(BorderFactory.createLineBorder(new Color(205, 216, 230)));

        JLabel lblTieuDe = new JLabel(xuat ? "LẬP PHIẾU XUẤT KHO PHỤ TÙNG & VẬT TƯ"
                : "LẬP PHIẾU NHẬP KHO PHỤ TÙNG & VẬT TƯ");
        lblTieuDe.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTieuDe.setForeground(new Color(30, 37, 49));
        JLabel lblMoTa = new JLabel(xuat ? "Ghi nhận phụ tùng xuất khỏi kho"
                : "Tạo đơn đặt hàng nhà cung cấp hoặc nhập trực tiếp phụ tùng vào kho");
        lblMoTa.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblMoTa.setForeground(new Color(92, 101, 115));

        JPanel titleText = new JPanel();
        titleText.setOpaque(false);
        titleText.setLayout(new BoxLayout(titleText, BoxLayout.Y_AXIS));
        titleText.add(lblTieuDe);
        titleText.add(Box.createVerticalStrut(2));
        titleText.add(lblMoTa);

        JPanel titleLeft = new JPanel(new BorderLayout(10, 0));
        titleLeft.setOpaque(false);
        titleLeft.add(lblIcon, BorderLayout.WEST);
        titleLeft.add(titleText, BorderLayout.CENTER);

        JButton btHuy = taoNutGiaoDien("Hủy bỏ", new Color(190, 45, 55), Color.WHITE, "cancel");
        JButton btIn = taoNutGiaoDien("In phiếu", new Color(45, 112, 178), Color.WHITE, "print");
        JButton btLamMoi = taoNutGiaoDien("Làm mới", new Color(92, 105, 122), Color.WHITE, "refresh");
        btHuy.addActionListener(e -> lamMoiForm());
        btIn.addActionListener(e -> inPhieu());
        btLamMoi.addActionListener(e -> lamMoiForm());
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        headerActions.setOpaque(false);
        headerActions.add(btHuy);
        headerActions.add(btIn);
        headerActions.add(btLamMoi);

        header.add(titleLeft, BorderLayout.CENTER);
        header.add(headerActions, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Khởi tạo dữ liệu combobox trước khi dựng các khu vực
        napComboPt();
        if (!xuat) napComboNcc();
        cboPhuTung.addActionListener(e -> {
            capNhatGia();
            if (!xuat) capNhatNhaCungCap();
        });
        capNhatGia();
        if (!xuat) capNhatNhaCungCap();

        // Nội dung chính: ba khu vực đúng thứ tự trong ảnh mẫu
        JPanel main = new JPanel(new BorderLayout(0, 8));
        main.setOpaque(false);
        root.add(main, BorderLayout.CENTER);

        // 1. Thông tin chứng từ và nhà cung cấp
        JPanel thongTinPanel = taoKhuVuc("1. THÔNG TIN CHỨNG TỪ & NHÀ CUNG CẤP", "▣");
        JPanel thongTin = new JPanel(new GridBagLayout());
        thongTin.setOpaque(false);
        thongTin.setBorder(new EmptyBorder(8, 8, 8, 8));

        JLabel lblNguoiLap = new JLabel(nv != null && nv.getHoTen() != null
                ? nv.getMaNV() + " - " + nv.getHoTen() : "Nhân viên kho");
        lblNguoiLap.setOpaque(true);
        lblNguoiLap.setBackground(new Color(235, 237, 241));
        lblNguoiLap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(195, 203, 214)),
                new EmptyBorder(5, 7, 5, 7)));

        addField(thongTin, 0, 0, 1, "Mã phiếu nhập *", txtSoPhieu);
        addField(thongTin, 1, 0, 1, "Ngày lập phiếu *", txtNgay);
        addField(thongTin, 2, 0, 1, "Người lập phiếu *", lblNguoiLap);
        addField(thongTin, 0, 1, 1, "Nhà cung cấp *", cboNcc);
        addField(thongTin, 1, 1, 1, "Ngày dự kiến giao *", txtNgayDuKien);
        addField(thongTin, 2, 1, 2, "Ghi chú", txtGhiChu);

        thongTinPanel.add(thongTin, BorderLayout.CENTER);
        main.add(thongTinPanel, BorderLayout.NORTH);

        // 2. Danh sách phụ tùng: thanh tìm kiếm + bảng + nút xóa
        JPanel dsPanel = taoKhuVuc("2. DANH SÁCH PHỤ TÙNG NHẬP KHO", "⊕");
        JPanel dsContent = new JPanel(new BorderLayout(0, 7));
        dsContent.setOpaque(false);
        dsContent.setBorder(new EmptyBorder(8, 8, 7, 8));

        JPanel searchBar = new JPanel(new BorderLayout(7, 0));
        searchBar.setOpaque(false);
        JLabel lblSearch = new JLabel("⌕");
        lblSearch.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 23));
        lblSearch.setForeground(new Color(72, 83, 99));
        JPanel searchInput = new JPanel(new BorderLayout(5, 0));
        searchInput.setBackground(new Color(248, 250, 253));
        searchInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(192, 203, 218)),
                new EmptyBorder(0, 8, 0, 8)));
        txtTimPhuTung.setBorder(null);
        txtTimPhuTung.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtTimPhuTung.setOpaque(false);
        txtTimPhuTung.setToolTipText("Nhập mã PT, tên phụ tùng hoặc mã OEM để tìm kiếm");
        txtTimPhuTung.setText("Tìm & thêm nhanh phụ tùng theo Mã PT, Tên hoặc Mã OEM... (Ví dụ: PT001...)");
        txtTimPhuTung.setForeground(new Color(105, 113, 125));
        txtTimPhuTung.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if (txtTimPhuTung.getText().startsWith("Tìm & thêm nhanh")) {
                    txtTimPhuTung.setText("");
                    txtTimPhuTung.setForeground(new Color(35, 43, 54));
                }
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (txtTimPhuTung.getText().isBlank()) {
                    txtTimPhuTung.setText("Tìm & thêm nhanh phụ tùng theo Mã PT, Tên hoặc Mã OEM... (Ví dụ: PT001...)");
                    txtTimPhuTung.setForeground(new Color(105, 113, 125));
                }
            }
        });
        txtTimPhuTung.addActionListener(e -> {
            if (chonPhuTungTheoTuKhoa()) themDong();
        });
        searchInput.add(lblSearch, BorderLayout.WEST);
        searchInput.add(txtTimPhuTung, BorderLayout.CENTER);

        JButton btThemNhanh = taoNutGiaoDien("Thêm nhanh PT mới", new Color(25, 135, 84), Color.WHITE, "add");
        btThemNhanh.addActionListener(e -> {
            if (chonPhuTungTheoTuKhoa()) themDong();
        });
        searchBar.add(searchInput, BorderLayout.CENTER);
        searchBar.add(btThemNhanh, BorderLayout.EAST);
        dsContent.add(searchBar, BorderLayout.NORTH);

        modelDong = new DefaultTableModel(new Object[][]{}, new String[]{
                "STT", "Mã PT", "Tên phụ tùng", "ĐVT", "Tồn hiện tại",
                "SL nhập", "Đơn giá nhập (VNĐ)", "Thành tiền (VNĐ)", ""
        }) {
            @Override public boolean isCellEditable(int row, int column) {
                return column == 5 || column == 6;
            }
        };
        table = new JTable(modelDong);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(39);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowGrid(true);
        table.setGridColor(new Color(222, 227, 234));
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(248, 250, 253));
        table.getTableHeader().setForeground(new Color(38, 45, 57));
        table.getTableHeader().setPreferredSize(new Dimension(30, 38));
        table.setSelectionBackground(new Color(225, 237, 252));
        table.setSelectionForeground(new Color(28, 38, 52));
        setColumnWidth(0, 48);
        setColumnWidth(1, 105);
        setColumnWidth(2, 235);
        setColumnWidth(3, 90);
        setColumnWidth(4, 110);
        setColumnWidth(5, 125);
        setColumnWidth(6, 145);
        setColumnWidth(7, 155);
        setColumnWidth(8, 42);
        canLech(table, 0, SwingConstants.CENTER);
        canLech(table, 3, SwingConstants.CENTER);
        canLech(table, 4, SwingConstants.RIGHT);
        canLech(table, 5, SwingConstants.CENTER);
        canLech(table, 6, SwingConstants.RIGHT);
        canLech(table, 7, SwingConstants.RIGHT);
        canLech(table, 8, SwingConstants.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            if (row < 0 || row >= dongTam.size()) return;
            ChiTietKho ct = dongTam.get(row);
            txtSoLuong.setText(String.valueOf(ct.getSoLuong()));
            txtDonGia.setText(String.valueOf(ct.getDonGia()));
            for (int i = 0; i < cboPhuTung.getItemCount(); i++) {
                String item = cboPhuTung.getItemAt(i);
                if (item != null && item.startsWith(ct.getMaPT() + " - ")) {
                    cboPhuTung.setSelectedIndex(i);
                    break;
                }
            }
        });
        modelDong.addTableModelListener(e -> {
            if (e.getType() != javax.swing.event.TableModelEvent.UPDATE || e.getFirstRow() < 0) return;
            int row = e.getFirstRow();
            if (row >= dongTam.size() || (e.getColumn() != 5 && e.getColumn() != 6)) return;
            try {
                ChiTietKho ct = dongTam.get(row);
                if (e.getColumn() == 5) {
                    int sl = Integer.parseInt(String.valueOf(modelDong.getValueAt(row, 5)).trim());
                    if (sl <= 0) throw new NumberFormatException();
                    ct.setSoLuong(sl);
                } else if (e.getColumn() == 6) {
                    long gia = chuyenTien(String.valueOf(modelDong.getValueAt(row, 6)));
                    if (gia < 0) throw new NumberFormatException();
                    ct.setDonGia(gia);
                    String giaHienThi = UiHelper.tien(gia);
                    if (!giaHienThi.equals(String.valueOf(modelDong.getValueAt(row, 6)))) {
                        modelDong.setValueAt(giaHienThi, row, 6);
                    }
                }
                modelDong.setValueAt(UiHelper.tien(ct.getThanhTien()), row, 7);
                capNhatTong();
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, "Số lượng hoặc đơn giá không hợp lệ.",
                        "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                capNhatDongBangTuDuLieu();
            }
        });

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(new Color(211, 218, 228)));
        sp.getViewport().setBackground(Color.WHITE);
        dsContent.add(sp, BorderLayout.CENTER);

        JPanel deleteBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        deleteBar.setOpaque(false);
        JButton btXoaDong = taoNutGiaoDien("Xóa dòng đã chọn", new Color(190, 45, 55), Color.WHITE, "delete");
        btXoaDong.addActionListener(e -> xoaDong());
        deleteBar.add(btXoaDong);
        dsContent.add(deleteBar, BorderLayout.SOUTH);
        dsPanel.add(dsContent, BorderLayout.CENTER);
        main.add(dsPanel, BorderLayout.CENTER);

        // 3. Tổng hợp giá trị và nút hành động
        JPanel tongPanel = taoKhuVuc("3. TỔNG HỢP GIÁ TRỊ & NÚT HÀNH ĐỘNG", "▤");
        JPanel tongContent = new JPanel(new BorderLayout(12, 0));
        tongContent.setOpaque(false);
        tongContent.setBorder(new EmptyBorder(8, 8, 8, 8));

        lblSoMatHang.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSoMatHang.setForeground(new Color(35, 43, 54));
        JPanel summaryLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 3));
        summaryLeft.setOpaque(false);
        summaryLeft.add(lblSoMatHang);
        tongContent.add(summaryLeft, BorderLayout.WEST);

        JPanel summaryRight = new JPanel();
        summaryRight.setOpaque(false);
        summaryRight.setLayout(new BoxLayout(summaryRight, BoxLayout.Y_AXIS));
        JPanel lineHang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        lineHang.setOpaque(false);
        JLabel lblHangTitle = new JLabel("Tổng tiền hàng (Chưa VAT):");
        lblHangTitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblTongHang.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lineHang.add(lblHangTitle);
        lineHang.add(lblTongHang);
        JPanel lineVat = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        lineVat.setOpaque(false);
        JLabel lblVat = new JLabel("Chiết khấu / VAT:");
        lblVat.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtChietKhau.setHorizontalAlignment(SwingConstants.RIGHT);
        txtChietKhau.setPreferredSize(new Dimension(48, 22));
        txtChietKhau.setText("0");
        txtChietKhau.setEditable(false); // Chưa có trường chiết khấu/VAT trong Entity PhieuKho
        lblChietKhauTien.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lineVat.add(lblVat);
        lineVat.add(txtChietKhau);
        lineVat.add(new JLabel("%"));
        lineVat.add(lblChietKhauTien);
        JPanel lineTotal = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        lineTotal.setOpaque(false);
        lblTong.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTong.setForeground(new Color(25, 39, 57));
        lineTotal.add(lblTong);
        summaryRight.add(lineHang);
        summaryRight.add(lineVat);
        summaryRight.add(lineTotal);
        tongContent.add(summaryRight, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        if (!xuat) {
            JButton btChoNhap = taoNutGiaoDien("Lưu chờ nhập (đặt NCC)", new Color(205, 135, 35), Color.WHITE, "clock");
            btChoNhap.addActionListener(e -> luuChoNhap());
            JButton btNhapNgay = taoNutGiaoDien("Xác nhận & Nhập kho ngay", new Color(23, 107, 69), Color.WHITE, "import");
            btNhapNgay.addActionListener(e -> taoPhieu());
            actions.add(btChoNhap);
            actions.add(btNhapNgay);
        } else {
            JButton btXuatKho = taoNutGiaoDien("Xác nhận xuất kho", new Color(37, 91, 148), Color.WHITE, "export");
            btXuatKho.addActionListener(e -> taoPhieu());
            actions.add(btXuatKho);
        }
        tongContent.add(actions, BorderLayout.SOUTH);
        tongPanel.add(tongContent, BorderLayout.CENTER);
        tongPanel.setPreferredSize(new Dimension(100, 155));
        main.add(tongPanel, BorderLayout.SOUTH);

        capNhatTong();

    }

    // Các hàm dựng thành phần giao diện theo màu sắc/bố cục ảnh mẫu.
    private JPanel taoKhuVuc(String tieuDe, String bieuTuong) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createLineBorder(new Color(197, 207, 222)));
        JLabel title = new JLabel(bieuTuong + "  " + tieuDe);
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(new Color(31, 43, 59));
        title.setBorder(new EmptyBorder(7, 9, 7, 7));
        title.setOpaque(true);
        title.setBackground(new Color(231, 237, 250));
        panel.add(title, BorderLayout.NORTH);
        return panel;
    }

    private JButton taoNutGiaoDien(String text, Color bg, Color fg, String loaiIcon) {
        // Dùng icon vector tự vẽ thay cho ký tự Unicode để hiển thị ổn định
        // trên các máy Windows dù thiếu font biểu tượng.
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                Color mauNen = getBackground();
                if (!isEnabled()) {
                    mauNen = new Color(205, 210, 218);
                } else if (getModel().isPressed()) {
                    mauNen = tronMau(getBackground(), Color.BLACK, 0.17f);
                } else if (getModel().isRollover()) {
                    mauNen = tronMau(getBackground(), Color.WHITE, 0.12f);
                }

                g2.setColor(mauNen);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(graphics);
            }
        };

        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground(fg);
        button.setBackground(bg);
        button.setIcon(new BieuTuongNut(loaiIcon, fg));
        button.setIconTextGap(7);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setHorizontalTextPosition(SwingConstants.RIGHT);
        button.setVerticalTextPosition(SwingConstants.CENTER);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(true);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tronMau(bg, Color.BLACK, 0.20f)),
                new EmptyBorder(7, 12, 7, 12)));
        button.setMargin(new Insets(5, 10, 5, 10));
        return button;
    }

    /** Icon vector 18x18, không phụ thuộc font/icon bên ngoài. */
    private static class BieuTuongNut implements Icon {
        private final String loai;
        private final Color mau;

        BieuTuongNut(String loai, Color mau) {
            this.loai = loai;
            this.mau = mau;
        }

        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(mau);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));

            switch (loai) {
                case "cancel" -> {
                    g.drawOval(2, 2, 14, 14);
                    g.drawLine(6, 6, 12, 12);
                    g.drawLine(12, 6, 6, 12);
                }
                case "print" -> {
                    g.drawRoundRect(2, 6, 14, 8, 2, 2);
                    g.drawRect(5, 2, 8, 5);
                    g.drawLine(5, 12, 13, 12);
                    g.drawLine(5, 15, 13, 15);
                    g.fillOval(12, 8, 2, 2);
                }
                case "refresh" -> {
                    g.drawArc(3, 3, 12, 12, 45, 285);
                    g.drawLine(12, 2, 15, 5);
                    g.drawLine(12, 2, 11, 6);
                    g.drawLine(3, 13, 6, 16);
                    g.drawLine(3, 13, 7, 12);
                }
                case "add" -> {
                    g.drawOval(2, 2, 14, 14);
                    g.drawLine(9, 5, 9, 13);
                    g.drawLine(5, 9, 13, 9);
                }
                case "delete" -> {
                    g.drawRoundRect(4, 6, 10, 10, 1, 1);
                    g.drawLine(3, 4, 15, 4);
                    g.drawLine(7, 2, 11, 2);
                    g.drawLine(7, 8, 7, 14);
                    g.drawLine(11, 8, 11, 14);
                }
                case "clock" -> {
                    g.drawOval(2, 2, 14, 14);
                    g.drawLine(9, 5, 9, 9);
                    g.drawLine(9, 9, 12, 11);
                }
                case "import" -> {
                    // Mũi tên đi xuống hộp: nhập hàng vào kho.
                    g.drawLine(9, 2, 9, 11);
                    g.drawLine(6, 8, 9, 11);
                    g.drawLine(12, 8, 9, 11);
                    g.drawLine(3, 12, 3, 16);
                    g.drawLine(3, 16, 15, 16);
                    g.drawLine(15, 16, 15, 12);
                }
                case "export" -> {
                    // Mũi tên đi lên khỏi hộp: xuất hàng khỏi kho.
                    g.drawLine(9, 12, 9, 3);
                    g.drawLine(6, 6, 9, 3);
                    g.drawLine(12, 6, 9, 3);
                    g.drawLine(3, 9, 3, 16);
                    g.drawLine(3, 16, 15, 16);
                    g.drawLine(15, 16, 15, 9);
                }
                default -> g.drawOval(3, 3, 12, 12);
            }
            g.dispose();
        }
    }

    private Color tronMau(Color mauGoc, Color mauTron, float tiLe) {
        float t = Math.max(0f, Math.min(1f, tiLe));
        int red = Math.round(mauGoc.getRed() * (1 - t) + mauTron.getRed() * t);
        int green = Math.round(mauGoc.getGreen() * (1 - t) + mauTron.getGreen() * t);
        int blue = Math.round(mauGoc.getBlue() * (1 - t) + mauTron.getBlue() * t);
        return new Color(red, green, blue);
    }

    private void addField(JPanel panel, int x, int y, int span, String label, Component input) {
        JPanel cell = new JPanel(new BorderLayout(0, 4));
        cell.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(37, 45, 57));
        cell.add(lbl, BorderLayout.NORTH);
        if (input instanceof JTextField tf) {
            tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            tf.setPreferredSize(new Dimension(100, 31));
            tf.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(190, 202, 218)),
                    new EmptyBorder(4, 6, 4, 6)));
            tf.setBackground(new Color(241, 247, 253));
        } else if (input instanceof JComboBox<?> cb) {
            cb.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            cb.setPreferredSize(new Dimension(100, 31));
        } else {
            input.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            input.setPreferredSize(new Dimension(100, 31));
        }
        cell.add(input, BorderLayout.CENTER);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = x;
        gc.gridy = y;
        gc.gridwidth = span;
        gc.weightx = span;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(3, 5, 4, 5);
        panel.add(cell, gc);
    }

    private void setColumnWidth(int index, int width) {
        if (table != null && index < table.getColumnModel().getColumnCount()) {
            table.getColumnModel().getColumn(index).setPreferredWidth(width);
        }
    }

    private void canLech(JTable table, int col, int align) {
        javax.swing.table.DefaultTableCellRenderer r = new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                                                           boolean selected, boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                setHorizontalAlignment(align);
                if (!selected) {
                    setBackground(row % 2 == 0
                            ? new Color(238, 244, 252) : Color.WHITE);
                }
                if (column == 5 || column == 6) {
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(new Color(177, 194, 214)),
                            new EmptyBorder(3, 6, 3, 6)));
                    if (!selected) setBackground(new Color(246, 250, 255));
                } else {
                    setBorder(new EmptyBorder(3, 6, 3, 6));
                }
                return c;
            }
        };
        table.getColumnModel().getColumn(col).setCellRenderer(r);
    }

    private long chuyenTien(String value) {
        String digits = value == null ? "" : value.replaceAll("[^0-9-]", "");
        if (digits.isBlank() || digits.equals("-")) throw new NumberFormatException();
        return Long.parseLong(digits);
    }

    private String layDonViTinh(PhuTung pt) {
        for (String method : new String[]{"getDonViTinh", "getDVT", "getDonVi"}) {
            try {
                Object value = pt.getClass().getMethod(method).invoke(pt);
                if (value != null && !value.toString().isBlank()) return value.toString();
            } catch (ReflectiveOperationException ignored) { }
        }
        return "—";
    }

    private boolean chonPhuTungTheoTuKhoa() {
        String keyword = txtTimPhuTung.getText().trim();
        if (keyword.isBlank() || keyword.startsWith("Tìm & thêm nhanh")) {
            JOptionPane.showMessageDialog(this, "Nhập mã hoặc tên phụ tùng cần thêm.",
                    "Thiếu thông tin tìm kiếm", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        for (int i = 0; i < cboPhuTung.getItemCount(); i++) {
            String item = cboPhuTung.getItemAt(i);
            if (item != null && item.toLowerCase().contains(keyword.toLowerCase())) {
                cboPhuTung.setSelectedIndex(i);
                return true;
            }
        }
        JOptionPane.showMessageDialog(this, "Không tìm thấy phụ tùng phù hợp.",
                "Kết quả tìm kiếm", JOptionPane.INFORMATION_MESSAGE);
        return false;
    }

    private void capNhatDongBangTuDuLieu() {
        if (modelDong == null) return;
        for (int i = 0; i < dongTam.size(); i++) {
            ChiTietKho ct = dongTam.get(i);
            modelDong.setValueAt(ct.getSoLuong(), i, 5);
            modelDong.setValueAt(UiHelper.tien(ct.getDonGia()), i, 6);
            modelDong.setValueAt(UiHelper.tien(ct.getThanhTien()), i, 7);
        }
    }

    // =====================================================
    // 1. NẠP DANH SÁCH PHỤ TÙNG
    // =====================================================

    private void napComboPt() {
        cboPhuTung.removeAllItems();
        java.util.List<PhuTung> list = new java.util.ArrayList<>();
        for (PhuTung pt : kho.getPhuTungs()) {
            if (pt.getMaPT() != null && pt.getMaPT().startsWith("DV")) continue;
            list.add(pt);
        }
        list.sort((a, b) -> BaoCaoTonKho_UI.soSanhMa(a.getMaPT(), b.getMaPT()));

        java.util.List<String> ds = new java.util.ArrayList<>();
        for (PhuTung pt : list) {
            String item = pt.getMaPT() + " - " + pt.getTen() + " (tồn " + pt.getSoLuongTon() + ")";
            cboPhuTung.addItem(item);
            ds.add(item);
        }
        UiHelper.ganLocTimKiemChoComboBox(cboPhuTung, ds, () -> {
            capNhatGia();
            if (!xuat) {
                capNhatNhaCungCap();
            }
        });
    }

    // =====================================================
    // 2. NẠP DANH SÁCH NHÀ CUNG CẤP
    // =====================================================

    private void napComboNcc() {
        cboNcc.removeAllItems();
        java.util.List<String> ds = new java.util.ArrayList<>(kho.layDanhSachNhaCungCap());
        for (String ncc : ds) {
            cboNcc.addItem(ncc);
        }
        UiHelper.ganLocTimKiemChoComboBox(cboNcc, ds, null);
    }

    // =====================================================
    // 3. LẤY NHÀ CUNG CẤP ĐANG CHỌN
    // =====================================================

    private String layNhaCungCap() {

        Object sel = cboNcc.getSelectedItem();

        return sel != null ? sel.toString().trim() : "";
    }

    // =====================================================
    // 4. LẤY PHỤ TÙNG ĐANG CHỌN
    // =====================================================

    private PhuTung ptDangChon() {

        Object sel = cboPhuTung.getSelectedItem();

        if (sel == null) {
            return null;
        }

        String s = sel.toString().trim();

        if (s.isEmpty()) {
            return null;
        }

        String ma = s.split(" - ")[0].trim();

        return kho.timPhuTung(ma);
    }

    // =====================================================
    // 5. CẬP NHẬT ĐƠN GIÁ
    // =====================================================

    private void capNhatGia() {

        PhuTung pt = ptDangChon();

        if (pt != null) {
            txtDonGia.setText(String.valueOf(pt.getDonGia()));
        } else {
            txtDonGia.setText("");
        }
    }

    // =====================================================
    // 6. TỰ ĐỘNG CẬP NHẬT NHÀ CUNG CẤP THEO PHỤ TÙNG
    // =====================================================

    private void capNhatNhaCungCap() {

        PhuTung pt = ptDangChon();

        if (pt == null) {
            cboNcc.setSelectedItem(null);
            return;
        }

        String maNCC = pt.getMaNCC();

        if (maNCC == null || maNCC.trim().isEmpty()) {
            cboNcc.setSelectedItem(null);
            return;
        }

        maNCC = maNCC.trim();

        // Tìm nhà cung cấp theo mã NCC trong ComboBox
        for (int i = 0; i < cboNcc.getItemCount(); i++) {

            String item = cboNcc.getItemAt(i);

            if (item == null) {
                continue;
            }

            item = item.trim();

            if (item.equalsIgnoreCase(maNCC)
                    || item.startsWith(maNCC + " - ")) {

                cboNcc.setSelectedIndex(i);
                return;
            }
        }

        // Nếu không tìm thấy trong danh sách,
        // hiển thị mã nhà cung cấp để người dùng nhận biết.
        cboNcc.setSelectedItem(maNCC);
    }

    // =====================================================
    // 7. THÊM DÒNG CHI TIẾT
    // =====================================================

    private void themDong() {

        PhuTung pt = ptDangChon();

        if (pt == null || kho.timPhuTung(pt.getMaPT()) == null) {

            UiHelper.loi(
                    this,
                    "Mã phụ tùng không tồn tại trong hệ thống!",
                    cboPhuTung
            );

            return;
        }

        // Một phiếu nhập chỉ gắn với một nhà cung cấp.
        if (!dongTam.isEmpty()) {
            PhuTung ptDauTien = kho.timPhuTung(dongTam.get(0).getMaPT());
            if (ptDauTien != null
                    && ptDauTien.getMaNCC() != null
                    && pt.getMaNCC() != null
                    && !ptDauTien.getMaNCC().equalsIgnoreCase(pt.getMaNCC())) {
                UiHelper.loi(this,
                        "Các phụ tùng trong cùng một phiếu phải thuộc cùng nhà cung cấp. "
                                + "Vui lòng lập phiếu riêng cho nhà cung cấp khác.",
                        cboPhuTung);
                return;
            }
        }

        // Kiểm tra số lượng
        String slStr = txtSoLuong.getText().trim();

        if (!slStr.matches("\\d+")) {

            UiHelper.loi(
                    this,
                    "Số lượng không hợp lệ! Vui lòng nhập số nguyên dương.",
                    txtSoLuong
            );

            return;
        }

        int sl;

        try {
            sl = Integer.parseInt(slStr);
        } catch (NumberFormatException ex) {

            UiHelper.loi(
                    this,
                    "Số lượng vượt quá giới hạn cho phép!",
                    txtSoLuong
            );

            return;
        }

        if (sl <= 0) {

            UiHelper.loi(
                    this,
                    "Số lượng phải lớn hơn 0!",
                    txtSoLuong
            );

            return;
        }

        // Kiểm tra đơn giá
        long gia;

        try {

            gia = Long.parseLong(
                    txtDonGia.getText().trim().replace(",", "")
            );

            if (gia < 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException ex) {

            UiHelper.loi(
                    this,
                    "Đơn giá không hợp lệ!",
                    txtDonGia
            );

            return;
        }

        // Kiểm tra tồn kho khi xuất
        if (xuat && sl > pt.getSoLuongTon()) {

            UiHelper.loi(
                    this,
                    "Số lượng xuất không được lớn hơn tồn kho ("
                            + pt.getSoLuongTon() + ")!",
                    txtSoLuong
            );

            return;
        }

        // Kiểm tra phụ tùng đã có trong danh sách chưa
        ChiTietKho daCo = null;
        int rowIdx = -1;

        for (int i = 0; i < dongTam.size(); i++) {

            if (dongTam.get(i).getMaPT()
                    .equalsIgnoreCase(pt.getMaPT())) {

                daCo = dongTam.get(i);
                rowIdx = i;
                break;
            }
        }

        if (daCo != null) {

            int slMoi = daCo.getSoLuong() + sl;

            if (xuat && slMoi > pt.getSoLuongTon()) {

                UiHelper.loi(
                        this,
                        "Tổng số lượng xuất vượt quá tồn kho ("
                                + pt.getSoLuongTon() + ")!",
                        txtSoLuong
                );

                return;
            }

            daCo.setSoLuong(slMoi);
            daCo.setDonGia(gia);

            modelDong.setValueAt(slMoi, rowIdx, 5);
            modelDong.setValueAt(UiHelper.tien(gia), rowIdx, 6);
            modelDong.setValueAt(UiHelper.tien(daCo.getThanhTien()), rowIdx, 7);

        } else {

            ChiTietKho ct = new ChiTietKho(
                    pt.getMaPT(),
                    pt.getTen(),
                    sl,
                    gia
            );

            dongTam.add(ct);

            modelDong.addRow(new Object[]{
                    dongTam.size(),
                    ct.getMaPT(),
                    ct.getTenPT(),
                    layDonViTinh(pt),
                    pt.getSoLuongTon(),
                    ct.getSoLuong(),
                    UiHelper.tien(ct.getDonGia()),
                    UiHelper.tien(ct.getThanhTien()),
                    "🗑"
            });
        }

        capNhatTong();
    }

    // =====================================================
    // 8. XÓA DÒNG CUỐI
    // =====================================================

    private void xoaDong() {
        int row = table != null ? table.getSelectedRow() : -1;

        if (row < 0 || row >= dongTam.size()) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn dòng phụ tùng cần xóa.",
                    "Chưa chọn dòng", JOptionPane.WARNING_MESSAGE);
            return;
        }

        dongTam.remove(row);
        modelDong.removeRow(row);
        for (int i = 0; i < modelDong.getRowCount(); i++) modelDong.setValueAt(i + 1, i, 0);
        capNhatTong();
    }

    private void capNhatDongChon() {
        int row = table != null ? table.getSelectedRow() : -1;
        if (row < 0 || row >= dongTam.size()) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn dòng phụ tùng cần cập nhật.",
                    "Chưa chọn dòng", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ChiTietKho ct = dongTam.get(row);
        PhuTung pt = kho.timPhuTung(ct.getMaPT());
        if (pt == null) {
            UiHelper.loi(this, "Phụ tùng không còn tồn tại trong hệ thống.", cboPhuTung);
            return;
        }

        int sl;
        long gia;
        try {
            sl = Integer.parseInt(txtSoLuong.getText().trim());
            gia = Long.parseLong(txtDonGia.getText().trim().replace(",", "").replace(".", ""));
            if (sl <= 0 || gia < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            UiHelper.loi(this, "Số lượng hoặc đơn giá không hợp lệ.", txtSoLuong);
            return;
        }

        if (xuat && sl > pt.getSoLuongTon()) {
            UiHelper.loi(this, "Số lượng xuất vượt quá tồn kho (" +
                    pt.getSoLuongTon() + ").", txtSoLuong);
            return;
        }

        ct.setSoLuong(sl);
        ct.setDonGia(gia);
        modelDong.setValueAt(sl, row, 5);
        modelDong.setValueAt(UiHelper.tien(gia), row, 6);
        modelDong.setValueAt(UiHelper.tien(ct.getThanhTien()), row, 7);
        capNhatTong();
    }

    // =====================================================
    // 9. CẬP NHẬT TỔNG TIỀN
    // =====================================================

    private void capNhatTong() {

        long tong = 0;

        for (ChiTietKho ct : dongTam) {
            tong += ct.getThanhTien();
        }

        int tongDonVi = 0;
        for (ChiTietKho ct : dongTam) tongDonVi += ct.getSoLuong();
        lblTongHang.setText(UiHelper.tien(tong) + " VNĐ");
        lblChietKhauTien.setText("(0 VNĐ)");
        lblTong.setText("TỔNG TIỀN THANH TOÁN: " + UiHelper.tien(tong) + " VNĐ");
        lblSoMatHang.setText("Tổng số mặt hàng: " + dongTam.size()
                + " mặt hàng (" + tongDonVi + " đơn vị)");
    }

    private LocalDate chuyenNgayLap() {
        try {
            String value = txtNgay.getText().trim();
            String datePart = value.length() >= 10 ? value.substring(0, 10) : value;
            return LocalDate.parse(datePart, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception ex) {
            UiHelper.loi(this, "Ngày lập phiếu không hợp lệ. Định dạng dd/MM/yyyy HH:mm.", txtNgay);
            return null;
        }
    }

    // =====================================================
    // 10. PHÂN NHÁNH TẠO PHIẾU
    // =====================================================

    private void taoPhieu() {

        if (xuat) {
            taoPhieuXuatKho();
        } else {
            nhapKhoNgay();
        }
    }

    // =====================================================
    // 11. NHẬP KHO NGAY
    // =====================================================

    private void nhapKhoNgay() {

        // Kiểm tra phiếu rỗng
        if (dongTam.isEmpty()) {

            UiHelper.loi(
                    this,
                    "Phiếu rỗng! Vui lòng thêm ít nhất một phụ tùng.",
                    cboPhuTung
            );

            return;
        }

        // Kiểm tra nhà cung cấp
        String ncc = layNhaCungCap();

        if (ncc.isEmpty()) {

            UiHelper.loi(
                    this,
                    "Nhà cung cấp không hợp lệ!",
                    cboNcc
            );

            return;
        }

        // Kiểm tra ngày lập
        LocalDate ldNgay = chuyenNgayLap();

        if (ldNgay == null) {
            txtNgay.requestFocus();
            return;
        }

        // Kiểm tra ngày dự kiến giao
        LocalDate ldGiao = UiHelper.chuyenChuoiSangNgay(
                txtNgayDuKien.getText().trim(),
                this,
                "Ngày dự kiến giao"
        );

        if (ldGiao == null) {
            txtNgayDuKien.requestFocus();
            return;
        }

        // Kiểm tra phụ tùng và số lượng
        for (ChiTietKho ct : dongTam) {

            PhuTung pt = kho.timPhuTung(ct.getMaPT());

            if (pt == null) {

                UiHelper.loi(
                        this,
                        "Mã phụ tùng " + ct.getMaPT()
                                + " không tồn tại!",
                        cboPhuTung
                );

                return;
            }

            if (ct.getSoLuong() <= 0) {

                UiHelper.loi(
                        this,
                        "Số lượng phụ tùng không hợp lệ!",
                        txtSoLuong
                );

                return;
            }
        }

        String maNV = (
                nv != null
                        && nv.getMaNV() != null
                        && !nv.getMaNV().isEmpty()
        ) ? nv.getMaNV() : "NV04";

        String tenNV = nv != null
                ? nv.getHoTen()
                : "Nhân viên kho";

        // Tạo phiếu nhập
        PhieuKho phieu = new PhieuKho(
                txtSoPhieu.getText().trim(),
                PhieuKho.NHAP,
                ldNgay,
                tenNV,
                txtGhiChu.getText().trim(),
                ncc,
                ldGiao,
                PhieuKho.DA_NHAP
        );

        phieu.getChiTiet().addAll(dongTam);

        try {

            // Lưu phiếu và cập nhật tồn kho bằng transaction
            kho.nhapKhoNgay(phieu, maNV);

            JOptionPane.showMessageDialog(
                    this,
                    "Hoàn tất nhập kho thành công!\n"
                            + "Số phiếu: " + phieu.getSoPhieu() + "\n"
                            + "Nhà cung cấp: " + ncc + "\n"
                            + "Tổng tiền: "
                            + UiHelper.tien(phieu.getTongTien()) + " VNĐ\n"
                            + "Trạng thái: "
                            + phieu.getTrangThaiHienThi() + "\n"
                            + "Tồn kho đã được cập nhật.",
                    "Hoàn tất nhập kho",
                    JOptionPane.INFORMATION_MESSAGE
            );

            resetSauKhiLuu();

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Lỗi CSDL trong quá trình nhập kho!\n"
                            + "Hệ thống đã thực hiện ROLLBACK.\n"
                            + "Chi tiết lỗi: " + ex.getMessage(),
                    "Lỗi nhập kho",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // =====================================================
    // 12. TẠO PHIẾU XUẤT KHO
    // =====================================================

    private void taoPhieuXuatKho() {

        if (dongTam.isEmpty()) {

            UiHelper.loi(
                    this,
                    "Phiếu chưa có dòng chi tiết!",
                    txtGhiChu
            );

            return;
        }

        LocalDate ngay = chuyenNgayLap();

        if (ngay == null) {
            txtNgay.requestFocus();
            return;
        }

        PhieuKho phieu = new PhieuKho(
                txtSoPhieu.getText().trim(),
                PhieuKho.XUAT,
                txtNgay.getText().trim().substring(0, 10),
                nv != null ? nv.getHoTen() : "Nhân viên kho",
                txtGhiChu.getText().trim()
        );

        phieu.getChiTiet().addAll(dongTam);

        if (!kho.apDungTonKho(phieu)) {

            UiHelper.loi(
                    this,
                    "Không đủ tồn kho để xuất!",
                    txtSoLuong
            );

            return;
        }

        JOptionPane.showMessageDialog(
                this,
                "Đã tạo phiếu xuất kho "
                        + phieu.getSoPhieu()
                        + " — Tổng: "
                        + UiHelper.tien(phieu.getTongTien())
                        + " VNĐ"
        );

        resetSauKhiLuu();
    }

    // =====================================================
    // 13. LƯU PHIẾU CHỜ NHẬP
    // =====================================================

    private void luuChoNhap() {

        if (xuat) {
            return;
        }

        // Kiểm tra phiếu rỗng
        if (dongTam.isEmpty()) {

            UiHelper.loi(
                    this,
                    "Phiếu rỗng! Vui lòng thêm phụ tùng.",
                    cboPhuTung
            );

            return;
        }

        // Kiểm tra nhà cung cấp
        String ncc = layNhaCungCap();

        if (ncc.isEmpty()) {

            UiHelper.loi(
                    this,
                    "Nhà cung cấp không hợp lệ!",
                    cboNcc
            );

            return;
        }

        // Kiểm tra ngày dự kiến giao
        LocalDate ldGiao = UiHelper.chuyenChuoiSangNgay(
                txtNgayDuKien.getText().trim(),
                this,
                "Ngày dự kiến giao"
        );

        if (ldGiao == null) {
            txtNgayDuKien.requestFocus();
            return;
        }

        // Kiểm tra ngày lập
        LocalDate ldNgay = chuyenNgayLap();

        if (ldNgay == null) {
            txtNgay.requestFocus();
            return;
        }

        // Kiểm tra chi tiết phiếu
        for (ChiTietKho ct : dongTam) {

            if (kho.timPhuTung(ct.getMaPT()) == null) {

                UiHelper.loi(
                        this,
                        "Mã phụ tùng " + ct.getMaPT()
                                + " không tồn tại!",
                        cboPhuTung
                );

                return;
            }

            if (ct.getSoLuong() <= 0) {

                UiHelper.loi(
                        this,
                        "Số lượng phụ tùng không hợp lệ!",
                        txtSoLuong
                );

                return;
            }
        }

        // Tạo phiếu chờ nhập
        PhieuKho phieu = new PhieuKho(
                txtSoPhieu.getText().trim(),
                PhieuKho.NHAP,
                ldNgay,
                nv != null ? nv.getHoTen() : "Nhân viên kho",
                txtGhiChu.getText().trim(),
                ncc,
                ldGiao,
                PhieuKho.CHO_NHAP
        );

        phieu.getChiTiet().addAll(dongTam);

        try {

            kho.luuPhieuChoNhap(phieu);

        } catch (IllegalStateException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Không lưu được phiếu",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        JOptionPane.showMessageDialog(
                this,
                "Đã lưu phiếu chờ nhập: "
                        + phieu.getSoPhieu() + "\n"
                        + "Nhà cung cấp: " + ncc + "\n"
                        + "Tổng tiền: "
                        + UiHelper.tien(phieu.getTongTien()) + " VNĐ\n\n"
                        + "Trạng thái: CHO_NHAP\n"
                        + "Chưa tăng tồn kho.",
                "Đã lưu đơn chờ nhập",
                JOptionPane.INFORMATION_MESSAGE
        );

        resetSauKhiLuu();
    }

    // =====================================================
    // 14. RESET FORM SAU KHI LƯU
    // =====================================================

    private void inPhieu() {
        try {
            boolean ok = table.print(JTable.PrintMode.FIT_WIDTH,
                    new java.text.MessageFormat(xuat ? "PHIEU XUAT KHO" : "PHIEU NHAP KHO"),
                    new java.text.MessageFormat("Ma phieu: " + txtSoPhieu.getText()));
            if (!ok) {
                JOptionPane.showMessageDialog(this, "Đã hủy thao tác in.");
            }
        } catch (java.awt.print.PrinterException ex) {
            JOptionPane.showMessageDialog(this,
                    "Không thể in phiếu: " + ex.getMessage(),
                    "Lỗi in phiếu", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lamMoiForm() {
        if (!dongTam.isEmpty()) {
            int chon = JOptionPane.showConfirmDialog(this,
                    "Làm mới sẽ xóa các dòng phụ tùng chưa lưu. Bạn có chắc không?",
                    "Xác nhận làm mới", JOptionPane.YES_NO_OPTION);
            if (chon != JOptionPane.YES_OPTION) return;
        }
        resetSauKhiLuu();
    }

    private void resetSauKhiLuu() {

        dongTam.clear();

        modelDong.setRowCount(0);

        txtGhiChu.setText("");
        txtSoLuong.setText("1");
        txtTimPhuTung.setText("Tìm & thêm nhanh phụ tùng theo Mã PT, Tên hoặc Mã OEM... (Ví dụ: PT001...)");
        txtTimPhuTung.setForeground(new Color(105, 113, 125));

        txtSoPhieu.setText(
                xuat ? kho.maPhieuXuatMoi() : kho.maPhieuNhapMoi()
        );

        txtNgay.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + " " + java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));

        txtNgayDuKien.setText(
                LocalDate.now().plusDays(7).format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy")
                )
        );

        napComboPt();

        if (!xuat) {
            napComboNcc();
        }

        capNhatGia();

        if (!xuat) {
            capNhatNhaCungCap();
        }

        capNhatTong();
    }
}