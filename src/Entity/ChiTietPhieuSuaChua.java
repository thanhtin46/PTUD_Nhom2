package Entity;

import java.util.Objects;

/**
 * Lớp thực thể Chi tiết phiếu sửa chữa (gồm phụ tùng và dịch vụ).
 */
public class ChiTietPhieuSuaChua {
    private PhieuSuaChua maPSC;
    private PhuTung maPT;
    private String noiDungSC;
    private String tenPhuTung;
    private int soLuong;
    private double donGiaPT;
    private DichVu maDV;
    private String tenDV;
    private double donGiaDV;
    private String trangThai;

    public ChiTietPhieuSuaChua() {
    }

    public ChiTietPhieuSuaChua(PhieuSuaChua maPSC, PhuTung maPT, String noiDungSC,
                               String tenPhuTung, int soLuong, double donGiaPT,
                               DichVu maDV, String tenDV, double donGiaDV, String trangThai) {
        this.maPSC = maPSC;
        this.maPT = maPT;
        this.noiDungSC = noiDungSC;
        this.tenPhuTung = tenPhuTung;
        this.soLuong = soLuong;
        this.donGiaPT = donGiaPT;
        this.maDV = maDV;
        this.tenDV = tenDV;
        this.donGiaDV = donGiaDV;
        this.trangThai = trangThai;
    }

    public PhieuSuaChua getMaPSC() {
        return maPSC;
    }

    public void setMaPSC(PhieuSuaChua maPSC) {
        this.maPSC = maPSC;
    }

    public PhuTung getMaPT() {
        return maPT;
    }

    public void setMaPT(PhuTung maPT) {
        this.maPT = maPT;
    }

    public String getNoiDungSC() {
        return noiDungSC;
    }

    public void setNoiDungSC(String noiDungSC) {
        this.noiDungSC = noiDungSC;
    }

    public String getTenPhuTung() {
        if (tenPhuTung != null && !tenPhuTung.isEmpty()) return tenPhuTung;
        return maPT != null ? maPT.getTen() : "";
    }

    public void setTenPhuTung(String tenPhuTung) {
        this.tenPhuTung = tenPhuTung;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        if (soLuong < 0) throw new IllegalArgumentException("Số lượng không được âm.");
        this.soLuong = soLuong;
    }

    public double getDonGiaPT() {
        return donGiaPT;
    }

    public void setDonGiaPT(double donGiaPT) {
        if (donGiaPT < 0) throw new IllegalArgumentException("Đơn giá phụ tùng không được âm.");
        this.donGiaPT = donGiaPT;
    }

    public DichVu getMaDV() {
        return maDV;
    }

    public void setMaDV(DichVu maDV) {
        this.maDV = maDV;
    }

    public String getTenDV() {
        if (tenDV != null && !tenDV.isEmpty()) return tenDV;
        return maDV != null ? maDV.getTenDV() : "";
    }

    public void setTenDV(String tenDV) {
        this.tenDV = tenDV;
    }

    public double getDonGiaDV() {
        return donGiaDV;
    }

    public void setDonGiaDV(double donGiaDV) {
        if (donGiaDV < 0) throw new IllegalArgumentException("Đơn giá dịch vụ không được âm.");
        this.donGiaDV = donGiaDV;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public double thanhTien() {
        return (soLuong * donGiaPT) + donGiaDV;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ChiTietPhieuSuaChua that = (ChiTietPhieuSuaChua) o;
        return Objects.equals(maPSC, that.maPSC) &&
               Objects.equals(maPT, that.maPT) &&
               Objects.equals(maDV, that.maDV);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maPSC, maPT, maDV);
    }

    @Override
    public String toString() {
        String psc = maPSC != null ? maPSC.getMaPSC() : "";
        return psc + " - " + (noiDungSC != null ? noiDungSC : getTenDV()) + " (" + String.format("%,.0f", thanhTien()) + " đ)";
    }
}
