-- Một khách hàng có thể cập nhật đánh giá của mình cho từng mẫu sản phẩm.
CREATE TABLE danhgia (
    MaDanhGia BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    MaSP INT NOT NULL,
    MaKH INT NOT NULL,
    SoSao TINYINT NOT NULL,
    NoiDung TEXT NULL,
    HienThi TINYINT NOT NULL DEFAULT 0,
    NgayTao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_danhgia_sp_kh UNIQUE (MaSP, MaKH),
    CONSTRAINT fk_danhgia_sp FOREIGN KEY (MaSP) REFERENCES sanpham (MaSP),
    CONSTRAINT fk_danhgia_kh FOREIGN KEY (MaKH) REFERENCES khachhang (MaKH),
    CONSTRAINT ck_danhgia_sao CHECK (SoSao BETWEEN 1 AND 5),
    CONSTRAINT ck_danhgia_hienthi CHECK (HienThi IN (0, 1)),
    INDEX ix_danhgia_thongke (MaSP, HienThi, SoSao)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
