
package com.phoneshop.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.PhienBanRequestDTO;
import com.phoneshop.dto.PhienBanResponseDTO;
import com.phoneshop.entity.CauHinhDungLuong;
import com.phoneshop.entity.MauSac;
import com.phoneshop.entity.PhienBan;
import com.phoneshop.entity.SanPham;
import com.phoneshop.entity.ThiTruong;
import com.phoneshop.repository.CauHinhDungLuongRepository;
import com.phoneshop.repository.MauSacRepository;
import com.phoneshop.repository.PhienBanRepository;
import com.phoneshop.repository.SanPhamRepository;
import com.phoneshop.repository.ThiTruongRepository;

/**
 * Service quản lý phiên bản sản phẩm dành cho ADMIN và STAFF.
 */
@Service
@Transactional
public class AdminPhienBanService {

	private final PhienBanRepository phienBanRepository;
	private final SanPhamRepository sanPhamRepository;
	private final CauHinhDungLuongRepository cauHinhDungLuongRepository;
	private final MauSacRepository mauSacRepository;
	private final ThiTruongRepository thiTruongRepository;

	public AdminPhienBanService(PhienBanRepository phienBanRepository, SanPhamRepository sanPhamRepository,
			CauHinhDungLuongRepository cauHinhDungLuongRepository, MauSacRepository mauSacRepository,
			ThiTruongRepository thiTruongRepository) {

		this.phienBanRepository = phienBanRepository;
		this.sanPhamRepository = sanPhamRepository;
		this.cauHinhDungLuongRepository = cauHinhDungLuongRepository;
		this.mauSacRepository = mauSacRepository;
		this.thiTruongRepository = thiTruongRepository;
	}

	/**
	 * 1. Tìm kiếm, lọc và phân trang phiên bản.
	 */
	@Transactional(readOnly = true)
	public Page<PhienBanResponseDTO> layDanhSachPhienBan(String keyword, Integer maSP, Integer maCHDL, Integer maMauSac,
			Integer maThiTruong, Boolean noiBat, int page, int size) {

		if (page < 0 || size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thong tin phan trang khong hop le");
		}

		if (keyword != null) {
			keyword = keyword.trim();

			if (keyword.isEmpty()) {
				keyword = null;
			}
		}

		Pageable pageable = PageRequest.of(page, size, Sort.by("maPB").descending());

		return phienBanRepository.timKiemPhienBanQuanLy(keyword, maSP, maCHDL, maMauSac, maThiTruong, noiBat, pageable)
				.map(this::mapToDTO);
	}

	/**
	 * 2. Lấy chi tiết phiên bản.
	 */
	@Transactional(readOnly = true)
	public PhienBanResponseDTO layChiTietPhienBan(Integer maPB) {

		return mapToDTO(timPhienBanTheoId(maPB));
	}

