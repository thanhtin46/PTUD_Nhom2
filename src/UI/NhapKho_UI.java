package UI;

import Entity.ChiTietKho;
import Entity.KhoDuLieu;
import Entity.NhanVien;
import Entity.PhieuKho;
import Entity.PhuTung;
import Entity.QuyenTruyCap;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Giao diện lập phiếu nhập kho (và xuất kho đơn giản khi xuat = true).
 * Bố cục 3 khu vực rõ ràng, dễ đọc, tái sử dụng UiHelper và UiIcon của dự án.
 */
public class NhapKho_UI extends JPanel {

    private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_GIO = DateTimeFormatter.ofPattern("HH:mm");

    private final boolean xuat;
    private final NhanVien nv;
    private final KhoDuLieu kho = KhoDuLieu.get();

    // Khu vực 1: Thông tin chứng từ
    private final JTextField txtSoPhieu = new JTextField();
    private final JTextField txtNgay = new JTextField();
    private final JTextField txtNgayDuKien = new JTextField();
    private final JTextField txtGhiChu = new JTextField();
    private final JComboBox<String> cboNcc = new JComboBox<>();

    // Khu vực 2: Chọn phụ tùng & bảng chi tiết
    private final JComboBox<String> cboPhuTung = new JComboBox<>();
    private final JTextField txtSoLuong = new JTextField("1");
    private final JTextField txtDonGia = new JTextField();
    private final List<String> dsPhuTungGoc = new ArrayList<>();
    private final List<String> dsNccGoc = new ArrayList<>();
    private DefaultTableModel modelDong;
    private JTable table;
    private final ArrayList<ChiTietKho> dongTam = new ArrayList<>();
    private boolean dangCapNhatBang = false;

    // Khu vực 3: Tổng hợp giá trị
    private final JLabel lblSoMatHang = new JLabel("Tổng số mặt hàng: 0 mặt hàng (0 đơn vị)");
    private final JLabel lblTong = new JLabel("TỔNG TIỀN THANH TOÁN: 0 VNĐ");

    public NhapKho_UI(NhanVien nv) {
        this(nv, false);
    }

    public NhapKho_UI(NhanVien nv, boolean xuat) {
        this.nv = nv;
        this.xuat = xuat;

        setLayout(new BorderLayout());
        setBackground(UiHelper.NEN);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(UiHelper.NEN);
        root.setBorder(new EmptyBorder(10, 12, 10, 12));
        add(root, BorderLayout.CENTER);

        khoiTaoDuLieuMacDinh();

        root.add(taoHeader(), BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(0, 10));
        main.setOpaque(false);
        main.add(taoKhuVucThongTin(), BorderLayout.NORTH);
        main.add(taoKhuVucDanhSach(), BorderLayout.CENTER);
        main.add(taoKhuVucTongHop(), BorderLayout.SOUTH);
        root.add(main, BorderLayout.CENTER);

        // Gắn tìm kiếm lọc 1 lần duy nhất cho ComboBox
        napDanhSachPhuTung();
        UiHelper.ganLocTimKiemChoComboBox(cboPhuTung, dsPhuTungGoc, () -> {
            capNhatGia();
            if (!xuat) capNhatNhaCungCap();
        });

        if (!xuat) {
            napDanhSachNcc();
            UiHelper.ganLocTimKiemChoComboBox(cboNcc, dsNccGoc, null);
        }

        capNhatGia();
        if (!xuat) capNhatNhaCungCap();
        capNhatTong();

        // Tự động đồng bộ phụ tùng khi quay lại màn hình
        addAncestorListener(new javax.swing.event.AncestorListener() {
            @Override public void ancestorAdded(javax.swing.event.AncestorEvent e) {
                kho.dongBoPhuTungTuDB();
                napDanhSachPhuTung();
                capNhatGia();
            }
            @Override public void ancestorRemoved(javax.swing.event.AncestorEvent e) {}
            @Override public void ancestorMoved(javax.swing.event.AncestorEvent e) {}
        });
    }

