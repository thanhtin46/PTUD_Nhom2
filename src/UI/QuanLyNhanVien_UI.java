package UI;

import ConnectDB.ConnectDB;
import DAO.ChucVu_DAO;
import Entity.ChucVu;
import Entity.KhoDuLieu;
import Entity.NhanVien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Giao diện quản lý danh sách nhân viên và tài khoản.
 */
public class QuanLyNhanVien_UI extends JPanel {

    // Bảng màu giao diện
    private static final Color XANH_CHINH       = new Color(37, 99, 235);
    private static final Color XANH_DAM         = new Color(15, 23, 42);
    private static final Color NEN_APP          = new Color(248, 250, 252);
    private static final Color NEN_CARD         = Color.WHITE;
    private static final Color VIEN_CARD        = new Color(226, 232, 240);
    private static final Color CHU_TIEU_DE      = new Color(15, 23, 42);
    private static final Color CHU_PHU          = new Color(100, 116, 139);
    private static final Color XANH_LA          = new Color(22, 163, 74);
    private static final Color CAM              = new Color(217, 119, 6);
    private static final Color XANH_DUONG_NHAT  = new Color(2, 132, 199);     // Sky 600

    private static final Color[] AVATAR_COLORS = {
            new Color(30, 41, 59),
            new Color(37, 99, 235),   // Blue
            new Color(16, 185, 129),  // Emerald
            new Color(139, 92, 246),
            new Color(245, 158, 11),
            new Color(6, 182, 212),   // Cyan
            new Color(236, 72, 153),  // Pink
            new Color(71, 85, 105)
    };

    private final KhoDuLieu kho = KhoDuLieu.get();
    private final ChucVu_DAO chucVuDAO = new ChucVu_DAO();
    private NhanVien nvHienTai;

    // Components Header
    private JLabel lblBadgeCount;

    // Components Bộ lọc
    private JTextField txtTimKiem;
    private JComboBox<String> cboBoPhan;
    private JComboBox<String> cboTrangThai;
    private JCheckBox chkAnThoiViec;
    private JLabel lblSoLuongHienThi;

    // Components Bảng
    private JTable table;
    private DefaultTableModel model;
    private final List<NhanVien> danhSachHienThi = new ArrayList<>();

    // Components Footer
    private JLabel lblThongKeTong;
    private JLabel lblTrangThaiDB;

    public QuanLyNhanVien_UI() {
        this(null);
    }

