package DAO;

import Entity.ChiTietPhieuBaoHanh;

import ConnectDB.ConnectDB;
import Entity.KhoDuLieu;
import Entity.PhieuBaoHanh;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Tắt cảnh báo SQL của IntelliJ (chưa cấu hình Data Source nên báo "dbo" đỏ).
// Đây không phải lỗi biên dịch, code vẫn chạy bình thường.
@SuppressWarnings({"SqlNoDataSourceInspection", "SqlResolve"})
public class PhieuBaoHanh_DAO {
    private final Connection suppliedConnection;

    public PhieuBaoHanh_DAO() { this.suppliedConnection = null; }

    // Allows transaction tests without opening the application's shared connection.
    public PhieuBaoHanh_DAO(Connection connection) { this.suppliedConnection = connection; }

    // Lấy kết nối dùng chung của project.
    // Lưu ý: KHÔNG đóng Connection ở đây vì ConnectDB dùng chung 1 kết nối.
    // Chỉ đóng PreparedStatement và ResultSet (đã dùng try-with-resources).
    private Connection getConnection() throws SQLException {
        Connection c = suppliedConnection != null ? suppliedConnection : ConnectDB.getInstance().getConnection();
        if (c == null || c.isClosed()) throw new SQLException("Chưa kết nối SQL Server.");
        return c;
    }

    // Kiểm tra chuỗi null hoặc rỗng (thay cho String.isBlank() của Java 11)
    private boolean rong(String s) {
        return s == null || s.trim().isEmpty();
    }

    // =========================================================
    // 1. LỚP LỰA CHỌN HIỂN THỊ TRÊN COMBOBOX
    // =========================================================
    public static class LuaChon {
        public final String ma;
        public final String ten;

        public LuaChon(String ma, String ten) {
            this.ma = ma;
            this.ten = ten;
        }

        @Override
        public String toString() {
            return ten;
        }
    }

    // =========================================================
    // 2. LỚP CHI TIẾT BẢO HÀNH
    // =========================================================
    public static class ChiTiet {
        public String maPT;
        public String loaiHangMuc = "Phụ tùng / Linh kiện";
        public String tenHangMuc;
        public int thoiHan;
        public Date ngayHetHan;
        public String dieuKien;
        public String ghiChu;

        public boolean laSuaChua() {
            String s = ((loaiHangMuc != null ? loaiHangMuc : "") + " " + (tenHangMuc != null ? tenHangMuc : "")).toLowerCase();
            return s.contains("sửa chữa") || s.contains("dịch vụ") || s.contains("công");
        }

        public boolean laPhuTung() {
            return !laSuaChua();
        }
    }

    // =========================================================
    // 3. LỚP DỮ LIỆU DÙNG ĐỂ IN PHIẾU
    // =========================================================
    public static class ThongTinIn {
        public String maPBH;
        public String maHD;
        public String maNV;
        public String tenNhanVien;

        public Date ngayLap;
        public Date ngayBatDau;

        public String trangThai;
        public String ghiChu;

        public String maKH;
        public String tenKhachHang;
        public String bienSoXe;
        public String tongTien;

        public List<ChiTiet> chiTiet = new ArrayList<>();

        public List<ChiTiet> getChiTietSuaChua() {
            List<ChiTiet> list = new ArrayList<>();
            for (ChiTiet ct : chiTiet) {
                if (ct.laSuaChua()) list.add(ct);
            }
            return list;
        }

        public List<ChiTiet> getChiTietPhuTung() {
            List<ChiTiet> list = new ArrayList<>();
            for (ChiTiet ct : chiTiet) {
                if (ct.laPhuTung()) list.add(ct);
            }
            return list;
        }
    }

