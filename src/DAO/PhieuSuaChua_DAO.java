package DAO;

import ConnectDB.ConnectDB;
import Entity.ChiTietDichVu;
import Entity.DuLieuPhieuSuaChua;
import java.math.BigDecimal;
import java.sql.*;

/** Lưu đầu phiếu, phụ tùng và tiền công trong một giao dịch. */
public class PhieuSuaChua_DAO {
    private final Connection ketNoiKiemThu;

    public PhieuSuaChua_DAO() { this(null); }
    public PhieuSuaChua_DAO(Connection ketNoi) { this.ketNoiKiemThu = ketNoi; }

    /** maNhanVienGioiHan = null khi người thực hiện có quyền phân công. */
    public String luu(DuLieuPhieuSuaChua duLieu, String maNhanVienGioiHan) throws SQLException {
        synchronized (ConnectDB.getInstance()) {
            Connection con = ketNoiKiemThu != null ? ketNoiKiemThu : ConnectDB.getInstance().getConnection();
            if (con == null) throw new SQLException("Không kết nối được SQL Server.");
            boolean autoCu = con.getAutoCommit();
            if (!autoCu) throw new SQLException("Kết nối đang có giao dịch khác. Vui lòng thử lại.");
            con.setAutoCommit(false);
            try {
                String maPSC = LienKetPhieu.maSuaChua(con, duLieu.getMaTiepNhan());
                kiemTraPhieu(con, maPSC, maNhanVienGioiHan);
                luuDauPhieu(con, maPSC, duLieu);
                luuPhuTung(con, maPSC, duLieu);
                luuCongViec(con, maPSC, duLieu);
                con.commit();
                return maPSC;
            } catch (SQLException | RuntimeException ex) {
                try { con.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                throw ex;
            } finally {
                con.setAutoCommit(autoCu);
            }
        }
    }

    private void kiemTraPhieu(Connection con, String maPSC, String maNV) throws SQLException {
        // Giữ khóa trong lúc thay chi tiết, tránh đổi phân công hoặc xuất kho xen giữa.
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT maNV, trangThai FROM PhieuSuaChua WITH (UPDLOCK, HOLDLOCK) WHERE maPSC=?")) {
            ps.setString(1, maPSC);
            try (ResultSet rs = ps.executeQuery()) {
                boolean tonTai = rs.next();
                if (tonTai) {
                    String tt = rs.getString("trangThai");
                    if ("DA_THANH_TOAN".equalsIgnoreCase(tt) || "DA_HUY".equalsIgnoreCase(tt)) {
                        throw new SQLException("Phiếu sửa chữa đã thanh toán hoặc đã hủy, không thể chỉnh sửa.");
                    }
                    if (maNV != null && !maNV.equals(rs.getString("maNV"))) {
                        throw new SQLException("Phiếu không thuộc phạm vi được giao.");
                    }
                }
            }
        }
    }

