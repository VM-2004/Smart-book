package com.smart.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		// Serve uploaded files from /uploads/**
		Path uploadPath = Paths.get("Uploads");
		String uploadPathStr = uploadPath.toFile().getAbsolutePath();

		registry.addResourceHandler("/uploads/**").addResourceLocations("file:" + uploadPathStr + "/");

		// Also serve from static resources if needed
		registry.addResourceHandler("/images/**").addResourceLocations("classpath:/static/images/");
	}
}