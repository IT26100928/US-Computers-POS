
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.DiscountSetting;
import com.uscomputers.pos.uscomputerspos.repository.DiscountSettingRepository;

import org.springframework.stereotype.Service;

@Service
public class DiscountSettingService {

    private final DiscountSettingRepository discountSettingRepository;

    public DiscountSettingService(
            DiscountSettingRepository discountSettingRepository) {
        this.discountSettingRepository = discountSettingRepository;
    }

    public DiscountSetting getSettings() {
        return discountSettingRepository.findById(1L)
                .orElseGet(() -> {
                    DiscountSetting setting = new DiscountSetting();
                    setting.setMaximumDiscount(0);
                    return discountSettingRepository.save(setting);
                });
    }

    public DiscountSetting updateMaximumDiscount(double maximumDiscount) {

        if (!Double.isFinite(maximumDiscount)
                || maximumDiscount < 0
                || maximumDiscount > 100) {
            throw new RuntimeException(
                    "Discount must be between 0 and 100!");
        }

        DiscountSetting setting = getSettings();
        setting.setMaximumDiscount(maximumDiscount);

        return discountSettingRepository.save(setting);
    }
}
