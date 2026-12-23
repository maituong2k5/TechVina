
package com.phoneshop.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.ThiTruong;

/**
 * Repository quản lý thị trường phân phối sản phẩm.
 */
@Repository
public interface ThiTruongRepository extends JpaRepository<ThiTruong, Integer> {

}
