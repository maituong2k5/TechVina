
package com.phoneshop.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.dto.LookupResponseDTO;
import com.phoneshop.entity.CauHinhDungLuong;
import com.phoneshop.entity.ThiTruong;
import com.phoneshop.repository.CauHinhDungLuongRepository;
import com.phoneshop.repository.DanhMucRepository;
import com.phoneshop.repository.HangRepository;
import com.phoneshop.repository.KhoRepository;
import com.phoneshop.repository.MauSacRepository;
import com.phoneshop.repository.ThiTruongRepository;

/**
 * Service cung cấp dữ liệu dùng chung cho các chức năng quản lý sản phẩm, phiên
 * bản sản phẩm và tồn kho.
 */
@Service
@Transactional(readOnly = true)
public class AdminLookupService {

	private final DanhMucRepository danhMucRepository;
	private final HangRepository hangRepository;
	private final MauSacRepository mauSacRepository;
	private final CauHinhDungLuongRepository cauHinhDungLuongRepository;
	private final ThiTruongRepository thiTruongRepository;
	private final KhoRepository khoRepository;

	/**
	 * Constructor Injection.
	 */
	public AdminLookupService(DanhMucRepository danhMucRepository, HangRepository hangRepository,
			MauSacRepository mauSacRepository, CauHinhDungLuongRepository cauHinhDungLuongRepository,
			ThiTruongRepository thiTruongRepository, KhoRepository khoRepository) {

		this.danhMucRepository = danhMucRepository;
		this.hangRepository = hangRepository;
		this.mauSacRepository = mauSacRepository;
		this.cauHinhDungLuongRepository = cauHinhDungLuongRepository;
		this.thiTruongRepository = thiTruongRepository;
		this.khoRepository = khoRepository;
	}

	/**
	 * Lấy danh sách danh mục đang hoạt động theo thứ tự hiển thị.
	 */
	public List<LookupResponseDTO> layDanhSachDanhMuc() {

		return danhMucRepository.findByTrangThaiTrueOrderByThuTuHienThiAsc().stream()
				.map(danhMuc -> new LookupResponseDTO(danhMuc.getMaDanhMuc(), danhMuc.getTenDanhMuc())).toList();
	}

	/**
	 * Lấy danh sách hãng sản xuất theo tên.
	 */
	public List<LookupResponseDTO> layDanhSachHang() {

		return hangRepository.findAllByOrderByTenHangAsc().stream()
				.map(hang -> new LookupResponseDTO(hang.getMaHang(), hang.getTenHang())).toList();
	}

	/**
	 * Lấy danh sách màu sắc theo tên.
	 */
	public List<LookupResponseDTO> layDanhSachMauSac() {

		return mauSacRepository.findAllByOrderByTenMauAsc().stream()
				.map(mauSac -> new LookupResponseDTO(mauSac.getMaMauSac(), mauSac.getTenMau())).toList();
	}

	/**
	 * Lấy danh sách cấu hình dung lượng. Sắp xếp theo RAM, sau đó theo ROM tăng
	 * dần.
	 */
	public List<LookupResponseDTO> layDanhSachCauHinh() {

		return cauHinhDungLuongRepository.findAll().stream()
				.sorted(Comparator.comparingInt((CauHinhDungLuong cauHinh) -> cauHinh.getRam().getDungLuong())
						.thenComparingInt(cauHinh -> cauHinh.getRom().getDungLuong())
						.thenComparing(CauHinhDungLuong::getMaCHDL))
				.map(cauHinh -> new LookupResponseDTO(cauHinh.getMaCHDL(),
						cauHinh.getRam().getDungLuong() + "GB RAM / " + cauHinh.getRom().getDungLuong() + "GB ROM"))
				.toList();
	}

	/**
	 * Lấy danh sách thị trường theo tên.
	 */
	public List<LookupResponseDTO> layDanhSachThiTruong() {

		return thiTruongRepository.findAll().stream()
				.sorted(Comparator.comparing(ThiTruong::getTenThiTruong, String.CASE_INSENSITIVE_ORDER))
				.map(thiTruong -> new LookupResponseDTO(thiTruong.getMaThiTruong(), thiTruong.getTenThiTruong()))
				.toList();
	}

	/**
	 * Lấy danh sách kho hàng theo tên kho.
	 */
	public List<LookupResponseDTO> layDanhSachKho() {

		return khoRepository.findAllByOrderByTenKhoAsc().stream()
				.map(kho -> new LookupResponseDTO(kho.getMaKho(), kho.getTenKho())).toList();
	}
}
