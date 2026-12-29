
package com.uscomputers.pos.uscomputerspos.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class ShopLogoWebConfig implements WebMvcConfigurer {

    @Value("${app.shop.logo-directory}")
    private String logoDirectory;

    @Override
    public void addResourceHandlers(
            ResourceHandlerRegistry registry) {

        String location = Path.of(logoDirectory)
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        if (!location.endsWith("/")) {
            location += "/";
        }

        registry.addResourceHandler("/shop-logos/**")
                .addResourceLocations(location);
    }
}
