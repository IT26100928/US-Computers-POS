package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.DiscountSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountSettingRepository
        extends JpaRepository<DiscountSetting, Long> {
}