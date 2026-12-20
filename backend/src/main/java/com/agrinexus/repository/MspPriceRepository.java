package com.agrinexus.repository;

import com.agrinexus.entity.MspPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MspPriceRepository extends JpaRepository<MspPrice, Long> {
    List<MspPrice> findAllByOrderByMarketingYearDescCropAsc();
}