    private void khoiTaoDuLieuMacDinh() {
        txtSoPhieu.setEditable(false);
        UiHelper.chiChoNhapSo(txtSoLuong, 6);
        UiHelper.chiChoNhapSo(txtDonGia, 12);

        txtSoPhieu.setText(xuat ? kho.maPhieuXuatMoi() : kho.maPhieuNhapMoi());
        txtNgay.setText(LocalDate.now().format(FMT_NGAY) + " " + LocalTime.now().format(FMT_GIO));
        txtNgayDuKien.setText(LocalDate.now().plusDays(7).format(FMT_NGAY));
    }

    // =========================================================================
    // DỰNG GIAO DIỆN 3 KHU VỰC
    // =========================================================================

    private JPanel taoHeader() {
        JPanel header = UiHelper.taoThe(new BorderLayout(12, 0));
        header.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel lblTieuDe = new JLabel(xuat
                ? "LẬP PHIẾU XUẤT KHO PHỤ TÙNG & VẬT TƯ"
                : "LẬP PHIẾU NHẬP KHO PHỤ TÙNG & VẬT TƯ");
        lblTieuDe.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTieuDe.setForeground(UiHelper.XANH_DAM);

        JLabel lblMoTa = new JLabel(xuat
                ? "Ghi nhận phụ tùng xuất khỏi kho"
                : "Tạo đơn đặt hàng nhà cung cấp hoặc nhập trực tiếp phụ tùng vào kho");
        lblMoTa.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblMoTa.setForeground(UiHelper.XAM);

        titleBox.add(lblTieuDe);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(lblMoTa);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(UiHelper.nut("In phiếu", UiIcon.of(UiIcon.PRINT, 14), UiHelper.XANH_TRUNG, e -> inPhieu()));
        actions.add(UiHelper.nut("Làm mới", UiIcon.of(UiIcon.REFRESH, 14), UiHelper.XAM, e -> lamMoiForm()));

        header.add(titleBox, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel taoKhuVucThongTin() {
        JPanel card = taoKhuVuc(xuat ? "1. THÔNG TIN CHỨNG TỪ XUẤT KHO" : "1. THÔNG TIN CHỨNG TỪ & NHÀ CUNG CẤP");
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(8, 10, 8, 10));

        JTextField txtNguoiLap = new JTextField(
                nv != null && nv.getHoTen() != null ? nv.getMaNV() + " - " + nv.getHoTen() : "Nhân viên kho");
        txtNguoiLap.setEditable(false);

        themOForm(form, 0, 0, 1, xuat ? "Mã phiếu xuất *" : "Mã phiếu nhập *", txtSoPhieu);
        themOForm(form, 1, 0, 1, "Ngày lập phiếu *", txtNgay);
        themOForm(form, 2, 0, 1, "Người lập phiếu *", txtNguoiLap);

        if (!xuat) {
            themOForm(form, 0, 1, 1, "Nhà cung cấp *", cboNcc);
            themOForm(form, 1, 1, 1, "Ngày dự kiến giao *", txtNgayDuKien);
            themOForm(form, 2, 1, 1, "Ghi chú", txtGhiChu);
        } else {
            themOForm(form, 0, 1, 3, "Ghi chú", txtGhiChu);
        }

        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JPanel taoKhuVucDanhSach() {
        JPanel card = taoKhuVuc(xuat ? "2. DANH SÁCH PHỤ TÙNG XUẤT KHO" : "2. DANH SÁCH PHỤ TÙNG NHẬP KHO");
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(8, 10, 8, 10));

        // Thanh chọn & thêm phụ tùng (hỗ trợ gõ tìm kiếm trực tiếp trên ComboBox)
        JPanel addBar = new JPanel(new GridBagLayout());
        addBar.setOpaque(false);

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(0, 0, 0, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;

        cboPhuTung.setFont(UiHelper.FONT_BT);
        cboPhuTung.setPreferredSize(new Dimension(260, 34));
        gc.gridx = 0; gc.weightx = 1.0;
        addBar.add(cboPhuTung, gc);

        JLabel lblSL = new JLabel("SL:");
        lblSL.setFont(UiHelper.FONT_NHAN);
        gc.gridx = 1; gc.weightx = 0;
        addBar.add(lblSL, gc);

        UiHelper.trangTriInput(txtSoLuong);
        txtSoLuong.setPreferredSize(new Dimension(65, 34));
        txtSoLuong.setHorizontalAlignment(SwingConstants.CENTER);
        gc.gridx = 2;
        addBar.add(txtSoLuong, gc);

        JLabel lblGia = new JLabel("Đơn giá:");
        lblGia.setFont(UiHelper.FONT_NHAN);
        gc.gridx = 3;
        addBar.add(lblGia, gc);

        UiHelper.trangTriInput(txtDonGia);
        txtDonGia.setPreferredSize(new Dimension(115, 34));
        txtDonGia.setHorizontalAlignment(SwingConstants.RIGHT);
        gc.gridx = 4;
        addBar.add(txtDonGia, gc);

        JButton btnThem = UiHelper.nut("Thêm phụ tùng", UiIcon.of(UiIcon.PLUS, 14), UiHelper.XANH_LA, e -> themDong());
        gc.gridx = 5; gc.insets = new Insets(0, 0, 0, 0);
        addBar.add(btnThem, gc);

        body.add(addBar, BorderLayout.NORTH);

        // Bảng chi tiết (cho sửa trực tiếp cột SL nhập & Đơn giá nhập)
        modelDong = new DefaultTableModel(new Object[][]{}, new String[]{
                "STT", "Mã PT", "Tên phụ tùng", "ĐVT", "Tồn hiện tại",
                xuat ? "SL xuất" : "SL nhập", "Đơn giá (VNĐ)", "Thành tiền (VNĐ)", "Xóa"
        }) {
            @Override public boolean isCellEditable(int row, int column) {
                return column == 5 || column == 6;
            }
        };

        table = UiHelper.bang(modelDong);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(1).setPreferredWidth(90);
        table.getColumnModel().getColumn(2).setPreferredWidth(230);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setPreferredWidth(90);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);
        table.getColumnModel().getColumn(6).setPreferredWidth(120);
        table.getColumnModel().getColumn(7).setPreferredWidth(130);
        table.getColumnModel().getColumn(8).setPreferredWidth(50);

        UiHelper.canGiua(table, 0, 1, 3, 5, 8);
        UiHelper.canTrai(table, 2);
        UiHelper.canPhai(table, 4, 6, 7);

        // Tô màu đỏ cho cột Xóa (cột 8)
        table.getColumnModel().getColumn(8).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setForeground(UiHelper.CHU_CHAY);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                return lbl;
            }
        });

        // Click vào cột "✕" để xóa nhanh dòng đó
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                int row = table.rowAtPoint(e.getPoint());
                if (col == 8 && row >= 0 && row < dongTam.size()) {
                    xoaDongTai(row);
                }
            }
        });

        // Cập nhật lại thành tiền khi người dùng sửa trực tiếp SL hoặc Đơn giá trên bảng
        modelDong.addTableModelListener(e -> {
            if (dangCapNhatBang || e.getType() != TableModelEvent.UPDATE || e.getFirstRow() < 0) return;
            int row = e.getFirstRow();
            int col = e.getColumn();
            if (row >= dongTam.size() || (col != 5 && col != 6)) return;

            dangCapNhatBang = true;
            try {
                ChiTietKho ct = dongTam.get(row);
                if (col == 5) {
                    int sl = Integer.parseInt(String.valueOf(modelDong.getValueAt(row, 5)).trim());
                    if (sl <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0!");
                    if (xuat) {
                        PhuTung pt = kho.timPhuTung(ct.getMaPT());
                        if (pt != null && sl > pt.getSoLuongTon()) {
                            throw new IllegalArgumentException("Số lượng xuất vượt quá tồn kho (" + pt.getSoLuongTon() + ")!");
                        }
                    }
                    ct.setSoLuong(sl);
                } else {
                    String raw = String.valueOf(modelDong.getValueAt(row, 6)).replaceAll("[^0-9]", "");
                    if (raw.isEmpty()) throw new IllegalArgumentException("Đơn giá không hợp lệ!");
                    long gia = Long.parseLong(raw);
                    ct.setDonGia(gia);
                    modelDong.setValueAt(UiHelper.tien(gia), row, 6);
                }
                modelDong.setValueAt(UiHelper.tien(ct.getThanhTien()), row, 7);
                capNhatTong();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                ChiTietKho ct = dongTam.get(row);
                modelDong.setValueAt(ct.getSoLuong(), row, 5);
                modelDong.setValueAt(UiHelper.tien(ct.getDonGia()), row, 6);
                modelDong.setValueAt(UiHelper.tien(ct.getThanhTien()), row, 7);
            } finally {
                dangCapNhatBang = false;
            }
        });

        JScrollPane sp = new JScrollPane(table);
        UiHelper.danhSachBong(sp);
        body.add(sp, BorderLayout.CENTER);

        JPanel deleteBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        deleteBar.setOpaque(false);
        deleteBar.add(UiHelper.nut("Xóa dòng đã chọn", UiIcon.of(UiIcon.TRASH, 14), UiHelper.CHU_CHAY, e -> xoaDongDangChon()));
        body.add(deleteBar, BorderLayout.SOUTH);

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel taoKhuVucTongHop() {
        JPanel card = taoKhuVuc("3. TỔNG HỢP GIÁ TRỊ & LƯU PHIẾU");
        JPanel body = new JPanel(new BorderLayout(12, 8));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10, 12, 10, 12));

        lblSoMatHang.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSoMatHang.setForeground(UiHelper.XANH_DAM);

        lblTong.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTong.setForeground(UiHelper.XANH_TRUNG);

        JPanel infoRow = new JPanel(new BorderLayout());
        infoRow.setOpaque(false);
        infoRow.add(lblSoMatHang, BorderLayout.WEST);
        infoRow.add(lblTong, BorderLayout.EAST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        if (!xuat) {
            actions.add(UiHelper.nut("Lưu chờ nhập (đặt NCC)", UiIcon.of(UiIcon.CLOCK, 14), UiHelper.CAM, e -> luuChoNhap()));
            actions.add(UiHelper.nut("Xác nhận & Nhập kho ngay", UiIcon.of(UiIcon.CHECK, 14), UiHelper.XANH_LA, e -> nhapKhoNgay()));
        } else {
            actions.add(UiHelper.nut("Xác nhận xuất kho", UiIcon.of(UiIcon.CHECK, 14), UiHelper.XANH_TRUNG, e -> taoPhieuXuatKho()));
        }

        body.add(infoRow, BorderLayout.NORTH);
        body.add(actions, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel taoKhuVuc(String tieuDe) {
        JPanel panel = UiHelper.taoThe(new BorderLayout());
        JLabel title = new JLabel(tieuDe);
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(UiHelper.XANH_DAM);
        title.setOpaque(true);
        title.setBackground(new Color(239, 246, 255));
        title.setBorder(new EmptyBorder(7, 12, 7, 12));
        panel.add(title, BorderLayout.NORTH);
        return panel;
    }

    private void themOForm(JPanel panel, int x, int y, int span, String nhan, Component comp) {
        JPanel cell = new JPanel(new BorderLayout(0, 4));
        cell.setOpaque(false);
        JLabel lbl = new JLabel(nhan);
        lbl.setFont(UiHelper.FONT_NHAN);
        lbl.setForeground(UiHelper.XANH_DAM);
        if (comp instanceof JTextField tf) {
            UiHelper.trangTriInput(tf);
            tf.setPreferredSize(new Dimension(120, 32));
        } else if (comp instanceof JComboBox<?> cb) {
            cb.setFont(UiHelper.FONT_BT);
            cb.setPreferredSize(new Dimension(120, 32));
        }
        cell.add(lbl, BorderLayout.NORTH);
        cell.add(comp, BorderLayout.CENTER);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = x;
        gc.gridy = y;
        gc.gridwidth = span;
        gc.weightx = span;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(3, 5, 4, 5);
        panel.add(cell, gc);
    }

    // =========================================================================
    // DỮ LIỆU COMBOBOX & THAO TÁC DÒNG
    // =========================================================================

    private void napDanhSachPhuTung() {
        List<PhuTung> list = new ArrayList<>();
        for (PhuTung pt : kho.getPhuTungs()) {
            if (pt.getMaPT() != null && !pt.getMaPT().startsWith("DV")) {
                list.add(pt);
            }
        }
        list.sort((a, b) -> UiHelper.soSanhTuNhien(a.getMaPT(), b.getMaPT()));

        dsPhuTungGoc.clear();
        for (PhuTung pt : list) {
            dsPhuTungGoc.add(pt.getMaPT() + " - " + pt.getTen() + " (tồn " + pt.getSoLuongTon() + ")");
        }
        cboPhuTung.setModel(new DefaultComboBoxModel<>(dsPhuTungGoc.toArray(new String[0])));
        if (!dsPhuTungGoc.isEmpty()) {
            UiHelper.chonMucComboBox(cboPhuTung, dsPhuTungGoc.get(0));
        }
    }

    private void napDanhSachNcc() {
        dsNccGoc.clear();
        dsNccGoc.addAll(kho.layDanhSachNhaCungCap());
        cboNcc.setModel(new DefaultComboBoxModel<>(dsNccGoc.toArray(new String[0])));
        if (!dsNccGoc.isEmpty()) {
            UiHelper.chonMucComboBox(cboNcc, dsNccGoc.get(0));
        }
    }

    private String layNhaCungCap() {
        Object sel = cboNcc.getSelectedItem();
        String s = sel != null ? sel.toString().trim() : "";
        return s.startsWith("-- Không tìm thấy") ? "" : s;
    }

    private PhuTung ptDangChon() {
        Object sel = cboPhuTung.getSelectedItem();
        if (sel == null) return null;
        String s = sel.toString().trim();
        if (s.isEmpty() || s.startsWith("--")) return null;
        String ma = s.split(" - ")[0].trim();
        return kho.timPhuTung(ma);
    }

    private void capNhatGia() {
        PhuTung pt = ptDangChon();
        txtDonGia.setText(pt != null ? String.valueOf(pt.getDonGia()) : "");
    }

    private void capNhatNhaCungCap() {
        PhuTung pt = ptDangChon();
        String maNCC = (pt != null && pt.getMaNCC() != null) ? pt.getMaNCC().trim() : "";
        if (maNCC.isEmpty()) {
            // Không xóa trắng NCC đang chọn khi phụ tùng không gắn NCC mặc định
            if (layNhaCungCap().isEmpty() && !dsNccGoc.isEmpty()) {
                UiHelper.chonMucComboBox(cboNcc, dsNccGoc.get(0));
            }
            return;
        }
        for (String item : dsNccGoc) {
            if (item.equalsIgnoreCase(maNCC) || item.startsWith(maNCC + " - ")) {
                UiHelper.chonMucComboBox(cboNcc, item);
                return;
            }
        }
    }

    private void themDong() {
        PhuTung pt = ptDangChon();
        if (pt == null) {
            UiHelper.loi(this, "Vui lòng chọn phụ tùng hợp lệ từ danh sách!", cboPhuTung);
            return;
        }

        int sl;
        long gia;
        try {
            sl = Integer.parseInt(txtSoLuong.getText().trim());
            if (sl <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            UiHelper.loi(this, "Số lượng phải là số nguyên dương!", txtSoLuong);
            return;
        }

        try {
            String giaRaw = txtDonGia.getText().trim().replaceAll("[^0-9]", "");
            if (giaRaw.isEmpty()) throw new NumberFormatException();
            gia = Long.parseLong(giaRaw);
        } catch (NumberFormatException ex) {
            UiHelper.loi(this, "Đơn giá không hợp lệ!", txtDonGia);
            return;
        }

        // Cộng dồn nếu phụ tùng đã có trong bảng
        int viTriCu = -1;
        for (int i = 0; i < dongTam.size(); i++) {
            if (dongTam.get(i).getMaPT().equalsIgnoreCase(pt.getMaPT())) {
                viTriCu = i;
                break;
            }
        }

        int slSau = (viTriCu >= 0 ? dongTam.get(viTriCu).getSoLuong() : 0) + sl;
        if (xuat && slSau > pt.getSoLuongTon()) {
            UiHelper.loi(this, "Số lượng xuất (" + slSau + ") vượt quá tồn kho (" + pt.getSoLuongTon() + ")!", txtSoLuong);
            return;
        }

        dangCapNhatBang = true;
        try {
            if (viTriCu >= 0) {
                ChiTietKho ct = dongTam.get(viTriCu);
                ct.setSoLuong(slSau);
                ct.setDonGia(gia);
                modelDong.setValueAt(slSau, viTriCu, 5);
                modelDong.setValueAt(UiHelper.tien(gia), viTriCu, 6);
                modelDong.setValueAt(UiHelper.tien(ct.getThanhTien()), viTriCu, 7);
            } else {
                ChiTietKho ct = new ChiTietKho(pt.getMaPT(), pt.getTen(), sl, gia);
                dongTam.add(ct);
                String dvt = (pt.getDonVi() != null && !pt.getDonVi().isBlank()) ? pt.getDonVi() : "Cái";
                modelDong.addRow(new Object[]{
                        dongTam.size(),
                        ct.getMaPT(),
                        ct.getTenPT(),
                        dvt,
                        pt.getSoLuongTon(),
                        ct.getSoLuong(),
                        UiHelper.tien(ct.getDonGia()),
                        UiHelper.tien(ct.getThanhTien()),
                        "✕"
                });
            }
        } finally {
            dangCapNhatBang = false;
        }

        txtSoLuong.setText("1");
        capNhatTong();
    }

    private void xoaDongDangChon() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= dongTam.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng phụ tùng cần xóa!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        xoaDongTai(row);
    }

    private void xoaDongTai(int row) {
        dongTam.remove(row);
        modelDong.removeRow(row);
        dangCapNhatBang = true;
        try {
            for (int i = 0; i < modelDong.getRowCount(); i++) {
                modelDong.setValueAt(i + 1, i, 0);
            }
        } finally {
            dangCapNhatBang = false;
        }
        capNhatTong();
    }

    private void capNhatTong() {
        long tongTien = 0;
        int tongDonVi = 0;
        for (ChiTietKho ct : dongTam) {
            tongTien += ct.getThanhTien();
            tongDonVi += ct.getSoLuong();
        }
        lblSoMatHang.setText("Tổng số mặt hàng: " + dongTam.size() + " mặt hàng (" + tongDonVi + " đơn vị)");
        lblTong.setText("TỔNG TIỀN THANH TOÁN: " + UiHelper.tien(tongTien) + " VNĐ");
    }

    private void dungChinhSuaBang() {
        if (table != null && table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    private LocalDate docNgayLap() {
        try {
            String value = txtNgay.getText().trim();
            String datePart = value.length() >= 10 ? value.substring(0, 10) : value;
            return LocalDate.parse(datePart, FMT_NGAY);
        } catch (Exception ex) {
            UiHelper.loi(this, "Ngày lập phiếu không đúng định dạng dd/MM/yyyy!", txtNgay);
            return null;
        }
    }

    // =========================================================================
    // LƯU PHIẾU NHẬP / CHỜ NHẬP / XUẤT / IN
    // =========================================================================

    private void nhapKhoNgay() {
        if (!BaoVeQuyen.yeuCau(this, QuyenTruyCap.Quyen.NHAP)) return;
        dungChinhSuaBang();

        if (dongTam.isEmpty()) {
            UiHelper.loi(this, "Phiếu rỗng! Vui lòng thêm ít nhất một phụ tùng.", cboPhuTung);
            return;
        }
        String ncc = layNhaCungCap();
        if (ncc.isEmpty()) {
            UiHelper.loi(this, "Vui lòng chọn nhà cung cấp hợp lệ!", cboNcc);
            return;
        }
        LocalDate ldNgay = docNgayLap();
        if (ldNgay == null) return;
        LocalDate ldGiao = UiHelper.chuyenChuoiSangNgay(txtNgayDuKien.getText().trim(), this, "Ngày dự kiến giao");
        if (ldGiao == null) return;

        String maNV = (nv != null && nv.getMaNV() != null && !nv.getMaNV().isEmpty()) ? nv.getMaNV() : "NV04";
        String tenNV = (nv != null && nv.getHoTen() != null) ? nv.getHoTen() : "Nhân viên kho";

        PhieuKho phieu = new PhieuKho(
                txtSoPhieu.getText().trim(), PhieuKho.NHAP, ldNgay, tenNV,
                txtGhiChu.getText().trim(), ncc, ldGiao, PhieuKho.DA_NHAP);
        phieu.getChiTiet().addAll(dongTam);

        try {
            kho.nhapKhoNgay(phieu, maNV);
            JOptionPane.showMessageDialog(this,
                    "Nhập kho thành công!\nSố phiếu: " + phieu.getSoPhieu()
                            + "\nNhà cung cấp: " + ncc
                            + "\nTổng tiền: " + UiHelper.tien(phieu.getTongTien()) + " VNĐ",
                    "Hoàn tất nhập kho", JOptionPane.INFORMATION_MESSAGE);
            resetSauKhiLuu();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi khi lưu phiếu nhập kho (đã rollback):\n" + ex.getMessage(),
                    "Lỗi nhập kho", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void luuChoNhap() {
        if (xuat || !BaoVeQuyen.yeuCau(this, QuyenTruyCap.Quyen.NHAP)) return;
        dungChinhSuaBang();

        if (dongTam.isEmpty()) {
            UiHelper.loi(this, "Phiếu rỗng! Vui lòng thêm phụ tùng.", cboPhuTung);
            return;
        }
        String ncc = layNhaCungCap();
        if (ncc.isEmpty()) {
            UiHelper.loi(this, "Vui lòng chọn nhà cung cấp hợp lệ!", cboNcc);
            return;
        }
        LocalDate ldNgay = docNgayLap();
        if (ldNgay == null) return;
        LocalDate ldGiao = UiHelper.chuyenChuoiSangNgay(txtNgayDuKien.getText().trim(), this, "Ngày dự kiến giao");
        if (ldGiao == null) return;

        String tenNV = (nv != null && nv.getHoTen() != null) ? nv.getHoTen() : "Nhân viên kho";
        PhieuKho phieu = new PhieuKho(
                txtSoPhieu.getText().trim(), PhieuKho.NHAP, ldNgay, tenNV,
                txtGhiChu.getText().trim(), ncc, ldGiao, PhieuKho.CHO_NHAP);
        phieu.getChiTiet().addAll(dongTam);

        try {
            kho.luuPhieuChoNhap(phieu);
            JOptionPane.showMessageDialog(this,
                    "Đã lưu đơn chờ nhập: " + phieu.getSoPhieu()
                            + "\nNhà cung cấp: " + ncc
                            + "\nTổng tiền: " + UiHelper.tien(phieu.getTongTien()) + " VNĐ",
                    "Đã lưu chờ nhập", JOptionPane.INFORMATION_MESSAGE);
            resetSauKhiLuu();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Không lưu được phiếu", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void taoPhieuXuatKho() {
        if (!BaoVeQuyen.yeuCau(this, QuyenTruyCap.Quyen.XUAT)) return;
        dungChinhSuaBang();

        if (dongTam.isEmpty()) {
            UiHelper.loi(this, "Phiếu chưa có dòng chi tiết!", cboPhuTung);
            return;
        }
        LocalDate ngay = docNgayLap();
        if (ngay == null) return;

        PhieuKho phieu = new PhieuKho(
                txtSoPhieu.getText().trim(), PhieuKho.XUAT, ngay.format(FMT_NGAY),
                nv != null ? nv.getHoTen() : "Nhân viên kho", txtGhiChu.getText().trim());
        phieu.getChiTiet().addAll(dongTam);

        if (!kho.apDungTonKho(phieu)) {
            UiHelper.loi(this, "Không đủ tồn kho để xuất!", txtSoLuong);
            return;
        }
        JOptionPane.showMessageDialog(this,
                "Đã tạo phiếu xuất kho " + phieu.getSoPhieu() + " — Tổng: " + UiHelper.tien(phieu.getTongTien()) + " VNĐ");
        resetSauKhiLuu();
    }

    private void inPhieu() {
        dungChinhSuaBang();
        if (dongTam.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có dòng phụ tùng nào để in!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            table.print(JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat(xuat ? "PHIEU XUAT KHO - " + txtSoPhieu.getText() : "PHIEU NHAP KHO - " + txtSoPhieu.getText()),
                    new MessageFormat("Trang {0}"));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không thể in phiếu: " + ex.getMessage(), "Lỗi in phiếu", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lamMoiForm() {
        dungChinhSuaBang();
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
        txtSoPhieu.setText(xuat ? kho.maPhieuXuatMoi() : kho.maPhieuNhapMoi());
        txtNgay.setText(LocalDate.now().format(FMT_NGAY) + " " + LocalTime.now().format(FMT_GIO));
        txtNgayDuKien.setText(LocalDate.now().plusDays(7).format(FMT_NGAY));

        napDanhSachPhuTung();
        if (!xuat) {
            napDanhSachNcc();
            capNhatNhaCungCap();
        }
        capNhatGia();
        capNhatTong();
    }
}
