package Entity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Lớp thực thể Nhân viên.
 */
public class NhanVien {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static final String DANG_LAM  = "DANG_LAM";
    public static final String NGHI_PHEP = "NGHI_PHEP";
    public static final String THU_VIEC  = "THU_VIEC";
    public static final String NGUNG     = "NGUNG";

    private String maNV;
    private String hoTen;
    private String taiKhoan;
    private String matKhau;
    private String vaiTro;
    private String trangThai;        // DANG_LAM | NGHI_PHEP | THU_VIEC | NGUNG
    private String[] cacQuyen;       // Danh sách quyền bổ sung
    private String soDT;
    private String email;
    private String bacNghe;          // Bậc nghề
    private String boPhan;           // Ban Cố Vấn Dịch Vụ, Xưởng Sửa Chữa...
    private LocalDate ngayVaoLam;

    public NhanVien() {
    }

    /** Bản nháp để sửa form, tránh đổi dữ liệu đang dùng trước khi lưu SQL. */
    public NhanVien(NhanVien nguon) {
        this(nguon.maNV, nguon.hoTen, nguon.taiKhoan, nguon.matKhau,
                nguon.vaiTro, nguon.trangThai, nguon.cacQuyen, nguon.soDT,
                nguon.email, nguon.bacNghe, nguon.boPhan, nguon.ngayVaoLam);
    }

    public NhanVien(String maNV) {
        this.maNV = maNV;
    }

    public NhanVien(String maNV, String hoTen,
                    String taiKhoan, String matKhau,
                    String vaiTro) {
        this(maNV, hoTen, taiKhoan, matKhau, vaiTro, DANG_LAM, null);
    }

    public NhanVien(String maNV, String hoTen,
                    String taiKhoan, String matKhau,
                    String vaiTro, String trangThai) {
        this(maNV, hoTen, taiKhoan, matKhau, vaiTro, trangThai, null);
    }

    public NhanVien(String maNV, String hoTen,
                    String taiKhoan, String matKhau,
                    String vaiTro, String trangThai, String[] cacQuyen) {
        this(maNV, hoTen, taiKhoan, matKhau, vaiTro, trangThai, cacQuyen, null, null, null, null, (LocalDate) null);
    }

    public NhanVien(String maNV, String hoTen,
                    String taiKhoan, String matKhau,
                    String vaiTro, String trangThai, String[] cacQuyen,
                    String soDT, String email, String bacNghe, String boPhan, String ngayVaoLam) {
        this(maNV, hoTen, taiKhoan, matKhau, vaiTro, trangThai, cacQuyen, soDT, email, bacNghe, boPhan, parseLocalDate(ngayVaoLam));
    }

    public NhanVien(String maNV, String hoTen,
                    String taiKhoan, String matKhau,
                    String vaiTro, String trangThai, String[] cacQuyen,
                    String soDT, String email, String bacNghe, String boPhan, LocalDate ngayVaoLam) {
        this.maNV = maNV;
        this.hoTen = QuyenTruyCap.giaiMaMojibake(hoTen);
        this.taiKhoan = taiKhoan;
        this.matKhau = matKhau;
        this.vaiTro = QuyenTruyCap.giaiMaMojibake(vaiTro);
        this.trangThai = QuyenTruyCap.giaiMaMojibake(trangThai == null ? DANG_LAM : trangThai);
        setCacQuyen(cacQuyen);
        this.soDT = soDT;
        this.email = email;
        this.bacNghe = QuyenTruyCap.giaiMaMojibake(bacNghe);
        this.boPhan = QuyenTruyCap.giaiMaMojibake(boPhan);
        this.ngayVaoLam = ngayVaoLam;
    }

