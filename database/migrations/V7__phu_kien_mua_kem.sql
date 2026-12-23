-- Phụ kiện không có cấu hình RAM/ROM.
ALTER TABLE phienban MODIFY MaCHDL INT NULL;

CREATE TABLE phukienmuakem (
    MaSP INT NOT NULL,
    MaPB INT NOT NULL,
    ThuTu INT NOT NULL,
    PRIMARY KEY (MaSP, MaPB),
    CONSTRAINT fk_pk_phone FOREIGN KEY (MaSP) REFERENCES sanpham(MaSP),
    CONSTRAINT fk_pk_accessory FOREIGN KEY (MaPB) REFERENCES phienban(MaPB)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
