package DAO;

import ConnectDB.ConnectDB;
import Entity.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * Lớp DAO xử lý dữ liệu phiếu tiếp nhận xe với CSDL SQL Server.
 */
public class PhieuTiepNhan_DAO {

    /**
     * Lấy toàn bộ danh sách phiếu tiếp nhận từ SQL Server
     */
    public ArrayList<PhieuTiepNhan> layTatCaPhieuTiepNhan() {
        ArrayList<PhieuTiepNhan> list = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return fallbackCache();

        String sql = "SELECT tn.maPTN, tn.maKH, " +
                     "COALESCE(kh.hoTen, tn.maKH, N'Khách hàng') AS hoTen, " +
                     "COALESCE(kh.soDT, '') AS soDT, " +
                     "COALESCE(pt.bienSoXe, tn.soVIN, '') AS bienSoXe, " +
                     "COALESCE(pt.hangXe, '') AS hangXe, " +
                     "COALESCE(pt.dongXe, '') AS dongXe, " +
                     "tn.ngayTN, tn.yeuCauSC, " +
                     "CASE WHEN sc.trangThai IN ('HOAN_THANH', 'DA_HOAN_THANH') THEN N'Hoàn thành' " +
                     "     WHEN sc.trangThai = 'DANG_SUA' THEN N'Đang sửa' " +
                     "     WHEN sc.trangThai = 'CHO_SUA' THEN N'Chờ phụ tùng' " +
                     "     WHEN sc.trangThai = 'CHO_KTV' THEN N'Chờ KTV' " +
                     "     WHEN sc.trangThai = 'DA_PHAN_CONG' THEN N'Đã phân công' " +
                     "     WHEN sc.trangThai IS NOT NULL AND sc.trangThai <> '' THEN sc.trangThai " +
                     "     ELSE tn.trangThaiXe END AS trangThaiXe, nv.hoTen AS tenNV, " +
                     "sc.maNV AS maNVPhanCong, " +
                     "ktv.hoTen AS tenKtvPhanCong " +
                     "FROM PhieuTiepNhan tn " +
                     "LEFT JOIN KhachHang kh ON tn.maKH = kh.maKH " +
                     "LEFT JOIN PhuongTien pt ON (tn.soVIN = pt.soVIN OR pt.soVIN = ('VIN_' + REPLACE(tn.soVIN, 'VIN-', '')) OR pt.bienSoXe = tn.soVIN) " +
                     "LEFT JOIN NhanVien nv ON tn.maNV = nv.maNV " +
                     "LEFT JOIN PhieuSuaChua sc ON sc.maPTN = tn.maPTN " +
                     "LEFT JOIN NhanVien ktv ON sc.maNV = ktv.maNV " +
                     "ORDER BY COALESCE(tn.ngayTN, '1970-01-01') DESC, LEN(tn.maPTN) DESC, tn.maPTN DESC";

        try (PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String maTN = rs.getString("maPTN");
                String maKH = rs.getString("maKH");
                String hoTen = rs.getString("hoTen");
                String sdt = rs.getString("soDT");
                String bienSo = rs.getString("bienSoXe");
                String hangXe = rs.getString("hangXe");
                String loaiXe = rs.getString("dongXe");
                Timestamp tsTN = rs.getTimestamp("ngayTN");
                LocalDateTime ngayTN = tsTN != null ? tsTN.toLocalDateTime() : null;
                String yeuCau = rs.getString("yeuCauSC");
                String trangThai = rs.getString("trangThaiXe");
                String nguoiLap = rs.getString("tenNV");
                String maKtv = rs.getString("maNVPhanCong");

                KhachHang kh = new KhachHang(maKH, hoTen, sdt, "", "");
                PhuongTien pt = new PhuongTien(bienSo, hangXe, loaiXe, "VIN_" + (bienSo != null ? bienSo.replaceAll("[^A-Za-z0-9]", "") : ""), "", "", "2022", "0", kh, ngayTN != null ? ngayTN.toLocalDate() : null);
                NhanVien nv = new NhanVien();
                nv.setHoTen(nguoiLap != null ? nguoiLap : "Tiếp tân");

                PhieuTiepNhan p = new PhieuTiepNhan(
                        maTN, nv, kh, pt, ngayTN, yeuCau,
                        trangThai != null ? trangThai : "Chờ tiếp nhận", 0,
                        maKtv != null ? maKtv : ""
                );
                list.add(p);
            }
        } catch (SQLException e) {
            System.err.println("Lỗi PhieuTiepNhan_DAO.layTatCaPhieuTiepNhan: " + e.getMessage());
            return fallbackCache();
        }
        return list;
    }

    /**
     * Thêm mới phiếu tiếp nhận vào SQL Server
     */
    public boolean themPhieuTiepNhan(PhieuTiepNhan ptn, String maNV) {
        if (ptn == null) return false;
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return false;

        try {
            // 1. Xác định số VIN của xe
            String soVIN = "";
            try (PreparedStatement ps = con.prepareStatement("SELECT soVIN FROM PhuongTien WHERE bienSoXe = ?")) {
                ps.setString(1, ptn.getBienSo());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) soVIN = rs.getString("soVIN");
                }
            }

            if (soVIN.isEmpty()) {
                soVIN = "VIN_" + ptn.getBienSo().replaceAll("[^A-Za-z0-9]", "");
                // Thêm xe nhanh vào CSDL nếu chưa có
                new PhuongTien_DAO().themPhuongTien(new PhuongTien(
                        ptn.getBienSo(), ptn.getHangXe(), ptn.getLoaiXe(), soVIN,
                        "", "Mặc định", "2022", "0", ptn.getMaKH(), ptn.getNgayTN() != null ? ptn.getNgayTN().toLocalDate() : LocalDate.now()
                ));
            }

            // 2. Xác định mã khách hàng
            String maKH = ptn.getMaKH();
            if (maKH == null || maKH.isEmpty()) {
                try (PreparedStatement ps = con.prepareStatement("SELECT maKH FROM PhuongTien WHERE soVIN = ?")) {
                    ps.setString(1, soVIN);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) maKH = rs.getString("maKH");
                    }
                }
            }
            if (maKH == null || maKH.isEmpty()) maKH = "KH001";

            // 3. Xác định nhân viên lập
            String nvLap = (maNV != null && !maNV.isEmpty()) ? maNV : "NV01";

            // 4. Thêm phiếu tiếp nhận
            String sqlTN = "INSERT INTO PhieuTiepNhan (maPTN, maNV, maKH, soVIN, ngayTN, yeuCauSC, trangThaiXe) " +
                           "VALUES (?, ?, ?, ?, SYSDATETIME(), ?, ?)";
            try (PreparedStatement stmt = con.prepareStatement(sqlTN)) {
                stmt.setString(1, ptn.getSoPhieu());
                stmt.setString(2, nvLap);
                stmt.setString(3, maKH);
                stmt.setString(4, soVIN);
                stmt.setString(5, ptn.getYeuCau() != null ? ptn.getYeuCau() : "Yêu cầu kiểm tra & sửa chữa");
                stmt.setString(6, ptn.getTienDo() != null ? ptn.getTienDo() : "Chờ tiếp nhận");
                stmt.executeUpdate();
            }


            try {
                new KhachHang_DAO().tuDongCapNhatNhomKhachHang(maKH);
            } catch (Exception ignored) {}

            return true;
        } catch (SQLException e) {
            System.err.println("Lỗi PhieuTiepNhan_DAO.themPhieuTiepNhan: " + e.getMessage());
            return false;
        }
    }

    /**
     * Cập nhật thông tin phiếu tiếp nhận trong SQL Server
     */
    public boolean capNhatPhieuTiepNhan(PhieuTiepNhan ptn) {
        if (ptn == null || ptn.getSoPhieu() == null) return false;
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return false;

        try {
            // Xác định số VIN từ biển số xe
            String soVIN = "";
            try (PreparedStatement ps = con.prepareStatement("SELECT soVIN FROM PhuongTien WHERE bienSoXe = ?")) {
                ps.setString(1, ptn.getBienSo());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) soVIN = rs.getString("soVIN");
                }
            }

            StringBuilder sql = new StringBuilder("UPDATE PhieuTiepNhan SET yeuCauSC = ?, trangThaiXe = ? ");
            if (!soVIN.isEmpty()) {
                sql.append(", soVIN = ? ");
            }
            if (ptn.getMaKH() != null && !ptn.getMaKH().isEmpty()) {
                sql.append(", maKH = ? ");
            }
            sql.append("WHERE maPTN = ?");

            try (PreparedStatement stmt = con.prepareStatement(sql.toString())) {
                int idx = 1;
                stmt.setString(idx++, ptn.getYeuCau() != null ? ptn.getYeuCau() : "");
                stmt.setString(idx++, ptn.getTienDo() != null ? ptn.getTienDo() : "Chờ tiếp nhận");
                if (!soVIN.isEmpty()) {
                    stmt.setString(idx++, soVIN);
                }
                if (ptn.getMaKH() != null && !ptn.getMaKH().isEmpty()) {
                    stmt.setString(idx++, ptn.getMaKH());
                }
                stmt.setString(idx, ptn.getSoPhieu());
                stmt.executeUpdate();
            }

            // Đồng bộ trạng thái sang PhieuSuaChua theo mã maPTN thực (không ghi đè phiếu đã thanh toán/đã hủy)
            String tienDo = ptn.getTienDo() != null ? ptn.getTienDo().trim() : "Chờ tiếp nhận";
            String ttSql = chuanTrangThaiPSC(tienDo);
            try (PreparedStatement stmt = con.prepareStatement(
                    "UPDATE PhieuSuaChua SET trangThai = ? WHERE maPTN = ? AND trangThai NOT IN ('DA_THANH_TOAN', 'DA_HUY', N'Đã thanh toán', N'Đã hủy')")) {
                stmt.setString(1, ttSql);
                stmt.setString(2, ptn.getSoPhieu());
                stmt.executeUpdate();
            }

            return true;
        } catch (SQLException e) {
            System.err.println("Lỗi PhieuTiepNhan_DAO.capNhatPhieuTiepNhan: " + e.getMessage());
            return false;
        }
    }

    private static String chuanTrangThaiPSC(String tienDo) {
        if (tienDo == null) return "CHO_TIEP_NHAN";
        String low = tienDo.toLowerCase();
        if (low.contains("hoàn thành") || low.equals("hoan_thanh")) return "HOAN_THANH";
        if (low.contains("đang sửa") || low.equals("dang_sua")) return "DANG_SUA";
        if (low.contains("phụ tùng") || low.equals("cho_sua")) return "CHO_SUA";
        if (low.contains("ktv") || low.equals("cho_ktv")) return "CHO_KTV";
        return "CHO_TIEP_NHAN";
    }

    private static volatile String loiXoaGanNhat = null;

    public static String getLoiXoaGanNhat() {
        return loiXoaGanNhat;
    }

    /**
     * Xóa phiếu tiếp nhận và bảo toàn lịch sử chứng từ:
     * - Dùng liên kết mã phiếu thực trong SQL để kiểm tra các chứng từ phụ thuộc.
     * - Nếu đã có phiếu sửa chữa, chứng từ kho, hóa đơn hoặc bảo hành liên quan:
     *   chặn xóa cứng và ghi nhận lý do cụ thể để hiển thị trên giao diện.
     * - Với phiếu đủ điều kiện xóa: xử lý trong một transaction có rollback an toàn.
     */
    public boolean xoaPhieuTiepNhan(String soPhieu) {
        loiXoaGanNhat = null;
        if (soPhieu == null || soPhieu.trim().isEmpty()) {
            loiXoaGanNhat = "Mã phiếu tiếp nhận không hợp lệ.";
            return false;
        }
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) {
            loiXoaGanNhat = "Không thể kết nối CSDL SQL Server.";
            return false;
        }

        String maPTN = soPhieu.trim();
        boolean autoCommitBanDau = true;

        try {
            autoCommitBanDau = con.getAutoCommit();
            con.setAutoCommit(false);

            // 1. Kiểm tra các chứng từ phụ thuộc thực tế trong SQL bằng mã thực
            String sqlKiemTra = """
                SELECT sc.maPSC,
                       (SELECT COUNT(*) FROM PhieuXuatKho px WHERE px.maPSC = sc.maPSC) AS cntPX,
                       (SELECT COUNT(*) FROM HoaDon hd WHERE hd.soPhieuSC = sc.maPSC) AS cntHD,
                       (SELECT COUNT(*) FROM PhieuBaoHanh bh JOIN HoaDon hd ON bh.maHoaDon = hd.maHD WHERE hd.soPhieuSC = sc.maPSC) AS cntBH
                FROM PhieuSuaChua sc
                WHERE sc.maPTN = ?
            """;

            try (PreparedStatement psKT = con.prepareStatement(sqlKiemTra)) {
                psKT.setString(1, maPTN);
                try (ResultSet rs = psKT.executeQuery()) {
                    if (rs.next()) {
                        String maPSC = rs.getString("maPSC");
                        int cntPX = rs.getInt("cntPX");
                        int cntHD = rs.getInt("cntHD");
                        int cntBH = rs.getInt("cntBH");

                        if (cntBH > 0) {
                            throw new SQLException("Phiếu tiếp nhận " + maPTN + " đã phát sinh hồ sơ bảo hành. Không thể xóa để bảo toàn lịch sử dữ liệu!");
                        }
                        if (cntHD > 0) {
                            throw new SQLException("Phiếu tiếp nhận " + maPTN + " đã có hóa đơn thanh toán (" + maPSC + "). Không thể xóa để bảo toàn lịch sử tài chính!");
                        }
                        if (cntPX > 0) {
                            throw new SQLException("Phiếu tiếp nhận " + maPTN + " đã có chứng từ xuất kho phụ tùng. Không thể xóa để bảo toàn dữ liệu tồn kho!");
                        }
                        throw new SQLException("Phiếu tiếp nhận " + maPTN + " đã có lệnh sửa chữa (" + maPSC + ") liên quan. Không thể xóa cứng để bảo toàn quy trình xưởng. Vui lòng dùng chức năng Hủy phiếu!");
                    }
                }
            }

            // 2. Không có chứng từ liên quan -> thực hiện xóa an toàn trong transaction
            try (PreparedStatement psXoa = con.prepareStatement("DELETE FROM PhieuTiepNhan WHERE maPTN = ?")) {
                psXoa.setString(1, maPTN);
                int rows = psXoa.executeUpdate();
                if (rows <= 0) {
                    throw new SQLException("Không tìm thấy phiếu tiếp nhận " + maPTN + " để xóa.");
                }
            }

            con.commit();
            return true;

        } catch (SQLException e) {
            try { con.rollback(); } catch (SQLException ignored) {}
            loiXoaGanNhat = e.getMessage();
            System.err.println("Chặn xóa phiếu tiếp nhận: " + e.getMessage());
            return false;
        } finally {
            try { con.setAutoCommit(autoCommitBanDau); } catch (SQLException ignored) {}
        }
    }

    /**
     * Hủy phiếu tiếp nhận (đổi trạng thái nghiệp vụ an toàn thay vì xóa cứng).
     */
    public boolean huyPhieuTiepNhan(String soPhieu) {
        if (soPhieu == null || soPhieu.trim().isEmpty()) return false;
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return false;
        boolean auto = true;
        try {
            auto = con.getAutoCommit();
            con.setAutoCommit(false);
            String maPTN = soPhieu.trim();

            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE PhieuTiepNhan SET trangThaiXe = N'Đã hủy' WHERE maPTN = ?")) {
                ps.setString(1, maPTN);
                ps.executeUpdate();
            }
            try (PreparedStatement psSC = con.prepareStatement(
                    "UPDATE PhieuSuaChua SET trangThai = 'DA_HUY' WHERE maPTN = ? AND trangThai NOT IN ('HOAN_THANH', 'DA_THANH_TOAN')")) {
                psSC.setString(1, maPTN);
                psSC.executeUpdate();
            }

            con.commit();
            return true;
        } catch (SQLException ex) {
            try { con.rollback(); } catch (SQLException ignored) {}
            System.err.println("Lỗi hủy phiếu tiếp nhận: " + ex.getMessage());
            return false;
        } finally {
            try { con.setAutoCommit(auto); } catch (SQLException ignored) {}
        }
    }

    /**
     * Tra cứu phiếu tiếp nhận theo từ khóa, tiêu chí và tiến độ
     * @param tuKhoa Từ khóa tìm kiếm
     * @param tieuChi 0: Tất cả, 1: Số phiếu, 2: Biển số xe, 3: Khách hàng, 4: Yêu cầu
     * @param locTienDo "TAT_CA", "Chờ tiếp nhận", "Đang sửa", "Chờ phụ tùng", "Hoàn thành"
     */
    public ArrayList<PhieuTiepNhan> traCuuPhieuTiepNhan(String tuKhoa, int tieuChi, String locTienDo) {
        ArrayList<PhieuTiepNhan> list = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return fallbackTraCuuCache(tuKhoa, tieuChi, locTienDo);

        String q = (tuKhoa != null) ? tuKhoa.trim().toLowerCase() : "";

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT tn.maPTN, tn.maKH, kh.hoTen, kh.soDT, pt.bienSoXe, pt.hangXe, pt.dongXe, ")
           .append("tn.ngayTN, tn.yeuCauSC, tn.trangThaiXe, nv.hoTen AS tenNV, ")
           .append("sc.maNV AS maNVPhanCong, ktv.hoTen AS tenKtvPhanCong ")
           .append("FROM PhieuTiepNhan tn ")
           .append("JOIN KhachHang kh ON tn.maKH = kh.maKH ")
           .append("JOIN PhuongTien pt ON tn.soVIN = pt.soVIN ")
           .append("LEFT JOIN NhanVien nv ON tn.maNV = nv.maNV ")
           .append("LEFT JOIN PhieuSuaChua sc ON sc.maPTN = tn.maPTN ")
           .append("LEFT JOIN NhanVien ktv ON sc.maNV = ktv.maNV ")
           .append("WHERE 1=1 ");

        // Lọc theo tiến độ
        if (locTienDo != null && !locTienDo.isEmpty() && !"TAT_CA".equalsIgnoreCase(locTienDo) && !"Tất cả tiến độ".equalsIgnoreCase(locTienDo)) {
            sql.append("AND LOWER(tn.trangThaiXe) LIKE ? ");
        }

        // Lọc theo từ khóa và tiêu chí
        if (!q.isEmpty()) {
            switch (tieuChi) {
                case 1 -> sql.append("AND LOWER(tn.maPTN) LIKE ? ");
                case 2 -> sql.append("AND LOWER(pt.bienSoXe) LIKE ? ");
                case 3 -> sql.append("AND (LOWER(kh.hoTen) LIKE ? OR LOWER(kh.soDT) LIKE ? OR LOWER(tn.maKH) LIKE ?) ");
                case 4 -> sql.append("AND LOWER(tn.yeuCauSC) LIKE ? ");
                default -> {
                    sql.append("AND (LOWER(tn.maPTN) LIKE ? ")
                       .append("OR LOWER(pt.bienSoXe) LIKE ? ")
                       .append("OR LOWER(kh.hoTen) LIKE ? ")
                       .append("OR LOWER(kh.soDT) LIKE ? ")
                       .append("OR LOWER(tn.maKH) LIKE ? ")
                       .append("OR LOWER(pt.hangXe) LIKE ? ")
                       .append("OR LOWER(pt.dongXe) LIKE ? ")
                       .append("OR LOWER(tn.yeuCauSC) LIKE ?) ");
                }
            }
        }

        sql.append("ORDER BY tn.maPTN DESC");

        try (PreparedStatement stmt = con.prepareStatement(sql.toString())) {
            int pIdx = 1;
            if (locTienDo != null && !locTienDo.isEmpty() && !"TAT_CA".equalsIgnoreCase(locTienDo) && !"Tất cả tiến độ".equalsIgnoreCase(locTienDo)) {
                stmt.setString(pIdx++, "%" + locTienDo.trim().toLowerCase() + "%");
            }

            if (!q.isEmpty()) {
                String pat = "%" + q + "%";
                switch (tieuChi) {
                    case 1, 2, 4 -> stmt.setString(pIdx++, pat);
                    case 3 -> {
                        stmt.setString(pIdx++, pat);
                        stmt.setString(pIdx++, pat);
                        stmt.setString(pIdx++, pat);
                    }
                    default -> {
                        for (int i = 0; i < 8; i++) {
                            stmt.setString(pIdx++, pat);
                        }
                    }
                }
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String maTN = rs.getString("maPTN");
                    String maKH = rs.getString("maKH");
                    String hoTen = rs.getString("hoTen");
                    String sdt = rs.getString("soDT");
                    String bienSo = rs.getString("bienSoXe");
                    String hangXe = rs.getString("hangXe");
                    String loaiXe = rs.getString("dongXe");
                    Timestamp tsTN = rs.getTimestamp("ngayTN");
                LocalDateTime ngayTN = tsTN != null ? tsTN.toLocalDateTime() : null;
                    String yeuCau = rs.getString("yeuCauSC");
                    String trangThai = rs.getString("trangThaiXe");
                    String nguoiLap = rs.getString("tenNV");
                    String maKtv = rs.getString("maNVPhanCong");

                    list.add(new PhieuTiepNhan(
                            maTN, maKH, hoTen, sdt, bienSo, hangXe, loaiXe, ngayTN, yeuCau,
                            trangThai != null ? trangThai : "Chờ tiếp nhận",
                            nguoiLap != null ? nguoiLap : "Tiếp tân", 0,
                            maKtv != null ? maKtv : ""
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Lỗi PhieuTiepNhan_DAO.traCuuPhieuTiepNhan: " + e.getMessage());
            return fallbackTraCuuCache(tuKhoa, tieuChi, locTienDo);
        }

        return list;
    }

    private ArrayList<PhieuTiepNhan> fallbackCache() {
        return new ArrayList<>(KhoDuLieu.get().getPhieuTiepNhans());
    }

    private ArrayList<PhieuTiepNhan> fallbackTraCuuCache(String tuKhoa, int tieuChi, String locTienDo) {
        ArrayList<PhieuTiepNhan> list = new ArrayList<>();
        String q = (tuKhoa != null) ? tuKhoa.trim().toLowerCase() : "";

        for (PhieuTiepNhan p : KhoDuLieu.get().getPhieuTiepNhans()) {
            if (locTienDo != null && !locTienDo.isEmpty() && !"TAT_CA".equalsIgnoreCase(locTienDo) && !"Tất cả tiến độ".equalsIgnoreCase(locTienDo)) {
                if (p.getTienDo() == null || !p.getTienDo().toLowerCase().contains(locTienDo.toLowerCase())) {
                    continue;
                }
            }

            boolean match = q.isEmpty();
            if (!match) {
                switch (tieuChi) {
                    case 1 -> match = p.getSoPhieu() != null && p.getSoPhieu().toLowerCase().contains(q);
                    case 2 -> match = p.getBienSo() != null && p.getBienSo().toLowerCase().contains(q);
                    case 3 -> match = (p.getHoTen() != null && p.getHoTen().toLowerCase().contains(q))
                            || (p.getSdt() != null && p.getSdt().contains(q))
                            || (p.getMaKH() != null && p.getMaKH().toLowerCase().contains(q));
                    case 4 -> match = p.getYeuCau() != null && p.getYeuCau().toLowerCase().contains(q);
                    default -> {
                        String gop = (p.getSoPhieu() + " " + p.getBienSo() + " " + p.getHoTen() + " "
                                + p.getSdt() + " " + p.getHangXe() + " " + p.getLoaiXe() + " " + p.getYeuCau()).toLowerCase();
                        match = gop.contains(q);
                    }
                }
            }

            if (match) {
                list.add(p);
            }
        }
        return list;
    }

    public int layTongSoPhieu() {
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null) return KhoDuLieu.get().getPhieuTiepNhans().size();

        String sql = "SELECT COUNT(*) FROM PhieuTiepNhan";
        try (PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("Lỗi PhieuTiepNhan_DAO.layTongSoPhieu: " + e.getMessage());
        }
        return KhoDuLieu.get().getPhieuTiepNhans().size();
    }

    /**
     * Tự động sinh mã phiếu tiếp nhận mới (TN001, TN002...).
     */
    public String sinhMaTiepNhanTuDong() {
        Connection con = ConnectDB.getInstance().getConnection();
        java.util.TreeSet<Integer> dsSo = new java.util.TreeSet<>();

        // 1. Quét danh sách mã phiếu từ CSDL SQL Server
        if (con != null) {
            String sql = "SELECT maPTN FROM PhieuTiepNhan WHERE maPTN LIKE 'TN%'";
            try (PreparedStatement stmt = con.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String ma = rs.getString("maPTN");
                    if (ma != null) {
                        try {
                            int so = Integer.parseInt(ma.replaceAll("[^0-9]", ""));
                            dsSo.add(so);
                        } catch (Exception ignored) {}
                    }
                }
            } catch (SQLException e) {
                System.err.println("Lỗi PhieuTiepNhan_DAO.sinhMaTiepNhanTuDong: " + e.getMessage());
            }
        }

        // 2. Quét thêm từ bộ nhớ cache phòng trường hợp offline
        for (PhieuTiepNhan p : KhoDuLieu.get().getPhieuTiepNhans()) {
            if (p.getSoPhieu() != null && p.getSoPhieu().toUpperCase().startsWith("TN")) {
                try {
                    int so = Integer.parseInt(p.getSoPhieu().replaceAll("[^0-9]", ""));
                    dsSo.add(so);
                } catch (Exception ignored) {}
            }
        }

        // 3. Tìm số nguyên dương nhỏ nhất chưa được sử dụng
        int soMoi = 1;
        while (dsSo.contains(soMoi)) {
            soMoi++;
        }

        return String.format("TN%03d", soMoi);
    }
}
