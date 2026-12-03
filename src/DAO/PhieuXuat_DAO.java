package DAO;

import ConnectDB.ConnectDB;

import javax.swing.table.DefaultTableModel;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class PhieuXuat_DAO {

    private Connection getConnection() {
        return ConnectDB.getInstance().getConnection();
    }

    // =========================================================
    // 1. KIỂM TRA PSC ĐÃ XUẤT ĐỦ PHỤ TÙNG HAY CHƯA
    // =========================================================
    public boolean daXuatKhoChoPSC(String maPSC) throws SQLException {
        if (maPSC == null || maPSC.isBlank()) return false;
        String sqlCheckPSC = "SELECT COUNT(*) FROM PhieuSuaChua WHERE maPSC = ?";
        String sqlCountAll = "SELECT COUNT(*) FROM ChiTietSuaChua WHERE maPSC = ?";
        String sqlCountIncomplete = """
            SELECT COUNT(*)
            FROM ChiTietSuaChua ct
            LEFT JOIN (
                SELECT px.maPSC, cx.maPT, SUM(cx.soLuongXuat) AS daXuat
                FROM PhieuXuatKho px
                JOIN ChiTietPhieuXuatKho cx ON px.maPhieuXuat = cx.maPhieuXuat
                WHERE px.trangThai NOT IN ('DA_HUY', N'Đã hủy')
                GROUP BY px.maPSC, cx.maPT
            ) x ON x.maPSC = ct.maPSC AND x.maPT = ct.maPT
            WHERE ct.maPSC = ? AND (x.daXuat IS NULL OR x.daXuat < ct.soLuong)
        """;
        Connection con = getConnection();
        if (con == null) return false;
        // 1. Kiểm tra phiếu sửa chữa có tồn tại trong CSDL hay chưa
        try (PreparedStatement psCheck = con.prepareStatement(sqlCheckPSC)) {
            psCheck.setString(1, maPSC.trim());
            try (ResultSet rsCheck = psCheck.executeQuery()) {
                if (!rsCheck.next() || rsCheck.getInt(1) == 0) return false;
            }
        }
        // 2. Nếu phiếu sửa chữa không có phụ tùng nào cần xuất -> coi như hoàn tất phụ tùng
        try (PreparedStatement psAll = con.prepareStatement(sqlCountAll)) {
            psAll.setString(1, maPSC.trim());
            try (ResultSet rsAll = psAll.executeQuery()) {
                if (rsAll.next() && rsAll.getInt(1) == 0) return true;
            }
        }
        // 3. Nếu có phụ tùng, kiểm tra xem có mục nào chưa xuất đủ số lượng không
        try (PreparedStatement psInc = con.prepareStatement(sqlCountIncomplete)) {
            psInc.setString(1, maPSC.trim());
            try (ResultSet rsInc = psInc.executeQuery()) {
                if (rsInc.next()) {
                    return rsInc.getInt(1) == 0;
                }
            }
        }
        return false;
    }

    /** Lấy bản đồ số lượng đã xuất thực tế theo từng mã phụ tùng của một phiếu sửa chữa. */
    public java.util.Map<String, Integer> laySoLuongDaXuatTheoPSC(String maPSC) throws SQLException {
        java.util.Map<String, Integer> map = new java.util.HashMap<>();
        if (maPSC == null || maPSC.isBlank()) return map;
        Connection con = getConnection();
        if (con == null) return map;
        String sql = "SELECT cpx.maPT, SUM(cpx.soLuongXuat) AS daXuat " +
                "FROM PhieuXuatKho px " +
                "JOIN ChiTietPhieuXuatKho cpx ON px.maPhieuXuat = cpx.maPhieuXuat " +
                "WHERE px.maPSC = ? AND px.trangThai NOT IN ('DA_HUY', N'Đã hủy') " +
                "GROUP BY cpx.maPT";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maPSC.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("maPT"), rs.getInt("daXuat"));
                }
            }
        }
        return map;
    }

    @Deprecated
    public boolean daXuatKhoChoPTN(String maPTN) throws SQLException {
        if (maPTN == null || maPTN.isBlank()) return false;
        Connection con = getConnection();
        if (con == null) return false;
        try (PreparedStatement ps = con.prepareStatement("SELECT TOP 1 maPSC FROM PhieuSuaChua WHERE maPTN = ?")) {
            ps.setString(1, maPTN.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return daXuatKhoChoPSC(rs.getString("maPSC"));
            }
        }
        return false;
    }

    // =========================================================
    // 2. TẠO YÊU CẦU XUẤT KHO TỪ PHIẾU SỬA CHỮA
    // =========================================================
    public String taoPhieuXuat(
            String maPSC,
            String maNV,
            DefaultTableModel model,
            String lyDoXuat) {

        String sqlKiemTra = "SELECT COUNT(*) FROM PhieuSuaChua WHERE maPSC = ?";
        String sqlTaoPhieu =
                "INSERT INTO PhieuXuatKho " +
                        "(maPhieuXuat, maPSC, maNV, ngayXuat, trangThai, lyDoXuat) " +
                        "VALUES (?, ?, ?, GETDATE(), N'Chờ xuất', ?)";
        String sqlChiTiet =
                "INSERT INTO ChiTietPhieuXuatKho " +
                        "(maPhieuXuat, maPT, soLuongYeuCau, soLuongXuat, donGia, tinhTrangXuat) " +
                        "VALUES (?, ?, ?, 0, ?, N'Chờ xuất')";

        String maPX = "PXK" + java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyMMddHHmmssSSS"));

        Connection conn = null;

        try {
            conn = getConnection();
            if (conn == null) return null;
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlKiemTra)) {
                ps.setString(1, maPSC);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) == 0) {
                        throw new SQLException("Không tìm thấy phiếu sửa chữa " + maPSC);
                    }
                }
            }

            // Mỗi phiếu sửa chữa chỉ có một phiếu xuất kho theo UNIQUE(maPSC).
            String sqlDaTonTai = "SELECT COUNT(*) FROM PhieuXuatKho WHERE maPSC = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlDaTonTai)) {
                ps.setString(1, maPSC);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new SQLException("Phiếu sửa chữa này đã có phiếu xuất kho.");
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlTaoPhieu)) {
                ps.setString(1, maPX);
                ps.setString(2, maPSC);
                ps.setString(3, maNV);
                ps.setString(4, lyDoXuat == null || lyDoXuat.isBlank()
                        ? "Xuất vật tư theo phiếu sửa chữa"
                        : lyDoXuat);
                ps.executeUpdate();
            }

            int soDongDaThem = 0;
            try (PreparedStatement ps = conn.prepareStatement(sqlChiTiet)) {
                for (int i = 0; i < model.getRowCount(); i++) {
                    Object chon = model.getValueAt(i, 0);
                    if (!Boolean.TRUE.equals(chon)) continue;

                    String maPT = String.valueOf(model.getValueAt(i, 2));
                    int soLuongYeuCau = Integer.parseInt(String.valueOf(model.getValueAt(i, 6)));
                    long donGia = Long.parseLong(String.valueOf(model.getValueAt(i, 8)).replaceAll("[^0-9]", ""));

                    if (soLuongYeuCau <= 0 || donGia < 0) {
                        throw new SQLException("Số lượng yêu cầu hoặc đơn giá không hợp lệ: " + maPT);
                    }

                    ps.setString(1, maPX);
                    ps.setString(2, maPT);
                    ps.setInt(3, soLuongYeuCau);
                    ps.setLong(4, donGia);
                    ps.addBatch();
                    soDongDaThem++;
                }

                if (soDongDaThem == 0) {
                    throw new SQLException("Bạn chưa chọn phụ tùng nào.");
                }

                ps.executeBatch();
            }

            try (PreparedStatement psUpdatePSC = conn.prepareStatement(
                    "UPDATE PhieuSuaChua SET maPhieuXuat = ? WHERE maPSC = ?")) {
                psUpdatePSC.setString(1, maPX);
                psUpdatePSC.setString(2, maPSC);
                psUpdatePSC.executeUpdate();
            }

            conn.commit();
            return maPX;

        } catch (Exception e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            e.printStackTrace();
            return null;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            }
        }
    }

    // =========================================================
    // 3. LẤY DANH SÁCH PHIẾU XUẤT ĐANG CHỜ
    // =========================================================
    public void layDanhSachPhieuChoXuat(DefaultTableModel model) throws SQLException {
        model.setRowCount(0);
        String sql =
                "SELECT maPhieuXuat, maPSC, ngayXuat, trangThai " +
                        "FROM PhieuXuatKho " +
                        "WHERE trangThai IN (N'Chờ xuất', N'Xuất một phần') " +
                        "ORDER BY ngayXuat DESC";

        try (PreparedStatement ps = getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Timestamp tsXuat = rs.getTimestamp("ngayXuat");
                LocalDateTime ngayXuat = tsXuat != null ? tsXuat.toLocalDateTime() : null;
                model.addRow(new Object[]{
                        rs.getString("maPhieuXuat"),
                        rs.getString("maPSC"),
                        ngayXuat != null ? ngayXuat.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) : "—",
                        rs.getString("trangThai")
                });
            }
        }
    }

    // =========================================================
    // 4. LẤY CHI TIẾT PHỤ TÙNG CỦA PHIẾU XUẤT ĐÃ TẠO
    // =========================================================
    public void layChiTietPhieuXuat(String maPX, DefaultTableModel model) throws SQLException {
        model.setRowCount(0);
        String sql =
                "SELECT ct.maPT, pt.tenPT, " +
                        "ct.soLuongYeuCau, ct.soLuongXuat, " +
                        "ct.donGia, ct.tinhTrangXuat, COALESCE(k.soLuongTon, 0) AS soLuongTon " +
                        "FROM ChiTietPhieuXuatKho ct " +
                        "JOIN PhuTung pt ON pt.maPT = ct.maPT " +
                        "LEFT JOIN Kho k ON k.maPT = pt.maPT " +
                        "WHERE ct.maPhieuXuat = ?";

        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, maPX);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getString("maPT"),
                            rs.getString("tenPT"),
                            rs.getInt("soLuongYeuCau"),
                            rs.getInt("soLuongXuat"),
                            rs.getBigDecimal("donGia"),
                            rs.getString("tinhTrangXuat"),
                            rs.getInt("soLuongTon")
                    });
                }
            }
        }
    }

    // =========================================================
    // 5. NẠP PHỤ TÙNG THEO PSC CHO GIAO DIỆN XUẤT KHO
    // Tính đúng số lượng đã xuất, còn thiếu và số lượng xuất đợt này.
    // =========================================================
    public void layPhuTungTheoPSC(String maPSC, DefaultTableModel model) throws SQLException {
        model.setRowCount(0);
        String sql = """
            SELECT ct.maPT, pt.tenPT, pt.donViTinh,
                   COALESCE(k.soLuongTon, 0) AS soLuongTon,
                   ct.soLuong AS soLuongYeuCau,
                   ISNULL(cx.daXuat, 0) AS soLuongDaXuat,
                   ct.donGia
            FROM ChiTietSuaChua ct
            JOIN PhuTung pt ON pt.maPT = ct.maPT
            LEFT JOIN Kho k ON k.maPT = pt.maPT
            LEFT JOIN (
                SELECT px.maPSC, cpx.maPT, SUM(cpx.soLuongXuat) AS daXuat
                FROM PhieuXuatKho px
                JOIN ChiTietPhieuXuatKho cpx ON px.maPhieuXuat = cpx.maPhieuXuat
                WHERE px.trangThai NOT IN ('DA_HUY', N'Đã hủy')
                GROUP BY px.maPSC, cpx.maPT
            ) cx ON cx.maPSC = ct.maPSC AND cx.maPT = ct.maPT
            WHERE ct.maPSC = ?
            ORDER BY ct.maPT
        """;

        Connection con = getConnection();
        if (con == null) return;
        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, maPSC.trim());

            try (ResultSet rs = ps.executeQuery()) {
                int stt = 1;

                while (rs.next()) {
                    String maPT = rs.getString("maPT");
                    String tenPT = rs.getString("tenPT");
                    String donVi = rs.getString("donViTinh");

                    int tonKho = rs.getInt("soLuongTon");
                    int yeuCau = rs.getInt("soLuongYeuCau");
                    int daXuat = rs.getInt("soLuongDaXuat");
                    long donGia = rs.getBigDecimal("donGia") != null ? rs.getBigDecimal("donGia").longValue() : 0;

                    int conThieu = Math.max(0, yeuCau - daXuat);
                    int slXuatDotNay = Math.min(conThieu, tonKho);

                    String tinhTrang;
                    boolean chon;
                    if (conThieu == 0) {
                        tinhTrang = "Đã xuất đủ (" + daXuat + "/" + yeuCau + ")";
                        chon = false;
                    } else if (daXuat > 0) {
                        tinhTrang = "Đã xuất " + daXuat + ", còn thiếu " + conThieu;
                        chon = (slXuatDotNay > 0);
                    } else {
                        if (tonKho == 0) {
                            tinhTrang = "Không đủ tồn kho";
                        } else if (tonKho < conThieu) {
                            tinhTrang = "Xuất một phần";
                        } else {
                            tinhTrang = "Chờ xuất";
                        }
                        chon = (slXuatDotNay > 0);
                    }

                    model.addRow(new Object[]{
                            chon,
                            stt++,
                            maPT,
                            tenPT,
                            donVi,
                            tonKho,
                            yeuCau,
                            slXuatDotNay,
                            donGia,
                            (long) slXuatDotNay * donGia,
                            tinhTrang
                    });
                }
            }
        }
    }

    // =========================================================
    // 6. XÁC NHẬN XUẤT KHO VÀ TRỪ TỒN KHO CHO PHIẾU CÓ SẴN
    // =========================================================
    public boolean xacNhanXuat(String maPX) {
        String sqlChiTiet =
                "SELECT maPT, soLuongYeuCau, soLuongXuat " +
                        "FROM ChiTietPhieuXuatKho WHERE maPhieuXuat = ?";
        String sqlTruTon =
                "UPDATE Kho SET soLuongTon = soLuongTon - ? " +
                        "WHERE maPT = ? AND soLuongTon >= ?";
        String sqlCapNhatChiTiet =
                "UPDATE ChiTietPhieuXuatKho SET tinhTrangXuat = ? " +
                        "WHERE maPhieuXuat = ? AND maPT = ?";
        String sqlCapNhatPhieu =
                "UPDATE PhieuXuatKho SET trangThai = ? " +
                        "WHERE maPhieuXuat = ?";

        Connection conn = null;

        try {
            conn = getConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);

            String maPSC = null;
            String ttHienTai = null;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT maPSC, trangThai FROM PhieuXuatKho WITH (UPDLOCK, HOLDLOCK) WHERE maPhieuXuat = ?")) {
                ps.setString(1, maPX);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Phiếu xuất kho không tồn tại.");
                    maPSC = rs.getString("maPSC");
                    ttHienTai = rs.getString("trangThai");
                }
            }

            if ("Đã xuất".equalsIgnoreCase(ttHienTai) || "DA_XUAT".equalsIgnoreCase(ttHienTai)) {
                throw new SQLException("Phiếu xuất kho đã được xác nhận hoàn tất trước đó.");
            }

            class ChiTiet {
                String maPT;
                int soLuongYeuCau;
                int soLuongXuat;
                ChiTiet(String maPT, int yeuCau, int xuat) {
                    this.maPT = maPT;
                    this.soLuongYeuCau = yeuCau;
                    this.soLuongXuat = xuat;
                }
            }

            java.util.List<ChiTiet> ds = new java.util.ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlChiTiet)) {
                ps.setString(1, maPX);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ds.add(new ChiTiet(
                                rs.getString("maPT"),
                                rs.getInt("soLuongYeuCau"),
                                rs.getInt("soLuongXuat")
                        ));
                    }
                }
            }

            if (ds.isEmpty()) throw new SQLException("Phiếu xuất kho chưa có phụ tùng.");

            boolean coHangDuocXuat = false;
            boolean tatCaDaXuatDu = true;

            for (ChiTiet ct : ds) {
                if (ct.soLuongXuat > 0) {
                    coHangDuocXuat = true;
                    try (PreparedStatement ps = conn.prepareStatement(sqlTruTon)) {
                        ps.setInt(1, ct.soLuongXuat);
                        ps.setString(2, ct.maPT);
                        ps.setInt(3, ct.soLuongXuat);
                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("Phụ tùng " + ct.maPT + " không đủ tồn kho.");
                        }
                    }
                }

                String tinhTrang;
                if (ct.soLuongXuat == 0) {
                    tinhTrang = "Không đủ tồn kho";
                    tatCaDaXuatDu = false;
                } else if (ct.soLuongXuat < ct.soLuongYeuCau) {
                    tinhTrang = "Xuất một phần";
                    tatCaDaXuatDu = false;
                } else {
                    tinhTrang = "Đã xuất";
                }

                try (PreparedStatement ps = conn.prepareStatement(sqlCapNhatChiTiet)) {
                    ps.setString(1, tinhTrang);
                    ps.setString(2, maPX);
                    ps.setString(3, ct.maPT);
                    ps.executeUpdate();
                }
            }

            if (!coHangDuocXuat) {
                throw new SQLException("Chưa có phụ tùng nào được xuất. Vui lòng kiểm tra số lượng.");
            }

            String trangThaiPX = tatCaDaXuatDu ? "Đã xuất" : "Xuất một phần";
            try (PreparedStatement ps = conn.prepareStatement(sqlCapNhatPhieu)) {
                ps.setString(1, trangThaiPX);
                ps.setString(2, maPX);
                ps.executeUpdate();
            }

            if (maPSC != null) {
                String ttPSC = tatCaDaXuatDu ? "DANG_SUA" : "CHO_SUA";
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE PhieuSuaChua SET trangThai = ?, maPhieuXuat = ? WHERE maPSC = ?")) {
                    ps.setString(1, ttPSC);
                    ps.setString(2, maPX);
                    ps.setString(3, maPSC);
                    ps.executeUpdate();
                }
                String ttPTN = tatCaDaXuatDu ? "Đang sửa" : "Chờ phụ tùng";
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE PhieuTiepNhan SET trangThaiXe = ? WHERE maPTN = (SELECT maPTN FROM PhieuSuaChua WHERE maPSC = ?)")) {
                    ps.setString(1, ttPTN);
                    ps.setString(2, maPSC);
                    ps.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            }
        }
    }

    // =========================================================
    // 7. LẤY DANH SÁCH LỆNH SỬA CHỮA ĐANG CHỜ PHỤ TÙNG
    // Nạp cả các phiếu chưa có phiếu xuất và phiếu đã xuất một phần.
    // =========================================================
    public DefaultTableModel layDanhSachPSCChoXuat() throws SQLException {
        String[] columns = {
                "Mã phiếu SC",
                "Mã khách hàng",
                "Số VIN",
                "Biển số xe",
                "Mã nhân viên",
                "Ngày bắt đầu",
                "Ngày dự kiến hoàn thành",
                "Trạng thái"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql = """
            SELECT p.maPSC, p.maKH, p.soVIN, pt.bienSoXe, p.maNV, p.ngayBD,
                   p.ngayHoanThanhDuKien, p.trangThai
            FROM PhieuSuaChua p
            LEFT JOIN PhuongTien pt ON p.soVIN = pt.soVIN
            WHERE (p.trangThai IN ('CHO_SUA', 'DANG_SUA', 'CHO_TIEP_NHAN', 'CHO_PHU_TUNG')
                   OR p.trangThai LIKE N'%sửa%' OR p.trangThai LIKE N'%chờ%' OR p.trangThai LIKE N'%phụ tùng%')
              AND EXISTS (SELECT 1 FROM ChiTietSuaChua ct WHERE ct.maPSC = p.maPSC)
              AND EXISTS (
                  SELECT 1 FROM ChiTietSuaChua ct
                  LEFT JOIN (
                      SELECT px.maPSC, cx.maPT, SUM(cx.soLuongXuat) AS daXuat
                      FROM PhieuXuatKho px
                      JOIN ChiTietPhieuXuatKho cx ON px.maPhieuXuat = cx.maPhieuXuat
                      WHERE px.trangThai NOT IN ('DA_HUY', N'Đã hủy')
                      GROUP BY px.maPSC, cx.maPT
                  ) x ON x.maPSC = ct.maPSC AND x.maPT = ct.maPT
                  WHERE ct.maPSC = p.maPSC AND (x.daXuat IS NULL OR x.daXuat < ct.soLuong)
              )
            ORDER BY p.ngayBD DESC
        """;

        try (PreparedStatement ps = getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Timestamp tsBD = rs.getTimestamp("ngayBD");
                Date dHen = rs.getDate("ngayHoanThanhDuKien");
                LocalDateTime ngayBD = tsBD != null ? tsBD.toLocalDateTime() : null;
                LocalDate ngayHen = dHen != null ? dHen.toLocalDate() : null;
                model.addRow(new Object[]{
                        rs.getString("maPSC"),
                        rs.getString("maKH"),
                        rs.getString("soVIN"),
                        rs.getString("bienSoXe"),
                        rs.getString("maNV"),
                        ngayBD != null ? ngayBD.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) : "—",
                        ngayHen != null ? ngayHen.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "—",
                        rs.getString("trangThai")
                });
            }
        }

        return model;
    }

    // =========================================================
    // 8. TẠO VÀ XÁC NHẬN XUẤT KHO (HỖ TRỢ XUẤT THIẾU & BỔ SUNG)
    // Tự động kiểm tra nếu đã có phiếu xuất kho thì bổ sung vào phiếu cũ,
    // trừ đúng số lượng xuất thêm, không trừ lại số lượng cũ.
    // =========================================================
    public String taoVaXacNhanXuat(
            String maPSC,
            String maNV,
            DefaultTableModel model,
            String lyDoXuat) throws SQLException {

        if (maPSC == null || maPSC.isBlank()) {
            throw new SQLException("Vui lòng chọn phiếu sửa chữa.");
        }
        if (maNV == null || maNV.isBlank()) {
            throw new SQLException("Không xác định được nhân viên xuất kho.");
        }

        Connection conn = getConnection();
        if (conn == null) throw new SQLException("Không kết nối được SQL Server.");
        boolean autoCommitCu = conn.getAutoCommit();

        try {
            conn.setAutoCommit(false);

            String maPX = null;
            boolean daCoPXK = false;

            // Kiểm tra xem phiếu sửa chữa đã có phiếu xuất kho nào chưa
            try (PreparedStatement psCheck = conn.prepareStatement(
                    "SELECT maPhieuXuat, trangThai FROM PhieuXuatKho WITH (UPDLOCK, HOLDLOCK) WHERE maPSC = ?")) {
                psCheck.setString(1, maPSC.trim());
                try (ResultSet rsCheck = psCheck.executeQuery()) {
                    if (rsCheck.next()) {
                        maPX = rsCheck.getString("maPhieuXuat");
                        daCoPXK = true;
                    }
                }
            }

            if (!daCoPXK) {
                // Tạo mới phiếu xuất kho
                maPX = "PXK" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmssSSS"));
                String sqlHeader = "INSERT INTO PhieuXuatKho (maPhieuXuat, maPSC, maNV, ngayXuat, trangThai, lyDoXuat) " +
                        "VALUES (?, ?, ?, GETDATE(), N'Chờ xuất', ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlHeader)) {
                    ps.setString(1, maPX);
                    ps.setString(2, maPSC.trim());
                    ps.setString(3, maNV.trim());
                    ps.setString(4, (lyDoXuat == null || lyDoXuat.isBlank()) ? "Xuất vật tư theo phiếu sửa chữa" : lyDoXuat.trim());
                    ps.executeUpdate();
                }
            }

            String sqlTruTon = "UPDATE Kho SET soLuongTon = soLuongTon - ? WHERE maPT = ? AND soLuongTon >= ?";
            String sqlInsertCT = "INSERT INTO ChiTietPhieuXuatKho (maPhieuXuat, maPT, soLuongYeuCau, soLuongXuat, donGia, tinhTrangXuat) VALUES (?, ?, ?, ?, ?, ?)";
            String sqlUpdateCT = "UPDATE ChiTietPhieuXuatKho SET soLuongXuat = soLuongXuat + ?, tinhTrangXuat = ? WHERE maPhieuXuat = ? AND maPT = ?";

            int soDongDaXuat = 0;

            for (int i = 0; i < model.getRowCount(); i++) {
                if (!Boolean.TRUE.equals(model.getValueAt(i, 0))) continue;

                String maPT = String.valueOf(model.getValueAt(i, 2)).trim();
                String tenPT = String.valueOf(model.getValueAt(i, 3)).trim();
                int slYeuCau = Integer.parseInt(String.valueOf(model.getValueAt(i, 6)).trim());
                int slXuatDotNay = Integer.parseInt(String.valueOf(model.getValueAt(i, 7)).trim());
                String giaText = String.valueOf(model.getValueAt(i, 8)).replaceAll("[^0-9]", "");
                java.math.BigDecimal donGia = new java.math.BigDecimal(giaText.isEmpty() ? "0" : giaText);

                if (maPT.isBlank() || slYeuCau <= 0 || slXuatDotNay <= 0 || donGia.signum() < 0) {
                    continue;
                }

                // 0. Đảm bảo phụ tùng thêm ngoài lệnh trên XuatKho_UI cũng được đồng bộ vào ChiTietSuaChua để thu ngân tính tiền đủ
                try (PreparedStatement psCheckCTSC = conn.prepareStatement(
                        "SELECT soLuong FROM ChiTietSuaChua WHERE maPSC = ? AND maPT = ?")) {
                    psCheckCTSC.setString(1, maPSC.trim());
                    psCheckCTSC.setString(2, maPT);
                    try (ResultSet rsCTSC = psCheckCTSC.executeQuery()) {
                        if (!rsCTSC.next()) {
                            try (PreparedStatement psInsCTSC = conn.prepareStatement(
                                    "INSERT INTO ChiTietSuaChua (maPSC, maPT, noiDungSC, tenPhuTung, soLuong, donGia, trangThai) VALUES (?, ?, N'Bổ sung khi xuất kho', ?, ?, ?, N'CHO_THUC_HIEN')")) {
                                psInsCTSC.setString(1, maPSC.trim());
                                psInsCTSC.setString(2, maPT);
                                psInsCTSC.setString(3, tenPT);
                                psInsCTSC.setInt(4, slYeuCau);
                                psInsCTSC.setBigDecimal(5, donGia);
                                psInsCTSC.executeUpdate();
                            }
                        }
                    }
                }

                // 1. Trừ tồn kho theo số lượng thực xuất đợt này
                try (PreparedStatement psTon = conn.prepareStatement(sqlTruTon)) {
                    psTon.setInt(1, slXuatDotNay);
                    psTon.setString(2, maPT);
                    psTon.setInt(3, slXuatDotNay);
                    if (psTon.executeUpdate() != 1) {
                        throw new SQLException("Phụ tùng " + maPT + " không đủ tồn kho để xuất thêm " + slXuatDotNay + " cái.");
                    }
                }

                // 2. Ghi nhận vào ChiTietPhieuXuatKho
                boolean daCoChiTiet = false;
                int daXuatCu = 0;
                try (PreparedStatement psFindCT = conn.prepareStatement(
                        "SELECT soLuongXuat FROM ChiTietPhieuXuatKho WITH (UPDLOCK, HOLDLOCK) WHERE maPhieuXuat = ? AND maPT = ?")) {
                    psFindCT.setString(1, maPX);
                    psFindCT.setString(2, maPT);
                    try (ResultSet rsFind = psFindCT.executeQuery()) {
                        if (rsFind.next()) {
                            daCoChiTiet = true;
                            daXuatCu = rsFind.getInt("soLuongXuat");
                        }
                    }
                }

                int tongXuatMoi = daXuatCu + slXuatDotNay;
                if (tongXuatMoi > slYeuCau) {
                    throw new SQLException("Tổng xuất phụ tùng " + maPT + " (" + tongXuatMoi + ") vượt quá số lượng yêu cầu (" + slYeuCau + ").");
                }
                String tinhTrang = (tongXuatMoi >= slYeuCau) ? "Đã xuất" : "Xuất một phần";

                if (daCoChiTiet) {
                    try (PreparedStatement psUpCT = conn.prepareStatement(sqlUpdateCT)) {
                        psUpCT.setInt(1, slXuatDotNay);
                        psUpCT.setString(2, tinhTrang);
                        psUpCT.setString(3, maPX);
                        psUpCT.setString(4, maPT);
                        psUpCT.executeUpdate();
                    }
                } else {
                    try (PreparedStatement psInsCT = conn.prepareStatement(sqlInsertCT)) {
                        psInsCT.setString(1, maPX);
                        psInsCT.setString(2, maPT);
                        psInsCT.setInt(3, slYeuCau);
                        psInsCT.setInt(4, slXuatDotNay);
                        psInsCT.setBigDecimal(5, donGia);
                        psInsCT.setString(6, tinhTrang);
                        psInsCT.executeUpdate();
                    }
                }
                soDongDaXuat++;
            }

            if (soDongDaXuat == 0) {
                throw new SQLException("Bạn chưa chọn phụ tùng nào hợp lệ để xuất kho.");
            }

            // 3. Kiểm tra xem toàn bộ các hạng mục phụ tùng yêu cầu đã xuất đủ hay chưa
            boolean tatCaDaDu = true;
            String sqlCheckDu = """
                SELECT COUNT(*)
                FROM ChiTietSuaChua ct
                LEFT JOIN (
                    SELECT px.maPSC, cx.maPT, SUM(cx.soLuongXuat) AS daXuat
                    FROM PhieuXuatKho px
                    JOIN ChiTietPhieuXuatKho cx ON px.maPhieuXuat = cx.maPhieuXuat
                    WHERE px.trangThai NOT IN ('DA_HUY', N'Đã hủy')
                    GROUP BY px.maPSC, cx.maPT
                ) x ON x.maPSC = ct.maPSC AND x.maPT = ct.maPT
                WHERE ct.maPSC = ? AND (x.daXuat IS NULL OR x.daXuat < ct.soLuong)
            """;
            try (PreparedStatement psCheckDu = conn.prepareStatement(sqlCheckDu)) {
                psCheckDu.setString(1, maPSC.trim());
                try (ResultSet rsCheckDu = psCheckDu.executeQuery()) {
                    if (rsCheckDu.next() && rsCheckDu.getInt(1) > 0) {
                        tatCaDaDu = false;
                    }
                }
            }

            String trangThaiPX = tatCaDaDu ? "Đã xuất" : "Xuất một phần";
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE PhieuXuatKho SET trangThai = ? WHERE maPhieuXuat = ?")) {
                ps.setString(1, trangThaiPX);
                ps.setString(2, maPX);
                ps.executeUpdate();
            }

            // Cập nhật trạng thái phiếu sửa chữa: nếu xuất thiếu thì GIỮ Ở TRẠNG THÁI 'CHO_SUA' (Chờ phụ tùng)
            String trangThaiPSC = tatCaDaDu ? "DANG_SUA" : "CHO_SUA";
            try (PreparedStatement psUpdatePSC = conn.prepareStatement(
                    "UPDATE PhieuSuaChua SET maPhieuXuat = ?, trangThai = ? WHERE maPSC = ?")) {
                psUpdatePSC.setString(1, maPX);
                psUpdatePSC.setString(2, trangThaiPSC);
                psUpdatePSC.setString(3, maPSC.trim());
                psUpdatePSC.executeUpdate();
            }

            String ttPTN = tatCaDaDu ? "Đang sửa" : "Chờ phụ tùng";
            try (PreparedStatement psPTN = conn.prepareStatement(
                    "UPDATE PhieuTiepNhan SET trangThaiXe = ? WHERE maPTN = (SELECT maPTN FROM PhieuSuaChua WHERE maPSC = ?)")) {
                psPTN.setString(1, ttPTN);
                psPTN.setString(2, maPSC.trim());
                psPTN.executeUpdate();
            }

            conn.commit();
            return maPX;

        } catch (Exception ex) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            if (ex instanceof SQLException) throw (SQLException) ex;
            throw new SQLException("Lỗi khi xác nhận xuất kho: " + ex.getMessage(), ex);
        } finally {
            try { conn.setAutoCommit(autoCommitCu); } catch (SQLException ignored) {}
        }
    }
}