    public QuanLyNhanVien_UI(NhanVien nv) {
        this.nvHienTai = nv;
        setLayout(new BorderLayout());
        setBackground(NEN_APP);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(NEN_APP);
        root.setBorder(new EmptyBorder(14, 18, 14, 18));

        // 1. Header trên cùng
        root.add(taoHeaderPanel(), BorderLayout.NORTH);

        // 2. Nội dung chính: Bộ lọc + Bảng danh sách
        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));
        centerPanel.setOpaque(false);
        centerPanel.add(taoBoLocCard(), BorderLayout.NORTH);
        centerPanel.add(taoBangCard(), BorderLayout.CENTER);
        root.add(centerPanel, BorderLayout.CENTER);

        // 3. Footer dưới đáy
        root.add(taoFooterPanel(), BorderLayout.SOUTH);

        add(root, BorderLayout.CENTER);

        setupKeyBindings();
        napBang();
    }

    // ===============================================================
    // 1. Tiêu đề trang
    // ===============================================================
    private JPanel taoHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        // Bên trái: Breadcrumb + Tiêu đề + Count Badge + Subtitle
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        // Breadcrumb
        JLabel lblBreadcrumb = new JLabel("Hệ thống  ›  Nhân sự & Phân quyền  ›  Danh mục nhân viên");
        lblBreadcrumb.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblBreadcrumb.setForeground(new Color(100, 116, 139));
        left.add(lblBreadcrumb);
        left.add(Box.createVerticalStrut(3));

        // Tiêu đề + Badge
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);

        JLabel lblTitle = new JLabel("QUẢN LÝ DANH MỤC NHÂN VIÊN");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitle.setForeground(CHU_TIEU_DE);
        titleRow.add(lblTitle);

        lblBadgeCount = new JLabel("9 Hồ sơ");
        lblBadgeCount.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblBadgeCount.setForeground(new Color(37, 99, 235));
        lblBadgeCount.setBackground(new Color(239, 246, 255));
        lblBadgeCount.setOpaque(true);
        lblBadgeCount.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(191, 219, 254), 1, true),
                new EmptyBorder(3, 8, 3, 8)
        ));
        titleRow.add(lblBadgeCount);
        left.add(titleRow);

        left.add(Box.createVerticalStrut(2));
        JLabel lblSub = new JLabel("Quản lý hồ sơ nhân sự, phân quyền tài khoản kỹ thuật, vai trò xưởng và trạng thái công tác.");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(CHU_PHU);
        left.add(lblSub);

        header.add(left, BorderLayout.WEST);

        // Bên phải: 4 Nút chức năng
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        right.setOpaque(false);

        // Nút thêm nhân viên mới (F2)
        JButton btnThem = new JButton("+ Thêm nhân viên mới (F2)", UiIcon.of(UiIcon.PLUS, 13, Color.WHITE)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isPressed() ? new Color(23, 37, 84) :
                          (getModel().isRollover() ? new Color(29, 78, 216) : new Color(30, 58, 138));
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnThem.setContentAreaFilled(false);
        btnThem.setOpaque(false);
        btnThem.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnThem.setForeground(Color.WHITE);
        btnThem.setFocusPainted(false);
        btnThem.setBorder(new EmptyBorder(8, 14, 8, 14));
        btnThem.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThem.addActionListener(e -> hienDialogThem());
        right.add(btnThem);

        // Nút Quản lý chức vụ & chức danh (Dữ liệu động)
        JButton btnQuanLyChucVu = new JButton("Quản lý chức vụ", UiIcon.of(UiIcon.USERS, 13, new Color(37, 99, 235)));
        btnQuanLyChucVu.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnQuanLyChucVu.setForeground(new Color(51, 65, 85));
        btnQuanLyChucVu.setBackground(Color.WHITE);
        btnQuanLyChucVu.setFocusPainted(false);
        btnQuanLyChucVu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(7, 12, 7, 12)
        ));
        btnQuanLyChucVu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnQuanLyChucVu.addActionListener(e -> hienDialogQuanLyChucVu());
        right.add(btnQuanLyChucVu);



        // Nút 3: Phân quyền vai trò
        JButton btnPhanQuyen = new JButton("Phân quyền vai trò", UiIcon.of(UiIcon.SHIELD, 13, new Color(37, 99, 235)));
        btnPhanQuyen.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnPhanQuyen.setForeground(new Color(51, 65, 85));
        btnPhanQuyen.setBackground(Color.WHITE);
        btnPhanQuyen.setFocusPainted(false);
        btnPhanQuyen.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(7, 12, 7, 12)
        ));
        btnPhanQuyen.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnPhanQuyen.addActionListener(e -> hienDialogPhanQuyen());
        right.add(btnPhanQuyen);

        // Nút 4: Tải lại (F5)
        JButton btnLamMoi = new JButton(UiIcon.of(UiIcon.REFRESH, 14, new Color(71, 85, 105)));
        btnLamMoi.setBackground(Color.WHITE);
        btnLamMoi.setToolTipText("Tải lại danh sách (F5)");
        btnLamMoi.setFocusPainted(false);
        btnLamMoi.setPreferredSize(new Dimension(36, 36));
        btnLamMoi.setBorder(new LineBorder(VIEN_CARD, 1, true));
        btnLamMoi.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLamMoi.addActionListener(e -> {
            ConnectDB.getInstance().connect();
            napBang();
            JOptionPane.showMessageDialog(this, "Đã làm mới dữ liệu từ CSDL SQL Server!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        });
        right.add(btnLamMoi);

        header.add(right, BorderLayout.EAST);
        return header;
    }

    // ===============================================================
    // 2. BỘ LỌC CARD (SEARCH & FILTER)
    // ===============================================================
    private JPanel taoBoLocCard() {
        JPanel card = taoCardContainer(new BorderLayout(12, 0));
        card.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 5, 0, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 1. Ô tìm kiếm với Icon Search và Placeholder tự vẽ
        gbc.gridx = 0;
        gbc.weightx = 0.45;
        txtTimKiem = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Vẽ icon Search bên trái
                UiIcon searchIcon = UiIcon.of(UiIcon.SEARCH, 13, new Color(148, 163, 184));
                searchIcon.paintIcon(this, g2, 10, (getHeight() - 13) / 2);

                // Vẽ placeholder nếu rỗng
                if (getText().isEmpty() && !hasFocus()) {
                    g2.setColor(new Color(148, 163, 184));
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                    g2.drawString("Tìm theo Mã NV, Tên, SĐT, CCCD...", 30, (getHeight() + g2.getFontMetrics().getAscent() - 4) / 2);
                }
                g2.dispose();
            }
        };
        txtTimKiem.setPreferredSize(new Dimension(240, 36));
        txtTimKiem.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtTimKiem.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(0, 30, 0, 10)
        ));
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { napBang(); }
            @Override public void removeUpdate(DocumentEvent e) { napBang(); }
            @Override public void changedUpdate(DocumentEvent e) { napBang(); }
        });
        form.add(txtTimKiem, gbc);

        // 2. Bộ phận
        gbc.gridx = 1;
        gbc.weightx = 0.25;
        cboBoPhan = new JComboBox<>(new String[]{
                "Tất cả bộ phận",
                "Ban Điều Hành Gara",
                "Ban Cố Vấn Dịch Vụ",
                "Tổ Tiếp Nhận Xe",
                "Xưởng Sửa Chữa Lớn",
                "Tổ Điện - Điện Tử",
                "Kho Phụ Tùng & Vật Tư",
                "Phòng Tài Chính - Kế Toán",
                "Tổ Học Việc Kỹ Thuật"
        });
        cboBoPhan.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cboBoPhan.setPreferredSize(new Dimension(170, 36));
        cboBoPhan.setBackground(Color.WHITE);
        cboBoPhan.addActionListener(e -> napBang());
        form.add(cboBoPhan, gbc);

        // 3. Trạng thái
        gbc.gridx = 2;
        gbc.weightx = 0.20;
        cboTrangThai = new JComboBox<>(new String[]{
                "Tất cả trạng thái",
                "Đang làm việc",
                "Nghỉ phép",
                "Thử việc",
                "Đã thôi việc"
        });
        cboTrangThai.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cboTrangThai.setPreferredSize(new Dimension(140, 36));
        cboTrangThai.setBackground(Color.WHITE);
        cboTrangThai.addActionListener(e -> napBang());
        form.add(cboTrangThai, gbc);

        // 4. Nút Đặt lại
        gbc.gridx = 3;
        gbc.weightx = 0.10;
        JButton btnReset = new JButton("Đặt lại", UiIcon.of(UiIcon.CLOSE, 11, new Color(100, 116, 139)));
        btnReset.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnReset.setForeground(CHU_PHU);
        btnReset.setBackground(new Color(241, 245, 249));
        btnReset.setFocusPainted(false);
        btnReset.setBorder(new LineBorder(VIEN_CARD, 1, true));
        btnReset.setPreferredSize(new Dimension(85, 36));
        btnReset.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnReset.addActionListener(e -> {
            txtTimKiem.setText("");
            cboBoPhan.setSelectedIndex(0);
            cboTrangThai.setSelectedIndex(0);
            chkAnThoiViec.setSelected(true);
            napBang();
        });
        form.add(btnReset, gbc);

        card.add(form, BorderLayout.CENTER);
        return card;
    }

    // ===============================================================
    // 3. Bảng danh sách nhân viên
    // ===============================================================
    private JPanel taoBangCard() {
        JPanel card = taoCardContainer(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        // Sub-header trên bảng
        JPanel subHeader = new JPanel(new BorderLayout());
        subHeader.setOpaque(false);

        JPanel subLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        subLeft.setOpaque(false);

        JLabel lblListTitle = new JLabel("DANH SÁCH HỒ SƠ NHÂN SỰ GARA");
        lblListTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblListTitle.setForeground(new Color(30, 41, 59));
        subLeft.add(lblListTitle);

        lblSoLuongHienThi = new JLabel("|  Hiển thị 9 / 9 nhân viên");
        lblSoLuongHienThi.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSoLuongHienThi.setForeground(CHU_PHU);
        subLeft.add(lblSoLuongHienThi);
        subHeader.add(subLeft, BorderLayout.WEST);

        chkAnThoiViec = new JCheckBox("Ẩn nhân viên đã thôi việc", true);
        chkAnThoiViec.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkAnThoiViec.setForeground(CHU_PHU);
        chkAnThoiViec.setOpaque(false);
        chkAnThoiViec.setFocusPainted(false);
        chkAnThoiViec.addActionListener(e -> napBang());
        subHeader.add(chkAnThoiViec, BorderLayout.EAST);

        card.add(subHeader, BorderLayout.NORTH);

        // Danh sách các cột hiển thị
        String[] columns = {
                "STT", "Mã NV", "Họ và tên", "Chức vụ / Bộ phận", "Bậc nghề / Trình độ",
                "Số điện thoại", "Email công vụ", "Ngày vào làm", "Tài khoản & Quyền hạn", "Trạng thái", "Thao tác"
        };
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        table = new JTable(model) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                int prefW = 0;
                for (int i = 0; i < getColumnCount(); i++) {
                    prefW += getColumnModel().getColumn(i).getPreferredWidth();
                }
                if (prefW > 0) {
                    d.width = Math.max(d.width, prefW);
                }
                return d;
            }

            @Override
            public boolean getScrollableTracksViewportWidth() {
                if (getParent() instanceof JViewport vp) {
                    int prefW = 0;
                    for (int i = 0; i < getColumnCount(); i++) {
                        prefW += getColumnModel().getColumn(i).getPreferredWidth();
                    }
                    return vp.getWidth() >= prefW;
                }
                return false;
            }
        };
        table.setRowHeight(52);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setGridColor(new Color(241, 245, 249));
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setSelectionBackground(new Color(239, 246, 255));
        table.setSelectionForeground(CHU_TIEU_DE);

        // Bật cuộn ngang tự nhiên và giữ đúng kích thước chuẩn của từng cột
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        // Header Table
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 36));
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(new Color(71, 85, 105));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, VIEN_CARD));
        header.setReorderingAllowed(false);

        // Thiết lập kích thước cột cân đối, không bị khuất cột thao tác khi phóng to
        table.getColumnModel().getColumn(0).setPreferredWidth(45);   // STT
        table.getColumnModel().getColumn(1).setPreferredWidth(85);   // Mã NV
        table.getColumnModel().getColumn(2).setPreferredWidth(210);  // Họ và tên (Initials Avatar + Tên đầy đủ)
        table.getColumnModel().getColumn(3).setPreferredWidth(190);  // Chức vụ / Bộ phận (2 dòng)
        table.getColumnModel().getColumn(4).setPreferredWidth(135);  // Bậc nghề / Trình độ (Chip tag)
        table.getColumnModel().getColumn(5).setPreferredWidth(115);  // Số điện thoại
        table.getColumnModel().getColumn(6).setPreferredWidth(190);  // Email công vụ
        table.getColumnModel().getColumn(7).setPreferredWidth(105);  // Ngày vào làm
        table.getColumnModel().getColumn(8).setPreferredWidth(195);  // Tài khoản & Quyền hạn (2 dòng)
        table.getColumnModel().getColumn(9).setPreferredWidth(130);  // Trạng thái (Pill badge)
        table.getColumnModel().getColumn(10).setPreferredWidth(110); // Thao tác (3 icon buttons)

        // Gán Renderers chuyên dụng
        table.getColumnModel().getColumn(0).setCellRenderer(new SttCellRenderer());
        table.getColumnModel().getColumn(1).setCellRenderer(new MaNVCellRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new HoTenCellRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new ChucVuBoPhanCellRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new BacNgheCellRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new SdtCellRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new EmailCellRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new NgayVaoLamCellRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(new TaiKhoanQuyenCellRenderer());
        table.getColumnModel().getColumn(9).setCellRenderer(new TrangThaiCellRenderer());
        table.getColumnModel().getColumn(10).setCellRenderer(new ThaoTacCellRenderer());

        // Bắt sự kiện click chuột
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || row >= danhSachHienThi.size()) return;

                NhanVien nv = danhSachHienThi.get(row);

                // Click vào cột Thao tác (col 10)
                if (col == 10) {
                    Rectangle rect = table.getCellRect(row, col, false);
                    int clickX = e.getX() - rect.x;
                    // Phân vùng 3 icon: Xem (~33px), Sửa (~33px), Khóa (~34px)
                    if (clickX < 34) {
                        hienDialogChiTiet(nv);
                    } else if (clickX < 67) {
                        hienDialogSua(nv);
                    } else {
                        voHieuHoa(nv);
                    }
                } else if (e.getClickCount() == 2) {
                    hienDialogChiTiet(nv);
                }
            }
        });

        table.setComponentPopupMenu(taoContextMenu());

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(24);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBorder(new LineBorder(VIEN_CARD, 1, true));
        scrollPane.getViewport().setBackground(Color.WHITE);
        card.add(scrollPane, BorderLayout.CENTER);

        return card;
    }

    // ===============================================================
    // 4. FOOTER STATUS BAR
    // ===============================================================
    private JPanel taoFooterPanel() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(6, 4, 4, 4));

        lblThongKeTong = new JLabel("Tổng cộng: 9 nhân viên | 8 đang làm | 1 thử việc | 0 nghỉ phép");
        lblThongKeTong.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblThongKeTong.setForeground(CHU_PHU);
        footer.add(lblThongKeTong, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        JLabel lblShortcuts = new JLabel("Phím tắt:  [F2] Thêm NV   [F3] Tìm kiếm   [F5] Tải lại   [Ctrl+E] Xuất file   [Esc] Đóng");
        lblShortcuts.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblShortcuts.setForeground(new Color(148, 163, 184));
        right.add(lblShortcuts);

        lblTrangThaiDB = new JLabel("● SQL Server: Trực tuyến");
        lblTrangThaiDB.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTrangThaiDB.setForeground(new Color(22, 163, 74));
        right.add(lblTrangThaiDB);

        footer.add(right, BorderLayout.EAST);
        return footer;
    }

    // ===============================================================
    // NẠP VÀ LỌC DỮ LIỆU BẢNG
    // ===============================================================
    public void napBang() {
        String keyword = txtTimKiem != null ? txtTimKiem.getText().trim().toLowerCase() : "";
        String boPhanChon = cboBoPhan != null ? (String) cboBoPhan.getSelectedItem() : "Tất cả bộ phận";
        String trangThaiChon = cboTrangThai != null ? (String) cboTrangThai.getSelectedItem() : "Tất cả trạng thái";
        boolean anThoiViec = chkAnThoiViec == null || chkAnThoiViec.isSelected();

        danhSachHienThi.clear();
        for (NhanVien nv : kho.getNhanViens()) {
            if (anThoiViec && NhanVien.NGUNG.equalsIgnoreCase(nv.getTrangThai())) {
                continue;
            }

            if (boPhanChon != null && !boPhanChon.equals("Tất cả bộ phận")) {
                if (nv.getBoPhan() == null || !nv.getBoPhan().equalsIgnoreCase(boPhanChon)) {
                    continue;
                }
            }

            if (trangThaiChon != null && !trangThaiChon.equals("Tất cả trạng thái")) {
                String tt = nv.getTrangThai();
                if ("Đang làm việc".equals(trangThaiChon) && !NhanVien.DANG_LAM.equalsIgnoreCase(tt)) continue;
                if ("Nghỉ phép".equals(trangThaiChon) && !NhanVien.NGHI_PHEP.equalsIgnoreCase(tt)) continue;
                if ("Thử việc".equals(trangThaiChon) && !NhanVien.THU_VIEC.equalsIgnoreCase(tt)) continue;
                if ("Đã thôi việc".equals(trangThaiChon) && !NhanVien.NGUNG.equalsIgnoreCase(tt)) continue;
            }

            if (!keyword.isEmpty()) {
                boolean match = (nv.getMaNV() != null && nv.getMaNV().toLowerCase().contains(keyword))
                        || (nv.getHoTen() != null && nv.getHoTen().toLowerCase().contains(keyword))
                        || (nv.getSoDT() != null && nv.getSoDT().toLowerCase().contains(keyword))
                        || (nv.getEmail() != null && nv.getEmail().toLowerCase().contains(keyword))
                        || (nv.getVaiTro() != null && nv.getVaiTro().toLowerCase().contains(keyword))
                        || (nv.getTaiKhoan() != null && nv.getTaiKhoan().toLowerCase().contains(keyword))
                        || (nv.getBacNghe() != null && nv.getBacNghe().toLowerCase().contains(keyword));
                if (!match) continue;
            }

            danhSachHienThi.add(nv);
        }

        model.setRowCount(0);
        int stt = 1;
        for (NhanVien nv : danhSachHienThi) {
            model.addRow(new Object[]{
                    String.format("%02d", stt++),
                    nv.getMaNV(),
                    nv,
                    nv,
                    nv.getBacNgheHienThi(),
                    nv.getSoDTHienThi(),
                    nv.getEmailHienThi(),
                    nv.getNgayVaoLamHienThi(),
                    nv,
                    nv.getTrangThai(),
                    nv
            });
        }

        capNhatThongKe();
    }

    private void capNhatThongKe() {
        int tong = kho.getNhanViens().size();
        int dangHien = danhSachHienThi.size();

        long dangLam = kho.getNhanViens().stream().filter(n -> NhanVien.DANG_LAM.equalsIgnoreCase(n.getTrangThai())).count();
        long nghiPhep = kho.getNhanViens().stream().filter(n -> NhanVien.NGHI_PHEP.equalsIgnoreCase(n.getTrangThai())).count();
        long thuViec = kho.getNhanViens().stream().filter(n -> NhanVien.THU_VIEC.equalsIgnoreCase(n.getTrangThai())).count();
        long thoiViec = kho.getNhanViens().stream().filter(n -> NhanVien.NGUNG.equalsIgnoreCase(n.getTrangThai())).count();

        if (lblBadgeCount != null) {
            lblBadgeCount.setText(tong + " Hồ sơ");
        }
        if (lblSoLuongHienThi != null) {
            lblSoLuongHienThi.setText("|  Hiển thị " + dangHien + " / " + tong + " nhân viên");
        }
        if (lblThongKeTong != null) {
            lblThongKeTong.setText(String.format("Tổng cộng: %d nhân viên | %d đang làm | %d thử việc | %d nghỉ phép",
                    tong, dangLam, thuViec, nghiPhep));
        }
    }

    // ===============================================================
    // DIALOGS & CÁC CHỨC NĂNG NGHIỆP VỤ
    // ===============================================================

    /**
     * Dialog Thêm nhân viên mới
     */
    private void hienDialogThem() {
        if (!BaoVeQuyen.yeuCau(this, Entity.QuyenTruyCap.Quyen.NHAN_VIEN)) return;
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Thêm Nhân Viên Mới", true);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(Color.WHITE);
        dlg.setSize(560, 620);
        dlg.setLocationRelativeTo(this);

        JPanel dlgHeader = new JPanel(new BorderLayout());
        dlgHeader.setBackground(new Color(248, 250, 252));
        dlgHeader.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel lblTitle = new JLabel("Thêm Hồ Sơ Nhân Viên Mới");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTitle.setForeground(CHU_TIEU_DE);
        dlgHeader.add(lblTitle, BorderLayout.WEST);

        JLabel lblSub = new JLabel("Nhập thông tin nhân sự và cấp tài khoản hệ thống");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(CHU_PHU);
        dlgHeader.add(lblSub, BorderLayout.SOUTH);
        dlg.add(dlgHeader, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 24, 16, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 4, 5, 4);

        String maTiepTheo = sinhMaNVTiepTheo();
        JTextField txtMa = taoInput(maTiepTheo);
        JTextField txtTen = taoInput("");
        JTextField txtSdt = taoInput("");
        UiHelper.chiChoNhapSo(txtSdt, 10);
        JTextField txtEmail = taoInput("");

        JComboBox<String> cboChucVu = new JComboBox<>();
        cboChucVu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cboChucVu.setPreferredSize(new Dimension(200, 34));
        cboChucVu.setBackground(Color.WHITE);
        napDanhSachChucVuVaoCombo(cboChucVu, null);

        JComboBox<String> cboBoPhanForm = new JComboBox<>(new String[]{
                "Ban Cố Vấn Dịch Vụ",
                "Tổ Tiếp Nhận Xe",
                "Xưởng Sửa Chữa Lớn",
                "Tổ Điện - Điện Tử",
                "Kho Phụ Tùng & Vật Tư",
                "Phòng Tài Chính - Kế Toán",
                "Ban Điều Hành Gara",
                "Tổ Học Việc Kỹ Thuật"
        });
        cboBoPhanForm.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cboBoPhanForm.setPreferredSize(new Dimension(200, 34));

        JComboBox<String> cboBacNgheForm = new JComboBox<>(new String[]{
                "Thợ bậc 4/7",
                "Thợ bậc 3/7",
                "Thợ bậc 5/7",
                "Kỹ sư Ô tô ĐHBK",
                "Cử nhân Quản trị",
                "Cử nhân Kế toán",
                "Trung cấp Vật tư",
                "Trung cấp Nghề"
        });
        cboBacNgheForm.setEditable(true);
        cboBacNgheForm.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cboBacNgheForm.setPreferredSize(new Dimension(200, 34));

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        JTextField txtNgayVao = taoInput(sdf.format(new Date()));

        JComboBox<String> cboTrangThaiForm = new JComboBox<>(new String[]{
                "Đang làm việc", "Thử việc", "Nghỉ phép"
        });
        cboTrangThaiForm.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JCheckBox chkCapTK = new JCheckBox("Cấp tài khoản đăng nhập hệ thống", true);
        chkCapTK.setFont(new Font("Segoe UI", Font.BOLD, 12));
        chkCapTK.setForeground(XANH_CHINH);
        chkCapTK.setOpaque(false);

        JTextField txtTaiKhoan = taoInput("");
        JPasswordField txtMatKhau = new JPasswordField("123");
        txtMatKhau.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtMatKhau.setPreferredSize(new Dimension(200, 34));
        txtMatKhau.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(0, 10, 0, 10)
        ));

        JComboBox<String> cboVaiTroTK = new JComboBox<>(new String[]{
                "Nhân viên tiếp tân", "Nhân viên sửa chữa", "Nhân viên kho", "Nhân viên thu ngân", "Quản lý"
        });
        cboVaiTroTK.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        Runnable dongBoVaiTroVaBoPhan = () -> {
            String cv = (String) cboChucVu.getSelectedItem();
            if (cv == null) return;
            Entity.QuyenTruyCap.VaiTro vt = Entity.QuyenTruyCap.vaiTro(cv);
            switch (vt) {
                case SUA_CHUA -> {
                    cboVaiTroTK.setSelectedItem("Nhân viên sửa chữa");
                    if (cboBoPhanForm.getSelectedIndex() <= 0) cboBoPhanForm.setSelectedItem("Xưởng Sửa Chữa Lớn");
                }
                case TIEP_TAN -> {
                    cboVaiTroTK.setSelectedItem("Nhân viên tiếp tân");
                    if (cboBoPhanForm.getSelectedIndex() <= 0) cboBoPhanForm.setSelectedItem("Ban Cố Vấn Dịch Vụ");
                }
                case KHO -> {
                    cboVaiTroTK.setSelectedItem("Nhân viên kho");
                    cboBoPhanForm.setSelectedItem("Kho Phụ Tùng & Vật Tư");
                }
                case THU_NGAN -> {
                    cboVaiTroTK.setSelectedItem("Nhân viên thu ngân");
                    cboBoPhanForm.setSelectedItem("Phòng Tài Chính - Kế Toán");
                }
                case QUAN_LY -> {
                    cboVaiTroTK.setSelectedItem("Quản lý");
                    cboBoPhanForm.setSelectedItem("Ban Điều Hành Gara");
                }
                default -> {}
            }
        };
        cboChucVu.addActionListener(e -> dongBoVaiTroVaBoPhan.run());
        dongBoVaiTroVaBoPhan.run();

        final boolean[] userEditedTk = {false};
        txtTaiKhoan.addKeyListener(new KeyAdapter() {
            @Override public void keyTyped(KeyEvent e) { userEditedTk[0] = true; }
        });
        txtTen.getDocument().addDocumentListener(new DocumentListener() {
            private void updateSug() {
                String name = txtTen.getText().trim();
                if (!name.isEmpty()) {
                    String clean = boDauTiengViet(name).toLowerCase().replaceAll("[^a-z0-9]", "");
                    if (!userEditedTk[0]) {
                        txtTaiKhoan.setText(clean.length() > 8 ? clean.substring(0, 8) : clean);
                    }
                    if (txtEmail.getText().isEmpty() || txtEmail.getText().contains("@garaauto.vn")) {
                        txtEmail.setText(clean + "@garaauto.vn");
                    }
                }
            }
            @Override public void insertUpdate(DocumentEvent e) { updateSug(); }
            @Override public void removeUpdate(DocumentEvent e) { updateSug(); }
            @Override public void changedUpdate(DocumentEvent e) { updateSug(); }
        });

        int r = 0;
        themDongForm(body, gbc, r++, "Mã nhân viên *", txtMa);
        themDongForm(body, gbc, r++, "Họ và tên *", txtTen);
        themDongForm(body, gbc, r++, "Số điện thoại *", txtSdt);
        themDongForm(body, gbc, r++, "Email công vụ", txtEmail);
        themDongForm(body, gbc, r++, "Chức vụ *", taoDongChucVuCoNutThem(cboChucVu, dlg));
        themDongForm(body, gbc, r++, "Bộ phận", cboBoPhanForm);
        themDongForm(body, gbc, r++, "Bậc thợ / Bằng cấp", cboBacNgheForm);
        themDongForm(body, gbc, r++, "Ngày vào làm", txtNgayVao);
        themDongForm(body, gbc, r++, "Trạng thái", cboTrangThaiForm);

        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        body.add(Box.createVerticalStrut(6), gbc);
        body.add(chkCapTK, gbc);

        gbc.gridwidth = 1;
        themDongForm(body, gbc, r++, "Tên đăng nhập", txtTaiKhoan);
        themDongForm(body, gbc, r++, "Mật khẩu ban đầu", txtMatKhau);
        themDongForm(body, gbc, r++, "Phân quyền vai trò", cboVaiTroTK);

        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null);
        dlg.add(sp, BorderLayout.CENTER);

        JPanel dlgFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        dlgFooter.setBackground(new Color(248, 250, 252));
        dlgFooter.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, VIEN_CARD));

        JButton btnHuy = taoNutOutline("✕ Hủy bỏ", e -> dlg.dispose());
        JButton btnLuu = taoNutPrimary("💾 Lưu hồ sơ", e -> {
            String ma = txtMa.getText().trim();
            String ten = txtTen.getText().trim();
            String sdt = txtSdt.getText().trim();
            String email = txtEmail.getText().trim();
            String chucVu = (String) cboChucVu.getSelectedItem();
            String boPhan = (String) cboBoPhanForm.getSelectedItem();
            String bacNghe = (String) cboBacNgheForm.getSelectedItem();
            String ngayVao = txtNgayVao.getText().trim();
            String ttStr = (String) cboTrangThaiForm.getSelectedItem();

            if (ma.isEmpty() || ten.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Vui lòng nhập Mã và Họ tên nhân viên!", "Lỗi nhập liệu", JOptionPane.WARNING_MESSAGE);
                txtTen.requestFocus();
                return;
            }

            if (kho.timNhanVienTheoMa(ma) != null) {
                JOptionPane.showMessageDialog(dlg, "Mã nhân viên [" + ma + "] đã tồn tại!", "Trùng lặp", JOptionPane.WARNING_MESSAGE);
                txtMa.requestFocus();
                return;
            }

            if (sdt.isEmpty()) {
                sdt = "09" + (int)(Math.random() * 89999999 + 10000000);
            }

            String trangThai = NhanVien.DANG_LAM;
            if ("Thử việc".equals(ttStr)) trangThai = NhanVien.THU_VIEC;
            else if ("Nghỉ phép".equals(ttStr)) trangThai = NhanVien.NGHI_PHEP;

            String tk = chkCapTK.isSelected() && !txtTaiKhoan.getText().trim().isEmpty() ? txtTaiKhoan.getText().trim() : ma;
            String mk = new String(txtMatKhau.getPassword());
            if (mk.isEmpty()) mk = "123";
            String vaiTro = (String) cboVaiTroTK.getSelectedItem();
            String vaiTroLuu = (chucVu != null && !chucVu.isBlank()) ? chucVu.trim() : vaiTro;
            if (Entity.QuyenTruyCap.vaiTro(vaiTroLuu) == Entity.QuyenTruyCap.VaiTro.KHONG_RO && vaiTro != null) {
                vaiTroLuu = vaiTro;
            }

            NhanVien nvMoi = new NhanVien(ma, ten, tk, mk, vaiTroLuu, trangThai, null, sdt, email, bacNghe, boPhan, ngayVao);
            nvMoi.khoiTaoQuyenMacDinh();
            boolean dbOk = kho.themNhanVien(BaoVeQuyen.hienTai(), nvMoi, sdt);
            if (!dbOk) {
                JOptionPane.showMessageDialog(dlg, "Không thêm được nhân viên. Kiểm tra dữ liệu và kết nối SQL.");
                return;
            }

            napBang();
            dlg.dispose();
            JOptionPane.showMessageDialog(this,
                    "Thêm nhân viên [" + ten + "] thành công!" + (dbOk ? "\n(Đã đồng bộ trực tiếp vào SQL Server)" : ""),
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        });

        dlgFooter.add(btnHuy);
        dlgFooter.add(btnLuu);
        dlg.add(dlgFooter, BorderLayout.SOUTH);

        dlg.setVisible(true);
    }

    /**
     * Dialog Sửa thông tin nhân viên
     */
    private void hienDialogSua(NhanVien nv) {
        if (nv == null) return;

        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Cập Nhật Hồ Sơ Nhân Viên", true);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(Color.WHITE);
        dlg.setSize(560, 620);
        dlg.setLocationRelativeTo(this);

        JPanel dlgHeader = new JPanel(new BorderLayout());
        dlgHeader.setBackground(new Color(248, 250, 252));
        dlgHeader.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel lblTitle = new JLabel("Cập Nhật Hồ Sơ: " + nv.getHoTen());
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTitle.setForeground(CHU_TIEU_DE);
        dlgHeader.add(lblTitle, BorderLayout.WEST);

        JLabel lblSub = new JLabel("Mã NV: " + nv.getMaNV() + "  |  Tài khoản: " + nv.getTaiKhoan());
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(CHU_PHU);
        dlgHeader.add(lblSub, BorderLayout.SOUTH);
        dlg.add(dlgHeader, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 24, 16, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 4, 5, 4);

        JTextField txtMa = taoInput(nv.getMaNV());
        txtMa.setEditable(false);
        txtMa.setBackground(new Color(241, 245, 249));

        JTextField txtTen = taoInput(nv.getHoTen());
        JTextField txtSdt = taoInput(nv.getSoDT());
        UiHelper.chiChoNhapSo(txtSdt, 10);
        JTextField txtEmail = taoInput(nv.getEmail());

        JComboBox<String> cboChucVu = new JComboBox<>();
        cboChucVu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cboChucVu.setPreferredSize(new Dimension(200, 34));
        cboChucVu.setBackground(Color.WHITE);
        napDanhSachChucVuVaoCombo(cboChucVu, nv.getVaiTro());

        JComboBox<String> cboBoPhanForm = new JComboBox<>(new String[]{
                "Ban Cố Vấn Dịch Vụ", "Tổ Tiếp Nhận Xe", "Xưởng Sửa Chữa Lớn",
                "Tổ Điện - Điện Tử", "Kho Phụ Tùng & Vật Tư", "Phòng Tài Chính - Kế Toán",
                "Ban Điều Hành Gara", "Tổ Học Việc Kỹ Thuật"
        });
        cboBoPhanForm.setEditable(true);
        cboBoPhanForm.setSelectedItem(nv.getBoPhan());
        cboBoPhanForm.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cboBoPhanForm.setPreferredSize(new Dimension(200, 34));

        JComboBox<String> cboBacNgheForm = new JComboBox<>(new String[]{
                "Kỹ sư Ô tô ĐHBK", "Thợ bậc 4/7", "Thợ bậc 5/7", "Thợ bậc 3/7",
                "Cử nhân Quản trị", "Cử nhân Kế toán", "Trung cấp Vật tư", "Trung cấp Nghề", "Thạc sĩ QTKD"
        });
        cboBacNgheForm.setEditable(true);
        cboBacNgheForm.setSelectedItem(nv.getBacNghe());
        cboBacNgheForm.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cboBacNgheForm.setPreferredSize(new Dimension(200, 34));

        JTextField txtNgayVao = taoInput(nv.getNgayVaoLam());

        JComboBox<String> cboTrangThaiForm = new JComboBox<>(new String[]{
                "Đang làm việc", "Nghỉ phép", "Thử việc", "Đã thôi việc"
        });
        if (NhanVien.DANG_LAM.equalsIgnoreCase(nv.getTrangThai())) cboTrangThaiForm.setSelectedItem("Đang làm việc");
        else if (NhanVien.NGHI_PHEP.equalsIgnoreCase(nv.getTrangThai())) cboTrangThaiForm.setSelectedItem("Nghỉ phép");
        else if (NhanVien.THU_VIEC.equalsIgnoreCase(nv.getTrangThai())) cboTrangThaiForm.setSelectedItem("Thử việc");
        else cboTrangThaiForm.setSelectedItem("Đã thôi việc");
        cboTrangThaiForm.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JTextField txtTaiKhoan = taoInput(nv.getTaiKhoan());
        JPasswordField txtMatKhau = new JPasswordField(nv.getMatKhau() != null ? nv.getMatKhau() : "");
        txtMatKhau.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtMatKhau.setPreferredSize(new Dimension(200, 34));
        txtMatKhau.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(0, 10, 0, 10)
        ));

        JComboBox<String> cboVaiTroTK = new JComboBox<>(new String[]{
                "Nhân viên tiếp tân", "Nhân viên sửa chữa", "Nhân viên kho", "Nhân viên thu ngân", "Quản lý"
        });
        cboVaiTroTK.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        switch (Entity.QuyenTruyCap.vaiTro(nv)) {
            case SUA_CHUA -> cboVaiTroTK.setSelectedItem("Nhân viên sửa chữa");
            case TIEP_TAN -> cboVaiTroTK.setSelectedItem("Nhân viên tiếp tân");
            case KHO -> cboVaiTroTK.setSelectedItem("Nhân viên kho");
            case THU_NGAN -> cboVaiTroTK.setSelectedItem("Nhân viên thu ngân");
            case QUAN_LY -> cboVaiTroTK.setSelectedItem("Quản lý");
            default -> {}
        }
        cboChucVu.addActionListener(e -> {
            String cv = (String) cboChucVu.getSelectedItem();
            if (cv == null) return;
            Entity.QuyenTruyCap.VaiTro vt = Entity.QuyenTruyCap.vaiTro(cv);
            switch (vt) {
                case SUA_CHUA -> cboVaiTroTK.setSelectedItem("Nhân viên sửa chữa");
                case TIEP_TAN -> cboVaiTroTK.setSelectedItem("Nhân viên tiếp tân");
                case KHO -> cboVaiTroTK.setSelectedItem("Nhân viên kho");
                case THU_NGAN -> cboVaiTroTK.setSelectedItem("Nhân viên thu ngân");
                case QUAN_LY -> cboVaiTroTK.setSelectedItem("Quản lý");
                default -> {}
            }
        });

        int r = 0;
        themDongForm(body, gbc, r++, "Mã nhân viên", txtMa);
        themDongForm(body, gbc, r++, "Họ và tên *", txtTen);
        themDongForm(body, gbc, r++, "Số điện thoại *", txtSdt);
        themDongForm(body, gbc, r++, "Email công vụ", txtEmail);
        themDongForm(body, gbc, r++, "Chức danh", taoDongChucVuCoNutThem(cboChucVu, dlg));
        themDongForm(body, gbc, r++, "Bộ phận", cboBoPhanForm);
        themDongForm(body, gbc, r++, "Bậc thợ / Bằng cấp", cboBacNgheForm);
        themDongForm(body, gbc, r++, "Ngày vào làm", txtNgayVao);
        themDongForm(body, gbc, r++, "Trạng thái", cboTrangThaiForm);

        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        body.add(Box.createVerticalStrut(6), gbc);
        JLabel lblTkTitle = new JLabel("Thông tin tài khoản đăng nhập");
        lblTkTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTkTitle.setForeground(XANH_CHINH);
        body.add(lblTkTitle, gbc);

        gbc.gridwidth = 1;
        themDongForm(body, gbc, r++, "Tên đăng nhập", txtTaiKhoan);
        themDongForm(body, gbc, r++, "Mật khẩu", txtMatKhau);
        themDongForm(body, gbc, r++, "Vai trò phân quyền", cboVaiTroTK);

        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null);
        dlg.add(sp, BorderLayout.CENTER);

        JPanel dlgFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        dlgFooter.setBackground(new Color(248, 250, 252));
        dlgFooter.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, VIEN_CARD));

        JButton btnHuy = taoNutOutline("✕ Hủy bỏ", e -> dlg.dispose());
        JButton btnLuu = taoNutPrimary("💾 Cập nhật", e -> {
            String ten = txtTen.getText().trim();
            if (ten.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Họ tên không được để trống!", "Lỗi nhập liệu", JOptionPane.WARNING_MESSAGE);
                return;
            }

            NhanVien banSua = new NhanVien(nv);
            banSua.setHoTen(ten);
            banSua.setSoDT(txtSdt.getText().trim());
            banSua.setEmail(txtEmail.getText().trim());
            String chucVu = (String) cboChucVu.getSelectedItem();
            String vaiTro = (String) cboVaiTroTK.getSelectedItem();
            String vaiTroLuu = (chucVu != null && !chucVu.isBlank()) ? chucVu.trim() : vaiTro;
            if (Entity.QuyenTruyCap.vaiTro(vaiTroLuu) == Entity.QuyenTruyCap.VaiTro.KHONG_RO && vaiTro != null) {
                vaiTroLuu = vaiTro;
            }
            banSua.setVaiTro(vaiTroLuu);
            banSua.khoiTaoQuyenMacDinh();
            banSua.setBoPhan((String) cboBoPhanForm.getSelectedItem());
            banSua.setBacNghe((String) cboBacNgheForm.getSelectedItem());
            banSua.setNgayVaoLam(txtNgayVao.getText().trim());

            String ttStr = (String) cboTrangThaiForm.getSelectedItem();
            if ("Đang làm việc".equals(ttStr)) banSua.setTrangThai(NhanVien.DANG_LAM);
            else if ("Nghỉ phép".equals(ttStr)) banSua.setTrangThai(NhanVien.NGHI_PHEP);
            else if ("Thử việc".equals(ttStr)) banSua.setTrangThai(NhanVien.THU_VIEC);
            else banSua.setTrangThai(NhanVien.NGUNG);

            banSua.setTaiKhoan(txtTaiKhoan.getText().trim());
            String mkMoi = new String(txtMatKhau.getPassword()).trim();
            if (!mkMoi.isEmpty()) banSua.setMatKhau(mkMoi);

            boolean dbOk = kho.capNhatNhanVien(BaoVeQuyen.hienTai(), banSua);
            if (!dbOk) {
                JOptionPane.showMessageDialog(dlg, "Không lưu được hồ sơ. Kiểm tra dữ liệu và quyền quản lý.");
                return;
            }
            napBang();
            dlg.dispose();
            JOptionPane.showMessageDialog(this,
                    "Cập nhật hồ sơ nhân viên [" + ten + "] thành công!" + (dbOk ? "\n(Đã đồng bộ trực tiếp vào SQL Server)" : ""),
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        });

        dlgFooter.add(btnHuy);
        dlgFooter.add(btnLuu);
        dlg.add(dlgFooter, BorderLayout.SOUTH);

        dlg.setVisible(true);
    }

    /**
     * Dialog Xem chi tiết hồ sơ nhân viên (Card Profile)
     */
    private void hienDialogChiTiet(NhanVien nv) {
        if (nv == null) return;

        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Hồ Sơ Chi Tiết Nhân Viên", true);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(Color.WHITE);
        dlg.setSize(520, 500);
        dlg.setLocationRelativeTo(this);

        JPanel pnlTop = new JPanel(new BorderLayout());
        pnlTop.setBackground(new Color(248, 250, 252));
        pnlTop.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel pnlUser = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        pnlUser.setOpaque(false);

        JPanel avatarBig = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int hash = Math.abs(nv.getHoTen().hashCode());
                g2.setColor(AVATAR_COLORS[hash % AVATAR_COLORS.length]);
                g2.fillRoundRect(0, 0, 56, 56, 12, 12);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
                String in = tinhInitials(nv.getHoTen());
                FontMetrics fm = g2.getFontMetrics();
                int tx = (56 - fm.stringWidth(in)) / 2;
                int ty = (56 - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(in, tx, ty);
                g2.dispose();
            }
        };
        avatarBig.setPreferredSize(new Dimension(56, 56));
        avatarBig.setOpaque(false);
        pnlUser.add(avatarBig);

        JPanel pnlName = new JPanel();
        pnlName.setLayout(new BoxLayout(pnlName, BoxLayout.Y_AXIS));
        pnlName.setOpaque(false);

        JLabel lblName = new JLabel(nv.getHoTen());
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblName.setForeground(CHU_TIEU_DE);
        pnlName.add(lblName);
        pnlName.add(Box.createVerticalStrut(3));

        JLabel lblRole = new JLabel(nv.getVaiTro() + "  •  " + nv.getBoPhanHienThi());
        lblRole.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblRole.setForeground(CHU_PHU);
        pnlName.add(lblRole);

        pnlUser.add(pnlName);
        pnlTop.add(pnlUser, BorderLayout.WEST);

        JLabel lblStatusBadge = new JLabel(nv.dangHoatDong() ? "● Đang làm việc" : ("● " + nv.getTrangThai()));
        lblStatusBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblStatusBadge.setForeground(nv.dangHoatDong() ? XANH_LA : CAM);
        pnlTop.add(lblStatusBadge, BorderLayout.EAST);

        dlg.add(pnlTop, BorderLayout.NORTH);

        JPanel pnlInfo = new JPanel(new GridLayout(4, 2, 16, 14));
        pnlInfo.setOpaque(false);
        pnlInfo.setBorder(new EmptyBorder(20, 24, 20, 24));

        themChiTiet(pnlInfo, "Mã nhân viên:", nv.getMaNV());
        themChiTiet(pnlInfo, "Số điện thoại:", nv.getSoDTHienThi());
        themChiTiet(pnlInfo, "Email công vụ:", nv.getEmailHienThi());
        themChiTiet(pnlInfo, "Bậc nghề / Trình độ:", nv.getBacNgheHienThi());
        themChiTiet(pnlInfo, "Bộ phận công tác:", nv.getBoPhanHienThi());
        themChiTiet(pnlInfo, "Ngày vào làm:", nv.getNgayVaoLamHienThi());
        themChiTiet(pnlInfo, "Tên tài khoản:", nv.getTaiKhoan());
        themChiTiet(pnlInfo, "Vai trò hệ thống:", nv.getVaiTro());

        dlg.add(pnlInfo, BorderLayout.CENTER);

        JPanel pnlFoot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        pnlFoot.setBackground(new Color(248, 250, 252));
        pnlFoot.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, VIEN_CARD));

        JButton btnSuaNhanh = taoNutPrimary("✏ Sửa hồ sơ", e -> {
            dlg.dispose();
            hienDialogSua(nv);
        });
        JButton btnDong = taoNutOutline("Đóng", e -> dlg.dispose());

        pnlFoot.add(btnSuaNhanh);
        pnlFoot.add(btnDong);
        dlg.add(pnlFoot, BorderLayout.SOUTH);

        dlg.setVisible(true);
    }

    private void themChiTiet(JPanel p, String title, String val) {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.setOpaque(false);
        JLabel l1 = new JLabel(title);
        l1.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l1.setForeground(CHU_PHU);
        JLabel l2 = new JLabel(val != null ? val : "—");
        l2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l2.setForeground(CHU_TIEU_DE);
        row.add(l1, BorderLayout.NORTH);
        row.add(l2, BorderLayout.CENTER);
        p.add(row);
    }

    /**
     * Vô hiệu hóa / Khóa tài khoản
     */
    private void voHieuHoa(NhanVien nv) {
        if (nv == null) return;

        long soDangLam = kho.getNhanViens().stream().filter(NhanVien::dangHoatDong).count();
        if (nv.dangHoatDong() && soDangLam <= 1) {
            JOptionPane.showMessageDialog(this,
                    "Không thể vô hiệu hóa nhân sự đang làm việc duy nhất trong hệ thống!",
                    "Cảnh báo an toàn", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String ttMoi;
        if (nv.dangHoatDong()) {
            int ch = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc muốn vô hiệu hóa / chuyển sang THÔI VIỆC cho nhân sự:\n" +
                    "[" + nv.getMaNV() + "] " + nv.getHoTen() + " (" + nv.getVaiTro() + ")?\n\n" +
                    "Tài khoản đăng nhập sẽ bị khóa. Toàn bộ lịch sử tiếp nhận/sửa chữa/hóa đơn vẫn được bảo toàn nguyên vẹn.",
                    "Xác nhận khóa hồ sơ", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ch != JOptionPane.YES_OPTION) return;
            ttMoi = NhanVien.NGUNG;
        } else {
            int ch = JOptionPane.showConfirmDialog(this,
                    "Kích hoạt mở lại tài khoản làm việc cho nhân viên:\n" +
                    "[" + nv.getMaNV() + "] " + nv.getHoTen() + "?",
                    "Xác nhận kích hoạt", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (ch != JOptionPane.YES_OPTION) return;
            ttMoi = NhanVien.DANG_LAM;
        }

        boolean ok = kho.doiTrangThaiNhanVien(BaoVeQuyen.hienTai(), nv.getMaNV(), ttMoi);
        if (!ok) {
            JOptionPane.showMessageDialog(this, "Không đổi được trạng thái. Phải giữ ít nhất một quản lý đang hoạt động.");
            return;
        }
        napBang();
        JOptionPane.showMessageDialog(this,
                (NhanVien.DANG_LAM.equals(ttMoi) ? "Đã kích hoạt hoạt động lại cho " : "Đã chuyển sang thôi việc / khóa tài khoản của ")
                + nv.getHoTen() + (ok ? "\n(Đã cập nhật trực tiếp vào SQL Server)" : ""));
    }

    // ===============================================================
    // CÁC HÀM XỬ LÝ CHỨC VỤ ĐỘNG (DYNAMIC POSITIONS)
    // ===============================================================
    private void napDanhSachChucVuVaoCombo(JComboBox<String> cbo, String chucVuChon) {
        cbo.removeAllItems();
        List<String> ds = chucVuDAO.layDanhSachTenChucVu();
        for (String cv : ds) {
            cbo.addItem(cv);
        }
        if (chucVuChon != null && !chucVuChon.isBlank()) {
            String chucVuChonTrim = chucVuChon.trim();
            boolean timThay = false;
            for (int i = 0; i < cbo.getItemCount(); i++) {
                if (cbo.getItemAt(i).equalsIgnoreCase(chucVuChonTrim)) {
                    cbo.setSelectedIndex(i);
                    timThay = true;
                    break;
                }
            }
            if (!timThay) {
                cbo.addItem(chucVuChonTrim);
                cbo.setSelectedItem(chucVuChonTrim);
            }
        } else if (cbo.getItemCount() > 0) {
            cbo.setSelectedIndex(0);
        }
    }

    private JPanel taoDongChucVuCoNutThem(JComboBox<String> cboChucVu, Window parentWindow) {
        JPanel p = new JPanel(new BorderLayout(6, 0));
        p.setOpaque(false);
        p.add(cboChucVu, BorderLayout.CENTER);

        JButton btnThemCV = new JButton(UiIcon.of(UiIcon.PLUS, 12, new Color(37, 99, 235)));
        btnThemCV.setToolTipText("Thêm nhanh chức vụ mới vào danh mục");
        btnThemCV.setPreferredSize(new Dimension(36, 34));
        btnThemCV.setBackground(new Color(239, 246, 255));
        btnThemCV.setFocusPainted(false);
        btnThemCV.setBorder(new LineBorder(new Color(191, 219, 254), 1, true));
        btnThemCV.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThemCV.addActionListener(e -> hienDialogThemNhanhChucVu(cboChucVu, parentWindow));

        p.add(btnThemCV, BorderLayout.EAST);
        return p;
    }

    private void hienDialogThemNhanhChucVu(JComboBox<String> cboTarget, Window parentWindow) {
        JDialog dlg = new JDialog(parentWindow, "Thêm Chức Vụ Mới", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(460, 320);
        dlg.setLocationRelativeTo(parentWindow);
        dlg.setLayout(new BorderLayout());

        JPanel pnlContent = new JPanel(new BorderLayout(0, 12));
        pnlContent.setBackground(Color.WHITE);
        pnlContent.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel lblT = new JLabel("+ Thêm chức vụ mới vào hệ thống");
        lblT.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblT.setForeground(XANH_DAM);
        JLabel lblSub = new JLabel("Chức vụ mới sẽ tự động lưu vào CSDL và cập nhật vào danh sách chọn.");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(CHU_PHU);
        head.add(lblT, BorderLayout.NORTH);
        head.add(lblSub, BorderLayout.SOUTH);
        pnlContent.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 4, 6, 4);

        String maTuDong = chucVuDAO.sinhMaChucVuTuDong();
        JTextField txtMa = taoInput(maTuDong);
        txtMa.setEditable(false);
        txtMa.setBackground(new Color(241, 245, 249));

        JTextField txtTen = taoInput("");
        txtTen.putClientProperty("placeholder", "Ví dụ: KTV Chẩn đoán điện tử...");

        JTextField txtMoTa = taoInput("");
        txtMoTa.putClientProperty("placeholder", "Mô tả ngắn quyền hạn / nhiệm vụ...");

        int r = 0;
        themDongForm(form, gbc, r++, "Mã chức vụ", txtMa);
        themDongForm(form, gbc, r++, "Tên chức vụ *", txtTen);
        themDongForm(form, gbc, r++, "Mô tả nhiệm vụ", txtMoTa);
        pnlContent.add(form, BorderLayout.CENTER);

        JPanel pnlBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlBtns.setOpaque(false);

        JButton btnHuy = new JButton("Hủy bỏ");
        btnHuy.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnHuy.setBackground(new Color(241, 245, 249));
        btnHuy.setForeground(new Color(71, 85, 105));
        btnHuy.setFocusPainted(false);
        btnHuy.addActionListener(e -> dlg.dispose());

        JButton btnLuu = new JButton("Lưu chức vụ", UiIcon.of(UiIcon.CHECK, 13, Color.WHITE));
        btnLuu.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLuu.setBackground(XANH_CHINH);
        btnLuu.setForeground(Color.WHITE);
        btnLuu.setFocusPainted(false);
        btnLuu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLuu.addActionListener(e -> {
            String ten = txtTen.getText().trim();
            if (ten.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Vui lòng nhập tên chức vụ!", "Lỗi nhập liệu", JOptionPane.WARNING_MESSAGE);
                txtTen.requestFocus();
                return;
            }
            try {
                ChucVu cv = new ChucVu(txtMa.getText().trim(), ten, txtMoTa.getText().trim());
                boolean ok = chucVuDAO.themChucVu(cv);
                if (ok) {
                    napDanhSachChucVuVaoCombo(cboTarget, ten);
                    dlg.dispose();
                    JOptionPane.showMessageDialog(parentWindow,
                            "Đã thêm chức vụ [" + ten + "] thành công vào CSDL!",
                            "Thành công", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(dlg, "Không thể lưu chức vụ vào CSDL!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Lỗi lưu chức vụ", JOptionPane.ERROR_MESSAGE);
            }
        });

        pnlBtns.add(btnHuy);
        pnlBtns.add(btnLuu);
        pnlContent.add(pnlBtns, BorderLayout.SOUTH);

        dlg.add(pnlContent, BorderLayout.CENTER);
        dlg.setVisible(true);
    }

    private void hienDialogQuanLyChucVu() {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(parentWindow, "Quản lý danh mục Chức vụ & Vai trò", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(950, 600);
        dlg.setLocationRelativeTo(parentWindow);
        dlg.setLayout(new BorderLayout());

        // Header dialog
        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(new Color(248, 250, 252));
        head.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, VIEN_CARD),
                new EmptyBorder(14, 20, 14, 20)
        ));

        JPanel leftHead = new JPanel();
        leftHead.setOpaque(false);
        leftHead.setLayout(new BoxLayout(leftHead, BoxLayout.Y_AXIS));

        JLabel lblTde = new JLabel(" QUẢN LÝ DANH MỤC CHỨC VỤ & VAI TRÒ", UiIcon.of(UiIcon.USERS, 18, XANH_CHINH), SwingConstants.LEFT);
        lblTde.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTde.setForeground(CHU_TIEU_DE);

        JLabel lblSub = new JLabel("Thêm mới, điều chỉnh tên chức vụ và quản lý chức danh nhân sự trong gara (Dữ liệu động SQL Server)");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(CHU_PHU);

        leftHead.add(lblTde);
        leftHead.add(Box.createVerticalStrut(3));
        leftHead.add(lblSub);
        head.add(leftHead, BorderLayout.WEST);

        // Center split: Left form (340px) + Right table
        JPanel center = new JPanel(new BorderLayout(14, 0));
        center.setBackground(NEN_APP);
        center.setBorder(new EmptyBorder(14, 18, 14, 18));

        // LEFT: Form Card
        JPanel cardForm = new JPanel(new BorderLayout(0, 12));
        cardForm.setBackground(Color.WHITE);
        cardForm.setPreferredSize(new Dimension(340, 0));
        cardForm.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(14, 14, 14, 14)
        ));

        JLabel lblFormTde = new JLabel("Thông tin chức vụ");
        lblFormTde.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblFormTde.setForeground(XANH_DAM);
        cardForm.add(lblFormTde, BorderLayout.NORTH);

        JPanel pnlFields = new JPanel(new GridBagLayout());
        pnlFields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 2, 5, 2);

        JTextField txtMaCV = taoInput(chucVuDAO.sinhMaChucVuTuDong());
        txtMaCV.setEditable(false);
        txtMaCV.setBackground(new Color(241, 245, 249));

        JTextField txtTenCV = taoInput("");
        txtTenCV.putClientProperty("placeholder", "Nhập tên chức danh...");

        JTextArea txtMoTaCV = new JTextArea(4, 15);
        txtMoTaCV.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtMoTaCV.setLineWrap(true);
        txtMoTaCV.setWrapStyleWord(true);
        txtMoTaCV.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane spMoTa = new JScrollPane(txtMoTaCV);
        spMoTa.setBorder(new LineBorder(VIEN_CARD, 1, true));

        JTextField txtNgayTaoCV = taoInput(LocalDate.now().toString());
        txtNgayTaoCV.setEditable(false);
        txtNgayTaoCV.setBackground(new Color(241, 245, 249));

        int r = 0;
        themDongForm(pnlFields, gbc, r++, "Mã chức vụ", txtMaCV);
        themDongForm(pnlFields, gbc, r++, "Tên chức vụ *", txtTenCV);
        themDongForm(pnlFields, gbc, r++, "Mô tả nhiệm vụ", spMoTa);
        themDongForm(pnlFields, gbc, r++, "Ngày tạo", txtNgayTaoCV);

        cardForm.add(pnlFields, BorderLayout.CENTER);

        // Buttons Left Form
        JPanel pnlBtns = new JPanel(new GridLayout(2, 2, 8, 8));
        pnlBtns.setOpaque(false);

        JButton btnThemCV = new JButton(" Thêm mới", UiIcon.of(UiIcon.PLUS, 12, Color.WHITE));
        btnThemCV.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnThemCV.setForeground(Color.WHITE);
        btnThemCV.setBackground(new Color(37, 99, 235));
        btnThemCV.setFocusPainted(false);
        btnThemCV.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JButton btnSuaCV = new JButton(" Cập nhật", UiIcon.of(UiIcon.EDIT, 12, new Color(30, 41, 59)));
        btnSuaCV.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSuaCV.setForeground(new Color(30, 41, 59));
        btnSuaCV.setBackground(new Color(241, 245, 249));
        btnSuaCV.setFocusPainted(false);
        btnSuaCV.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JButton btnXoaCV = new JButton(" Xóa", UiIcon.of(UiIcon.TRASH, 12, new Color(220, 38, 38)));
        btnXoaCV.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnXoaCV.setForeground(new Color(220, 38, 38));
        btnXoaCV.setBackground(new Color(254, 242, 242));
        btnXoaCV.setFocusPainted(false);
        btnXoaCV.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JButton btnLamMoiCV = new JButton(" Nhập lại", UiIcon.of(UiIcon.REFRESH, 12, new Color(71, 85, 105)));
        btnLamMoiCV.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnLamMoiCV.setForeground(new Color(71, 85, 105));
        btnLamMoiCV.setBackground(new Color(241, 245, 249));
        btnLamMoiCV.setFocusPainted(false);
        btnLamMoiCV.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        pnlBtns.add(btnThemCV);
        pnlBtns.add(btnSuaCV);
        pnlBtns.add(btnXoaCV);
        pnlBtns.add(btnLamMoiCV);

        cardForm.add(pnlBtns, BorderLayout.SOUTH);

        // RIGHT: Table Card
        JPanel cardTable = new JPanel(new BorderLayout(0, 10));
        cardTable.setBackground(Color.WHITE);
        cardTable.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));

        // Header table: Title + Search
        JPanel topTable = new JPanel(new BorderLayout(8, 0));
        topTable.setOpaque(false);
        JLabel lblSoLuongCV = new JLabel("Danh sách chức vụ");
        lblSoLuongCV.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSoLuongCV.setForeground(XANH_DAM);

        JTextField txtTimCV = taoInput("");
        txtTimCV.setPreferredSize(new Dimension(190, 32));
        txtTimCV.putClientProperty("placeholder", "Tìm theo tên chức vụ...");

        JPanel pnlTim = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlTim.setOpaque(false);
        pnlTim.add(new JLabel(UiIcon.of(UiIcon.SEARCH, 13, CHU_PHU)));
        pnlTim.add(Box.createHorizontalStrut(6));
        pnlTim.add(txtTimCV);

        topTable.add(lblSoLuongCV, BorderLayout.WEST);
        topTable.add(pnlTim, BorderLayout.EAST);
        cardTable.add(topTable, BorderLayout.NORTH);

        // JTable
        DefaultTableModel modelCV = new DefaultTableModel(
                new Object[]{"MÃ CV", "TÊN CHỨC VỤ", "SỐ NHÂN SỰ", "MÔ TẢ", "NGÀY TẠO"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable tblCV = new JTable(modelCV);
        tblCV.setRowHeight(38);
        tblCV.setShowGrid(false);
        tblCV.setIntercellSpacing(new Dimension(0, 0));
        tblCV.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tblCV.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));
        tblCV.getTableHeader().setBackground(new Color(248, 250, 252));
        tblCV.getTableHeader().setForeground(CHU_PHU);
        tblCV.getTableHeader().setPreferredSize(new Dimension(0, 32));

        tblCV.getColumnModel().getColumn(0).setPreferredWidth(65);
        tblCV.getColumnModel().getColumn(1).setPreferredWidth(170);
        tblCV.getColumnModel().getColumn(2).setPreferredWidth(95);
        tblCV.getColumnModel().getColumn(3).setPreferredWidth(160);
        tblCV.getColumnModel().getColumn(4).setPreferredWidth(85);

        // Center render column 0 & 4
        DefaultTableCellRenderer centerR = new DefaultTableCellRenderer();
        centerR.setHorizontalAlignment(SwingConstants.CENTER);
        tblCV.getColumnModel().getColumn(0).setCellRenderer(centerR);
        tblCV.getColumnModel().getColumn(4).setCellRenderer(centerR);

        // Custom badge render for "Số nhân sự" (Column 2)
        tblCV.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r, int c) {
                JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
                p.setBackground(sel ? new Color(239, 246, 255) : Color.WHITE);
                int count = 0;
                try { count = Integer.parseInt(String.valueOf(val).trim()); } catch (Exception ignored) {}
                JLabel tag = new JLabel(count + " người");
                tag.setFont(new Font("Segoe UI", Font.BOLD, 11));
                if (count > 0) {
                    tag.setForeground(new Color(22, 163, 74));
                    tag.setBackground(new Color(240, 253, 244));
                    tag.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(new Color(187, 247, 208), 1, true),
                            new EmptyBorder(2, 6, 2, 6)
                    ));
                } else {
                    tag.setForeground(new Color(100, 116, 139));
                    tag.setBackground(new Color(241, 245, 249));
                    tag.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                            new EmptyBorder(2, 6, 2, 6)
                    ));
                }
                tag.setOpaque(true);
                p.add(tag);
                return p;
            }
        });

        JScrollPane spTbl = new JScrollPane(tblCV);
        spTbl.setBorder(new LineBorder(VIEN_CARD, 1));
        spTbl.getViewport().setBackground(Color.WHITE);
        cardTable.add(spTbl, BorderLayout.CENTER);

        center.add(cardForm, BorderLayout.WEST);
        center.add(cardTable, BorderLayout.CENTER);

        dlg.add(head, BorderLayout.NORTH);
        dlg.add(center, BorderLayout.CENTER);

        final String[] tenDangChonHolder = new String[]{""};
        Runnable loadDataCV = () -> {
            modelCV.setRowCount(0);
            List<ChucVu> list = chucVuDAO.layDanhSachChucVu();
            String kw = txtTimCV.getText().trim().toLowerCase();
            int hienThi = 0;
            for (ChucVu cv : list) {
                if (!kw.isEmpty()) {
                    boolean match = cv.getMaCV().toLowerCase().contains(kw) ||
                            cv.getTenChucVu().toLowerCase().contains(kw) ||
                            cv.getMoTa().toLowerCase().contains(kw);
                    if (!match) continue;
                }
                int soNguoi = chucVuDAO.demSoNhanVienTheoTenChucVu(cv.getTenChucVu());
                modelCV.addRow(new Object[]{
                        cv.getMaCV(),
                        cv.getTenChucVu(),
                        soNguoi,
                        cv.getMoTa(),
                        cv.getNgayTao()
                });
                hienThi++;
            }
            lblSoLuongCV.setText("Danh sách chức vụ (" + hienThi + " / " + list.size() + ")");
        };

        Runnable resetForm = () -> {
            txtMaCV.setText(chucVuDAO.sinhMaChucVuTuDong());
            txtTenCV.setText("");
            txtMoTaCV.setText("");
            txtNgayTaoCV.setText(LocalDate.now().toString());
            tenDangChonHolder[0] = "";
            tblCV.clearSelection();
            txtTenCV.requestFocus();
        };

        txtTimCV.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadDataCV.run(); }
            @Override public void removeUpdate(DocumentEvent e) { loadDataCV.run(); }
            @Override public void changedUpdate(DocumentEvent e) { loadDataCV.run(); }
        });

        tblCV.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tblCV.getSelectedRow() >= 0) {
                int row = tblCV.getSelectedRow();
                txtMaCV.setText(String.valueOf(tblCV.getValueAt(row, 0)));
                String ten = String.valueOf(tblCV.getValueAt(row, 1));
                txtTenCV.setText(ten);
                tenDangChonHolder[0] = ten;
                txtMoTaCV.setText(String.valueOf(tblCV.getValueAt(row, 3)));
                txtNgayTaoCV.setText(String.valueOf(tblCV.getValueAt(row, 4)));
            }
        });

        btnLamMoiCV.addActionListener(e -> resetForm.run());

        btnThemCV.addActionListener(e -> {
            String ten = txtTenCV.getText().trim();
            if (ten.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Vui lòng nhập tên chức vụ!", "Lỗi nhập liệu", JOptionPane.WARNING_MESSAGE);
                txtTenCV.requestFocus();
                return;
            }
            try {
                ChucVu cv = new ChucVu(txtMaCV.getText().trim(), ten, txtMoTaCV.getText().trim());
                boolean ok = chucVuDAO.themChucVu(cv);
                if (ok) {
                    JOptionPane.showMessageDialog(dlg, "Thêm chức vụ [" + ten + "] thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                    loadDataCV.run();
                    resetForm.run();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSuaCV.addActionListener(e -> {
            String ma = txtMaCV.getText().trim();
            String tenMoi = txtTenCV.getText().trim();
            if (ma.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Vui lòng chọn chức vụ cần cập nhật!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (tenMoi.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Tên chức vụ không được để trống!", "Lỗi nhập liệu", JOptionPane.WARNING_MESSAGE);
                txtTenCV.requestFocus();
                return;
            }
            try {
                ChucVu cv = new ChucVu(ma, tenMoi, txtMoTaCV.getText().trim(), txtNgayTaoCV.getText());
                boolean ok = chucVuDAO.capNhatChucVu(cv, tenDangChonHolder[0]);
                if (ok) {
                    JOptionPane.showMessageDialog(dlg, "Cập nhật chức vụ [" + tenMoi + "] thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                    loadDataCV.run();
                    napBang(); // Làm mới bảng nhân viên nếu có đổi tên chức vụ
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnXoaCV.addActionListener(e -> {
            String ma = txtMaCV.getText().trim();
            String ten = txtTenCV.getText().trim();
            if (ma.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Vui lòng chọn chức vụ cần xóa trên bảng!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int opt = JOptionPane.showConfirmDialog(dlg,
                    "Bạn có chắc chắn muốn xóa chức vụ [" + ten + "] (" + ma + ") không?",
                    "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (opt == JOptionPane.YES_OPTION) {
                try {
                    boolean ok = chucVuDAO.xoaChucVu(ma);
                    if (ok) {
                        JOptionPane.showMessageDialog(dlg, "Đã xóa chức vụ [" + ten + "] thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                        loadDataCV.run();
                        resetForm.run();
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Không thể xóa chức vụ", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        loadDataCV.run();
        dlg.setVisible(true);
    }

    /**
     * Dialog Phân quyền vai trò
     */
    private void hienDialogPhanQuyen() {
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Ma Trận Phân Quyền Vai Trò Xưởng Gara The T4", true);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(Color.WHITE);
        dlg.setSize(750, 520);
        dlg.setLocationRelativeTo(this);

        JPanel pnlHead = new JPanel(new BorderLayout());
        pnlHead.setBackground(new Color(248, 250, 252));
        pnlHead.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel lblTitle = new JLabel("Phân Quyền Vai Trò & Phân Hệ Chức Năng");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTitle.setForeground(CHU_TIEU_DE);
        pnlHead.add(lblTitle, BorderLayout.WEST);

        JLabel lblSub = new JLabel("Hệ thống phân quyền chuẩn theo quy trình vận hành dịch vụ gara ô tô The T4");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(CHU_PHU);
        pnlHead.add(lblSub, BorderLayout.SOUTH);
        dlg.add(pnlHead, BorderLayout.NORTH);

        String[] cols = {"VAI TRÒ / CHỨC DANH", "MÔ TẢ TRÁCH NHIỆM CHÍNH", "QUYỀN TRUY CẬP PHÂN HỆ", "NHÂN SỰ ĐẢM TRÁCH"};
        DefaultTableModel m = new DefaultTableModel(cols, 0);
        JTable tbl = new JTable(m);
        tbl.setRowHeight(42);
        tbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tbl.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tbl.getTableHeader().setBackground(new Color(248, 250, 252));

        m.addRow(new Object[]{"Admin / Ban Giám Đốc", "Toàn quyền điều hành, cấu hình, quản lý nhân sự & tài chính", "Tất cả chức năng + Báo cáo + Cấu hình", demNhanSuTheoVaiTro("Quản lý") + " người"});
        m.addRow(new Object[]{"Cố vấn dịch vụ / Tiếp tân", "Tiếp nhận xe, kiểm tra tình trạng ban đầu, báo giá sơ bộ", "Tiếp nhận xe, Khách hàng, Tra cứu xe", (demNhanSuTheoVaiTro("Cố vấn") + demNhanSuTheoVaiTro("tiếp tân")) + " người"});
        m.addRow(new Object[]{"Kỹ thuật viên Sửa chữa", "Lập phiếu SC, chẩn đoán hư hỏng, xuất phụ tùng, sửa xe", "Phiếu sửa chữa, Cập nhật tiến độ", (demNhanSuTheoVaiTro("KTV") + demNhanSuTheoVaiTro("sửa chữa")) + " người"});
        m.addRow(new Object[]{"Nhân viên Thủ kho", "Quản lý tồn kho phụ tùng, kiểm tra nhập kho, xuất kho", "Kho phụ tùng, Nhập kho, Xuất kho, Tồn kho", demNhanSuTheoVaiTro("kho") + " người"});
        m.addRow(new Object[]{"Kế toán / Thu ngân", "Thu ngân quầy, xuất hóa đơn, in phiếu thu, báo cáo ca", "Quầy thu ngân, Thanh toán hóa đơn, Báo cáo DT", (demNhanSuTheoVaiTro("thu ngân") + demNhanSuTheoVaiTro("Kế toán")) + " người"});

        tbl.getColumnModel().getColumn(0).setPreferredWidth(170);
        tbl.getColumnModel().getColumn(1).setPreferredWidth(230);
        tbl.getColumnModel().getColumn(2).setPreferredWidth(200);
        tbl.getColumnModel().getColumn(3).setPreferredWidth(110);

        JScrollPane sp = new JScrollPane(tbl);
        sp.setBorder(new LineBorder(VIEN_CARD, 1, true));
        dlg.add(sp, BorderLayout.CENTER);

        JPanel pnlFoot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        pnlFoot.setBackground(new Color(248, 250, 252));
        JButton btnDong = taoNutPrimary("Đã hiểu & Đóng", e -> dlg.dispose());
        pnlFoot.add(btnDong);
        dlg.add(pnlFoot, BorderLayout.SOUTH);

        dlg.setVisible(true);
    }

    private int demNhanSuTheoVaiTro(String key) {
        int cnt = 0;
        String k = key.toLowerCase();
        for (NhanVien nv : kho.getNhanViens()) {
            if ((nv.getVaiTro() != null && nv.getVaiTro().toLowerCase().contains(k)) ||
                (nv.getBoPhan() != null && nv.getBoPhan().toLowerCase().contains(k))) {
                cnt++;
            }
        }
        return cnt;
    }

    private JPopupMenu taoContextMenu() {
        JPopupMenu menu = new JPopupMenu();

        JMenuItem mXem = new JMenuItem("Xem chi tiết hồ sơ", UiIcon.of(UiIcon.EYE, 13, new Color(37, 99, 235)));
        mXem.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0 && row < danhSachHienThi.size()) hienDialogChiTiet(danhSachHienThi.get(row));
        });
        menu.add(mXem);

        JMenuItem mSua = new JMenuItem("Chỉnh sửa thông tin", UiIcon.of(UiIcon.EDIT, 13, new Color(217, 119, 6)));
        mSua.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0 && row < danhSachHienThi.size()) hienDialogSua(danhSachHienThi.get(row));
        });
        menu.add(mSua);

        menu.addSeparator();

        JMenuItem mKhoa = new JMenuItem("Khóa / Mở khóa tài khoản", UiIcon.of(UiIcon.LOCK, 13, new Color(225, 29, 72)));
        mKhoa.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0 && row < danhSachHienThi.size()) voHieuHoa(danhSachHienThi.get(row));
        });
        menu.add(mKhoa);

        return menu;
    }

    private void setupKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "themNV");
        am.put("themNV", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { hienDialogThem(); }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0), "timKiem");
        am.put("timKiem", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { txtTimKiem.requestFocus(); txtTimKiem.selectAll(); }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "lamMoi");
        am.put("lamMoi", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                ConnectDB.getInstance().connect();
                kho.dongBoTuSQLServer();
                napBang();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "boChon");
        am.put("boChon", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { table.clearSelection(); }
        });
    }

    private String sinhMaNVTiepTheo() {
        int max = 0;
        for (NhanVien nv : kho.getNhanViens()) {
            String m = nv.getMaNV();
            if (m != null && m.toUpperCase().startsWith("NV")) {
                try {
                    int num = Integer.parseInt(m.substring(2).replaceAll("[^0-9]", ""));
                    if (num > max) max = num;
                } catch (Exception ignored) {}
            }
        }
        return String.format("NV-%04d", max + 1);
    }

    // ===============================================================
    // Định dạng hiển thị cho các ô trong bảng
    // ===============================================================

    /** Cột 0: STT (01, 02.. Centered) */
    private static class SttCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lbl.setForeground(new Color(100, 116, 139));
            lbl.setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            return lbl;
        }
    }

    /** Cột 1: Mã NV */
    private static class MaNVCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lbl.setForeground(new Color(30, 58, 138));
            lbl.setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            return lbl;
        }
    }

    /** Cột 2: Họ và tên */
    private static class HoTenCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lbl.setForeground(CHU_TIEU_DE);
            lbl.setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            lbl.setBorder(new EmptyBorder(0, 14, 0, 14));
            if (val instanceof NhanVien nv) {
                lbl.setText(nv.getHoTen());
            } else if (val != null) {
                lbl.setText(val.toString());
            }
            return lbl;
        }
    }

    /** Cột 3: Chức vụ / Bộ phận */
    private static class ChucVuBoPhanCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JLabel lblChucVu = new JLabel();
        private final JLabel lblBoPhan = new JLabel();

        public ChucVuBoPhanCellRenderer() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(true);
            setBorder(new EmptyBorder(8, 8, 8, 8));

            lblChucVu.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblChucVu.setForeground(new Color(30, 41, 59));

            lblBoPhan.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblBoPhan.setForeground(CHU_PHU);

            add(lblChucVu);
            add(Box.createVerticalStrut(2));
            add(lblBoPhan);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            if (val instanceof NhanVien nv) {
                lblChucVu.setText(nv.getVaiTro());
                lblBoPhan.setText(nv.getBoPhan());
            }
            return this;
        }
    }

    /** Cột 4: Bậc nghề / Trình độ */
    private static class BacNgheCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JLabel lblChip = new JLabel("", SwingConstants.CENTER);

        public BacNgheCellRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 0, 12));
            setOpaque(true);

            lblChip.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblChip.setOpaque(true);
            add(lblChip);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            String txt = val != null ? val.toString() : "—";
            lblChip.setText(txt);

            String low = txt.toLowerCase();
            if (low.contains("kỹ sư") || low.contains("cử nhân") || low.contains("thạc sĩ")) {
                lblChip.setBackground(new Color(239, 246, 255));
                lblChip.setForeground(new Color(29, 78, 216));
                lblChip.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(191, 219, 254), 1, true),
                        new EmptyBorder(3, 8, 3, 8)
                ));
            } else if (low.contains("bậc")) {
                lblChip.setBackground(new Color(254, 243, 199));
                lblChip.setForeground(new Color(180, 83, 9));
                lblChip.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(253, 230, 138), 1, true),
                        new EmptyBorder(3, 8, 3, 8)
                ));
            } else {
                lblChip.setBackground(new Color(241, 245, 249));
                lblChip.setForeground(new Color(71, 85, 105));
                lblChip.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(203, 213, 225), 1, true),
                        new EmptyBorder(3, 8, 3, 8)
                ));
            }
            return this;
        }
    }

    /** Cột 5: Số điện thoại */
    private static class SdtCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lbl.setForeground(new Color(30, 41, 59));
            lbl.setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));

            if (val != null) {
                String s = val.toString().replaceAll("[^0-9]", "");
                if (s.length() == 10) {
                    lbl.setText(s.substring(0, 4) + "." + s.substring(4, 7) + "." + s.substring(7));
                }
            }
            return lbl;
        }
    }

    /** Cột 6: Email công vụ */
    private static class EmailCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lbl.setForeground(new Color(71, 85, 105));
            lbl.setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            lbl.setBorder(new EmptyBorder(0, 8, 0, 8));
            return lbl;
        }
    }

    /** Cột 7: Ngày vào làm */
    private static class NgayVaoLamCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lbl.setForeground(new Color(71, 85, 105));
            lbl.setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            return lbl;
        }
    }

    /** Cột 8: Tài khoản & Quyền hạn */
    private static class TaiKhoanQuyenCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JLabel lblRole = new JLabel();
        private final JLabel lblUid = new JLabel();

        public TaiKhoanQuyenCellRenderer() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(true);
            setBorder(new EmptyBorder(8, 8, 8, 8));

            lblRole.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblRole.setForeground(new Color(30, 41, 59));

            lblUid.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblUid.setForeground(CHU_PHU);

            add(lblRole);
            add(Box.createVerticalStrut(2));
            add(lblUid);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            if (val instanceof NhanVien nv) {
                String vt = nv.getVaiTro() != null ? nv.getVaiTro().toUpperCase() : "NHÂN VIÊN";
                String roleTitle;
                String desc;

                if (vt.contains("QUẢN LÝ") || vt.contains("ADMIN")) {
                    roleTitle = "Admin Hệ Thống";
                    desc = "Tài khoản: " + nv.getTaiKhoan() + " / Toàn quyền";
                    lblRole.setIcon(UiIcon.of(UiIcon.SHIELD, 12, new Color(126, 34, 206)));
                } else if (vt.contains("TRƯỞNG TỔ") || vt.contains("KTV TRƯỞNG")) {
                    roleTitle = "KTV Trưởng";
                    desc = "Tài khoản: " + nv.getTaiKhoan() + " / Sửa chữa";
                    lblRole.setIcon(UiIcon.of(UiIcon.WRENCH, 12, new Color(217, 119, 6)));
                } else if (vt.contains("THU NGÂN") || vt.contains("KẾ TOÁN")) {
                    roleTitle = "Thu ngân & Kế toán";
                    desc = "Tài khoản: " + nv.getTaiKhoan() + " / Hóa đơn";
                    lblRole.setIcon(UiIcon.of(UiIcon.BILL, 12, new Color(22, 163, 74)));
                } else if (vt.contains("TIẾP TÂN") || vt.contains("CỐ VẤN")) {
                    roleTitle = "Cố vấn dịch vụ";
                    desc = "Tài khoản: " + nv.getTaiKhoan() + " / Tiếp nhận";
                    lblRole.setIcon(UiIcon.of(UiIcon.USER, 12, new Color(3, 105, 161)));
                } else if (vt.contains("KHO")) {
                    roleTitle = "Thủ kho vật tư";
                    desc = "Tài khoản: " + nv.getTaiKhoan() + " / Kho hàng";
                    lblRole.setIcon(UiIcon.of(UiIcon.BOX, 12, new Color(180, 83, 9)));
                } else if (vt.contains("HỌC VIỆC") || vt.contains("THỬ VIỆC")) {
                    roleTitle = "Chưa cấp tài khoản";
                    desc = "Thực tập sinh kỹ thuật";
                    lblRole.setIcon(UiIcon.of(UiIcon.LOCK, 12, new Color(148, 163, 184)));
                } else {
                    roleTitle = "Kỹ thuật viên";
                    desc = "Tài khoản: " + nv.getTaiKhoan() + " / Kỹ thuật";
                    lblRole.setIcon(UiIcon.of(UiIcon.WRENCH, 12, new Color(37, 99, 235)));
                }

                lblRole.setText(" " + roleTitle);
                lblUid.setText(desc);
            }
            return this;
        }
    }

    /** Cột 9: Trạng thái nhân viên */
    private static class TrangThaiCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JLabel lblPill = new JLabel("", SwingConstants.CENTER);

        public TrangThaiCellRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 0, 12));
            setOpaque(true);

            lblPill.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblPill.setOpaque(true);
            add(lblPill);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            String tt = val != null ? val.toString() : NhanVien.DANG_LAM;

            if (NhanVien.DANG_LAM.equalsIgnoreCase(tt)) {
                lblPill.setText("● Đang làm việc");
                lblPill.setBackground(new Color(220, 252, 231));
                lblPill.setForeground(new Color(21, 128, 61));
                lblPill.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(134, 239, 172), 1, true),
                        new EmptyBorder(3, 8, 3, 8)
                ));
            } else if (NhanVien.NGHI_PHEP.equalsIgnoreCase(tt)) {
                lblPill.setText("● Nghỉ phép (Phép năm)");
                lblPill.setBackground(new Color(254, 243, 199));
                lblPill.setForeground(new Color(180, 83, 9));
                lblPill.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(253, 230, 138), 1, true),
                        new EmptyBorder(3, 8, 3, 8)
                ));
            } else if (NhanVien.THU_VIEC.equalsIgnoreCase(tt)) {
                lblPill.setText("● Học việc / Thử việc");
                lblPill.setBackground(new Color(224, 242, 254)); 
                lblPill.setForeground(new Color(3, 105, 161));   
                lblPill.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(125, 211, 252), 1, true),
                        new EmptyBorder(3, 8, 3, 8)
                ));
            } else {
                lblPill.setText("● Đã thôi việc");
                lblPill.setBackground(new Color(241, 245, 249));
                lblPill.setForeground(new Color(100, 116, 139));
                lblPill.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(203, 213, 225), 1, true),
                        new EmptyBorder(3, 8, 3, 8)
                ));
            }
            return this;
        }
    }

    /** Cột 10: Thao tác */
    private static class ThaoTacCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JLabel btnXem = new JLabel("", SwingConstants.CENTER);
        private final JLabel btnSua = new JLabel("", SwingConstants.CENTER);
        private final JLabel btnKhoa = new JLabel("", SwingConstants.CENTER);

        public ThaoTacCellRenderer() {
            setLayout(new GridLayout(1, 3, 4, 0));
            setOpaque(true);
            setBorder(new EmptyBorder(12, 5, 12, 5));

            dinhDangButton(btnXem, UiIcon.of(UiIcon.EYE, 13, new Color(71, 85, 105)), "Xem chi tiết hồ sơ");
            dinhDangButton(btnSua, UiIcon.of(UiIcon.EDIT, 13, new Color(71, 85, 105)), "Chỉnh sửa thông tin");
            dinhDangButton(btnKhoa, UiIcon.of(UiIcon.KEY, 13, new Color(71, 85, 105)), "Khóa / Mở khóa");

            add(btnXem);
            add(btnSua);
            add(btnKhoa);
        }

        private void dinhDangButton(JLabel lbl, Icon icon, String tip) {
            lbl.setIcon(icon);
            lbl.setBackground(Color.WHITE);
            lbl.setOpaque(true);
            lbl.setToolTipText(tip);
            lbl.setBorder(new LineBorder(new Color(226, 232, 240), 1, true));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
            setBackground(isSel ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(250, 250, 250)));
            if (val instanceof NhanVien nv) {
                if (nv.dangHoatDong()) {
                    btnKhoa.setIcon(UiIcon.of(UiIcon.KEY, 13, new Color(71, 85, 105)));
                    btnKhoa.setToolTipText("Khóa tài khoản / Cho thôi việc");
                } else {
                    btnKhoa.setIcon(UiIcon.of(UiIcon.LOCK, 13, new Color(225, 29, 72)));
                    btnKhoa.setToolTipText("Kích hoạt lại tài khoản");
                }
            }
            return this;
        }
    }

    // ===============================================================
    // CÁC HÀM TIỆN ÍCH
    // ===============================================================

    private static String tinhInitials(String hoTen) {
        if (hoTen == null || hoTen.trim().isEmpty()) return "NV";
        String[] parts = hoTen.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        String first = parts[0].substring(0, 1);
        String last = parts[parts.length - 1].substring(0, 1);
        return (first + last).toUpperCase();
    }

    private static String boDauTiengViet(String s) {
        if (s == null) return "";
        String nfd = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replace('đ', 'd').replace('Đ', 'D');
    }

    private JPanel taoCardContainer(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(NEN_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(10, 14, 10, 14)
        ));
        return card;
    }

    private JButton taoNutPrimary(String text, ActionListener al) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean pressed = getModel().isPressed();
                boolean hover = getModel().isRollover();
                Color c = pressed ? UiHelper.darken(XANH_CHINH, 0.15f) : (hover ? UiHelper.lighten(XANH_CHINH, 0.12f) : XANH_CHINH);
                if (!pressed) {
                    g2.setColor(new Color(0, 0, 0, 20));
                    g2.fillRoundRect(0, 2, getWidth(), getHeight() - 2, 8, 8);
                }
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (al != null) btn.addActionListener(al);
        return btn;
    }

    private JButton taoNutOutline(String text, ActionListener al) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean pressed = getModel().isPressed();
                boolean hover = getModel().isRollover();
                Color bg = pressed ? new Color(226, 232, 240) : (hover ? new Color(241, 245, 249) : Color.WHITE);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(VIEN_CARD);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setForeground(new Color(51, 65, 85));
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (al != null) btn.addActionListener(al);
        return btn;
    }

    private JTextField taoInput(String val) {
        JTextField tf = new JTextField(val);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tf.setPreferredSize(new Dimension(200, 34));
        tf.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(VIEN_CARD, 1, true),
                new EmptyBorder(0, 10, 0, 10)
        ));
        return tf;
    }

    private void themDongForm(JPanel p, GridBagConstraints gbc, int row, String lbl, JComponent cmp) {
        gbc.gridy = row;

        gbc.gridx = 0;
        gbc.weightx = 0.35;
        JLabel l = new JLabel(lbl);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(51, 65, 85));
        p.add(l, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        p.add(cmp, gbc);
    }
}
