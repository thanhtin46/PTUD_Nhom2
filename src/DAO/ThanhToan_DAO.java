package DAO;

import ConnectDB.ConnectDB;
import Entity.ChiTietDichVu;
import Entity.HoaDon;
import java.sql.*;
import java.util.List;
import java.util.HashSet;

/** Lưu hóa đơn và chi tiết hóa đơn vào CSDL. */
public class ThanhToan_DAO {
    private static volatile String loiGanNhat = null;

    public static String getLoiGanNhat() {
        return loiGanNhat;
    }

    public boolean luu(HoaDon hd, String maNV, List<ChiTietDichVu> details) {
        loiGanNhat = null;
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null || hd == null || details == null || details.isEmpty()) return false;
        boolean auto = true;
        try {
            auto = con.getAutoCommit();
            con.setAutoCommit(false);
            String repair = hd.getSoPhieuSC();
            if (repair != null && (repair.isBlank() || "—".equals(repair) || "Bán lẻ".equalsIgnoreCase(repair))) {
                repair = null;
            }
            if (repair != null && !repair.isBlank()) {
                repair = LienKetPhieu.maSuaChua(con, repair);

                // 1. Kiểm tra trạng thái phiếu sửa chữa theo SQL tại thời điểm lưu
                String pscStatus = null;
                try (PreparedStatement psPSC = con.prepareStatement(
                        "SELECT trangThai FROM PhieuSuaChua WITH (UPDLOCK, HOLDLOCK) WHERE maPSC = ?")) {
                    psPSC.setString(1, repair);
                    try (ResultSet rsPSC = psPSC.executeQuery()) {
                        if (!rsPSC.next()) {
                            throw new SQLException("Không tìm thấy phiếu sửa chữa " + repair);
                        }
                        pscStatus = rsPSC.getString("trangThai");
                    }
                }

                boolean hopLe = "HOAN_THANH".equalsIgnoreCase(pscStatus)
                        || "DA_HOAN_THANH".equalsIgnoreCase(pscStatus)
                        || "CHO_THANH_TOAN".equalsIgnoreCase(pscStatus)
                        || "Hoàn thành".equalsIgnoreCase(pscStatus)
                        || (pscStatus != null && pscStatus.contains("Hoàn thành"));

                if (!hopLe) {
                    if (pscStatus != null && (pscStatus.contains("phụ tùng") || "CHO_SUA".equalsIgnoreCase(pscStatus))) {
                        throw new SQLException("Xe đang chờ phụ tùng nên chưa thể thanh toán.");
                    } else if (pscStatus != null && (pscStatus.contains("sửa") || "DANG_SUA".equalsIgnoreCase(pscStatus))) {
                        throw new SQLException("Xe đang sửa chữa nên chưa thể thanh toán.");
                    } else if (pscStatus != null && (pscStatus.contains("KTV") || "CHO_KTV".equalsIgnoreCase(pscStatus))) {
                        throw new SQLException("Xe đang chờ kỹ thuật viên tiếp nhận nên chưa thể thanh toán.");
                    } else if (pscStatus != null && (pscStatus.equalsIgnoreCase("DA_THANH_TOAN") || pscStatus.contains("đã thanh toán") || pscStatus.contains("Đã thanh toán"))) {
                        throw new SQLException("Xe đã được thanh toán trước đó.");
                    } else {
                        throw new SQLException("Xe chưa hoàn thành sửa chữa nên chưa thể thanh toán (" + pscStatus + ").");
                    }
                }

                // 1b. Kiểm tra xem toàn bộ phụ tùng yêu cầu đã được xuất kho thực tế hay chưa
                PhieuXuat_DAO pxkDAO = new PhieuXuat_DAO();
                if (!pxkDAO.daXuatKhoChoPSC(repair)) {
                    throw new SQLException("Xe chưa được xuất đủ phụ tùng từ kho nên chưa thể thanh toán.");
                }

                // 2. Chặn lập trùng hóa đơn còn hiệu lực cho cùng 1 phiếu sửa chữa
                try (PreparedStatement psDup = con.prepareStatement(
                        "SELECT maHD FROM HoaDon WITH (UPDLOCK, HOLDLOCK) WHERE soPhieuSC = ? AND trangThai NOT IN ('DA_HUY', N'Đã hủy')")) {
                    psDup.setString(1, repair);
                    try (ResultSet rsDup = psDup.executeQuery()) {
                        if (rsDup.next()) {
                            throw new SQLException("Phiếu sửa chữa " + repair + " đã có hóa đơn có hiệu lực (" + rsDup.getString("maHD") + "). Không thể lập trùng.");
                        }
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND trangThai NOT IN ('DA_HUY',N'Đã hủy')")) {
                ps.setString(1, hd.getMaHD());
                try (ResultSet rs = ps.executeQuery()) { rs.next(); if (rs.getInt(1)>0) throw new SQLException("Mã hóa đơn đã tồn tại"); }
            }
            long labour = 0, parts = 0;
            HashSet<String> partIds = new HashSet<>();
            for (ChiTietDichVu ct : details) {
                if (ct.getSoLuong() <= 0 || ct.getDonGia() < 0) throw new SQLException("Số lượng/đơn giá không hợp lệ");
                if ((ct.getLoai() != null && (ct.getLoai().equalsIgnoreCase("Tiền công") || ct.getLoai().toLowerCase().contains("công"))) || (ct.getMaPT() == null || ct.getMaPT().isBlank())) {
                    labour += ct.getThanhTien();
                } else {
                    if (!partIds.add(ct.getMaPT())) throw new SQLException("Mã phụ tùng thiếu hoặc trùng");
                    parts += ct.getThanhTien();
                }
            }
            double discount = hd.getGiamGiaPhanTram();
            if (discount < 0 || discount > 100 || !Double.isFinite(discount)
                    || labour != hd.getTienDichVu() || parts != hd.getTienPhuTung()
                    || hd.getTongTien() != labour + parts - Math.round((labour + parts) * discount / 100))
                throw new SQLException("Tổng hóa đơn không khớp chi tiết");
            String payment = hd.getPhuongThuc() == null ? "" : hd.getPhuongThuc().toLowerCase();
            payment = payment.contains("chuyển") || payment.contains("qr") ? "CHUYEN_KHOAN"
                    : payment.contains("thẻ") || payment.contains("pos") ? "THE_POS" : "TIEN_MAT";

            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO HoaDon(maHD,maKH,maNV,ngayLap,hinhThucThanhToan,tienDichVu,tienPhuTung,giamGia,tongTien,ghiChu,trangThai,soPhieuSC) " +
                    "VALUES(?,?,?,CAST(GETDATE() AS date),?,?,?,?,?,?,?,?)")) {
                String ghiChu = hd.getGhiChu();
                if ((ghiChu == null || ghiChu.isBlank()) && repair != null && !repair.isBlank()) {
                    ghiChu = "Thanh toán " + repair;
                }
                ps.setString(1,hd.getMaHD()); ps.setString(2,hd.getMaKH()); ps.setString(3,maNV);
                ps.setString(4,payment); ps.setLong(5,labour); ps.setLong(6,parts);
                ps.setDouble(7,discount); ps.setLong(8,hd.getTongTien()); ps.setString(9,ghiChu);
                ps.setString(10, "DA_THANH_TOAN");
                if (repair != null && !repair.isBlank()) {
                    ps.setString(11, repair);
                } else {
                    ps.setNull(11, Types.VARCHAR);
                }
                ps.executeUpdate();

                // Tách việc hoàn thành khỏi việc thu tiền: chỉ chuyển sang DA_THANH_TOAN khi lưu hóa đơn thành công
                if (repair != null && !repair.isBlank()) {
                    try (PreparedStatement psUpdate = con.prepareStatement("UPDATE PhieuSuaChua SET trangThai='DA_THANH_TOAN' WHERE maPSC=?")) {
                        psUpdate.setString(1, repair);
                        psUpdate.executeUpdate();
                    }
                    try (PreparedStatement psUpdatePTN = con.prepareStatement(
                            "UPDATE PhieuTiepNhan SET trangThaiXe = N'Đã thanh toán' WHERE maPTN = (SELECT maPTN FROM PhieuSuaChua WHERE maPSC = ?) OR maPTN = ?")) {
                        psUpdatePTN.setString(1, repair);
                        psUpdatePTN.setString(2, repair);
                        psUpdatePTN.executeUpdate();
                    }
                }
            }
            int index = 0;
            for (ChiTietDichVu ct : details) {
                boolean service = "Tiền công".equalsIgnoreCase(ct.getLoai());
                String sql = service ? "INSERT INTO ChiTietDichVuHoaDon(maHD,stt,tenDichVu,donViTinh,soLuong,donGia) VALUES(?,?,?,?,?,?)"
                        : "INSERT INTO ChiTietHoaDon(maHD,maPT,tenPhuTung,donViTinh,soLuong,donGia) VALUES(?,?,?,?,?,?)";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1,hd.getMaHD());
                    if (service) ps.setInt(2,++index); else ps.setString(2,ct.getMaPT());
                    ps.setString(3,ct.getTenHangMuc());
                    ps.setString(4,ct.getDonVi() != null && !ct.getDonVi().isBlank() ? ct.getDonVi() : (service ? "Lần" : "Cái"));
                    ps.setInt(5,ct.getSoLuong()); ps.setLong(6,ct.getDonGia()); ps.executeUpdate();
                }
            }
            con.commit();
            try {
                new KhachHang_DAO().tuDongCapNhatNhomKhachHang(hd.getMaKH());
            } catch (Exception ignored) {}
            return true;
        } catch (SQLException | RuntimeException ex) {
            try { con.rollback(); } catch (SQLException ignored) {}
            loiGanNhat = ex.getMessage();
            System.err.println("Không lưu được hóa đơn: " + ex.getMessage());
            return false;
        } finally { try { con.setAutoCommit(auto); } catch (SQLException ignored) {} }
    }

    /**
     * Hủy chứng từ thanh toán:
     * - Phân biệt hai loại hóa đơn bằng dữ liệu nghiệp vụ rõ ràng:
     *   + Hóa đơn sửa chữa (soPhieuSC != null): KHÔNG hoàn tồn kho, chuyển trạng thái phiếu SC về HOAN_THANH.
     *   + Hóa đơn bán lẻ (soPhieuSC == null): hoàn tồn kho đúng số lượng một lần duy nhất.
     * - Chặn hủy nếu hóa đơn đã phát sinh bảo hành hoặc đã bị hủy trước đó.
     * - Thao tác đổi trạng thái và hoàn tồn diễn ra trong cùng transaction.
     */
    public boolean huy(String maHD) {
        Connection con = ConnectDB.getInstance().getConnection();
        if (con == null || maHD == null || maHD.isBlank()) return false;
        boolean auto = true;
        try {
            auto = con.getAutoCommit();
            con.setAutoCommit(false);

            String soPhieuSC = null;
            long tienDichVu = 0;
            String trangThai = null;
            String ghiChu = null;

            // 1. Khóa và đọc thông tin hóa đơn
            try (PreparedStatement psLock = con.prepareStatement(
                    "SELECT soPhieuSC, tienDichVu, trangThai, ghiChu FROM HoaDon WITH (UPDLOCK, HOLDLOCK) WHERE maHD = ?")) {
                psLock.setString(1, maHD.trim());
                try (ResultSet rs = psLock.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Hóa đơn không tồn tại.");
                    }
                    soPhieuSC = rs.getString("soPhieuSC");
                    tienDichVu = (long) rs.getDouble("tienDichVu");
                    trangThai = rs.getString("trangThai");
                    ghiChu = rs.getString("ghiChu");
                }
            }

            if ("DA_HUY".equalsIgnoreCase(trangThai) || (trangThai != null && trangThai.contains("hủy"))) {
                throw new SQLException("Hóa đơn đã bị hủy trước đó. Không thể hủy lần thứ hai.");
            }

            // 2. Chặn hủy nếu đã phát sinh bảo hành
            try (PreparedStatement psBH = con.prepareStatement(
                    "SELECT COUNT(*) FROM PhieuBaoHanh WHERE maHoaDon = ? AND trangThaiBH NOT IN ('DA_HUY', N'Đã hủy')")) {
                psBH.setString(1, maHD.trim());
                try (ResultSet rsBH = psBH.executeQuery()) {
                    if (rsBH.next() && rsBH.getInt(1) > 0) {
                        throw new SQLException("Hóa đơn đã phát sinh phiếu bảo hành còn hiệu lực. Không thể hủy.");
                    }
                }
            }

            // 3. Cập nhật trạng thái DA_HUY cho hóa đơn
            try (PreparedStatement psHuy = con.prepareStatement(
                    "UPDATE HoaDon SET trangThai = 'DA_HUY' WHERE maHD = ? AND trangThai NOT IN ('DA_HUY', N'Đã hủy')")) {
                psHuy.setString(1, maHD.trim());
                if (psHuy.executeUpdate() != 1) {
                    throw new SQLException("Không thể cập nhật trạng thái hủy hóa đơn.");
                }
            }

            // 4. Phân biệt loại hóa đơn và hoàn tồn đúng loại giao dịch
            if (soPhieuSC != null && !soPhieuSC.isBlank()) {
                // HÓA ĐƠN SỬA CHỮA: Phụ tùng do xưởng xuất qua phiếu xuất kho, cấm cộng tồn tự do
                // Chuyển phiếu sửa chữa về lại 'HOAN_THANH' để có thể thanh toán lại nếu cần
                try (PreparedStatement psPSC = con.prepareStatement("UPDATE PhieuSuaChua SET trangThai = 'HOAN_THANH' WHERE maPSC = ?")) {
                    psPSC.setString(1, soPhieuSC);
                    psPSC.executeUpdate();
                }
                try (PreparedStatement psPTN = con.prepareStatement(
                        "UPDATE PhieuTiepNhan SET trangThaiXe = N'Hoàn thành' WHERE maPTN = (SELECT maPTN FROM PhieuSuaChua WHERE maPSC = ?)")) {
                    psPTN.setString(1, soPhieuSC);
                    psPTN.executeUpdate();
                }
            } else {
                // HÓA ĐƠN BÁN LẺ (soPhieuSC == null):
                boolean isLegacyRepair = (tienDichVu > 0) || (ghiChu != null && (ghiChu.toUpperCase().contains("SC") || ghiChu.toLowerCase().contains("sửa chữa")));
                if (isLegacyRepair) {
                    System.err.println("Cảnh báo: Hóa đơn cũ " + maHD + " chưa phân loại rõ ràng nguồn gốc sửa chữa/bán lẻ. Chặn tự hoàn tồn để đảm bảo an toàn.");
                } else {
                    // Bán lẻ shop: Hoàn tồn kho phụ tùng đúng số lượng đã bán
                    try (PreparedStatement psKho = con.prepareStatement(
                            "UPDATE Kho SET soLuongTon = soLuongTon + ct.soLuong " +
                            "FROM Kho k INNER JOIN ChiTietHoaDon ct ON k.maPT = ct.maPT " +
                            "WHERE ct.maHD = ?")) {
                        psKho.setString(1, maHD.trim());
                        psKho.executeUpdate();
                    }
                }
            }

            con.commit();
            return true;
        } catch (SQLException ex) {
            try { con.rollback(); } catch (SQLException ignored) {}
            loiGanNhat = ex.getMessage();
            System.err.println("Không hủy được hóa đơn: " + ex.getMessage());
            return false;
        } finally {
            try { con.setAutoCommit(auto); } catch (SQLException ignored) {}
        }
    }
}