    private void luuDauPhieu(
            Connection con,
            String maPSC,
            DuLieuPhieuSuaChua d) throws SQLException {

        String maKH;
        String soVIN;

        // Lấy thông tin khách hàng và phương tiện từ phiếu tiếp nhận
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT maKH, soVIN FROM PhieuTiepNhan WHERE maPTN=?")) {

            ps.setString(1, d.getMaTiepNhan());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "Không tìm thấy phiếu tiếp nhận " + d.getMaTiepNhan());
                }

                maKH = rs.getString("maKH");
                soVIN = rs.getString("soVIN");
            }
        }

        int soDong;

        // Cập nhật phiếu sửa chữa đã tồn tại
        String sqlUpdate = """
        UPDATE PhieuSuaChua
        SET maNV = ?,
            maKH = ?,
            soVIN = ?,
            ngayHoanThanhDuKien = ?,
            maPTN = ?,
            ghiChu = ?,
            trangThai = ?,
            gioHenGiao = ?
        WHERE maPSC = ?
        """;

        try (PreparedStatement ps = con.prepareStatement(sqlUpdate)) {

            if (d.getMaKyThuatVien() == null || d.getMaKyThuatVien().isBlank()) {
                ps.setNull(1, Types.VARCHAR);
            } else {
                ps.setString(1, d.getMaKyThuatVien());
            }
            ps.setString(2, maKH);
            ps.setString(3, soVIN);
            ps.setDate(4, Date.valueOf(d.getNgayHen()));
            ps.setString(5, d.getMaTiepNhan());
            ps.setString(6, d.getGhiChu());
            ps.setString(7, d.getTrangThai() != null ? d.getTrangThai() : "CHO_SUA");
            ps.setString(8, d.getGioHen());
            ps.setString(9, maPSC);

            soDong = ps.executeUpdate();
        }

        // Nếu chưa có phiếu sửa chữa thì tạo mới
        if (soDong == 0) {

            String sqlInsert = """
            INSERT INTO PhieuSuaChua
            (
                maPSC,
                maNV,
                maKH,
                soVIN,
                ngayBD,
                ngayHoanThanhDuKien,
                trangThai,
                maPTN,
                ghiChu,
                gioHenGiao
            )
            VALUES (?, ?, ?, ?, SYSDATETIME(), ?, ?, ?, ?, ?)
            """;

            try (PreparedStatement ps = con.prepareStatement(sqlInsert)) {

                ps.setString(1, maPSC);
                if (d.getMaKyThuatVien() == null || d.getMaKyThuatVien().isBlank()) {
                    ps.setNull(2, Types.VARCHAR);
                } else {
                    ps.setString(2, d.getMaKyThuatVien());
                }
                ps.setString(3, maKH);
                ps.setString(4, soVIN);
                ps.setDate(5, Date.valueOf(d.getNgayHen()));
                ps.setString(6, d.getTrangThai() != null ? d.getTrangThai() : "CHO_SUA");
                ps.setString(7, d.getMaTiepNhan());
                ps.setString(8, d.getGhiChu());
                ps.setString(9, d.getGioHen());

                ps.executeUpdate();
            }
        }

        // Đồng bộ trạng thái và KTV sang PhieuTiepNhan
        String tt = d.getTrangThai() != null ? d.getTrangThai() : "CHO_SUA";
        String ttPTN = "CHO_KTV".equalsIgnoreCase(tt) ? "Chờ KTV" : ("CHO_SUA".equalsIgnoreCase(tt) ? "Chờ phụ tùng" : "Đang sửa");
        try (PreparedStatement psPTN = con.prepareStatement(
                "UPDATE PhieuTiepNhan SET trangThaiXe = ? WHERE maPTN = ?")) {
            psPTN.setString(1, ttPTN);
            psPTN.setString(2, d.getMaTiepNhan());
            psPTN.executeUpdate();
        }
    }

    private void luuPhuTung(Connection con, String maPSC, DuLieuPhieuSuaChua d) throws SQLException {
        // Kiểm tra số lượng đã xuất thực tế theo từng phụ tùng: không cho giảm thấp hơn số đã xuất
        java.util.Map<String, Integer> daXuatMap = new java.util.HashMap<>();
        String sqlDaXuat = "SELECT cpx.maPT, SUM(cpx.soLuongXuat) AS daXuat " +
                "FROM PhieuXuatKho px " +
                "JOIN ChiTietPhieuXuatKho cpx ON px.maPhieuXuat = cpx.maPhieuXuat " +
                "WHERE px.maPSC = ? AND px.trangThai NOT IN ('DA_HUY', N'Đã hủy') " +
                "GROUP BY cpx.maPT";
        try (PreparedStatement psDX = con.prepareStatement(sqlDaXuat)) {
            psDX.setString(1, maPSC);
            try (ResultSet rsDX = psDX.executeQuery()) {
                while (rsDX.next()) {
                    int slDX = rsDX.getInt("daXuat");
                    if (slDX > 0) {
                        daXuatMap.put(rsDX.getString("maPT"), slDX);
                    }
                }
            }
        }
        if (!daXuatMap.isEmpty()) {
            java.util.Map<String, Integer> moiMap = new java.util.HashMap<>();
            for (ChiTietDichVu ct : d.getPhuTungs()) {
                moiMap.merge(ct.getMaPT(), ct.getSoLuong(), Integer::sum);
            }
            for (java.util.Map.Entry<String, Integer> e : daXuatMap.entrySet()) {
                int slMoi = moiMap.getOrDefault(e.getKey(), 0);
                if (slMoi < e.getValue()) {
                    throw new SQLException("Phụ tùng [" + e.getKey() + "] đã xuất kho " + e.getValue()
                            + ", không thể giảm hoặc xóa xuống còn " + slMoi + ".");
                }
            }
        }

        try (PreparedStatement ps = con.prepareStatement("DELETE FROM ChiTietSuaChua WHERE maPSC=?")) {
            ps.setString(1, maPSC);
            ps.executeUpdate();
        }
        String sql = "INSERT INTO ChiTietSuaChua (maPSC, maPT, noiDungSC, tenPhuTung, soLuong, donGia, trangThai) "
                + "VALUES (?, ?, ?, ?, ?, ?, N'CHO_THUC_HIEN')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (ChiTietDichVu ct : d.getPhuTungs()) {
                ps.setString(1, maPSC);
                ps.setString(2, ct.getMaPT());
                ps.setString(3, "Thay thế theo phiếu sửa chữa");
                ps.setString(4, ct.getTenHangMuc());
                ps.setInt(5, ct.getSoLuong());
                ps.setBigDecimal(6, BigDecimal.valueOf(ct.getDonGia()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void luuCongViec(Connection con, String maPSC, DuLieuPhieuSuaChua d) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM ChiTietCongViecSuaChua WHERE maPSC=?")) {
            ps.setString(1, maPSC);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO ChiTietCongViecSuaChua (maPSC, stt, noiDungCongViec, tenKTV, tienCong) VALUES (?, ?, ?, ?, ?)")) {
            int stt = 1;
            for (DuLieuPhieuSuaChua.CongViec cv : d.getCongViecs()) {
                ps.setString(1, maPSC);
                ps.setInt(2, stt++);
                ps.setString(3, cv.getNoiDung());
                ps.setString(4, cv.getTenKyThuatVien());
                ps.setBigDecimal(5, BigDecimal.valueOf(cv.getTienCong()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public boolean duocPhanCong(String maNV, String maPhieu) throws SQLException {
        Connection con = ketNoiKiemThu != null ? ketNoiKiemThu : ConnectDB.getInstance().getConnection();
        if (con == null) return false;
        String sql = "SELECT 1 FROM PhieuSuaChua WHERE maNV=? AND (maPSC=? OR maPTN=?) " +
                     "UNION " +
                     "SELECT 1 FROM PhieuTiepNhan tn " +
                     "WHERE (tn.maPTN=? OR ('SC' + SUBSTRING(tn.maPTN, 3, 18))=?) " +
                     "  AND (NOT EXISTS (SELECT 1 FROM PhieuSuaChua sc WHERE sc.maPTN=tn.maPTN) " +
                     "       OR EXISTS (SELECT 1 FROM PhieuSuaChua sc WHERE sc.maPTN=tn.maPTN AND sc.maNV=?))";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maNV);
            ps.setString(2, maPhieu);
            ps.setString(3, maPhieu);
            ps.setString(4, maPhieu);
            ps.setString(5, maPhieu);
            ps.setString(6, maNV);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
}