    public static LocalDate parseLocalDate(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        String v = s.trim();
        try {
            if (v.contains("/")) {
                String[] p = v.split("/");
                if (p.length == 3) {
                    return LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
                }
            } else if (v.contains("-")) {
                if (v.length() >= 10) return LocalDate.parse(v.substring(0, 10));
                return LocalDate.parse(v);
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    public String getMaNV() { return maNV; }
    public void setMaNV(String maNV) { this.maNV = maNV; }

    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = QuyenTruyCap.giaiMaMojibake(hoTen); }

    public String getTaiKhoan() { return taiKhoan; }
    public void setTaiKhoan(String taiKhoan) { this.taiKhoan = taiKhoan; }

    public String getMatKhau() { return matKhau; }
    public void setMatKhau(String matKhau) { this.matKhau = matKhau; }

    public String getVaiTro() { return vaiTro; }
    public void setVaiTro(String vaiTro) { this.vaiTro = QuyenTruyCap.giaiMaMojibake(vaiTro); }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = QuyenTruyCap.giaiMaMojibake(trangThai); }

    public boolean dangHoatDong() {
        if (trangThai == null || trangThai.trim().isEmpty()) return true;
        String clear = QuyenTruyCap.giaiMaMojibake(trangThai);
        String tt = java.text.Normalizer.normalize(clear, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace("đ", "d").trim().toUpperCase(java.util.Locale.ROOT);
        if (tt.contains("NGUNG") || tt.contains("KHOA") || tt.contains("THOI") || tt.contains("THÔI")) {
            return false;
        }
        return true;
    }

    public String[] getCacQuyen() { return cacQuyen == null ? null : cacQuyen.clone(); }
    public void setCacQuyen(String[] cacQuyen) {
        this.cacQuyen = cacQuyen == null ? null : cacQuyen.clone();
    }

    public String getSoDT() {
        return soDT != null ? soDT : "";
    }
    public void setSoDT(String soDT) { this.soDT = soDT; }

    public String getEmail() {
        return email != null ? email : "";
    }
    public void setEmail(String email) { this.email = email; }

    public String getSoDTHienThi() {
        return (soDT != null && !soDT.trim().isEmpty()) ? soDT.trim() : "Chưa cập nhật";
    }

    public String getEmailHienThi() {
        return (email != null && !email.trim().isEmpty()) ? email.trim() : "Chưa cập nhật";
    }

    public String getBacNghe() {
        return bacNghe != null ? bacNghe.trim() : "";
    }
    public String getBacNgheHienThi() {
        return (bacNghe != null && !bacNghe.trim().isEmpty()) ? bacNghe.trim() : "Chưa cập nhật";
    }
    public void setBacNghe(String bacNghe) { this.bacNghe = QuyenTruyCap.giaiMaMojibake(bacNghe); }

    public String getBoPhan() {
        return boPhan != null ? boPhan.trim() : "";
    }
    public String getBoPhanHienThi() {
        return (boPhan != null && !boPhan.trim().isEmpty()) ? boPhan.trim() : "Chưa cập nhật";
    }
    public void setBoPhan(String boPhan) { this.boPhan = QuyenTruyCap.giaiMaMojibake(boPhan); }

    public LocalDate getNgayVaoLam() {
        return ngayVaoLam;
    }
    public String getNgayVaoLamHienThi() {
        return ngayVaoLam != null ? ngayVaoLam.format(DATE_FORMATTER) : "Chưa cập nhật";
    }
    public void setNgayVaoLam(LocalDate ngayVaoLam) { this.ngayVaoLam = ngayVaoLam; }
    public void setNgayVaoLam(String ngayVaoLam) { this.ngayVaoLam = parseLocalDate(ngayVaoLam); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NhanVien nhanVien = (NhanVien) o;
        return Objects.equals(maNV, nhanVien.maNV);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maNV);
    }

    @Override
    public String toString() {
        if (hoTen != null && !hoTen.trim().isEmpty()) {
            return (maNV != null && !maNV.trim().isEmpty()) ? (maNV + " - " + hoTen) : hoTen;
        }
        return maNV != null ? maNV : "";
    }

    /** Kiểm tra có quyền truy cập 1 module không. */
    public boolean coQuyen(String maModule) {
        if (cacQuyen == null) return false;
        for (String q : cacQuyen) if (q.equals(maModule)) return true;
        return false;
    }

    /** Khởi tạo quyền mặc định theo vai trò (gọi 1 lần khi cần). */
    public void khoiTaoQuyenMacDinh() {
        QuyenTruyCap.VaiTro vt = QuyenTruyCap.vaiTro(this);
        switch (vt) {
            case QUAN_LY ->
                cacQuyen = new String[]{"KH","PT","BH","SC","TD","PHUTUNG","NHAPKHO","XUATKHO","TONKHO","NV","PQ","HD","BCDT"};
            case TIEP_TAN ->
                cacQuyen = new String[]{"KH","PT","BH","HD"};
            case THU_NGAN ->
                cacQuyen = new String[]{"HD","BCDT","KH","PT"};
            case SUA_CHUA ->
                cacQuyen = new String[]{"SC","TD","TONKHO"};
            case KHO ->
                cacQuyen = new String[]{"PHUTUNG","NHAPKHO","XUATKHO","TONKHO"};
            default -> {}
        }
    }
}
