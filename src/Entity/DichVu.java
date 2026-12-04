package Entity;

import java.util.Objects;

/**
 * Lớp thực thể Dịch vụ sửa chữa / bảo dưỡng.
 */
public class DichVu {
    private String maDV;
    private String tenDV;
    private String moTa;
    private double donGia;
    private int soLanThucHien;

    public DichVu() {
    }

    public DichVu(String maDV) {
        this.maDV = maDV;
    }

    public DichVu(String maDV, String tenDV, String moTa, double donGia, int soLanThucHien) {
        this.maDV = maDV;
        this.tenDV = tenDV;
        this.moTa = moTa;
        this.donGia = donGia;
        this.soLanThucHien = soLanThucHien;
    }

    public String getMaDV() {
        return maDV;
    }

    public void setMaDV(String maDV) {
        this.maDV = maDV;
    }

    public String getTenDV() {
        return tenDV;
    }

    public void setTenDV(String tenDV) {
        this.tenDV = tenDV;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public double getDonGia() {
        return donGia;
    }

    public void setDonGia(double donGia) {
        if (donGia < 0) throw new IllegalArgumentException("Đơn giá dịch vụ không được âm.");
        this.donGia = donGia;
    }

    public int getSoLanThucHien() {
        return soLanThucHien;
    }

    public void setSoLanThucHien(int soLanThucHien) {
        if (soLanThucHien < 0) throw new IllegalArgumentException("Số lần thực hiện không được âm.");
        this.soLanThucHien = soLanThucHien;
    }

    public double tongTien() {
        return donGia * soLanThucHien;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DichVu dichVu = (DichVu) o;
        return Objects.equals(maDV, dichVu.maDV);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maDV);
    }

    @Override
    public String toString() {
        return (maDV != null ? maDV + " - " : "") + (tenDV != null ? tenDV : "") + " (" + String.format("%,.0f", tongTien()) + " đ)";
    }
}