	/**
	 * 3. Thêm phiên bản sản phẩm.
	 */
	public PhienBanResponseDTO themPhienBan(PhienBanRequestDTO request) {

		kiemTraRequest(request);

		String sku = request.getSku().trim();

		if (phienBanRepository.existsBySkuIgnoreCase(sku)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU da ton tai");
		}

		if (phienBanRepository.existsBySanPham_MaSPAndCauHinhDungLuong_MaCHDLAndMauSac_MaMauSacAndThiTruong_MaThiTruong(
				request.getMaSP(), request.getMaCauHinh(), request.getMaMau(), request.getMaThiTruong())) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "To hop phien ban da ton tai");
		}

		PhienBan phienBan = new PhienBan();

		ganThongTinPhienBan(phienBan, request);

		phienBan.setNoiBat(Boolean.TRUE.equals(request.getNoiBat()));

		return mapToDTO(phienBanRepository.saveAndFlush(phienBan));
	}

	/**
	 * 4. Cập nhật phiên bản sản phẩm.
	 */
	public PhienBanResponseDTO capNhatPhienBan(Integer maPB, PhienBanRequestDTO request) {

		kiemTraRequest(request);

		PhienBan phienBan = timPhienBanTheoId(maPB);

		String sku = request.getSku().trim();

		if (phienBanRepository.existsBySkuIgnoreCaseAndMaPBNot(sku, maPB)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU da ton tai");
		}

		if (phienBanRepository
				.existsBySanPham_MaSPAndCauHinhDungLuong_MaCHDLAndMauSac_MaMauSacAndThiTruong_MaThiTruongAndMaPBNot(
						request.getMaSP(), request.getMaCauHinh(), request.getMaMau(), request.getMaThiTruong(),
						maPB)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "To hop phien ban da ton tai");
		}

		ganThongTinPhienBan(phienBan, request);

		if (request.getNoiBat() != null) {
			phienBan.setNoiBat(request.getNoiBat());
		}

		return mapToDTO(phienBanRepository.saveAndFlush(phienBan));
	}

	/**
	 * 5. Cập nhật trạng thái nổi bật.
	 */
	public PhienBanResponseDTO capNhatNoiBat(Integer maPB, Boolean noiBat) {

		if (noiBat == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trang thai noi bat khong hop le");
		}

		PhienBan phienBan = timPhienBanTheoId(maPB);

		phienBan.setNoiBat(noiBat);

		return mapToDTO(phienBanRepository.saveAndFlush(phienBan));
	}

	/**
	 * 6. Kiểm tra dữ liệu đầu vào.
	 */
	private void kiemTraRequest(PhienBanRequestDTO request) {

		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Du lieu khong hop le");
		}

		if (request.getSku() == null || request.getSku().trim().isEmpty()) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SKU khong duoc de trong");
		}

		if (request.getSku().trim().length() > 50) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SKU khong duoc vuot qua 50 ky tu");
		}

		if (request.getMaSP() == null || request.getMaCauHinh() == null || request.getMaMau() == null
				|| request.getMaThiTruong() == null) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thieu thong tin phien ban");
		}
	}

	/**
	 * 7. Kiểm tra khóa ngoại và gán thông tin.
	 */
	private void ganThongTinPhienBan(PhienBan phienBan, PhienBanRequestDTO request) {

		SanPham sanPham = sanPhamRepository.findById(request.getMaSP())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay san pham"));

		CauHinhDungLuong cauHinh = cauHinhDungLuongRepository.findById(request.getMaCauHinh()).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay cau hinh dung luong"));

		MauSac mauSac = mauSacRepository.findById(request.getMaMau())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay mau sac"));

		ThiTruong thiTruong = thiTruongRepository.findById(request.getMaThiTruong())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay thi truong"));

		phienBan.setSanPham(sanPham);
		phienBan.setCauHinhDungLuong(cauHinh);
		phienBan.setMauSac(mauSac);
		phienBan.setThiTruong(thiTruong);
		phienBan.setSku(request.getSku().trim());
	}

	/**
	 * 8. Tìm phiên bản theo mã.
	 */
	private PhienBan timPhienBanTheoId(Integer maPB) {

		return phienBanRepository.findById(maPB).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay phien ban san pham"));
	}

	/**
	 * 9. Chuyển Entity sang ResponseDTO.
	 */
	private PhienBanResponseDTO mapToDTO(PhienBan phienBan) {

		PhienBanResponseDTO dto = new PhienBanResponseDTO();

		dto.setMaPB(phienBan.getMaPB());

		dto.setMaSP(phienBan.getSanPham().getMaSP());
		dto.setTenSP(phienBan.getSanPham().getTenSP());

		dto.setMaCauHinh(phienBan.getCauHinhDungLuong() == null ? null : phienBan.getCauHinhDungLuong().getMaCHDL());

		dto.setMaMau(phienBan.getMauSac().getMaMauSac());

		dto.setTenMau(phienBan.getMauSac().getTenMau());

		dto.setMaThiTruong(phienBan.getThiTruong().getMaThiTruong());

		dto.setTenThiTruong(phienBan.getThiTruong().getTenThiTruong());

		dto.setSku(phienBan.getSku());
		dto.setNoiBat(phienBan.getNoiBat());

		return dto;
	}
}
