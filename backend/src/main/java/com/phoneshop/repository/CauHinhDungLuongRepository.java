
package com.phoneshop.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.CauHinhDungLuong;

/**
 * Repository quản lý cấu hình dung lượng RAM và ROM.
 */
@Repository
public interface CauHinhDungLuongRepository extends JpaRepository<CauHinhDungLuong, Integer> {

}
