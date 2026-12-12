-- V2: Create inventory allocation table for order management.
CREATE TABLE IF NOT EXISTS `phanbotonkho` (
    `MaPhanBo` INT NOT NULL AUTO_INCREMENT,
    `MaCTDH` INT NOT NULL,
    `MaTonKho` INT NOT NULL,
    `SoLuong` INT NOT NULL,

    PRIMARY KEY (`MaPhanBo`),

    UNIQUE KEY `UQ_PhanBo_ChiTiet_TonKho`
        (`MaCTDH`, `MaTonKho`),

    KEY `FK_PhanBo_TonKho` (`MaTonKho`),

    CONSTRAINT `FK_PhanBo_ChiTietDonHang`
        FOREIGN KEY (`MaCTDH`)
        REFERENCES `chitietdonhang` (`MaCTDH`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,

    CONSTRAINT `FK_PhanBo_TonKho`
        FOREIGN KEY (`MaTonKho`)
        REFERENCES `tonkho` (`MaTonKho`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,

    CONSTRAINT `CK_PhanBo_SoLuong`
        CHECK (`SoLuong` > 0)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;
