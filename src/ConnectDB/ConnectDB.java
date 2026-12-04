package ConnectDB;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import Entity.QuyenTruyCap;

public class ConnectDB {

    private static final ConnectDB instance = new ConnectDB();

    private Connection connection;
    private static boolean daDongBoCauTruc = false;

    // Danh sách mật khẩu phổ biến của các thành viên trong nhóm để máy nào cũng chạy được
    private static final String[] DANH_SACH_MAT_KHAU = {
            "sapassword123@",
            "sapassword",
            "123456",
            "123",
            "sa",
            "12345678",
            "admin",
            "root",
            ""
    };

    private static final String[] DANH_SACH_BASE_URL = {
            "jdbc:sqlserver://localhost:1433;databaseName=QuanLySuaChuaXe;encrypt=true;trustServerCertificate=true;loginTimeout=3;",
            "jdbc:sqlserver://localhost\\SQLEXPRESS;databaseName=QuanLySuaChuaXe;encrypt=true;trustServerCertificate=true;loginTimeout=3;",
            "jdbc:sqlserver://127.0.0.1:1433;databaseName=QuanLySuaChuaXe;encrypt=true;trustServerCertificate=true;loginTimeout=3;"
    };

    private static final String BASE_URL =
            "jdbc:sqlserver://localhost:1433;"
                    + "databaseName=QuanLySuaChuaXe;"
                    + "encrypt=true;"
                    + "trustServerCertificate=true;"
                    + "loginTimeout=3;";

    private static final String USER = "sa";
    private static final String PASSWORD = "sapassword123@";

    private ConnectDB() {
    }

    public static ConnectDB getInstance() {
        return instance;
    }

    public synchronized void connect() {
        try {
            if (connection != null && !connection.isClosed()) {
                return;
            }

            String configuredUrl = System.getProperty("gara.db.url", System.getenv("GARA_DB_URL"));
            if (configuredUrl != null && !configuredUrl.isBlank()) {
                String configuredUser = System.getProperty("gara.db.user", System.getenv("GARA_DB_USER"));
                String configuredPassword = System.getProperty("gara.db.password", System.getenv("GARA_DB_PASSWORD"));
                connection = configuredUser == null || configuredUser.isBlank()
                        ? DriverManager.getConnection(configuredUrl)
                        : DriverManager.getConnection(configuredUrl, configuredUser, configuredPassword);
                damBaoCauTrucDatabase(connection);
                return;
            }
            // Thử qua từng URL (localhost:1433, SQLEXPRESS, 127.0.0.1) và các mật khẩu phổ biến
            for (String baseUrl : DANH_SACH_BASE_URL) {
                for (String mk : DANH_SACH_MAT_KHAU) {
                    try {
                        connection = DriverManager.getConnection(baseUrl, USER, mk);
                        if (connection != null && !connection.isClosed()) {
                            System.out.println("Kết nối CSDL SQL Server (QuanLySuaChuaXe) thành công!");
                            damBaoCauTrucDatabase(connection);
                            return;
                        }
                    } catch (SQLException ignored) {}
                }

                // Thử Windows Authentication cho URL tương ứng
                try {
                    String winUrl = baseUrl + "integratedSecurity=true;";
                    connection = DriverManager.getConnection(winUrl);
                    if (connection != null && !connection.isClosed()) {
                        System.out.println("Kết nối CSDL SQL Server qua Windows Authentication thành công!");
                        damBaoCauTrucDatabase(connection);
                        return;
                    }
                } catch (SQLException ignored) {}
            }

            // 2. Thử các mật khẩu dự phòng khác của thành viên trong nhóm
            for (String mk : DANH_SACH_MAT_KHAU) {
                if (mk.equals(PASSWORD)) continue;
                try {
                    connection = DriverManager.getConnection(BASE_URL, USER, mk);
                    if (connection != null && !connection.isClosed()) {
                        System.out.println("Kết nối CSDL SQL Server (QuanLySuaChuaXe) thành công với mật khẩu dự phòng!");
                        damBaoCauTrucDatabase(connection);
                        return;
                    }
                } catch (SQLException ignored) {}
            }

            // 3. Thử kết nối qua Windows Authentication (nếu cấu hình)
            try {
                String winUrl = "jdbc:sqlserver://localhost:1433;databaseName=QuanLySuaChuaXe;integratedSecurity=true;encrypt=true;trustServerCertificate=true;loginTimeout=3;";
                connection = DriverManager.getConnection(winUrl);
                if (connection != null && !connection.isClosed()) {
                    System.out.println("Kết nối CSDL SQL Server qua Windows Authentication thành công!");
                    damBaoCauTrucDatabase(connection);
                    return;
                }
            } catch (SQLException ignored) {}

            System.err.println("Không thể kết nối SQL Server (localhost:1433, DB: QuanLySuaChuaXe). Kiểm tra cấu hình kết nối; dữ liệu chưa lưu sẽ không được xem là thành công.");

        } catch (Exception e) {
            connection = null;
            System.err.println("Lỗi khởi tạo kết nối CSDL: " + e.getMessage());
        }
    }

    private static void thucThiAnToan(Statement stmt, String sql) {
        try {
            stmt.execute(sql);
        } catch (Exception ex) {
            // Ghi nhận nhưng không làm gián đoạn các cập nhật tiếp theo
        }
    }

