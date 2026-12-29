
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.ShopSettings;
import com.uscomputers.pos.uscomputerspos.repository.ShopSettingsRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopSettingsService {

    private final ShopSettingsRepository shopSettingsRepository;

    public ShopSettingsService(
            ShopSettingsRepository shopSettingsRepository) {

        this.shopSettingsRepository = shopSettingsRepository;
    }

    public ShopSettings getSettings() {

        return shopSettingsRepository.findAll()
                .stream()
                .findFirst()
                .orElseGet(() -> {

                    ShopSettings settings = new ShopSettings();

                    settings.setShopName("US COMPUTERS");
                    settings.setAddress("Your Shop Address");
                    settings.setPhone("Your Shop Phone Number");

                    return shopSettingsRepository.save(settings);
                });
    }

    @Transactional
    public ShopSettings saveSettings(ShopSettings settings) {

        if (settings.getShopName() == null
                || settings.getShopName().isBlank()) {
            throw new RuntimeException("Shop name is required!");
        }

        ShopSettings existing = getSettings();

        existing.setShopName(settings.getShopName().trim());
        existing.setAddress(settings.getAddress());
        existing.setPhone(settings.getPhone());

// Save new logo path when a logo is uploaded
        if (settings.getLogoPath() != null
                && !settings.getLogoPath().isBlank()) {

            existing.setLogoPath(settings.getLogoPath());
        }

        return shopSettingsRepository.save(existing);
    }
}