    // =========================================================
    // 4. LẤY DANH SÁCH HÓA ĐƠN ĐỂ LẬP PHIẾU BẢO HÀNH
    // =========================================================
    public List<LuaChon> layDanhSachHoaDon() throws SQLException {

        String sql = "SELECT h.maHD, h.ngayLap, "
                + "ROUND((ISNULL(h.tienDichVu,0) + ISNULL(h.tienPhuTung,0)) * (1.0 - ISNULL(h.giamGia,0) / 100.0), 0) AS tongTien, "
                + "h.maKH, k.hoTen "
                + "FROM dbo.HoaDon h "
                + "LEFT JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "WHERE h.trangThai IN (N'Đã thanh toán','DA_THANH_TOAN') ORDER BY h.ngayLap DESC, h.maHD DESC";

        List<LuaChon> ds = new ArrayList<>();
        Connection c = getConnection();

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String maHD = rs.getString("maHD");
                Date ngay = rs.getDate("ngayLap");
                String tenKH = rs.getString("hoTen");
                String tongTien = String.format("%,d đ", rs.getLong("tongTien"));

                if (tenKH == null) {
                    tenKH = "Chưa có tên KH";
                }

                String ten = maHD + " | " + ngay + " | " + tenKH
                        + " | Tổng tiền: " + tongTien;

                ds.add(new LuaChon(maHD, ten));
            }
        }

        return ds;
    }

    // =========================================================
    // 5. SINH MÃ PHIẾU: PBH00001, PBH00002, ...
    // =========================================================
    public String taoMaPhieuMoi() throws SQLException {

        String sql = "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(maPBH, 4, 17))), 0) + 1 AS soMoi "
                + "FROM dbo.PhieuBaoHanh "
                + "WHERE maPBH LIKE 'PBH%'";

        Connection c = getConnection();

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                int soMoi = rs.getInt("soMoi");
                return String.format("PBH%05d", soMoi);
            }
        }

        throw new SQLException("Không tạo được mã phiếu bảo hành.");
    }

    // =========================================================
    // 6. KIỂM TRA HÓA ĐƠN ĐÃ CÓ PHIẾU BẢO HÀNH CHƯA
    // =========================================================
    public boolean hoaDonDaCoPhieu(String maHD) throws SQLException {
        return hoaDonDaCoPhieu(getConnection(), maHD);
    }

    // Bản dùng chung kết nối (để gọi bên trong transaction)
    private boolean hoaDonDaCoPhieu(Connection c, String maHD) throws SQLException {

        String sql = "SELECT COUNT(*) FROM dbo.PhieuBaoHanh WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE maHoaDon = ? AND trangThaiBH <> N'DA_HUY'";

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maHD);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Kiểm tra hóa đơn có tồn tại không
    private boolean hoaDonTonTai(Connection c, String maHD) throws SQLException {

        String sql = "SELECT maHD FROM dbo.HoaDon WHERE maHD = ?";

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maHD);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Ngày bắt đầu bảo hành không được trước ngày lập phiếu (ngày hôm nay)
    private void kiemTraNgayBatDau(Connection c, Date ngayBatDau) throws SQLException {

        String sql = "SELECT CAST(GETDATE() AS DATE) AS ngayLap";

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                Date ngayLap = rs.getDate("ngayLap");

                if (ngayBatDau.before(ngayLap)) {
                    throw new SQLException(
                            "Ngày bắt đầu bảo hành không được trước ngày lập phiếu.");
                }
            }
        }
    }

    // =========================================================
    // 7. THÊM PHIẾU BẢO HÀNH VÀ CÁC HẠNG MỤC
    // Mỗi hạng mục dùng một đối tượng có tên thuộc tính rõ ràng.
    // =========================================================
    public void themPhieuBaoHanh(
            String maPBH,
            String maHD,
            String maNV,
            String bienSoXe,
            Date ngayBatDau,
            String trangThai,
            String ghiChu,
            List<ChiTietPhieuBaoHanh> dsChiTiet) throws SQLException {

        // --- Kiểm tra dữ liệu đầu vào ---
        if (rong(maPBH)) {
            throw new SQLException("Mã phiếu bảo hành không được để trống.");
        }
        if (rong(maHD)) {
            throw new SQLException("Vui lòng chọn hóa đơn.");
        }
        if (rong(maNV)) {
            throw new SQLException("Vui lòng chọn nhân viên.");
        }
        if (rong(bienSoXe)) {
            throw new SQLException("Vui lòng nhập hoặc chọn biển số xe.");
        }
        if (ngayBatDau == null) {
            throw new SQLException("Ngày bắt đầu bảo hành không được để trống.");
        }
        if (dsChiTiet == null || dsChiTiet.isEmpty()) {
            throw new SQLException("Phiếu bảo hành phải có ít nhất một hạng mục.");
        }

        Connection c = getConnection();
        boolean autoCu = c.getAutoCommit();

        try {
            // Bắt đầu transaction: lưu phiếu + chi tiết cùng lúc, lỗi thì hủy hết
            c.setAutoCommit(false);

            if (!hoaDonTonTai(c, maHD)) {
                throw new SQLException("Hóa đơn không tồn tại.");
            }

            if (hoaDonDaCoPhieu(c, maHD)) {
                throw new SQLException("Hóa đơn này đã có phiếu bảo hành.");
            }

            kiemTraNgayBatDau(c, ngayBatDau);

            Date ngayKetThuc = ngayBatDau;
            for (ChiTietPhieuBaoHanh ct : dsChiTiet) {
                if (ct == null || ct.getNgayHetHan() == null)
                    throw new SQLException("Chi tiết bảo hành không hợp lệ.");
                int thang = ct.getThoiHanBaoHanh();
                Date hetHan = Date.valueOf(ct.getNgayHetHan());
                if (thang <= 0 || !hetHan.equals(Date.valueOf(ngayBatDau.toLocalDate().plusMonths(thang))))
                    throw new SQLException("Ngày hết hạn phải khớp ngày bắt đầu và số tháng bảo hành. Hãy nhập lại hạng mục.");
                if (hetHan.after(ngayKetThuc)) ngayKetThuc = hetHan;
            }
            luuPhieu(c, maPBH, maHD, maNV, bienSoXe, ngayBatDau, ngayKetThuc, trangThai, ghiChu);
            luuChiTiet(c, maPBH, dsChiTiet);

            c.commit();

        } catch (SQLException e) {
            huyGiaoDich(c);
            throw e;

        } catch (RuntimeException e) {
            // Ví dụ: ép kiểu sai, dữ liệu null trong chi tiết
            huyGiaoDich(c);
            throw new SQLException("Dữ liệu chi tiết phiếu bảo hành không hợp lệ.", e);

        } finally {
            c.setAutoCommit(autoCu);
        }
    }

    // Lưu 1 dòng vào bảng PhieuBaoHanh
    private void luuPhieu(Connection c, String maPBH, String maHD, String maNV,
                          String bienSoXe, Date ngayBatDau, Date ngayKetThuc,
                          String trangThai, String ghiChu) throws SQLException {
        String sql = "INSERT INTO dbo.PhieuBaoHanh "
                + "(maPBH, maHoaDon, maNV, ngayBD, ngayKT, trangThaiBH, ghiChu, maKH, soVIN) "
                + "SELECT ?, h.maHD, ?, ?, ?, ?, ?, h.maKH, pt.soVIN FROM dbo.HoaDon h "
                + "JOIN dbo.PhuongTien pt ON pt.maKH = h.maKH AND pt.bienSoXe = ? "
                + "WHERE h.maHD = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maPBH); ps.setString(2, maNV);
            ps.setDate(3, ngayBatDau); ps.setDate(4, ngayKetThuc);
            ps.setString(5, toDatabaseStatus(trangThai)); ps.setString(6, ghiChu);
            ps.setString(7, bienSoXe); ps.setString(8, maHD);
            if (ps.executeUpdate() != 1) throw new SQLException("Xe không khớp với hóa đơn đã chọn.");
        }
    }
    // Lưu các hạng mục vào bảng ChiTietPhieuBaoHanh
    private void luuChiTiet(Connection c, String maPBH, List<ChiTietPhieuBaoHanh> dsChiTiet)
            throws SQLException {

        boolean coCotLoai = false;
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COL_LENGTH('dbo.ChiTietPhieuBaoHanh', 'loaiHangMuc')")) {
            if (rs.next() && rs.getObject(1) != null) coCotLoai = true;
        } catch (SQLException ignored) {}

        String sql = coCotLoai
                ? "INSERT INTO dbo.ChiTietPhieuBaoHanh (maPBH, maPT, tenHangMuc, thoiHanBaoHanh, ngayHetHan, dieuKienBaoHanh, ghiChu, loaiHangMuc) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
                : "INSERT INTO dbo.ChiTietPhieuBaoHanh (maPBH, maPT, tenHangMuc, thoiHanBaoHanh, ngayHetHan, dieuKienBaoHanh, ghiChu) VALUES (?, ?, ?, ?, ?, ?, ?)";

        java.util.Set<String> daDungMaPT = new java.util.HashSet<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            for (ChiTietPhieuBaoHanh ct : dsChiTiet) {

                if (ct == null) throw new SQLException("Thiếu hạng mục bảo hành.");
                String tenHangMuc = ct.getTenHangMuc();
                int thoiHan = ct.getThoiHanBaoHanh();
                Date ngayHetHan = ct.getNgayHetHan() == null ? null : Date.valueOf(ct.getNgayHetHan());
                String dieuKien = ct.getDieuKienBaoHanh();
                String ghiChuCT = ct.getGhiChu();
                String loai = ct.getLoaiHangMuc();

                if (rong(tenHangMuc)) {
                    throw new SQLException("Tên hạng mục bảo hành không được để trống.");
                }
                if (thoiHan <= 0) {
                    throw new SQLException("Thời hạn bảo hành phải lớn hơn 0.");
                }
                if (ngayHetHan == null) {
                    throw new SQLException("Ngày hết hạn bảo hành không được để trống.");
                }

                String maPT = (ct.getMaPT() != null && !ct.getMaPT().isBlank()) ? ct.getMaPT().trim() : null;

                // Nếu là dịch vụ sửa chữa hoặc chưa có maPT:
                if (ct.laSuaChua()) {
                    for (int i = 1; i <= 99; i++) {
                        String cand = String.format("DV%03d", i);
                        if (!daDungMaPT.contains(cand)) {
                            try (PreparedStatement psDV = c.prepareStatement("IF NOT EXISTS (SELECT 1 FROM dbo.PhuTung WHERE maPT=?) INSERT INTO dbo.PhuTung(maPT, tenPT, donViTinh, donGiaBan) VALUES (?, ?, N'Gói', 0)")) {
                                psDV.setString(1, cand);
                                psDV.setString(2, cand);
                                psDV.setString(3, tenHangMuc);
                                psDV.executeUpdate();
                            }
                            maPT = cand;
                            break;
                        }
                    }
                }

                if (maPT == null || daDungMaPT.contains(maPT)) {
                    try (PreparedStatement psPT = c.prepareStatement("SELECT TOP 1 maPT FROM PhuTung WHERE tenPT = ?")) {
                        psPT.setString(1, tenHangMuc);
                        try (ResultSet rsPT = psPT.executeQuery()) {
                            if (rsPT.next()) {
                                String found = rsPT.getString("maPT");
                                if (!daDungMaPT.contains(found)) maPT = found;
                            }
                        }
                    }
                }

                if (maPT == null || daDungMaPT.contains(maPT)) {
                    try (PreparedStatement psPT = c.prepareStatement("SELECT TOP 1 maPT FROM PhuTung WHERE ? LIKE '%' + tenPT + '%' OR tenPT LIKE '%' + ? + '%'")) {
                        psPT.setString(1, tenHangMuc);
                        psPT.setString(2, tenHangMuc);
                        try (ResultSet rsPT = psPT.executeQuery()) {
                            if (rsPT.next()) {
                                String found = rsPT.getString("maPT");
                                if (!daDungMaPT.contains(found)) maPT = found;
                            }
                        }
                    }
                }

                if (maPT == null || daDungMaPT.contains(maPT)) {
                    String prefix = ct.laSuaChua() ? "DV" : "BHPT";
                    for (int i = 1; i <= 99; i++) {
                        String cand = String.format("%s%03d", prefix, i);
                        if (!daDungMaPT.contains(cand)) {
                            try (PreparedStatement psAuto = c.prepareStatement(
                                    "IF NOT EXISTS (SELECT 1 FROM dbo.PhuTung WHERE maPT=?) " +
                                    "INSERT INTO dbo.PhuTung(maPT, tenPT, donViTinh, donGiaBan) VALUES (?, ?, N'Gói', 0)")) {
                                psAuto.setString(1, cand);
                                psAuto.setString(2, cand);
                                psAuto.setString(3, tenHangMuc.length() > 150 ? tenHangMuc.substring(0, 150) : tenHangMuc);
                                psAuto.executeUpdate();
                            }
                            maPT = cand;
                            break;
                        }
                    }
                }

                if (maPT == null || daDungMaPT.contains(maPT)) {
                    throw new SQLException("Hạng mục [" + tenHangMuc + "] chưa có mã phụ tùng/dịch vụ hợp lệ hoặc bị trùng trên phiếu bảo hành.");
                }
                daDungMaPT.add(maPT);

                ps.setString(1, maPBH);
                ps.setString(2, maPT);
                ps.setString(3, tenHangMuc);
                ps.setInt(4, thoiHan);
                ps.setDate(5, ngayHetHan);
                ps.setString(6, dieuKien);
                ps.setString(7, ghiChuCT);

                if (coCotLoai) {
                    ps.setString(8, loai);
                }

                ps.addBatch();
            }

            ps.executeBatch();
        }
    }

    // Hủy transaction, không để lỗi rollback che mất lỗi gốc
    private void huyGiaoDich(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ex) {
            System.err.println("Rollback thất bại: " + ex.getMessage());
        }
    }

    // =========================================================
    // 8. LẤY THÔNG TIN PHIẾU ĐỂ IN & XEM CHI TIẾT
    // =========================================================
    public ThongTinIn layThongTinIn(String maPBH) throws SQLException {

        String sql = "SELECT b.maPBH, b.maHoaDon AS maHD, b.maNV, nv.hoTen AS tenNhanVien, "
                + "b.ngayLap, b.ngayBD AS ngayBatDau, b.trangThaiBH AS trangThai, b.ghiChu, pt.bienSoXe, "
                + "h.maKH, k.hoTen AS tenKhachHang, "
                + "ROUND((ISNULL(h.tienDichVu,0) + ISNULL(h.tienPhuTung,0)) * (1.0 - ISNULL(h.giamGia,0) / 100.0), 0) AS tongTien "
                + "FROM dbo.PhieuBaoHanh b JOIN dbo.PhuongTien pt ON pt.soVIN = b.soVIN "
                + "JOIN dbo.HoaDon h ON h.maHD = b.maHoaDon "
                + "LEFT JOIN dbo.NhanVien nv ON nv.maNV = b.maNV "
                + "LEFT JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "WHERE b.maPBH = ?";

        String sqlCT = "SELECT maPT, tenHangMuc, thoiHanBaoHanh, ngayHetHan, "
                + "dieuKienBaoHanh, ghiChu, "
                + "COALESCE(loaiHangMuc, N'Phụ tùng / Linh kiện') AS loaiHangMuc "
                + "FROM dbo.ChiTietPhieuBaoHanh "
                + "WHERE maPBH = ? "
                + "ORDER BY loaiHangMuc DESC, maPT ASC";

        Connection c = getConnection();
        ThongTinIn t = new ThongTinIn();

        // Thông tin chung của phiếu
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maPBH);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException("Không tìm thấy phiếu " + maPBH);
                }

                t.maPBH = rs.getString("maPBH");
                t.maHD = rs.getString("maHD");
                t.maNV = rs.getString("maNV");
                t.tenNhanVien = rs.getString("tenNhanVien");

                t.ngayLap = rs.getDate("ngayLap");
                t.ngayBatDau = rs.getDate("ngayBatDau");

                t.trangThai = hienThiTrangThai(rs.getString("trangThai"));
                t.ghiChu = rs.getString("ghiChu");

                t.maKH = rs.getString("maKH");
                t.tenKhachHang = rs.getString("tenKhachHang");
                t.bienSoXe = rs.getString("bienSoXe");
                t.tongTien = String.format("%,d đ", rs.getLong("tongTien"));
            }
        }

        // Các hạng mục bảo hành
        try (PreparedStatement ps = c.prepareStatement(sqlCT)) {
            ps.setString(1, maPBH);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    ChiTiet ct = new ChiTiet();

                    ct.maPT = rs.getString("maPT");
                    ct.tenHangMuc = rs.getString("tenHangMuc");
                    ct.thoiHan = rs.getInt("thoiHanBaoHanh");
                    ct.ngayHetHan = rs.getDate("ngayHetHan");
                    ct.dieuKien = rs.getString("dieuKienBaoHanh");
                    ct.ghiChu = rs.getString("ghiChu");
                    ct.loaiHangMuc = rs.getString("loaiHangMuc");
                    if (ct.loaiHangMuc == null || ct.loaiHangMuc.isBlank()) {
                        ct.loaiHangMuc = ChiTietPhieuBaoHanh.tuDongNhanDienLoai(ct.tenHangMuc, ct.dieuKien);
                    }

                    t.chiTiet.add(ct);
                }
            }
        }

        return t;
    }

    // =========================================================
    // 9. LẤY GỢI Ý TOÀN BỘ CÁC MỤC SỬA CHỮA & PHỤ TÙNG TỪ HÓA ĐƠN
    // =========================================================
    public List<ChiTietPhieuBaoHanh> layGoiYHangMucTuHoaDon(String maHD) {
        List<ChiTietPhieuBaoHanh> list = new ArrayList<>();
        if (maHD == null || maHD.trim().isEmpty()) return list;
        try {
            Connection c = getConnection();

            // 1. LẤY CÁC HẠNG MỤC DỊCH VỤ SỬA CHỮA
            // 1.1 ChiTietDichVuHoaDon
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT stt, tenDichVu, donGia FROM ChiTietDichVuHoaDon WHERE maHD = ? ORDER BY stt")) {
                ps.setString(1, maHD);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String ten = rs.getString("tenDichVu");
                        if (ten != null && !ten.isBlank()) {
                            ChiTietPhieuBaoHanh ct = new ChiTietPhieuBaoHanh();
                            ct.setLoaiHangMuc(ChiTietPhieuBaoHanh.LOAI_SUA_CHUA);
                            ct.setTenHangMuc(ten.trim());
                            ct.setThoiHanBaoHanh(3);
                            ct.setDieuKienBaoHanh("Bảo hành chất lượng tay nghề, kỹ thuật thi công & căn chỉnh tại xưởng The T4 (không do va chạm/ngoại lực)");
                            ct.setGhiChu("Dịch vụ theo HĐ " + maHD);
                            list.add(ct);
                        }
                    }
                }
            }

            // 1.2 Nếu ChiTietDichVuHoaDon chưa có, tìm từ ChiTietCongViecSuaChua theo soPhieuSC trước
            if (list.isEmpty()) {
                String sqlPSC = "SELECT cv.noiDungCongViec FROM ChiTietCongViecSuaChua cv " +
                        "WHERE cv.maPSC IN (" +
                        "  SELECT sc.maPSC FROM PhieuSuaChua sc " +
                        "  JOIN HoaDon h ON (h.soPhieuSC = sc.maPSC OR (h.soPhieuSC IS NULL AND (h.ghiChu LIKE '%' + sc.maPSC + '%' OR sc.maKH = h.maKH))) " +
                        "  WHERE h.maHD = ?" +
                        ") ORDER BY cv.stt";
                try (PreparedStatement ps = c.prepareStatement(sqlPSC)) {
                    ps.setString(1, maHD);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String ten = rs.getString("noiDungCongViec");
                            if (ten != null && !ten.isBlank()) {
                                ChiTietPhieuBaoHanh ct = new ChiTietPhieuBaoHanh();
                                ct.setLoaiHangMuc(ChiTietPhieuBaoHanh.LOAI_SUA_CHUA);
                                ct.setTenHangMuc(ten.trim());
                                ct.setThoiHanBaoHanh(3);
                                ct.setDieuKienBaoHanh("Bảo hành chất lượng tay nghề, kỹ thuật thi công & căn chỉnh tại xưởng The T4 (không do va chạm/ngoại lực)");
                                ct.setGhiChu("Dịch vụ theo lệnh sửa chữa liên kết");
                                list.add(ct);
                            }
                        }
                    }
                }
            }

            // 2. LẤY CÁC HẠNG MỤC PHỤ TÙNG & LINH KIỆN
            // 2.1 ChiTietHoaDon
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT ct.maPT, ct.tenPhuTung, ct.donGia, pt.donViTinh FROM ChiTietHoaDon ct " +
                    "LEFT JOIN PhuTung pt ON ct.maPT = pt.maPT WHERE ct.maHD = ? ORDER BY ct.maPT")) {
                ps.setString(1, maHD);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String maPT = rs.getString("maPT");
                        String tenPT = rs.getString("tenPhuTung");
                        if (tenPT != null && !tenPT.isBlank()) {
                            ChiTietPhieuBaoHanh ct = new ChiTietPhieuBaoHanh();
                            ct.setLoaiHangMuc(ChiTietPhieuBaoHanh.LOAI_PHU_TUNG);
                            ct.setMaPT(maPT);
                            ct.setTenHangMuc(tenPT.trim());
                            ct.setThoiHanBaoHanh(6);
                            ct.setDieuKienBaoHanh("Bảo hành lỗi kỹ thuật vật tư / phụ tùng chính hãng từ nhà sản xuất (còn nguyên tem niêm phong)");
                            ct.setGhiChu("Linh kiện thay mới theo HĐ " + maHD);
                            list.add(ct);
                        }
                    }
                }
            }

            // 2.2 Nếu ChiTietHoaDon chưa có, tìm từ ChiTietSuaChua theo soPhieuSC trước
            boolean coPhuTung = list.stream().anyMatch(ChiTietPhieuBaoHanh::laPhuTung);
            if (!coPhuTung) {
                String sqlPTSuaChua = "SELECT ct.maPT, ct.tenPhuTung, ct.noiDungSC FROM ChiTietSuaChua ct " +
                        "WHERE ct.maPSC IN (" +
                        "  SELECT sc.maPSC FROM PhieuSuaChua sc " +
                        "  JOIN HoaDon h ON (h.soPhieuSC = sc.maPSC OR (h.soPhieuSC IS NULL AND (h.ghiChu LIKE '%' + sc.maPSC + '%' OR sc.maKH = h.maKH))) " +
                        "  WHERE h.maHD = ?" +
                        ")";
                try (PreparedStatement ps = c.prepareStatement(sqlPTSuaChua)) {
                    ps.setString(1, maHD);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String maPT = rs.getString("maPT");
                            String tenPT = rs.getString("tenPhuTung");
                            if (tenPT != null && !tenPT.isBlank()) {
                                ChiTietPhieuBaoHanh ct = new ChiTietPhieuBaoHanh();
                                ct.setLoaiHangMuc(ChiTietPhieuBaoHanh.LOAI_PHU_TUNG);
                                ct.setMaPT(maPT);
                                ct.setTenHangMuc(tenPT.trim());
                                ct.setThoiHanBaoHanh(6);
                                ct.setDieuKienBaoHanh("Bảo hành lỗi kỹ thuật vật tư / phụ tùng chính hãng từ nhà sản xuất (còn nguyên tem niêm phong)");
                                ct.setGhiChu("Linh kiện theo lệnh sửa chữa liên kết");
                                list.add(ct);
                            }
                        }
                    }
                }
            }

        } catch (SQLException ex) {
            System.err.println("Lỗi layGoiYHangMucTuHoaDon: " + ex.getMessage());
        }
        return list;
    }

    // =========================================================
    // 10. LẤY CHI TIẾT CỦA MỘT PHIẾU BẢO HÀNH ĐÃ LƯU
    // =========================================================
    public List<ChiTietPhieuBaoHanh> layChiTietPhieuBaoHanh(String maPBH) {
        List<ChiTietPhieuBaoHanh> list = new ArrayList<>();
        if (maPBH == null || maPBH.trim().isEmpty()) return list;
        try {
            Connection c = getConnection();
            String sql = "SELECT maPBH, maPT, tenHangMuc, thoiHanBaoHanh, ngayHetHan, dieuKienBaoHanh, ghiChu, " +
                    "COALESCE(loaiHangMuc, N'Phụ tùng / Linh kiện') AS loaiHangMuc " +
                    "FROM dbo.ChiTietPhieuBaoHanh WHERE maPBH = ? ORDER BY loaiHangMuc DESC, maPT ASC";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, maPBH);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String loai = rs.getString("loaiHangMuc");
                        String ten = rs.getString("tenHangMuc");
                        Date dHet = rs.getDate("ngayHetHan");
                        LocalDate ngayHet = dHet != null ? dHet.toLocalDate() : null;
                        ChiTietPhieuBaoHanh ct = new ChiTietPhieuBaoHanh(
                                rs.getString("maPBH"),
                                rs.getString("maPT"),
                                loai,
                                ten,
                                rs.getInt("thoiHanBaoHanh"),
                                ngayHet,
                                rs.getString("dieuKienBaoHanh"),
                                rs.getString("ghiChu")
                        );
                        list.add(ct);
                    }
                }
            }
        } catch (SQLException ex) {
            System.err.println("Lỗi layChiTietPhieuBaoHanh: " + ex.getMessage());
        }
        return list;
    }

    // =========================================================
    // 9. LẤY DANH SÁCH PHIẾU BẢO HÀNH ĐÃ LẬP
    // =========================================================
    public List<Object[]> layDanhSachPhieu() throws SQLException {

        String sql = "SELECT b.maPBH, b.maHoaDon AS maHD, b.maNV, b.ngayLap, b.ngayBD AS ngayBatDau, "
                + "b.trangThaiBH AS trangThai, pt.bienSoXe, k.hoTen AS tenKhachHang "
                + "FROM dbo.PhieuBaoHanh b JOIN dbo.PhuongTien pt ON pt.soVIN = b.soVIN "
                + "JOIN dbo.HoaDon h ON h.maHD = b.maHoaDon "
                + "LEFT JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "ORDER BY b.ngayLap DESC, b.maPBH DESC";

        List<Object[]> ds = new ArrayList<>();
        Connection c = getConnection();

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                ds.add(new Object[]{
                        rs.getString("maPBH"),
                        rs.getString("maHD"),
                        rs.getString("maNV"),
                        rs.getDate("ngayLap"),
                        rs.getDate("ngayBatDau"),
                        hienThiTrangThai(rs.getString("trangThai")),
                        rs.getString("bienSoXe"),
                        rs.getString("tenKhachHang")
                });
            }
        }

        return ds;
    }
    public ArrayList<PhieuBaoHanh> layTatCa() {
        ArrayList<PhieuBaoHanh> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return ds;

        String sql = "SELECT "
                + "bh.maPBH, bh.maHoaDon, bh.ngayLap, bh.ngayBD, bh.ngayKT, bh.trangThaiBH, bh.ghiChu, "
                + "COALESCE(bh.maKH, h.maKH, pt.maKH) AS maKH, "
                + "COALESCE(k.hoTen, N'Chưa rõ') AS tenKhachHang, "
                + "COALESCE(k.soDT, N'') AS soDienThoai, "
                + "COALESCE(pt.bienSoXe, N'') AS bienSoXe, "
                + "bh.soVIN, bh.maNV, "
                + "COALESCE(nv.hoTen, N'') AS tenNhanVien, "
                + "COALESCE(sc.dsSuaChua, N'') AS dsSuaChua, "
                + "COALESCE(ptg.dsPhuTung, N'') AS dsPhuTung, "
                + "COALESCE(hm.tatCaHangMuc, bh.ghiChu, N'') AS noiDungTong "
                + "FROM PhieuBaoHanh bh "
                + "LEFT JOIN HoaDon h ON h.maHD = bh.maHoaDon "
                + "LEFT JOIN PhuongTien pt ON pt.soVIN = bh.soVIN "
                + "LEFT JOIN KhachHang k ON k.maKH = COALESCE(bh.maKH, h.maKH, pt.maKH) "
                + "LEFT JOIN NhanVien nv ON nv.maNV = bh.maNV "
                + "OUTER APPLY ( "
                + "    SELECT STRING_AGG(CAST(tenHangMuc AS nvarchar(max)), N'; ') AS dsSuaChua "
                + "    FROM ChiTietPhieuBaoHanh "
                + "    WHERE maPBH = bh.maPBH AND (loaiHangMuc LIKE N'%sửa chữa%' OR loaiHangMuc LIKE N'%dịch vụ%') "
                + ") sc "
                + "OUTER APPLY ( "
                + "    SELECT STRING_AGG(CAST(tenHangMuc AS nvarchar(max)), N'; ') AS dsPhuTung "
                + "    FROM ChiTietPhieuBaoHanh "
                + "    WHERE maPBH = bh.maPBH AND (loaiHangMuc NOT LIKE N'%sửa chữa%' AND loaiHangMuc NOT LIKE N'%dịch vụ%' OR loaiHangMuc IS NULL) "
                + ") ptg "
                + "OUTER APPLY ( "
                + "    SELECT STRING_AGG(CAST(COALESCE(tenHangMuc, ghiChu) AS nvarchar(max)), N'; ') AS tatCaHangMuc "
                + "    FROM ChiTietPhieuBaoHanh "
                + "    WHERE maPBH = bh.maPBH "
                + ") hm "
                + "ORDER BY bh.ngayLap DESC, bh.maPBH DESC";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String maPBH = rs.getString("maPBH");
                String maHD = rs.getString("maHoaDon");
                String bienSoXe = rs.getString("bienSoXe");
                String tenKH = rs.getString("tenKhachHang");
                String soDT = rs.getString("soDienThoai");
                String tenNV = rs.getString("tenNhanVien");
                String trangThai = hienThiTrangThai(rs.getString("trangThaiBH"));

                Date dLap = rs.getDate("ngayLap");
                Date dBD = rs.getDate("ngayBD");
                Date dKT = rs.getDate("ngayKT");
                LocalDate ngayLap = dLap != null ? dLap.toLocalDate() : (dBD != null ? dBD.toLocalDate() : null);
                LocalDate ngayBD = dBD != null ? dBD.toLocalDate() : null;
                LocalDate ngayKT = dKT != null ? dKT.toLocalDate() : null;
                if (ngayKT != null && ngayKT.isBefore(LocalDate.now()) && "Còn hạn".equalsIgnoreCase(trangThai)) {
                    trangThai = "Hết hạn";
                }

                String dsSuaChua = rs.getString("dsSuaChua");
                String dsPhuTung = rs.getString("dsPhuTung");
                String noiDungTong = rs.getString("noiDungTong");

                PhieuBaoHanh p = new PhieuBaoHanh(
                        maPBH,
                        maHD,
                        bienSoXe,
                        tenKH,
                        soDT,
                        tenNV,
                        ngayLap,
                        ngayBD,
                        ngayKT,
                        trangThai,
                        dsSuaChua,
                        dsPhuTung,
                        noiDungTong
                );
                ds.add(p);
            }
        } catch (SQLException e) {
            System.err.println("Lỗi PhieuBaoHanh_DAO.layTatCa: " + e.getMessage());
        }
        return ds;
    }

    public ArrayList<PhieuBaoHanh> traCuu(String tuKhoa, int tieuChi, String tinhTrang, String loaiBaoHanh) {
        return traCuuTuDanhSach(layTatCa(), tuKhoa, tieuChi, tinhTrang, loaiBaoHanh);
    }

    public ArrayList<PhieuBaoHanh> traCuuTuDanhSach(List<PhieuBaoHanh> source, String tuKhoa, int tieuChi, String tinhTrang, String loaiBaoHanh) {
        String q = tuKhoa == null ? "" : tuKhoa.trim().toLowerCase();
        String qNorm = q.replaceAll("[\\s\\-\\.]", "");

        ArrayList<PhieuBaoHanh> result = new ArrayList<>();
        if (source == null) return result;

        for (PhieuBaoHanh p : source) {
            // 1. So khớp trạng thái
            boolean matchStatus = tinhTrang == null || tinhTrang.isBlank() || "TAT_CA".equalsIgnoreCase(tinhTrang)
                    || tinhTrang.equalsIgnoreCase(p.getTinhTrang());
            if (!matchStatus) continue;

            // 2. So khớp loại hạng mục bảo hành (Tất cả / Sửa chữa / Phụ tùng)
            if (loaiBaoHanh != null && !loaiBaoHanh.isBlank() && !"TAT_CA".equalsIgnoreCase(loaiBaoHanh)) {
                if (loaiBaoHanh.contains("sửa chữa") || loaiBaoHanh.contains("dịch vụ")) {
                    if (!p.coSuaChua()) continue;
                } else if (loaiBaoHanh.contains("phụ tùng") || loaiBaoHanh.contains("linh kiện")) {
                    if (!p.coPhuTung()) continue;
                }
            }

            // 3. So khớp từ khóa theo tiêu chí
            if (q.isEmpty()) {
                result.add(p);
                continue;
            }

            boolean matchText = false;
            String bs = safe(p.getBienSo());
            String bsNorm = bs.toLowerCase().replaceAll("[\\s\\-\\.]", "");
            String maPBH = safe(p.getSoPhieu()).toLowerCase();
            String maHD = safe(p.getMaHoaDon()).toLowerCase();
            String tenKH = safe(p.getTenKhachHang()).toLowerCase();
            String sdt = safe(p.getSoDienThoai()).toLowerCase();
            String sc = safe(p.getNoiDungSuaChua()).toLowerCase();
            String pt = safe(p.getNoiDungPhuTung()).toLowerCase();
            String tong = safe(p.getNoiDung()).toLowerCase();

            switch (tieuChi) {
                case 1 -> { // Số phiếu bảo hành
                    matchText = maPBH.contains(q) || maPBH.replaceAll("[^0-9]", "").contains(q);
                }
                case 2 -> { // Mã hóa đơn
                    matchText = maHD.contains(q) || maHD.replaceAll("[^0-9]", "").contains(q);
                }
                case 3 -> { // Biển số xe
                    matchText = bs.toLowerCase().contains(q) || bsNorm.contains(qNorm);
                }
                case 4 -> { // Khách hàng (Tên / SĐT)
                    matchText = tenKH.contains(q) || sdt.contains(q);
                }
                case 5 -> { // Dịch vụ sửa chữa
                    matchText = sc.contains(q);
                }
                case 6 -> { // Phụ tùng / Linh kiện
                    matchText = pt.contains(q);
                }
                default -> { // Tất cả tiêu chí (Tự động nhận diện)
                    matchText = maPBH.contains(q)
                            || maHD.contains(q)
                            || bs.toLowerCase().contains(q)
                            || bsNorm.contains(qNorm)
                            || tenKH.contains(q)
                            || sdt.contains(q)
                            || sc.contains(q)
                            || pt.contains(q)
                            || tong.contains(q)
                            || safe(p.getTinhTrang()).toLowerCase().contains(q)
                            || safe(p.getNguoiLap()).toLowerCase().contains(q);
                }
            }

            if (matchText) {
                result.add(p);
            }
        }
        return result;
    }

    public ArrayList<PhieuBaoHanh> traCuu(String tuKhoa, int tieuChi, String tinhTrang) {
        return traCuu(tuKhoa, tieuChi, tinhTrang, "TAT_CA");
    }

    public boolean them(PhieuBaoHanh pbh) {
        if (pbh == null) return false;
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return false;
        String lookup = "SELECT soVIN, maKH FROM PhuongTien WHERE bienSoXe = ?";
        try {
            String vin, maKH;
            try (PreparedStatement ps = con.prepareStatement(lookup)) {
                ps.setString(1, pbh.getBienSo());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return false;
                    vin = rs.getString("soVIN"); maKH = rs.getString("maKH");
                }
            }
            con.setAutoCommit(false);
            String status = toDatabaseStatus(pbh.getTinhTrang());
            String insert = "INSERT INTO PhieuBaoHanh (maPBH, ngayBD, ngayKT, trangThaiBH, maKH, soVIN, maHoaDon) " +
                    "VALUES (?, ?, ?, ?, ?, ?, NULL)";
            try (PreparedStatement ps = con.prepareStatement(insert)) {
                ps.setString(1, pbh.getSoPhieu());
                ps.setDate(2, pbh.getNgayBD() != null ? Date.valueOf(pbh.getNgayBD()) : null);
                ps.setDate(3, pbh.getNgayKT() != null ? Date.valueOf(pbh.getNgayKT()) : null);
                ps.setString(4, status); ps.setString(5, maKH); ps.setString(6, vin); ps.executeUpdate();
            }
            themChiTietMacDinh(con, pbh);
            con.commit();
            return true;
        } catch (SQLException e) {
            rollback(con); System.err.println("Lỗi PhieuBaoHanh_DAO.them: " + e.getMessage()); return false;
        } finally { autoCommit(con); }
    }

    public boolean capNhat(PhieuBaoHanh pbh) {
        if (pbh == null) return false;
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return false;
        String sql = "UPDATE bh SET ngayBD = ?, ngayKT = ?, " +
                "trangThaiBH = ?, soVIN = pt.soVIN, maKH = pt.maKH FROM PhieuBaoHanh bh " +
                "JOIN PhuongTien pt ON pt.bienSoXe = ? WHERE bh.maPBH = ?";
        try {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setDate(1, pbh.getNgayBD() != null ? Date.valueOf(pbh.getNgayBD()) : null);
                ps.setDate(2, pbh.getNgayKT() != null ? Date.valueOf(pbh.getNgayKT()) : null);
                ps.setString(3, toDatabaseStatus(pbh.getTinhTrang())); ps.setString(4, pbh.getBienSo()); ps.setString(5, pbh.getSoPhieu());
                if (ps.executeUpdate() == 0) { con.rollback(); return false; }
            }
            try (PreparedStatement ps = con.prepareStatement("UPDATE ChiTietPhieuBaoHanh SET tenHangMuc = ? WHERE maPBH = ?")) {
                ps.setString(1, pbh.getNoiDung()); ps.setString(2, pbh.getSoPhieu());
                if (ps.executeUpdate() == 0) themChiTietMacDinh(con, pbh);
            }
            con.commit(); return true;
        } catch (SQLException e) {
            rollback(con); System.err.println("Lỗi PhieuBaoHanh_DAO.capNhat: " + e.getMessage()); return false;
        } finally { autoCommit(con); }
    }

    public boolean xoa(String soPhieu) {
        if (soPhieu == null || soPhieu.isBlank()) return false;
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return false;
        try {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM ChiTietPhieuBaoHanh WHERE maPBH = ?")) {
                ps.setString(1, soPhieu); ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM PhieuBaoHanh WHERE maPBH = ?")) {
                ps.setString(1, soPhieu); if (ps.executeUpdate() == 0) { con.rollback(); return false; }
            }
            con.commit(); return true;
        } catch (SQLException e) {
            rollback(con); System.err.println("Lỗi PhieuBaoHanh_DAO.xoa: " + e.getMessage()); return false;
        } finally { autoCommit(con); }
    }

    private void themChiTietMacDinh(Connection con, PhieuBaoHanh pbh) throws SQLException {
        String sql = "INSERT INTO ChiTietPhieuBaoHanh (maPBH, maPT, tenHangMuc, thoiHanBaoHanh, ngayHetHan, dieuKienBaoHanh, ghiChu) " +
                "VALUES (?, ?, ?, 6, DATEADD(month, 6, ?), N'B\u1EA3o h\u00E0nh ch\u00EDnh h\u00E3ng', N'Theo phi\u1EBFu s\u1EEDa ch\u1EEFa')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, pbh.getSoPhieu()); ps.setString(2, "PT001");
            ps.setString(3, pbh.getNoiDung() == null || pbh.getNoiDung().isBlank() ? "B\u1EA3o h\u00E0nh linh ki\u1EC7n xe" : pbh.getNoiDung());
            ps.setDate(4, pbh.getNgayBD() != null ? Date.valueOf(pbh.getNgayBD()) : null);
            ps.executeUpdate();
        }
    }

    private String toDatabaseStatus(String status) {
        if ("Tạm ngưng".equalsIgnoreCase(status)) return "TAM_NGUNG";
        if ("Đã hủy".equalsIgnoreCase(status)) return "DA_HUY";
        if ("Hết hạn".equalsIgnoreCase(status)) return "HET_HAN";
        if ("Đang xử lý".equalsIgnoreCase(status)) return "DANG_XU_LY";
        return "CON_HAN";
    }
    private String hienThiTrangThai(String status) {
        if (status == null) return "";
        return switch (status) {
            case "CON_HAN" -> "Còn hạn";
            case "HET_HAN" -> "Hết hạn";
            case "DANG_XU_LY" -> "Đang xử lý";
            case "TAM_NGUNG" -> "Tạm ngưng";
            case "DA_HUY" -> "Đã hủy";
            default -> status;
        };
    }

    private String safe(String value) { return value == null ? "" : value; }
    private void rollback(Connection con) { if (con != null) try { con.rollback(); } catch (SQLException ignored) { } }
    private void autoCommit(Connection con) { if (con != null) try { con.setAutoCommit(true); } catch (SQLException ignored) { } }
}