    /**
     * Tự động quét và khôi phục toàn diện tiếng Việt chuẩn cho CSDL nếu bị nạp nhầm mã ANSI/Windows-1252.
     * Áp dụng cho mọi bảng: NhanVien, KhachHang, PhieuTiepNhan, PhuongTien, PhuTung, CongViec, NhaCungCap...
     */
    public static void tuDongKhoiPhucTiengViet(Connection c) {
        if (c == null) return;
        try {
            // 1. Phục hồi Nhân viên (cả bảng NhanVien)
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT maNV, hoTen, chucVu, boPhan, trangThai FROM dbo.NhanVien WHERE " +
                         "chucVu LIKE N'%Ã%' OR chucVu LIKE N'%áº%' OR chucVu LIKE N'%á»%' OR chucVu LIKE N'%Æ%' OR chucVu LIKE N'%Ä%' " +
                         "OR hoTen LIKE N'%Ã%' OR hoTen LIKE N'%áº%' OR hoTen LIKE N'%á»%' OR hoTen LIKE N'%Æ%' OR hoTen LIKE N'%Ä%'")) {
                List<String[]> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)});
                }
                if (!list.isEmpty()) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE dbo.NhanVien SET hoTen=?, chucVu=?, boPhan=?, trangThai=? WHERE maNV=?")) {
                        for (String[] row : list) {
                            up.setString(1, QuyenTruyCap.giaiMaMojibake(row[1]));
                            up.setString(2, QuyenTruyCap.giaiMaMojibake(row[2]));
                            up.setString(3, QuyenTruyCap.giaiMaMojibake(row[3]));
                            up.setString(4, QuyenTruyCap.giaiMaMojibake(row[4]));
                            up.setString(5, row[0]);
                            up.addBatch();
                        }
                        up.executeBatch();
                    }
                }
            } catch (Exception ignored) {}

            // Chuẩn hóa chắc chắn 100% cho 9 nhân viên mặc định của hệ thống
            try (Statement st = c.createStatement()) {
                st.execute("UPDATE dbo.NhanVien SET hoTen = N'Nguyễn Văn Tiếp Tân', chucVu = N'Nhân viên tiếp tân', boPhan = N'Tiếp tân', trangThai = N'Đang làm việc' WHERE maNV = 'NV01'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Trần Văn Sửa Chữa', chucVu = N'Nhân viên sửa chữa', boPhan = N'Xưởng sửa chữa', trangThai = N'Đang làm việc' WHERE maNV = 'NV02'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Nguyễn Văn Kho', chucVu = N'Nhân viên kho', boPhan = N'Kho phụ tùng', trangThai = N'Đang làm việc' WHERE maNV = 'NV03'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Quản Lý Tổng', chucVu = N'Quản lý', boPhan = N'Ban Giám đốc', trangThai = N'Đang làm việc' WHERE maNV = 'NV04'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Trần Thị Thu Ngân', chucVu = N'Nhân viên thu ngân', boPhan = N'Kế toán thu ngân', trangThai = N'Đang làm việc' WHERE maNV = 'NV05'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Lê Văn Cường', chucVu = N'Nhân viên sửa chữa', boPhan = N'Xưởng sửa chữa', trangThai = N'Đang làm việc' WHERE maNV = 'NV101'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Hoàng Đình Kha', chucVu = N'Nhân viên sửa chữa', boPhan = N'Xưởng sửa chữa', trangThai = N'Đang làm việc' WHERE maNV = 'NV102'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Nguyễn Thị Hạnh', chucVu = N'Nhân viên tiếp tân', boPhan = N'Tiếp tân', trangThai = N'Đang làm việc' WHERE maNV = 'NV103'; " +
                           "UPDATE dbo.NhanVien SET hoTen = N'Trần Quốc Phong', chucVu = N'Nhân viên kho', boPhan = N'Kho phụ tùng', trangThai = N'Đang làm việc' WHERE maNV = 'NV104';");
            } catch (Exception ignored) {}

            // 2. Phục hồi Khách hàng
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT maKH, hoTen, diaChi, ghiChu FROM dbo.KhachHang WHERE " +
                         "hoTen LIKE N'%Ã%' OR hoTen LIKE N'%áº%' OR hoTen LIKE N'%á»%' OR hoTen LIKE N'%Æ%' OR hoTen LIKE N'%Ä%' " +
                         "OR diaChi LIKE N'%Ã%' OR diaChi LIKE N'%áº%' OR diaChi LIKE N'%á»%' OR diaChi LIKE N'%Æ%' OR diaChi LIKE N'%Ä%'")) {
                List<String[]> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)});
                }
                if (!list.isEmpty()) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE dbo.KhachHang SET hoTen=?, diaChi=?, ghiChu=? WHERE maKH=?")) {
                        for (String[] row : list) {
                            up.setString(1, QuyenTruyCap.giaiMaMojibake(row[1]));
                            up.setString(2, QuyenTruyCap.giaiMaMojibake(row[2]));
                            up.setString(3, QuyenTruyCap.giaiMaMojibake(row[3]));
                            up.setString(4, row[0]);
                            up.addBatch();
                        }
                        up.executeBatch();
                    }
                }
            } catch (Exception ignored) {}

            // 3. Phục hồi Phiếu tiếp nhận (Trạng thái xe, Yêu cầu dịch vụ, Ghi chú)
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT maPTN, trangThaiXe, yeuCauSC, ghiChu FROM dbo.PhieuTiepNhan WHERE " +
                         "trangThaiXe LIKE N'%Ã%' OR trangThaiXe LIKE N'%áº%' OR trangThaiXe LIKE N'%á»%' OR trangThaiXe LIKE N'%Æ%' OR trangThaiXe LIKE N'%Ä%' " +
                         "OR yeuCauSC LIKE N'%Ã%' OR yeuCauSC LIKE N'%áº%' OR yeuCauSC LIKE N'%á»%' OR yeuCauSC LIKE N'%Æ%' OR yeuCauSC LIKE N'%Ä%'")) {
                List<String[]> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)});
                }
                if (!list.isEmpty()) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE dbo.PhieuTiepNhan SET trangThaiXe=?, yeuCauSC=?, ghiChu=? WHERE maPTN=?")) {
                        for (String[] row : list) {
                            up.setString(1, QuyenTruyCap.giaiMaMojibake(row[1]));
                            up.setString(2, QuyenTruyCap.giaiMaMojibake(row[2]));
                            up.setString(3, QuyenTruyCap.giaiMaMojibake(row[3]));
                            up.setString(4, row[0]);
                            up.addBatch();
                        }
                        up.executeBatch();
                    }
                }
            } catch (Exception ignored) {}

            // Chuẩn hóa các trạng thái xe phổ biến trong PhieuTiepNhan
            try (Statement st = c.createStatement()) {
                st.execute("UPDATE dbo.PhieuTiepNhan SET trangThaiXe = N'Chờ phân công' WHERE trangThaiXe LIKE N'%phÃ¢n%' OR trangThaiXe LIKE N'%Chá»  phÃ%' OR trangThaiXe LIKE N'%Chưa phân%'; " +
                           "UPDATE dbo.PhieuTiepNhan SET trangThaiXe = N'Đang sửa' WHERE trangThaiXe LIKE N'%Ä ang%' OR trangThaiXe LIKE N'%sá»­a%' OR trangThaiXe LIKE N'%Đang sửa%'; " +
                           "UPDATE dbo.PhieuTiepNhan SET trangThaiXe = N'Đã phân công' WHERE trangThaiXe LIKE N'%Ä Ã£ phÃ%' OR trangThaiXe LIKE N'%Đã phân%'; " +
                           "UPDATE dbo.PhieuTiepNhan SET trangThaiXe = N'Chờ tiếp nhận' WHERE trangThaiXe LIKE N'%tiáº¿p%' OR trangThaiXe LIKE N'%Chờ tiếp%'; " +
                           "UPDATE dbo.PhieuTiepNhan SET trangThaiXe = N'Hoàn thành' WHERE trangThaiXe LIKE N'%HoÃ%' OR trangThaiXe LIKE N'%hoÃ%' OR trangThaiXe LIKE N'%Hoàn thành%';");
            } catch (Exception ignored) {}

            // 4. Phục hồi Phụ tùng
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT maPT, tenPT, loaiPT, donViTinh FROM dbo.PhuTung WHERE " +
                         "tenPT LIKE N'%Ã%' OR tenPT LIKE N'%áº%' OR tenPT LIKE N'%á»%' OR tenPT LIKE N'%Æ%' OR tenPT LIKE N'%Ä%'")) {
                List<String[]> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)});
                }
                if (!list.isEmpty()) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE dbo.PhuTung SET tenPT=?, loaiPT=?, donViTinh=? WHERE maPT=?")) {
                        for (String[] row : list) {
                            up.setString(1, QuyenTruyCap.giaiMaMojibake(row[1]));
                            up.setString(2, QuyenTruyCap.giaiMaMojibake(row[2]));
                            up.setString(3, QuyenTruyCap.giaiMaMojibake(row[3]));
                            up.setString(4, row[0]);
                            up.addBatch();
                        }
                        up.executeBatch();
                    }
                }
            } catch (Exception ignored) {}

            // 5. Phục hồi Phương tiện
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT soVIN, hangXe, dongXe, mauXe FROM dbo.PhuongTien WHERE " +
                         "hangXe LIKE N'%Ã%' OR dongXe LIKE N'%Ã%' OR mauXe LIKE N'%Ã%' " +
                         "OR hangXe LIKE N'%áº%' OR dongXe LIKE N'%áº%' OR mauXe LIKE N'%áº%'")) {
                List<String[]> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)});
                }
                if (!list.isEmpty()) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE dbo.PhuongTien SET hangXe=?, dongXe=?, mauXe=? WHERE soVIN=?")) {
                        for (String[] row : list) {
                            up.setString(1, QuyenTruyCap.giaiMaMojibake(row[1]));
                            up.setString(2, QuyenTruyCap.giaiMaMojibake(row[2]));
                            up.setString(3, QuyenTruyCap.giaiMaMojibake(row[3]));
                            up.setString(4, row[0]);
                            up.addBatch();
                        }
                        up.executeBatch();
                    }
                }
            } catch (Exception ignored) {}

            // 6. Phục hồi Nhà cung cấp
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT maNCC, tenNCC, diaChi FROM dbo.NhaCungCap WHERE " +
                         "tenNCC LIKE N'%Ã%' OR diaChi LIKE N'%Ã%' OR tenNCC LIKE N'%áº%' OR diaChi LIKE N'%áº%'")) {
                List<String[]> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3)});
                }
                if (!list.isEmpty()) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE dbo.NhaCungCap SET tenNCC=?, diaChi=? WHERE maNCC=?")) {
                        for (String[] row : list) {
                            up.setString(1, QuyenTruyCap.giaiMaMojibake(row[1]));
                            up.setString(2, QuyenTruyCap.giaiMaMojibake(row[2]));
                            up.setString(3, row[0]);
                            up.addBatch();
                        }
                        up.executeBatch();
                    }
                }
            } catch (Exception ignored) {}

        } catch (Exception ex) {
            System.err.println("Cảnh báo khôi phục tiếng Việt CSDL: " + ex.getMessage());
        }
    }

    // Kiểm tra và cập nhật cấu trúc bảng khi khởi động
    private static synchronized void damBaoCauTrucDatabase(Connection c) {
        if (c == null || daDongBoCauTruc) return;

        // Tự động khôi phục font chữ tiếng Việt ngay khi kết nối
        tuDongKhoiPhucTiengViet(c);

        // Đảm bảo bảng chức vụ và các chức danh động đã sẵn sàng
        DAO.ChucVu_DAO.kiemTraVaKhoiTaoBangChucVu(c);

        try (Statement stmt = c.createStatement()) {
            // NhanVien
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.NhanVien', 'email') IS NULL ALTER TABLE dbo.NhanVien ADD email VARCHAR(100) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.NhanVien', 'bacNghe') IS NULL ALTER TABLE dbo.NhanVien ADD bacNghe NVARCHAR(50) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.NhanVien', 'boPhan') IS NULL ALTER TABLE dbo.NhanVien ADD boPhan NVARCHAR(50) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.NhanVien', 'ngayVaoLam') IS NULL ALTER TABLE dbo.NhanVien ADD ngayVaoLam VARCHAR(20) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.NhanVien', 'trangThai') IS NULL ALTER TABLE dbo.NhanVien ADD trangThai NVARCHAR(30) NOT NULL CONSTRAINT DF_NV_TrangThai DEFAULT N'Đang làm việc' WITH VALUES;");

            // Đảm bảo phiếu sửa chữa chỉ phân công cho nhân viên sửa chữa
            thucThiAnToan(stmt, "UPDATE sc SET sc.maNV = 'NV102' " +
                                "FROM dbo.PhieuSuaChua sc " +
                                "JOIN dbo.NhanVien nv ON sc.maNV = nv.maNV " +
                                "WHERE LOWER(nv.chucVu) NOT LIKE N'%sửa chữa%' AND LOWER(nv.chucVu) NOT LIKE '%ktv%';");

            // Chuẩn hóa cột DATE cho KhachHang và PhuongTien
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.KhachHang', 'ngayDangKy') IS NOT NULL " +
                                "AND (SELECT DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME='KhachHang' AND COLUMN_NAME='ngayDangKy') <> 'date' BEGIN " +
                                "  UPDATE dbo.KhachHang SET ngayDangKy = CONVERT(VARCHAR(10), CONVERT(DATE, ngayDangKy, 103), 120) WHERE ngayDangKy LIKE '__/__/____'; " +
                                "  ALTER TABLE dbo.KhachHang ALTER COLUMN ngayDangKy DATE NULL; " +
                                "END;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhuongTien', 'ngayTiepNhanGanNhat') IS NOT NULL " +
                                "AND (SELECT DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME='PhuongTien' AND COLUMN_NAME='ngayTiepNhanGanNhat') <> 'date' BEGIN " +
                                "  UPDATE dbo.PhuongTien SET ngayTiepNhanGanNhat = CONVERT(VARCHAR(10), CONVERT(DATE, ngayTiepNhanGanNhat, 103), 120) WHERE ngayTiepNhanGanNhat LIKE '__/__/____'; " +
                                "  ALTER TABLE dbo.PhuongTien ALTER COLUMN ngayTiepNhanGanNhat DATE NULL; " +
                                "END;");

            // PhieuTiepNhan / PhieuSuaChua: liên kết tường minh maPTN và maPhieuXuat
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuSuaChua', 'maPTN') IS NULL BEGIN " +
                                "  ALTER TABLE dbo.PhieuSuaChua ADD maPTN VARCHAR(20) NULL CONSTRAINT FK_PSC_PTN REFERENCES dbo.PhieuTiepNhan(maPTN); " +
                                "  EXEC('UPDATE sc SET sc.maPTN = tn.maPTN FROM dbo.PhieuSuaChua sc JOIN dbo.PhieuTiepNhan tn ON sc.maPSC = ''SC'' + SUBSTRING(tn.maPTN, 3, 18) WHERE sc.maPTN IS NULL'); " +
                                "END;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuSuaChua', 'maPhieuXuat') IS NULL ALTER TABLE dbo.PhieuSuaChua ADD maPhieuXuat VARCHAR(20) NULL;");
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.FK_PSC_PhieuXuatKho', 'F') IS NULL AND OBJECT_ID('dbo.PhieuXuatKho', 'U') IS NOT NULL " +
                                "ALTER TABLE dbo.PhieuSuaChua ADD CONSTRAINT FK_PSC_PhieuXuatKho FOREIGN KEY (maPhieuXuat) REFERENCES dbo.PhieuXuatKho(maPhieuXuat);");

            // PhieuNhapKho: trạng thái, ngày giao, ghi chú
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuNhapKho', 'trangThai') IS NULL ALTER TABLE dbo.PhieuNhapKho ADD trangThai VARCHAR(20) NOT NULL CONSTRAINT DF_PNK_TrangThai DEFAULT 'DA_NHAP' WITH VALUES;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuNhapKho', 'ngayDuKienGiao') IS NULL ALTER TABLE dbo.PhieuNhapKho ADD ngayDuKienGiao DATE NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuNhapKho', 'ghiChu') IS NULL ALTER TABLE dbo.PhieuNhapKho ADD ghiChu NVARCHAR(255) NULL;");

            // PhieuBaoHanh
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuBaoHanh', 'ngayLap') IS NULL ALTER TABLE dbo.PhieuBaoHanh ADD ngayLap DATE NOT NULL CONSTRAINT DF_PBH_NgayLap DEFAULT (CONVERT(date, GETDATE())) WITH VALUES;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuBaoHanh', 'maNV') IS NULL ALTER TABLE dbo.PhieuBaoHanh ADD maNV VARCHAR(20) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuBaoHanh', 'ghiChu') IS NULL ALTER TABLE dbo.PhieuBaoHanh ADD ghiChu NVARCHAR(MAX) NULL;");

            // ChiTietPhieuBaoHanh: Hợp nhất Hạng mục bảo hành vào ChiTietPhieuBaoHanh (khóa chính maPBH, maPT)
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.ChiTietPhieuBaoHanh', 'U') IS NULL " +
                                "CREATE TABLE dbo.ChiTietPhieuBaoHanh (" +
                                "  maPBH VARCHAR(20) NOT NULL, maPT VARCHAR(20) NOT NULL, " +
                                "  tenHangMuc NVARCHAR(255) NOT NULL, thoiHanBaoHanh INT NOT NULL DEFAULT 6 CHECK (thoiHanBaoHanh > 0), " +
                                "  ngayHetHan DATE NOT NULL, dieuKienBaoHanh NVARCHAR(MAX) NULL, ghiChu NVARCHAR(MAX) NULL, " +
                                "  loaiHangMuc NVARCHAR(50) NULL DEFAULT N'Phụ tùng / Linh kiện', " +
                                "  CONSTRAINT PK_ChiTietPhieuBaoHanh PRIMARY KEY (maPBH, maPT), " +
                                "  CONSTRAINT FK_CTPBH_PhieuBaoHanh FOREIGN KEY (maPBH) REFERENCES dbo.PhieuBaoHanh(maPBH) ON DELETE CASCADE, " +
                                "  CONSTRAINT FK_CTPBH_PhuTung FOREIGN KEY (maPT) REFERENCES dbo.PhuTung(maPT));");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietPhieuBaoHanh', 'tenHangMuc') IS NULL ALTER TABLE dbo.ChiTietPhieuBaoHanh ADD tenHangMuc NVARCHAR(255) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietPhieuBaoHanh', 'thoiHanBaoHanh') IS NULL ALTER TABLE dbo.ChiTietPhieuBaoHanh ADD thoiHanBaoHanh INT NOT NULL CONSTRAINT DF_CTPBH_ThoiHan DEFAULT 6 WITH VALUES;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietPhieuBaoHanh', 'ngayHetHan') IS NULL ALTER TABLE dbo.ChiTietPhieuBaoHanh ADD ngayHetHan DATE NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietPhieuBaoHanh', 'dieuKienBaoHanh') IS NULL ALTER TABLE dbo.ChiTietPhieuBaoHanh ADD dieuKienBaoHanh NVARCHAR(MAX) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietPhieuBaoHanh', 'ghiChu') IS NULL ALTER TABLE dbo.ChiTietPhieuBaoHanh ADD ghiChu NVARCHAR(MAX) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietPhieuBaoHanh', 'loaiHangMuc') IS NULL ALTER TABLE dbo.ChiTietPhieuBaoHanh ADD loaiHangMuc NVARCHAR(50) NULL CONSTRAINT DF_CTPBH_Loai DEFAULT N'Phụ tùng / Linh kiện' WITH VALUES;");

            // Đảm bảo các mã gói dịch vụ sửa chữa có sẵn trong PhuTung để bảo toàn ràng buộc khóa ngoại FK
            for (int i = 1; i <= 20; i++) {
                String dvCode = String.format("DV%03d", i);
                thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM dbo.PhuTung WHERE maPT='" + dvCode + "') " +
                                    "INSERT INTO dbo.PhuTung (maPT, tenPT, donViTinh, donGiaBan) VALUES ('" + dvCode + "', N'Dịch vụ sửa chữa bảo hành " + i + "', N'Gói', 0);");
            }

            // Chuyển dữ liệu từ bảng cũ HangMucBaoHanh sang ChiTietPhieuBaoHanh nếu bảng cũ còn tồn tại dưới dạng Table
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.HangMucBaoHanh', 'U') IS NOT NULL BEGIN " +
                                "  UPDATE ct SET " +
                                "    ct.tenHangMuc = COALESCE(ct.tenHangMuc, hm.tenHangMuc), " +
                                "    ct.thoiHanBaoHanh = COALESCE(ct.thoiHanBaoHanh, hm.thoiHanBaoHanh, 6), " +
                                "    ct.ngayHetHan = COALESCE(ct.ngayHetHan, hm.ngayHetHan), " +
                                "    ct.dieuKienBaoHanh = COALESCE(ct.dieuKienBaoHanh, hm.dieuKienBaoHanh), " +
                                "    ct.ghiChu = COALESCE(ct.ghiChu, hm.ghiChu) " +
                                "  FROM dbo.ChiTietPhieuBaoHanh ct JOIN dbo.HangMucBaoHanh hm ON ct.maPBH = hm.maPBH; " +
                                "  INSERT INTO dbo.ChiTietPhieuBaoHanh (maPBH, maPT, tenHangMuc, thoiHanBaoHanh, ngayHetHan, dieuKienBaoHanh, ghiChu) " +
                                "  SELECT hm.maPBH, COALESCE((SELECT TOP 1 maPT FROM dbo.PhuTung WHERE tenPT = hm.tenHangMuc), 'PT001'), " +
                                "         hm.tenHangMuc, hm.thoiHanBaoHanh, hm.ngayHetHan, hm.dieuKienBaoHanh, hm.ghiChu " +
                                "  FROM dbo.HangMucBaoHanh hm " +
                                "  WHERE NOT EXISTS (SELECT 1 FROM dbo.ChiTietPhieuBaoHanh ct WHERE ct.maPBH = hm.maPBH); " +
                                "  DROP TABLE dbo.HangMucBaoHanh; " +
                                "END;");

            // Tạo VIEW HangMucBaoHanh tương thích ngược
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.HangMucBaoHanh', 'V') IS NULL AND OBJECT_ID('dbo.HangMucBaoHanh', 'U') IS NULL " +
                                "EXEC('CREATE VIEW dbo.HangMucBaoHanh AS SELECT maPBH, maPT, tenHangMuc, thoiHanBaoHanh, ngayHetHan, dieuKienBaoHanh, ghiChu FROM dbo.ChiTietPhieuBaoHanh');");

            // PhuTung: bổ sung soLuongTon, soLuongToiThieu theo sơ đồ CSDL mới
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhuTung', 'soLuongTon') IS NULL ALTER TABLE dbo.PhuTung ADD soLuongTon INT NOT NULL CONSTRAINT DF_PT_Ton DEFAULT 0 WITH VALUES;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhuTung', 'soLuongToiThieu') IS NULL ALTER TABLE dbo.PhuTung ADD soLuongToiThieu INT NOT NULL CONSTRAINT DF_PT_ToiThieu DEFAULT 5 WITH VALUES;");

            // DichVu & ChiTietPhieuSuaChua (theo sơ đồ CSDL mới)
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.DichVu', 'U') IS NULL " +
                                "CREATE TABLE dbo.DichVu (" +
                                "  maDV VARCHAR(20) NOT NULL PRIMARY KEY, tenDV NVARCHAR(255) NOT NULL, " +
                                "  moTa NVARCHAR(255) NULL, donGia DECIMAL(15,2) NOT NULL DEFAULT 0 CHECK (donGia >= 0), " +
                                "  soLanThucHien INT NOT NULL DEFAULT 1 CHECK (soLanThucHien >= 0));");
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.ChiTietPhieuSuaChua', 'U') IS NULL " +
                                "CREATE TABLE dbo.ChiTietPhieuSuaChua (" +
                                "  maPSC VARCHAR(20) NOT NULL, maPT VARCHAR(20) NOT NULL, noiDungSC NVARCHAR(255) NOT NULL, " +
                                "  tenPhuTung NVARCHAR(150) NULL, soLuong INT NOT NULL DEFAULT 1 CHECK (soLuong >= 0), " +
                                "  donGiaPT DECIMAL(15,2) NOT NULL DEFAULT 0 CHECK (donGiaPT >= 0), " +
                                "  maDV VARCHAR(20) NOT NULL, tenDV NVARCHAR(255) NULL, " +
                                "  donGiaDV DECIMAL(15,2) NOT NULL DEFAULT 0 CHECK (donGiaDV >= 0), " +
                                "  trangThai NVARCHAR(50) NOT NULL DEFAULT N'CHO_THUC_HIEN', " +
                                "  CONSTRAINT PK_ChiTietPhieuSuaChua PRIMARY KEY (maPSC, maPT, maDV), " +
                                "  CONSTRAINT FK_CTPSC_PhieuSuaChua FOREIGN KEY (maPSC) REFERENCES dbo.PhieuSuaChua(maPSC), " +
                                "  CONSTRAINT FK_CTPSC_PhuTung FOREIGN KEY (maPT) REFERENCES dbo.PhuTung(maPT), " +
                                "  CONSTRAINT FK_CTPSC_DichVu FOREIGN KEY (maDV) REFERENCES dbo.DichVu(maDV));");

            // ChiTietSuaChua & ChiTietCongViecSuaChua (tương thích ngược với các DAO hiện hành)
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.ChiTietSuaChua', 'U') IS NULL " +
                                "CREATE TABLE dbo.ChiTietSuaChua (" +
                                "  maPSC VARCHAR(20) NOT NULL, maPT VARCHAR(20) NOT NULL, noiDungSC NVARCHAR(255) NOT NULL, " +
                                "  tenPhuTung NVARCHAR(150) NOT NULL, soLuong INT NOT NULL DEFAULT 1 CHECK (soLuong > 0), " +
                                "  donGia DECIMAL(15,2) NOT NULL CHECK (donGia >= 0), trangThai NVARCHAR(50) NOT NULL DEFAULT N'CHO_THUC_HIEN', " +
                                "  PRIMARY KEY (maPSC, maPT), " +
                                "  CONSTRAINT FK_CTSC_PhieuSuaChua FOREIGN KEY (maPSC) REFERENCES dbo.PhieuSuaChua(maPSC), " +
                                "  CONSTRAINT FK_CTSC_PhuTung FOREIGN KEY (maPT) REFERENCES dbo.PhuTung(maPT));");
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.ChiTietCongViecSuaChua', 'U') IS NULL " +
                                "CREATE TABLE dbo.ChiTietCongViecSuaChua (" +
                                "  maPSC VARCHAR(20) NOT NULL, stt INT NOT NULL, noiDungCongViec NVARCHAR(255) NOT NULL, " +
                                "  tenKTV NVARCHAR(100) NULL, tienCong DECIMAL(15,2) NOT NULL DEFAULT 0 CHECK (tienCong >= 0), " +
                                "  PRIMARY KEY (maPSC, stt), CONSTRAINT FK_CTCV_PSC FOREIGN KEY (maPSC) REFERENCES dbo.PhieuSuaChua(maPSC));");

            // ChiTietHoaDon & ChiTietDichVuHoaDon: Bổ sung donViTinh
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietHoaDon', 'donViTinh') IS NULL ALTER TABLE dbo.ChiTietHoaDon ADD donViTinh NVARCHAR(50) NULL CONSTRAINT DF_CTHD_DonViTinh DEFAULT N'Cái' WITH VALUES;");
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.ChiTietDichVuHoaDon', 'U') IS NULL " +
                                "CREATE TABLE dbo.ChiTietDichVuHoaDon (" +
                                "  maHD VARCHAR(20) NOT NULL, stt INT NOT NULL, tenDichVu NVARCHAR(255) NOT NULL, " +
                                "  donViTinh NVARCHAR(50) NULL CONSTRAINT DF_CTDVHD_DVT DEFAULT N'Lần', " +
                                "  soLuong INT NOT NULL CHECK (soLuong > 0), donGia DECIMAL(15,2) NOT NULL CHECK (donGia >= 0), " +
                                "  PRIMARY KEY (maHD, stt), CONSTRAINT FK_CTDVHD_HoaDon FOREIGN KEY (maHD) REFERENCES dbo.HoaDon(maHD));");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.ChiTietDichVuHoaDon', 'donViTinh') IS NULL ALTER TABLE dbo.ChiTietDichVuHoaDon ADD donViTinh NVARCHAR(50) NULL CONSTRAINT DF_CTDVHD_DonViTinh DEFAULT N'Lần' WITH VALUES;");

            // HoaDon: Bao toan cot soPhieuSC, thiet lap khoa ngoai va chi muc doc nhat loc cho hoa don co hieu luc
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.HoaDon', 'soPhieuSC') IS NULL ALTER TABLE dbo.HoaDon ADD soPhieuSC VARCHAR(20) NULL;");
            thucThiAnToan(stmt, "UPDATE dbo.HoaDon SET soPhieuSC = 'SC001' WHERE maHD = 'HD001' AND soPhieuSC IS NULL;");
            thucThiAnToan(stmt, "UPDATE dbo.HoaDon SET soPhieuSC = 'SC002' WHERE maHD = 'HD002' AND soPhieuSC IS NULL;");
            thucThiAnToan(stmt, "UPDATE dbo.HoaDon SET soPhieuSC = 'SC120' WHERE maHD = 'HD003' AND soPhieuSC IS NULL;");
            thucThiAnToan(stmt, "UPDATE dbo.HoaDon SET trangThai = 'DA_HUY', ghiChu = ISNULL(ghiChu, '') + N' (Hoa don trung SC120)' WHERE maHD = 'HD004' AND (soPhieuSC IS NULL OR trangThai <> 'DA_HUY');");
            thucThiAnToan(stmt, "UPDATE hd SET hd.soPhieuSC = psc.maPSC FROM dbo.HoaDon hd JOIN dbo.PhieuSuaChua psc ON hd.ghiChu LIKE '%' + psc.maPSC + '%' WHERE hd.soPhieuSC IS NULL AND hd.maHD NOT IN ('HD004', 'HD201', 'HD202', 'HD203');");
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.FK_HoaDon_PhieuSuaChua', 'F') IS NULL ALTER TABLE dbo.HoaDon ADD CONSTRAINT FK_HoaDon_PhieuSuaChua FOREIGN KEY (soPhieuSC) REFERENCES dbo.PhieuSuaChua(maPSC);");
            thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UQ_HoaDon_soPhieuSC_Active') CREATE UNIQUE NONCLUSTERED INDEX UQ_HoaDon_soPhieuSC_Active ON dbo.HoaDon(soPhieuSC) WHERE soPhieuSC IS NOT NULL AND trangThai <> 'DA_HUY' AND trangThai <> N'Đã hủy';");

            // PhieuSuaChua: Bo sung gioHenGiao
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhieuSuaChua', 'gioHenGiao') IS NULL ALTER TABLE dbo.PhieuSuaChua ADD gioHenGiao VARCHAR(10) NULL;");

            // NhanVien: Cho phep soDT la NULL
            thucThiAnToan(stmt, "ALTER TABLE dbo.NhanVien ALTER COLUMN soDT VARCHAR(20) NULL;");

            // PhieuXuatKho: Noi long CHECK constraint trang thai de ho tro 'Xuất một phần'
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.CK_PXK_TrangThai', 'C') IS NOT NULL ALTER TABLE dbo.PhieuXuatKho DROP CONSTRAINT CK_PXK_TrangThai;");
            thucThiAnToan(stmt, "ALTER TABLE dbo.PhieuXuatKho ADD CONSTRAINT CK_PXK_TrangThai CHECK (trangThai IN ('DA_HUY', 'DA_XUAT', 'CHO_XUAT', 'XUAT_MOT_PHAN', N'Đã hủy', N'Đã xuất', N'Chờ xuất', N'Xuất một phần'));");

            // Dữ liệu mẫu hóa đơn bán lẻ phụ tùng shop (HD201, HD202, HD203)
            thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD201') " +
                                "INSERT INTO dbo.HoaDon (maHD, maKH, maNV, ngayLap, hinhThucThanhToan, tienDichVu, tienPhuTung, giamGia, ghiChu, trangThai) " +
                                "VALUES ('HD201', 'KH101', 'NV05', '2026-10-25', 'CHUYEN_KHOAN', 0, 420000, 0, N'Bán lẻ phụ tùng tại shop', 'DA_THANH_TOAN');");
            thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietHoaDon WHERE maHD = 'HD201' AND maPT = 'PT101') " +
                                "INSERT INTO dbo.ChiTietHoaDon (maHD, maPT, tenPhuTung, donViTinh, soLuong, donGia) VALUES " +
                                "('HD201', 'PT101', N'Lọc dầu động cơ', N'Chiếc', 1, 150000), " +
                                "('HD201', 'PT103', N'Bugi Denso Iridium', N'Cái', 2, 85000), " +
                                "('HD201', 'PT110', N'Nước làm mát cao cấp', N'Can', 1, 100000);");

            thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD202') " +
                                "INSERT INTO dbo.HoaDon (maHD, maKH, maNV, ngayLap, hinhThucThanhToan, tienDichVu, tienPhuTung, giamGia, ghiChu, trangThai) " +
                                "VALUES ('HD202', 'KH102', 'NV05', '2026-10-26', 'TIEN_MAT', 0, 480000, 5, N'Bán lẻ dầu nhớt động cơ (Chiết khấu 5%)', 'DA_THANH_TOAN');");
            thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietHoaDon WHERE maHD = 'HD202' AND maPT = 'PT104') " +
                                "INSERT INTO dbo.ChiTietHoaDon (maHD, maPT, tenPhuTung, donViTinh, soLuong, donGia) VALUES " +
                                "('HD202', 'PT104', N'Dầu động cơ Castrol Magnatec', N'Lít', 4, 120000);");

            thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD203') " +
                                "INSERT INTO dbo.HoaDon (maHD, maKH, maNV, ngayLap, hinhThucThanhToan, tienDichVu, tienPhuTung, giamGia, ghiChu, trangThai) " +
                                "VALUES ('HD203', 'KH103', 'NV05', '2026-10-27', 'TIEN_MAT', 0, 350000, 0, N'Khách đổi ý trả hàng hủy hóa đơn', 'DA_HUY');");
            thucThiAnToan(stmt, "IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietHoaDon WHERE maHD = 'HD203' AND maPT = 'PT109') " +
                                "INSERT INTO dbo.ChiTietHoaDon (maHD, maPT, tenPhuTung, donViTinh, soLuong, donGia) VALUES " +
                                "('HD203', 'PT109', N'Cần gạt mưa Bosch AeroTwin', N'Bộ', 1, 350000);");

            // PhuTung: bổ sung cột loaiPT và maNCC nếu chưa có
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhuTung', 'loaiPT') IS NULL ALTER TABLE dbo.PhuTung ADD loaiPT NVARCHAR(100) NULL;");
            thucThiAnToan(stmt, "IF COL_LENGTH('dbo.PhuTung', 'maNCC') IS NULL ALTER TABLE dbo.PhuTung ADD maNCC VARCHAR(20) NULL CONSTRAINT FK_PhuTung_NhaCungCap FOREIGN KEY REFERENCES dbo.NhaCungCap(maNCC);");

            // QuyenBoSung & NhatKyQuyen
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.QuyenBoSung', 'U') IS NULL " +
                                "CREATE TABLE dbo.QuyenBoSung (" +
                                "  maNV VARCHAR(20) NOT NULL, maQuyen VARCHAR(40) NOT NULL, " +
                                "  CONSTRAINT PK_QuyenBoSung PRIMARY KEY(maNV, maQuyen), " +
                                "  CONSTRAINT FK_QBS_NhanVien FOREIGN KEY (maNV) REFERENCES dbo.NhanVien(maNV) ON DELETE CASCADE);");
            thucThiAnToan(stmt, "IF OBJECT_ID('dbo.NhatKyQuyen', 'U') IS NULL " +
                                "CREATE TABLE dbo.NhatKyQuyen (" +
                                "  id BIGINT IDENTITY(1,1) PRIMARY KEY, thoiGian DATETIME2 NOT NULL DEFAULT SYSDATETIME(), " +
                                "  nguoiThucHien VARCHAR(20) NOT NULL, doiTuong VARCHAR(20) NOT NULL, " +
                                "  noiDung NVARCHAR(2000) NOT NULL);");

            // Chuẩn hóa Nhóm khách hàng: Chỉ gồm "Khách mới" và "Khách hàng thân thiết".
            // Tự động nâng hạng lên "Khách hàng thân thiết" khi khách có từ 2 lần sửa chữa/tiếp nhận/hóa đơn.
            thucThiAnToan(stmt, "UPDATE dbo.KhachHang SET ghiChu = N'Khách hàng thân thiết' " +
                                "WHERE maKH IN (" +
                                "  SELECT maKH FROM (" +
                                "    SELECT maKH, COUNT(DISTINCT maPTN) as cnt FROM dbo.PhieuTiepNhan GROUP BY maKH HAVING COUNT(DISTINCT maPTN) >= 2 " +
                                "    UNION " +
                                "    SELECT maKH, COUNT(DISTINCT maPSC) as cnt FROM dbo.PhieuSuaChua GROUP BY maKH HAVING COUNT(DISTINCT maPSC) >= 2 " +
                                "    UNION " +
                                "    SELECT maKH, COUNT(DISTINCT maHD) as cnt FROM dbo.HoaDon WHERE trangThai <> 'DA_HUY' GROUP BY maKH HAVING COUNT(DISTINCT maHD) >= 2 " +
                                "  ) t " +
                                ");");
            thucThiAnToan(stmt, "UPDATE dbo.KhachHang SET ghiChu = N'Khách mới' " +
                                "WHERE maKH NOT IN (" +
                                "  SELECT maKH FROM (" +
                                "    SELECT maKH, COUNT(DISTINCT maPTN) as cnt FROM dbo.PhieuTiepNhan GROUP BY maKH HAVING COUNT(DISTINCT maPTN) >= 2 " +
                                "    UNION " +
                                "    SELECT maKH, COUNT(DISTINCT maPSC) as cnt FROM dbo.PhieuSuaChua GROUP BY maKH HAVING COUNT(DISTINCT maPSC) >= 2 " +
                                "    UNION " +
                                "    SELECT maKH, COUNT(DISTINCT maHD) as cnt FROM dbo.HoaDon WHERE trangThai <> 'DA_HUY' GROUP BY maKH HAVING COUNT(DISTINCT maHD) >= 2 " +
                                "  ) t " +
                                ");");

            daDongBoCauTruc = true;
        } catch (SQLException ex) {
            System.err.println("Cảnh báo đồng bộ cấu trúc CSDL: " + ex.getMessage());
        }
    }

    public synchronized void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
            connection = null;

        } catch (SQLException e) {
            System.err.println("Lỗi đóng kết nối: " + e.getMessage());
        }
    }

    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connect();
            }
        } catch (SQLException e) {
            System.err.println("Lỗi kiểm tra kết nối: " + e.getMessage());
        }

        return connection;
    }

    public static void main(String[] args) {
        Connection con = getInstance().getConnection();

        if (con != null) {
            System.out.println("Cơ sở dữ liệu: " + getCatalog(con));
        } else {
            System.out.println("Kết nối thất bại. Xem thông báo lỗi phía trên.");
        }
    }

    private static String getCatalog(Connection con) {
        try {
            return con.getCatalog();
        } catch (SQLException e) {
            return "Không xác định";
        }
    }
}
